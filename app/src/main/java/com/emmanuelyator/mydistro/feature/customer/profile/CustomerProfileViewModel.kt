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
    val avatarUrl: String = "",
    val avatarMessage: String = "",
    val isSavingAvatar: Boolean = false,
    val shopTitle: String = "",
    val shopDetail: String = "",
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
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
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

    fun save(
        firstName: String,
        lastName: String,
        phoneNumber: String,
        email: String,
        shopName: String,
        onFinished: (Boolean, String) -> Unit
    ) {
        val fullName = listOf(firstName, lastName).joinToString(" ") { it.trim() }.trim()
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
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            when (
                val result = authRepository.updateProfile(
                    fullName = fullName,
                    phoneNumber = phoneNumber,
                    email = email,
                    shopName = shopName
                )
            ) {
                is DataResult.Success -> {
                    load()
                    val savedShop = _uiState.value.shopTitle
                    val shopNote = if (shopName.isNotBlank() && !savedShop.equals(shopName.trim(), ignoreCase = true)) {
                        " Add a delivery address before the shop name can be kept."
                    } else {
                        ""
                    }
                    onFinished(true, "Profile saved.$shopNote")
                }
                is DataResult.Failure -> {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    onFinished(false, result.error.message ?: "The profile could not be saved")
                }
            }
        }
    }

    fun uploadAvatar(bytes: ByteArray, mimeType: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSavingAvatar = true, avatarMessage = "")
            when (val result = authRepository.uploadAvatar(bytes, mimeType)) {
                is DataResult.Success -> _uiState.value = _uiState.value.copy(
                    avatarUrl = result.data.avatarUrl.orEmpty(),
                    isSavingAvatar = false,
                    avatarMessage = ""
                )
                is DataResult.Failure -> _uiState.value = _uiState.value.copy(
                    isSavingAvatar = false,
                    avatarMessage = "The photo could not be saved. Try again."
                )
            }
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
        avatarUrl = profile?.avatarUrl.orEmpty(),
        shopTitle = shopTitle,
        shopDetail = addressSummary?.takeIf { it.isNotBlank() && it != shopTitle }.orEmpty(),
        isLoading = false
    )
}
