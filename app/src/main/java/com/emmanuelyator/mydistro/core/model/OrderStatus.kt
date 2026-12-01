package com.emmanuelyator.mydistro.core.model

/**
 * Conceptual order lifecycle shared with the Spring Boot backend and the Angular
 * admin console. The happy path runs SUBMITTED through CLOSED; the remaining
 * entries are terminal or exceptional states that can interrupt it.
 *
 * Keep this in sync with the backend enum — it is the contract, not a UI concern.
 */
enum class OrderStatus {
    SUBMITTED,
    CONFIRMED,
    PAYMENT_PENDING,
    PAID,
    ASSIGNED,
    DISPATCHED,
    IN_TRANSIT,
    DELIVERED,
    CLOSED,

    DELAYED,
    CANCELLED,
    PAYMENT_FAILED,
    DELIVERY_FAILED,
    DISPUTED,
    UNKNOWN;

    val isTerminal: Boolean
        get() = this in setOf(CLOSED, CANCELLED, DELIVERY_FAILED, DISPUTED)
}

/** The ordered happy-path states, used to render lifecycle timelines. */
val OrderStatusTimeline: List<OrderStatus> = listOf(
    OrderStatus.SUBMITTED,
    OrderStatus.CONFIRMED,
    OrderStatus.PAYMENT_PENDING,
    OrderStatus.PAID,
    OrderStatus.ASSIGNED,
    OrderStatus.DISPATCHED,
    OrderStatus.IN_TRANSIT,
    OrderStatus.DELIVERED,
    OrderStatus.CLOSED
)

enum class TimelineMark { COMPLETED, CURRENT, FAILED, PENDING }

/**
 * Where this order sits on the happy path.
 * A failed payment stops at payment. A confirmed delivery finishes on Closed.
 */
fun OrderStatus.timelineMarks(): List<TimelineMark> {
    val steps = OrderStatusTimeline
    fun paint(reached: Int, failedAt: Int? = null, finish: Boolean = false): List<TimelineMark> =
        steps.indices.map { index ->
            when {
                failedAt != null && index == failedAt -> TimelineMark.FAILED
                failedAt != null && index > failedAt -> TimelineMark.PENDING
                finish && index <= reached -> TimelineMark.COMPLETED
                index < reached -> TimelineMark.COMPLETED
                index == reached -> TimelineMark.CURRENT
                else -> TimelineMark.PENDING
            }
        }
    val payment = steps.indexOf(OrderStatus.PAYMENT_PENDING)
    val transit = steps.indexOf(OrderStatus.IN_TRANSIT)
    return when (this) {
        OrderStatus.PAYMENT_FAILED -> paint(payment, failedAt = payment)
        OrderStatus.CANCELLED -> paint(steps.indexOf(OrderStatus.SUBMITTED))
        OrderStatus.DELIVERY_FAILED -> paint(transit, failedAt = transit)
        OrderStatus.DELIVERED, OrderStatus.CLOSED -> paint(steps.lastIndex, finish = true)
        OrderStatus.DELAYED -> paint(transit)
        OrderStatus.UNKNOWN, OrderStatus.DISPUTED -> paint(-1)
        else -> {
            val index = steps.indexOf(this)
            if (index < 0) paint(-1) else paint(index)
        }
    }
}
