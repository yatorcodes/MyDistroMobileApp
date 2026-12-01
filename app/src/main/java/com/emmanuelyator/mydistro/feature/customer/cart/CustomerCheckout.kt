package com.emmanuelyator.mydistro.feature.customer.cart

import com.emmanuelyator.mydistro.core.common.AppError
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.model.DeliveryAddress
import com.emmanuelyator.mydistro.feature.customer.data.OrderItemRequest
import com.emmanuelyator.mydistro.feature.customer.domain.OrderRepository
import java.util.UUID

enum class CustomerPaymentMethod {
    MPESA,
    CARD
}

/** Outcome of placing an order and waiting for payment to settle. */
sealed interface CheckoutResult {
    data class Paid(val orderId: String, val message: String) : CheckoutResult
    data class Failed(
        val message: String,
        val paidOrganizationIds: List<String> = emptyList()
    ) : CheckoutResult
}

/**
 * Places one unpaid order for a single supplier, sends the STK prompt, and polls
 * until the payment is confirmed (or the window runs out). The cart is cleared
 * only after [CheckoutResult.Paid] so a failed or abandoned prompt keeps the items.
 */
class CustomerCheckout(
    private val orderRepository: OrderRepository,
    private val pollIntervalMs: Long = 2_000L,
    private val pollTimeoutMs: Long = 90_000L,
    private val delay: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
    private val newIdempotencyKey: () -> String = { UUID.randomUUID().toString() }
) {

    /**
     * [idempotencyKey] is reused when the same payment attempt is retried (for
     * example after a network blip before the prompt was accepted). Pass null to
     * mint a new key for a fresh attempt.
     */
    suspend fun checkout(
        items: List<CartItemUiModel>,
        address: DeliveryAddress?,
        phoneNumber: String,
        idempotencyKey: String? = null,
        method: CustomerPaymentMethod = CustomerPaymentMethod.MPESA,
        onAuthorizationUrl: (String) -> Unit = {}
    ): Pair<CheckoutResult, String> {
        val key = idempotencyKey ?: newIdempotencyKey()
        val validationError = validate(items, address, phoneNumber, method)
        if (validationError != null) {
            return CheckoutResult.Failed(validationError) to key
        }
        val groups = items.groupBy { it.product.organizationId.trim() }
        if (groups.size > 1) {
            return checkoutEachSupplier(groups.values.toList(), address, phoneNumber, method, onAuthorizationUrl) to key
        }
        val organizationId = groups.keys.single()
        val orderItems = items.map {
            OrderItemRequest(stockItemId = it.product.id, quantity = it.quantity)
        }

        when (val placed = orderRepository.placeOrder(organizationId, address!!, orderItems)) {
            is DataResult.Failure -> return CheckoutResult.Failed(placed.error.message) to key
            is DataResult.Success -> {
                val orderId = placed.data.id
                when (
                    val initiated = orderRepository.initiatePayment(
                        orderId = orderId,
                        phoneNumber = phoneNumber.trim(),
                        idempotencyKey = key,
                        provider = if (method == CustomerPaymentMethod.CARD) "PAYSTACK" else "MPESA"
                    )
                ) {
                    is DataResult.Failure ->
                        return CheckoutResult.Failed(initiated.error.message) to key
                    is DataResult.Success -> {
                        val authorizationUrl = initiated.data.authorizationUrl?.trim().orEmpty()
                        if (method == CustomerPaymentMethod.CARD) {
                            if (!authorizationUrl.startsWith("https://")) {
                                val reason = initiated.data.customerMessage?.takeIf { it.isNotBlank() }
                                    ?: "Card checkout did not return a payment page."
                                return CheckoutResult.Failed(reason) to key
                            }
                            onAuthorizationUrl(authorizationUrl)
                        }
                        val promptMessage = initiated.data.customerMessage
                            ?.takeIf { it.isNotBlank() }
                            ?: if (method == CustomerPaymentMethod.CARD) {
                                "Continue to Paystack to complete your card payment."
                            } else {
                                "Payment prompt sent. Complete M-Pesa on your phone."
                            }
                        val paid = awaitPayment(
                            orderId,
                            timeoutMs = if (method == CustomerPaymentMethod.CARD) {
                                CARD_POLL_TIMEOUT_MS
                            } else {
                                pollTimeoutMs
                            },
                            waitingMessage = if (method == CustomerPaymentMethod.CARD) {
                                "Still waiting for the card payment. Finish it in the browser, then open the order to check status. Your cart was kept."
                            } else {
                                "Still waiting for M-Pesa. Complete the prompt on your phone, then open the order to check status. Your cart was kept."
                            }
                        )
                        return when (paid) {
                            is DataResult.Success ->
                                CheckoutResult.Paid(
                                    orderId = orderId,
                                    message = "$promptMessage Order ${placed.data.orderNumber ?: orderId} is paid."
                                ) to key
                            is DataResult.Failure ->
                                CheckoutResult.Failed(paid.error.message) to key
                        }
                    }
                }
            }
        }
    }

    private suspend fun awaitPayment(
        orderId: String,
        timeoutMs: Long = pollTimeoutMs,
        waitingMessage: String
    ): DataResult<Unit> {
        val deadline = System.currentTimeMillis() + timeoutMs
        var lastFailure: String? = null
        while (System.currentTimeMillis() < deadline) {
            when (val status = orderRepository.getPaymentStatus(orderId)) {
                is DataResult.Success -> {
                    when (status.data.status?.uppercase()) {
                        "CONFIRMED", "RECONCILED" -> return DataResult.Success(Unit)
                        "FAILED", "REVERSED" -> {
                            val reason = status.data.failureReason?.takeIf { it.isNotBlank() }
                                ?: "Payment was not completed. You can try again."
                            return DataResult.Failure(AppError.Validation(reason))
                        }
                        else -> lastFailure = status.data.failureReason
                    }
                }
                is DataResult.Failure -> lastFailure = status.error.message
            }
            delay(pollIntervalMs)
        }
        return DataResult.Failure(
            AppError.Validation(
                lastFailure?.takeIf { it.isNotBlank() } ?: waitingMessage
            )
        )
    }

    /**
     * One order and one existing payment per distributor. Each order keeps its
     * own delivery OTP. A single-supplier cart does not use this path.
     */
    private suspend fun checkoutEachSupplier(
        groups: List<List<CartItemUiModel>>,
        address: DeliveryAddress?,
        phoneNumber: String,
        method: CustomerPaymentMethod,
        onAuthorizationUrl: (String) -> Unit
    ): CheckoutResult {
        val paid = mutableListOf<String>()
        val paidOrganizations = mutableListOf<String>()
        for ((index, group) in groups.withIndex()) {
            val (result, _) = checkout(
                items = group,
                address = address,
                phoneNumber = phoneNumber,
                idempotencyKey = newIdempotencyKey(),
                method = method,
                onAuthorizationUrl = onAuthorizationUrl
            )
            when (result) {
                is CheckoutResult.Paid -> {
                    paid += result.message
                    paidOrganizations += group.first().product.organizationId.trim()
                }
                is CheckoutResult.Failed -> {
                    val progress = if (paid.isEmpty()) {
                        "No supplier has been paid yet."
                    } else {
                        "Already paid: ${paid.size} of ${groups.size}."
                    }
                    return CheckoutResult.Failed(
                        message = "Supplier ${index + 1} of ${groups.size} was not paid. ${result.message} $progress",
                        paidOrganizationIds = paidOrganizations
                    )
                }
            }
        }
        return CheckoutResult.Paid(
            orderId = "",
            message = paid.joinToString(separator = " ")
        )
    }

    companion object {
        private const val CARD_POLL_TIMEOUT_MS = 300_000L

        fun validate(
            items: List<CartItemUiModel>,
            address: DeliveryAddress?,
            phoneNumber: String,
            method: CustomerPaymentMethod = CustomerPaymentMethod.MPESA
        ): String? {
            if (items.isEmpty()) return "Cart is empty"
            if (address == null) return "Choose a delivery address before paying."
            if (address.summary.isBlank()) return "The selected delivery address is incomplete."
            val phone = phoneNumber.trim()
            if (method == CustomerPaymentMethod.MPESA && phone.length < 10) {
                return "Enter a valid M-Pesa phone number."
            }
            val orgIds = items.map { it.product.organizationId.trim() }.filter { it.isNotEmpty() }.distinct()
            if (orgIds.isEmpty()) {
                return "These products are missing a supplier. Refresh the catalogue and try again."
            }
            return null
        }

        fun paymentStatusLabel(status: String?): String = when (status?.uppercase()) {
            "CONFIRMED", "RECONCILED" -> "Paid"
            "PENDING", "INITIATING" -> "Pending"
            "FAILED" -> "Failed"
            "REVERSED" -> "Reversed"
            null, "" -> "Unknown"
            else -> status
        }
    }
}
