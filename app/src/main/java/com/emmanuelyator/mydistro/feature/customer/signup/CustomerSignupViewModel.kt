package com.emmanuelyator.mydistro.feature.customer.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.common.PasswordRules
import com.emmanuelyator.mydistro.core.common.Validators
import com.emmanuelyator.mydistro.feature.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomerSignupViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignupUiState())
    val uiState: StateFlow<SignupUiState> = _uiState.asStateFlow()

    fun updateFullName(value: String) {
        _uiState.value = _uiState.value.copy(fullName = value)
    }

    fun updatePhoneNumber(value: String) {
        _uiState.value = _uiState.value.copy(phoneNumber = value)
    }

    fun updateEmail(value: String) {
        _uiState.value = _uiState.value.copy(email = value)
    }

    fun updatePassword(value: String) {
        _uiState.value = _uiState.value.copy(password = value)
    }

    fun updateConfirmPassword(value: String) {
        _uiState.value = _uiState.value.copy(confirmPassword = value)
    }

    fun onRegisterClicked() {
        val currentState = _uiState.value
        val error = when {
            currentState.fullName.isBlank() -> "Enter your full name."
            !Validators.isValidKenyanPhone(currentState.phoneNumber) ->
                "Enter a valid Kenyan phone number."
            !Validators.isValidEmail(currentState.email) ->
                "Enter the email address where we should send the verification code."
            PasswordRules.accountPolicyError(currentState.password) != null ->
                PasswordRules.accountPolicyError(currentState.password)
            currentState.password != currentState.confirmPassword -> "Passwords do not match."
            else -> null
        }
        if (error != null) {
            _uiState.value = currentState.copy(errorMessage = error)
            return
        }
        register()
    }

    fun dismissOtpMethodDialog() {
        _uiState.value = _uiState.value.copy(showOtpMethodDialog = false)
    }

    private fun register() {
        _uiState.value = _uiState.value.copy(
            showOtpMethodDialog = false,
            isLoading = true,
            errorMessage = null
        )

        viewModelScope.launch {
            val currentState = _uiState.value
            val result = authRepository.registerCustomer(
                fullName = currentState.fullName,
                phone = currentState.phoneNumber,
                email = currentState.email.trim(),
                password = currentState.password,
                preferredOtpMethod = "EMAIL"
            )
            
            when (result) {
                is DataResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSuccess = true
                    )
                }
                is DataResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.error.message.ifBlank { "Registration failed" }
                    )
                }
            }
        }
    }

    fun consumeSuccess() {
        _uiState.value = _uiState.value.copy(isSuccess = false)
    }
    
    fun consumeError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

data class SignupUiState(
    val fullName: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val showOtpMethodDialog: Boolean = false,
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
) {
    val isFormValid: Boolean
        get() = fullName.isNotBlank() &&
            Validators.isValidKenyanPhone(phoneNumber) &&
            Validators.isValidEmail(email) &&
            PasswordRules.accountPolicyError(password) == null &&
            password == confirmPassword
}
