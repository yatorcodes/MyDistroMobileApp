package com.emmanuelyator.mydistro.feature.auth.invitation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.auth.data.InvitationApiService
import com.emmanuelyator.mydistro.feature.auth.data.InvitationPublicResponse
import com.emmanuelyator.mydistro.feature.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DriverInvitationUiState(
    val token: String = "",
    val phoneNumber: String = "",
    val password: String = "",
    val invitation: InvitationPublicResponse? = null,
    val isLoading: Boolean = false,
    val isAccepting: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class DriverInvitationViewModel @Inject constructor(
    private val invitationApi: InvitationApiService,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverInvitationUiState())
    val uiState: StateFlow<DriverInvitationUiState> = _uiState.asStateFlow()

    fun onTokenChange(value: String) = _uiState.update { it.copy(token = value, error = null) }
    fun onPhoneChange(value: String) = _uiState.update { it.copy(phoneNumber = value, error = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }

    fun lookup() {
        val token = _uiState.value.token.trim()
        if (token.isBlank()) {
            _uiState.update { it.copy(error = "Paste the invitation token first") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val response = invitationApi.getInvitation(token)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.update {
                        it.copy(isLoading = false, invitation = response.body())
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = "Invitation not found (${response.code()})")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Connection failed")
                }
            }
        }
    }

    fun accept(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.token.isBlank() || state.phoneNumber.isBlank() || state.password.length < 8) {
            _uiState.update { it.copy(error = "Token, phone, and password (8+ chars) are required") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAccepting = true, error = null) }
            when (
                val result = authRepository.acceptInvitation(
                    token = state.token.trim(),
                    phoneNumber = state.phoneNumber.trim(),
                    password = state.password
                )
            ) {
                is DataResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAccepting = false,
                            successMessage = "Account created. Sign in with your phone and password."
                        )
                    }
                    onSuccess()
                }
                is DataResult.Failure -> {
                    _uiState.update {
                        it.copy(isAccepting = false, error = result.error.message)
                    }
                }
            }
        }
    }
}
