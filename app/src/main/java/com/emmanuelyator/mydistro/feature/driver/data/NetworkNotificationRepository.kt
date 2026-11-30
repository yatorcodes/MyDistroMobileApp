package com.emmanuelyator.mydistro.feature.driver.data

import com.emmanuelyator.mydistro.core.common.AppError
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.driver.domain.NotificationRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class NetworkNotificationRepository @Inject constructor(
    private val api: NotificationApiService
) : NotificationRepository {

    private val notifications = MutableStateFlow<List<NotificationDto>>(emptyList())
    private val unread = MutableStateFlow(0L)

    override fun observeNotifications(): Flow<List<NotificationDto>> = notifications.asStateFlow()

    override fun observeUnreadCount(): Flow<Long> = unread.asStateFlow()

    override suspend fun refresh(): DataResult<Unit> {
        return try {
            val listResponse = api.list()
            val countResponse = api.unreadCount()
            if (listResponse.isSuccessful) {
                notifications.value = listResponse.body().orEmpty()
            } else {
                return DataResult.Failure(AppError.Network("Notifications failed: ${listResponse.code()}"))
            }
            if (countResponse.isSuccessful) {
                unread.value = countResponse.body() ?: notifications.value.count { it.readAt == null }.toLong()
            } else {
                unread.value = notifications.value.count { it.readAt == null }.toLong()
            }
            DataResult.Success(Unit)
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun markRead(id: String): DataResult<Unit> {
        return try {
            val response = api.markRead(id)
            if (response.isSuccessful) {
                notifications.value = notifications.value.map {
                    if (it.id == id) it.copy(readAt = it.readAt ?: "now") else it
                }
                unread.value = notifications.value.count { it.readAt == null }.toLong()
                DataResult.Success(Unit)
            } else {
                DataResult.Failure(AppError.Network("Mark read failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun markAllRead(): DataResult<Unit> {
        return try {
            val response = api.markAllRead()
            if (response.isSuccessful) {
                notifications.value = notifications.value.map { it.copy(readAt = it.readAt ?: "now") }
                unread.value = 0
                DataResult.Success(Unit)
            } else {
                DataResult.Failure(AppError.Network("Mark all read failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }
}
