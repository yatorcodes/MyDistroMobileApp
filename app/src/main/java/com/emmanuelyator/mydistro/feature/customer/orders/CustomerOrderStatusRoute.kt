package com.emmanuelyator.mydistro.feature.customer.orders

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.component.OrderStatusBadge
import com.emmanuelyator.mydistro.core.designsystem.component.label
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.MyDistroTheme
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing
import com.emmanuelyator.mydistro.core.model.Order
import com.emmanuelyator.mydistro.core.model.OrderStatus
import com.emmanuelyator.mydistro.core.model.OrderStatusTimeline
import com.emmanuelyator.mydistro.core.model.TimelineMark
import com.emmanuelyator.mydistro.core.model.timelineMarks
import java.time.format.DateTimeFormatter

@Composable
fun CustomerOrderStatusRoute(
    orderId: String,
    onBack: () -> Unit,
    viewModel: CustomerOrderStatusViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        uiState.isLoading && uiState.order == null -> {
            Scaffold(
                topBar = { MyDistroTopBar(title = "Order Status", onBack = onBack) },
                containerColor = MaterialTheme.colorScheme.background
            ) { padding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
        uiState.order == null -> {
            Scaffold(
                topBar = { MyDistroTopBar(title = "Order Status", onBack = onBack) },
                containerColor = MaterialTheme.colorScheme.background
            ) { padding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(uiState.error ?: "Order not found ($orderId)")
                }
            }
        }
        else -> {
            val payment = uiState.paymentDetail
            val paymentStatusLabel = buildString {
                val status = payment?.status ?: uiState.paymentStatus?.status
                if (status != null) {
                    append(
                        "Payment: ${com.emmanuelyator.mydistro.feature.customer.cart.CustomerCheckout.paymentStatusLabel(status)}"
                    )
                }
                (payment?.mpesaReceiptNumber ?: uiState.paymentStatus?.mpesaReceiptNumber)
                    ?.let { append(" · Receipt $it") }
                payment?.method?.let { append(" · $it") }
                payment?.amount?.let { append(" · KSh ${it.toInt()}") }
                uiState.paymentStatus?.failureReason?.let { append(" · $it") }
            }.ifBlank { null }

            CustomerOrderStatusScreen(
                order = uiState.order!!,
                paymentStatusLabel = paymentStatusLabel,
                trackingLabel = uiState.trackingLabel,
                deliveryOtp = uiState.deliveryOtp,
                otpMessage = uiState.otpMessage,
                canRequestOtp = uiState.canRequestDeliveryOtp(),
                isRequestingOtp = uiState.isRequestingOtp,
                canCancel = uiState.canCancel(),
                isCancelling = uiState.isCancelling,
                onRequestOtp = viewModel::requestDeliveryOtp,
                onCancel = viewModel::cancelOrder,
                onBack = onBack
            )
        }
    }
}

@Composable
fun CustomerOrderStatusScreen(
    order: Order,
    onBack: () -> Unit,
    paymentStatusLabel: String? = null,
    trackingLabel: String? = null,
    deliveryOtp: String? = null,
    otpMessage: String? = null,
    canRequestOtp: Boolean = false,
    isRequestingOtp: Boolean = false,
    canCancel: Boolean = false,
    isCancelling: Boolean = false,
    onRequestOtp: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            MyDistroTopBar(
                title = "Order Status",
                onBack = onBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.screenPadding, vertical = Spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${order.displayId}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MyDistroTheme.colors.heroSurface
                )
                OrderStatusBadge(status = order.status)
            }

            if (paymentStatusLabel != null) {
                Text(
                    text = paymentStatusLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MyDistroTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = Dimens.screenPadding)
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            if (trackingLabel != null) {
                Text(
                    text = trackingLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MyDistroTheme.colors.info,
                    modifier = Modifier.padding(horizontal = Dimens.screenPadding)
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            OrderSummaryCard(order)
            DriverDeliveryCard(order)

            Spacer(modifier = Modifier.height(Spacing.lg))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.screenPadding)
            ) {
                val marks = order.status.timelineMarks()
                OrderStatusTimeline.forEachIndexed { index, status ->
                    val mark = marks[index]
                    val label = if (mark == TimelineMark.FAILED && status == OrderStatus.PAYMENT_PENDING) {
                        "Payment failed"
                    } else {
                        status.label
                    }
                    TimelineNode(
                        label = label,
                        mark = mark,
                        showAwaitingPayment = mark == TimelineMark.CURRENT && status == OrderStatus.PAYMENT_PENDING,
                        isLast = index == OrderStatusTimeline.lastIndex,
                        timestamp = if (mark != TimelineMark.PENDING) {
                            order.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a"))
                        } else null
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xl))

            if (!deliveryOtp.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.screenPadding)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MyDistroTheme.colors.warning, RoundedCornerShape(12.dp))
                        .padding(Spacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Delivery code",
                        style = MaterialTheme.typography.titleMedium,
                        color = MyDistroTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Text(
                        text = deliveryOtp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                        letterSpacing = 6.sp,
                        textAlign = TextAlign.Center,
                        color = MyDistroTheme.colors.warning
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Text(
                        text = "Read this to the driver when they arrive.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MyDistroTheme.colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(Spacing.md))
            } else if (canRequestOtp) {
                Button(
                    onClick = onRequestOtp,
                    enabled = !isRequestingOtp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.screenPadding)
                ) {
                    Text(if (isRequestingOtp) "Getting code…" else "Show delivery code")
                }
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            if (canCancel) {
                Button(
                    onClick = onCancel,
                    enabled = !isCancelling,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.screenPadding)
                ) {
                    Text(if (isCancelling) "Cancelling…" else "Cancel order")
                }
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            if (otpMessage != null) {
                Text(
                    text = otpMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MyDistroTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = Dimens.screenPadding)
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.screenPadding)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MyDistroTheme.colors.infoContainer)
                    .padding(Spacing.lg)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.LocalShipping,
                        contentDescription = null,
                        tint = MyDistroTheme.colors.info,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(Spacing.md))
                    Text(
                        text = when (order.status) {
                            OrderStatus.IN_TRANSIT ->
                                "Your order is on the way. The delivery code appears here for the driver."
                            OrderStatus.PAYMENT_PENDING ->
                                "Awaiting M-Pesa payment confirmation."
                            else ->
                                "Track your order status above. Pull to refresh from the orders list."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MyDistroTheme.colors.info
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(order: Order) {
    SurfaceCard {
        Text(
            text = order.itemSummary,
            style = MaterialTheme.typography.titleMedium,
            color = MyDistroTheme.colors.textPrimary
        )
        Spacer(modifier = Modifier.height(Spacing.xs))
        Text(
            text = order.totalLabel,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MyDistroTheme.colors.textPrimary
        )
        if (!order.deliveryAddress.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = order.deliveryAddress,
                style = MaterialTheme.typography.bodyMedium,
                color = MyDistroTheme.colors.textSecondary
            )
        }
        order.lines.filter { it.quantity > 0 }.forEach { line ->
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = "${line.quantity} × KSh ${"%,d".format(line.lineTotalKes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MyDistroTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun DriverDeliveryCard(order: Order) {
    val context = LocalContext.current
    val hasDriver = !order.driverName.isNullOrBlank() || !order.driverPhone.isNullOrBlank()
    SurfaceCard {
        Text(
            text = "Your driver",
            style = MaterialTheme.typography.labelLarge,
            color = MyDistroTheme.colors.textTertiary
        )
        Spacer(modifier = Modifier.height(Spacing.md))
        if (!hasDriver) {
            Text(
                text = "A driver will appear here once your order is dispatched.",
                style = MaterialTheme.typography.bodyMedium,
                color = MyDistroTheme.colors.textSecondary
            )
            return@SurfaceCard
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(Dimens.avatarLg)
                    .clip(CircleShape)
                    .background(MyDistroTheme.colors.heroSurface),
                contentAlignment = Alignment.Center
            ) {
                if (!order.driverAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = order.driverAvatarUrl,
                        contentDescription = order.driverName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = MyDistroTheme.colors.onHeroSurface
                    )
                }
            }
            Spacer(modifier = Modifier.width(Spacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = order.driverName?.ifBlank { "Driver" } ?: "Driver",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MyDistroTheme.colors.textPrimary
                )
                if (!order.vehicleRegistration.isNullOrBlank()) {
                    Text(
                        text = order.vehicleRegistration,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MyDistroTheme.colors.textSecondary
                    )
                }
            }
        }
        if (!order.driverPhone.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(Spacing.md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.driverPhone}")))
                    }
                    .padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(order.driverPhone, style = MaterialTheme.typography.bodyLarge, color = MyDistroTheme.colors.textPrimary)
            }
        }
        if (!order.driverEmail.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${order.driverEmail}")))
                    }
                    .padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(order.driverEmail, style = MaterialTheme.typography.bodyLarge, color = MyDistroTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
private fun SurfaceCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Spacing.sm)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(Spacing.lg)
    ) {
        content()
    }
}

@Composable
private fun TimelineNode(
    label: String,
    mark: TimelineMark,
    showAwaitingPayment: Boolean,
    isLast: Boolean,
    timestamp: String?
) {
    val isCompleted = mark == TimelineMark.COMPLETED
    val isCurrent = mark == TimelineMark.CURRENT
    val isFailed = mark == TimelineMark.FAILED
    val isPending = mark == TimelineMark.PENDING
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCompleted -> MyDistroTheme.colors.success
                            isFailed -> MaterialTheme.colorScheme.error
                            isCurrent -> MyDistroTheme.colors.warning
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = 2.dp,
                        color = when {
                            isCompleted -> MyDistroTheme.colors.success
                            isFailed -> MaterialTheme.colorScheme.error
                            isCurrent -> MyDistroTheme.colors.warning
                            else -> MyDistroTheme.colors.border
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted || isFailed) {
                    Icon(
                        imageVector = if (isFailed) Icons.Filled.Close else Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }

            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 4.dp)
                        .background(
                            if (isCompleted) MyDistroTheme.colors.success
                            else if (isCurrent) MyDistroTheme.colors.warning
                            else MyDistroTheme.colors.border
                        )
                )
            }
        }

        Spacer(modifier = Modifier.width(Spacing.md))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent || isFailed) FontWeight.Bold else FontWeight.Medium
                ),
                color = when {
                    isFailed -> MaterialTheme.colorScheme.error
                    isPending -> MyDistroTheme.colors.textSecondary
                    else -> MyDistroTheme.colors.textPrimary
                }
            )

            if (timestamp != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MyDistroTheme.colors.textTertiary
                )
            }

            if (showAwaitingPayment) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Awaiting M-Pesa payment",
                    style = MaterialTheme.typography.bodySmall,
                    color = MyDistroTheme.colors.warning
                )
            }
        }
    }
}
