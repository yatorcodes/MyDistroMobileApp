package com.emmanuelyator.mydistro.feature.driver.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.driver.data.NotificationDto
import com.emmanuelyator.mydistro.feature.driver.domain.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DriverNotificationsUiState(
    val notifications: List<NotificationDto> = emptyList(),
    val unreadCount: Long = 0,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class DriverNotificationsViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val loadState = MutableStateFlow(true to null as String?)

    val uiState: StateFlow<DriverNotificationsUiState> = combine(
        notificationRepository.observeNotifications(),
        notificationRepository.observeUnreadCount(),
        loadState
    ) { list, unread, load ->
        DriverNotificationsUiState(
            notifications = list,
            unreadCount = unread,
            isLoading = load.first,
            error = load.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DriverNotificationsUiState())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loadState.value = true to null
            loadState.value = when (val result = notificationRepository.refresh()) {
                is DataResult.Success -> false to null
                is DataResult.Failure -> false to result.error.message
            }
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            notificationRepository.markRead(id)
        }
    }
}
