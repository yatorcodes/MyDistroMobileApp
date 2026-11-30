package com.emmanuelyator.mydistro.feature.driver.domain

import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.feature.driver.data.NotificationDto
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun observeNotifications(): Flow<List<NotificationDto>>
    fun observeUnreadCount(): Flow<Long>
    suspend fun refresh(): DataResult<Unit>
    suspend fun markRead(id: String): DataResult<Unit>
    suspend fun markAllRead(): DataResult<Unit>
}
