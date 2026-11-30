package com.emmanuelyator.mydistro.feature.customer.data

import com.emmanuelyator.mydistro.core.model.Order
import com.emmanuelyator.mydistro.core.model.OrderStatus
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
