package com.emmanuelyator.mydistro.feature.driver.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DriverProfileUiState(
    val fullName: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val vehicleRegistration: String = "",
    val vehicleMake: String = "",
    val vehicleModel: String = "",
    val vehicleImageUrl: String = "",
    val avatarUrl: String = "",
    val isLoading: Boolean = true
) {
    val initials: String
        get() {
            val parts = fullName.split(" ").filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> ""
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts[0].first()}${parts.last().first()}".uppercase()
            }
        }

    val vehicleLabel: String
        get() = vehicleRegistration.takeIf { it.isNotBlank() && it != "—" } ?: "No vehicle assigned"
}

@HiltViewModel
class DriverProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverProfileUiState())
    val uiState: StateFlow<DriverProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val driver = when (val result = authRepository.currentDriver()) {
                is DataResult.Success -> result.data
                is DataResult.Failure -> null
            }
            val account = when (val result = authRepository.currentProfile()) {
                is DataResult.Success -> result.data
                is DataResult.Failure -> null
            }
            _uiState.value = DriverProfileUiState(
                fullName = driver?.fullName?.takeIf { it.isNotBlank() } ?: account?.fullName.orEmpty(),
                phoneNumber = driver?.phoneNumber?.takeIf { it.isNotBlank() } ?: account?.phoneNumber.orEmpty(),
                email = driver?.email?.takeIf { it.isNotBlank() } ?: account?.email.orEmpty(),
                vehicleRegistration = driver?.vehicleRegistration.orEmpty(),
                vehicleMake = driver?.vehicleMake.orEmpty(),
                vehicleModel = driver?.vehicleModel.orEmpty(),
                vehicleImageUrl = driver?.vehicleImageUrl.orEmpty(),
                avatarUrl = driver?.avatarUrl.orEmpty(),
                isLoading = false
            )
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onComplete()
        }
    }
}
