package com.emmanuelyator.mydistro.feature.driver.data

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path

data class NotificationDto(
    val id: String,
    val title: String? = null,
    val message: String? = null,
    val type: String? = null,
    val priority: String? = null,
    val status: String? = null,
    val referenceId: String? = null,
    val referenceType: String? = null,
    val createdAt: String? = null,
    val readAt: String? = null
)

interface NotificationApiService {
    @GET("api/notifications")
    suspend fun list(): Response<List<NotificationDto>>

    @GET("api/notifications/unread-count")
    suspend fun unreadCount(): Response<Long>

    @PATCH("api/notifications/{id}/read")
    suspend fun markRead(@Path("id") id: String): Response<Unit>

    @PATCH("api/notifications/read-all")
    suspend fun markAllRead(): Response<Unit>
}
