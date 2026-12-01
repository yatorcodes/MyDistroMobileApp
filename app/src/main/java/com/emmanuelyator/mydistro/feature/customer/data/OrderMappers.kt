package com.emmanuelyator.mydistro.feature.customer.data

import com.emmanuelyator.mydistro.BuildConfig
import com.emmanuelyator.mydistro.core.model.Order
import com.emmanuelyator.mydistro.core.model.OrderLine
import com.emmanuelyator.mydistro.core.model.OrderStatus
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

fun OrderResponseDto.toOrder(): Order {
    val summary = when {
        !items.isNullOrEmpty() -> {
            val count = items.sumOf { it.quantity ?: 0 }
            if (count <= 1) "${count} item" else "$count items"
        }
        else -> orderNumber ?: "Order"
    }
    return Order(
        id = id,
        status = mapOrderStatus(status),
        itemSummary = summary,
        totalKes = totalAmount?.toInt() ?: 0,
        date = parseBackendTime(placedAt) ?: LocalDateTime.now(),
        orderNumber = orderNumber,
        deliveryAddress = deliveryAddress,
        lines = items.orEmpty().map { item ->
            OrderLine(
                quantity = item.quantity ?: 0,
                lineTotalKes = item.lineTotal?.toInt() ?: 0
            )
        },
        driverName = driverName,
        driverPhone = driverPhone,
        driverEmail = driverEmail,
        driverAvatarUrl = driverAvatarUrl.toAbsoluteApiUrl(),
        vehicleRegistration = vehicleRegistration
    )
}

private fun String?.toAbsoluteApiUrl(): String? {
    val value = this?.takeIf { it.isNotBlank() } ?: return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    val base = BuildConfig.BASE_URL.trimEnd('/')
    return if (value.startsWith("/")) base + value else "$base/$value"
}

fun mapOrderStatus(raw: String?): OrderStatus = when (raw?.uppercase()) {
    "PENDING" -> OrderStatus.PAYMENT_PENDING
    "CONFIRMED" -> OrderStatus.CONFIRMED
    "PROCESSING", "READY_TO_PACK" -> OrderStatus.PAID
    "AWAITING_DISPATCH" -> OrderStatus.DISPATCHED
    "IN_TRANSIT" -> OrderStatus.IN_TRANSIT
    "DELIVERED" -> OrderStatus.DELIVERED
    "CANCELLED" -> OrderStatus.CANCELLED
    "REFUNDED" -> OrderStatus.CLOSED
    "FAILED" -> OrderStatus.PAYMENT_FAILED
    else -> OrderStatus.UNKNOWN
}

fun parseBackendTime(raw: String?): LocalDateTime? {
    if (raw.isNullOrBlank()) return null
    return try {
        OffsetDateTime.parse(raw).toLocalDateTime()
    } catch (_: DateTimeParseException) {
        try {
            LocalDateTime.parse(raw)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
