package com.emmanuelyator.mydistro.feature.customer.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrivacySecurityUiState(
    val isDeleting: Boolean = false,
    val isChangingPassword: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class PrivacySecurityViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrivacySecurityUiState())
    val uiState: StateFlow<PrivacySecurityUiState> = _uiState.asStateFlow()

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onFinished: (Boolean, String) -> Unit
    ) {
        val error = when {
            currentPassword.isBlank() -> "Enter your current password. A temporary password works here."
            newPassword.length !in 8..72 -> "Password must be 8–72 characters."
            !newPassword.any { it.isLowerCase() } ||
                !newPassword.any { it.isUpperCase() } ||
                !newPassword.any { it.isDigit() } ->
                "Password needs an upper-case letter, a lower-case letter, and a digit."
            newPassword != confirmPassword -> "New passwords do not match."
            else -> null
        }
        if (error != null) {
            onFinished(false, error)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPassword = true, error = null) }
            when (val result = authRepository.changePassword(currentPassword, newPassword)) {
                is DataResult.Success -> {
                    _uiState.update { it.copy(isChangingPassword = false) }
                    onFinished(true, "Password updated. Use it the next time you sign in.")
                }
                is DataResult.Failure -> {
                    _uiState.update { it.copy(isChangingPassword = false, error = result.error.message) }
                    onFinished(false, result.error.message ?: "Could not update the password")
                }
            }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, error = null) }
            when (val result = authRepository.deleteAccount()) {
                is DataResult.Success -> {
                    _uiState.update { it.copy(isDeleting = false) }
                    onDeleted()
                }
                is DataResult.Failure -> {
                    _uiState.update {
                        it.copy(isDeleting = false, error = result.error.message)
                    }
                }
            }
        }
    }
}
