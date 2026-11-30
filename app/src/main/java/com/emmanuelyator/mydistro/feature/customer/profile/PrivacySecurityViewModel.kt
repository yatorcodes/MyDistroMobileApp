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
    val error: String? = null
)

@HiltViewModel
class PrivacySecurityViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrivacySecurityUiState())
    val uiState: StateFlow<PrivacySecurityUiState> = _uiState.asStateFlow()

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
