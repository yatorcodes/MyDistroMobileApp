package com.emmanuelyator.mydistro.feature.customer.login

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

@HiltViewModel
class CustomerForgotPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun updateIdentifier(value: String) {
        _uiState.value = _uiState.value.copy(identifier = value, errorMessage = null)
    }

    fun updateOtp(value: String) {
        _uiState.value = _uiState.value.copy(otp = value.filter { it.isDigit() }.take(6), errorMessage = null)
    }

    fun updateNewPassword(value: String) {
        _uiState.value = _uiState.value.copy(newPassword = value, errorMessage = null)
    }

    fun updateConfirmPassword(value: String) {
        _uiState.value = _uiState.value.copy(confirmPassword = value, errorMessage = null)
    }

    fun requestResetCode() {
        val current = _uiState.value
        if (current.identifier.isBlank()) {
            _uiState.value = current.copy(errorMessage = "Enter the phone number or email on the account.")
            return
        }

        _uiState.value = current.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = authRepository.forgotPassword(current.identifier.trim())) {
                is DataResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = ForgotPasswordStep.ENTER_CODE
                    )
                }
                is DataResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.error.message ?: "Could not send reset code"
                    )
                }
            }
        }
    }

    fun submitNewPassword() {
        val current = _uiState.value
        val passwordError = backendPasswordError(current.newPassword)
        val error = when {
            current.otp.length != 6 -> "Enter the 6-digit code."
            passwordError != null -> passwordError
            current.newPassword != current.confirmPassword -> "Passwords do not match."
            else -> null
        }
        if (error != null) {
            _uiState.value = current.copy(errorMessage = error)
            return
        }

        _uiState.value = current.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (
                val result = authRepository.resetPassword(
                    identifier = current.identifier.trim(),
                    otp = current.otp,
                    newPassword = current.newPassword
                )
            ) {
                is DataResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        step = ForgotPasswordStep.DONE
                    )
                }
                is DataResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.error.message ?: "Could not reset password"
                    )
                }
            }
        }
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

enum class ForgotPasswordStep {
    REQUEST_CODE,
    ENTER_CODE,
    DONE
}

data class ForgotPasswordUiState(
    val identifier: String = "",
    val otp: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val step: ForgotPasswordStep = ForgotPasswordStep.REQUEST_CODE,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

private fun backendPasswordError(password: String): String? {
    if (password.length !in 8..72) return "Password must be 8–72 characters."
    if (!password.any { it.isLowerCase() } ||
        !password.any { it.isUpperCase() } ||
        !password.any { it.isDigit() }
    ) {
        return "Password needs an upper-case letter, a lower-case letter, and a digit."
    }
    return null
}
