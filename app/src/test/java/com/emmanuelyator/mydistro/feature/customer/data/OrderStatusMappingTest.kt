package com.emmanuelyator.mydistro.feature.customer.data

import com.emmanuelyator.mydistro.core.model.Order
import com.emmanuelyator.mydistro.core.model.OrderStatus
import com.emmanuelyator.mydistro.core.model.OrderStatusTimeline
import com.emmanuelyator.mydistro.core.model.TimelineMark
import com.emmanuelyator.mydistro.core.model.timelineMarks
import com.emmanuelyator.mydistro.feature.customer.orders.CustomerOrderStatusUiState
import com.emmanuelyator.mydistro.feature.customer.orders.canCancel
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OrderStatusMappingTest {

    @Test
    fun unknownServerStatusIsNotSubmittedAndCannotBeCancelled() {
        assertEquals(OrderStatus.UNKNOWN, mapOrderStatus("NOT_A_REAL_STATUS"))
        assertEquals(OrderStatus.UNKNOWN, mapOrderStatus(null))

        val state = CustomerOrderStatusUiState(
            order = Order(
                id = "order-1",
                status = OrderStatus.UNKNOWN,
                itemSummary = "1 item",
                totalKes = 100,
                date = LocalDateTime.parse("2026-11-30T12:00:00")
            ),
            isLoading = false
        )

        assertFalse(state.canCancel())
    }

    @Test
    fun failedPaymentStopsBeforePaid() {
        val marks = OrderStatus.PAYMENT_FAILED.timelineMarks()
        assertEquals(TimelineMark.COMPLETED, marks[OrderStatusTimeline.indexOf(OrderStatus.SUBMITTED)])
        assertEquals(TimelineMark.COMPLETED, marks[OrderStatusTimeline.indexOf(OrderStatus.CONFIRMED)])
        assertEquals(TimelineMark.FAILED, marks[OrderStatusTimeline.indexOf(OrderStatus.PAYMENT_PENDING)])
        assertEquals(TimelineMark.PENDING, marks[OrderStatusTimeline.indexOf(OrderStatus.PAID)])
        assertEquals(TimelineMark.PENDING, marks[OrderStatusTimeline.indexOf(OrderStatus.CLOSED)])
    }

    @Test
    fun deliveredOrderClosesTheTimeline() {
        val marks = OrderStatus.DELIVERED.timelineMarks()
        assertEquals(TimelineMark.COMPLETED, marks[OrderStatusTimeline.indexOf(OrderStatus.DELIVERED)])
        assertEquals(TimelineMark.COMPLETED, marks[OrderStatusTimeline.indexOf(OrderStatus.CLOSED)])
    }

    @Test
    fun pendingPaymentCanStillBeCancelled() {
        val state = CustomerOrderStatusUiState(
            order = Order(
                id = "order-1",
                status = mapOrderStatus("PENDING"),
                itemSummary = "1 item",
                totalKes = 100,
                date = LocalDateTime.parse("2026-11-30T12:00:00")
            ),
            isLoading = false
        )

        assertEquals(OrderStatus.PAYMENT_PENDING, state.order?.status)
        assertEquals(true, state.canCancel())
    }
}
