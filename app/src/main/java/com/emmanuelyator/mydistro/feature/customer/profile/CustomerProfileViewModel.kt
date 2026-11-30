package com.emmanuelyator.mydistro.feature.customer.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.auth.domain.AccountProfile
import com.emmanuelyator.mydistro.feature.auth.domain.AuthRepository
import com.emmanuelyator.mydistro.feature.customer.domain.AddressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CustomerProfileUiState(
    val fullName: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val shopTitle: String = "",
    val shopDetail: String = "",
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

    val hasShop: Boolean
        get() = shopTitle.isNotBlank() || shopDetail.isNotBlank()
}

@HiltViewModel
class CustomerProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerProfileUiState())
    val uiState: StateFlow<CustomerProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = when (val result = authRepository.currentProfile()) {
                is DataResult.Success -> result.data
                is DataResult.Failure -> null
            }
            val address = when (val result = addressRepository.list()) {
                is DataResult.Success -> result.data.firstOrNull { it.isDefault } ?: result.data.firstOrNull()
                is DataResult.Failure -> null
            }
            _uiState.value = profile.toUiState(address?.label, address?.summary)
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }
}

private fun AccountProfile?.toUiState(addressLabel: String?, addressSummary: String?): CustomerProfileUiState {
    val profile = this
    val shopTitle = profile?.organizationName?.takeIf { it.isNotBlank() }
        ?: addressLabel?.takeIf { it.isNotBlank() }
        ?: ""
    return CustomerProfileUiState(
        fullName = profile?.fullName.orEmpty(),
        phoneNumber = profile?.phoneNumber.orEmpty(),
        email = profile?.email.orEmpty(),
        shopTitle = shopTitle,
        shopDetail = addressSummary?.takeIf { it.isNotBlank() && it != shopTitle }.orEmpty(),
        isLoading = false
    )
}
