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
    val isLoading: Boolean = true,
    val isSaving: Boolean = false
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
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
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

    fun save(
        firstName: String,
        lastName: String,
        phoneNumber: String,
        email: String,
        onFinished: (Boolean, String) -> Unit
    ) {
        val fullName = listOf(firstName, lastName).joinToString(" ") { it.trim() }.trim()
        val current = _uiState.value
        if (fullName.isBlank()) {
            onFinished(false, "Enter your name.")
            return
        }
        if (phoneNumber.isBlank()) {
            onFinished(false, "Enter your phone number.")
            return
        }
        if (email.isNotBlank() && !email.contains("@")) {
            onFinished(false, "Enter a valid email address.")
            return
        }
        val identityChanged = !fullName.equals(current.fullName, ignoreCase = true) ||
            phoneNumber.filter { it.isDigit() } != current.phoneNumber.filter { it.isDigit() }
        viewModelScope.launch {
            _uiState.value = current.copy(isSaving = true)
            when (
                val result = authRepository.updateProfile(
                    fullName = fullName,
                    phoneNumber = phoneNumber,
                    email = email,
                    shopName = null
                )
            ) {
                is DataResult.Success -> {
                    load()
                    val message = if (identityChanged) {
                        "Email updated. A new name or phone number waits for your organization to approve it."
                    } else {
                        "Email updated."
                    }
                    onFinished(true, message)
                }
                is DataResult.Failure -> {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    onFinished(false, result.error.message ?: "The profile could not be saved")
                }
            }
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onComplete()
        }
    }
}
