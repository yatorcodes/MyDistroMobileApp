package com.emmanuelyator.mydistro.feature.driver.data

import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.driver.domain.NotificationRepository
import com.emmanuelyator.mydistro.feature.driver.profile.MockNotificationData
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

@Singleton
class MockNotificationRepository @Inject constructor() : NotificationRepository {

    private val notifications = MutableStateFlow(MockNotificationData.notifications.map { it.toDto() })

    override fun observeNotifications(): Flow<List<NotificationDto>> = notifications.asStateFlow()

    override fun observeUnreadCount(): Flow<Long> =
        notifications.map { list -> list.count { it.readAt == null }.toLong() }

    override suspend fun refresh(): DataResult<Unit> {
        delay(300)
        notifications.value = MockNotificationData.notifications.map { it.toDto() }
        return DataResult.Success(Unit)
    }

    override suspend fun markRead(id: String): DataResult<Unit> {
        delay(150)
        notifications.value = notifications.value.map {
            if (it.id == id) it.copy(readAt = it.readAt ?: "now") else it
        }
        val index = MockNotificationData.notifications.indexOfFirst { it.id == id }
        if (index != -1) {
            MockNotificationData.notifications[index] =
                MockNotificationData.notifications[index].copy(isRead = true)
        }
        return DataResult.Success(Unit)
    }

    override suspend fun markAllRead(): DataResult<Unit> {
        delay(150)
        notifications.value = notifications.value.map { it.copy(readAt = it.readAt ?: "now") }
        MockNotificationData.notifications.forEachIndexed { i, item ->
            MockNotificationData.notifications[i] = item.copy(isRead = true)
        }
        return DataResult.Success(Unit)
    }

    private fun com.emmanuelyator.mydistro.feature.driver.profile.MockNotification.toDto() =
        NotificationDto(
            id = id,
            title = title,
            message = body,
            type = "TRIP",
            createdAt = timeAgo,
            readAt = if (isRead) "read" else null
        )
}
