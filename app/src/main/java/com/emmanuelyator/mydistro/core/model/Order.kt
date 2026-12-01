package com.emmanuelyator.mydistro.core.model

import java.time.LocalDateTime

data class OrderLine(
    val quantity: Int,
    val lineTotalKes: Int
)

data class Order(
    val id: String,
    val status: OrderStatus,
    val itemSummary: String,
    val totalKes: Int,
    val date: LocalDateTime,
    val orderNumber: String? = null,
    val deliveryAddress: String? = null,
    val lines: List<OrderLine> = emptyList(),
    val driverName: String? = null,
    val driverPhone: String? = null,
    val driverEmail: String? = null,
    val driverAvatarUrl: String? = null,
    val vehicleRegistration: String? = null
) {
    val totalLabel: String get() = "KSh %,d".format(totalKes)
    val displayId: String get() = orderNumber ?: id.take(8)
}
