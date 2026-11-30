package com.emmanuelyator.mydistro.feature.customer.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val RESEND_COOLDOWN_SECONDS = 60

@HiltViewModel
class CustomerOtpViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OtpUiState())
    val uiState: StateFlow<OtpUiState> = _uiState.asStateFlow()

    private var identifier: String = ""
    private var countdownJob: Job? = null

    fun setIdentifier(identifier: String) {
        this.identifier = identifier
        startCooldownTimer()
    }

    fun updateOtp(otp: String) {
        _uiState.value = _uiState.value.copy(otp = otp)
    }

    fun verifyOtp() {
        if (_uiState.value.otp.length < 6) return

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            when (val result = authRepository.verifyOtp(identifier, _uiState.value.otp)) {
                is DataResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSuccess = true
                    )
                }
                is DataResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.error.message ?: "Verification failed"
                    )
                }
            }
        }
    }

    fun resendOtp() {
        if (_uiState.value.resendCooldownSeconds > 0 || _uiState.value.isResendLoading) return

        _uiState.value = _uiState.value.copy(isResendLoading = true, errorMessage = null)

        viewModelScope.launch {
            when (val result = authRepository.resendOtp(identifier)) {
                is DataResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isResendLoading = false,
                        resendSuccessMessage = "A new code has been sent. Check your spam folder if you don't see it."
                    )
                    startCooldownTimer()
                }
                is DataResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isResendLoading = false,
                        errorMessage = "Something went wrong. Please try again."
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

    fun consumeResendSuccess() {
        _uiState.value = _uiState.value.copy(resendSuccessMessage = null)
    }

    private fun startCooldownTimer() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (seconds in RESEND_COOLDOWN_SECONDS downTo 0) {
                _uiState.value = _uiState.value.copy(resendCooldownSeconds = seconds)
                if (seconds > 0) delay(1_000)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }
}

data class OtpUiState(
    val otp: String = "",
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    /** Counts down from 60 → 0. Button is enabled only when this reaches 0. */
    val resendCooldownSeconds: Int = RESEND_COOLDOWN_SECONDS,
    /** True while the resend network call is in-flight. */
    val isResendLoading: Boolean = false,
    /** One-shot success message consumed by the UI to show a snackbar. */
    val resendSuccessMessage: String? = null
)
