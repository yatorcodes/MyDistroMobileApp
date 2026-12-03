package com.emmanuelyator.mydistro.feature.customer.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroCard
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroPrimaryButton
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTextField
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.MyDistroTheme
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing
import com.emmanuelyator.mydistro.feature.customer.address.AddDeliveryAddressForm
import com.emmanuelyator.mydistro.feature.customer.address.DeliveryAddressList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerCartRoute(
    viewModel: CustomerCartViewModel = hiltViewModel(),
    onCheckoutSuccess: (orderId: String) -> Unit,
    onAddMoreProducts: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showPaymentSheet by remember { mutableStateOf(false) }
    var showAddressSheet by remember { mutableStateOf(false) }
    var showAddAddress by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(CustomerPaymentMethod.MPESA) }
    val context = LocalContext.current

    if (uiState.paymentMessage != null && !uiState.paymentConfirmed) {
        showPaymentSheet = false
    }

    CustomerCartScreen(
        uiState = uiState,
        onUpdateQuantity = viewModel::onUpdateQuantity,
        onRemoveProduct = viewModel::onRemoveProduct,
        paymentMethod = paymentMethod,
        onPaymentMethodChange = { paymentMethod = it },
        onCheckout = {
            if (uiState.selectedAddress == null) {
                showAddressSheet = true
                showAddAddress = uiState.addresses.isEmpty()
            } else {
                showPaymentSheet = true
            }
        },
        onChangeAddress = {
            showAddressSheet = true
            showAddAddress = false
        },
        onAddMoreProducts = onAddMoreProducts
    )

    if (showAddressSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showAddressSheet = false
                showAddAddress = false
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.screenPadding)
                    .padding(bottom = 32.dp)
            ) {
                if (showAddAddress) {
                    AddDeliveryAddressForm(
                        isSaving = uiState.isSavingAddress,
                        error = uiState.addressError,
                        onSave = { address ->
                            viewModel.addAddress(address) {
                                showAddAddress = false
                                showAddressSheet = false
                            }
                        }
                    )
                } else {
                    Text(
                        text = "Delivery address",
                        style = MaterialTheme.typography.titleLarge,
                        color = MyDistroTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))
                    if (uiState.addressesLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else if (uiState.addresses.isEmpty()) {
                        Text(
                            text = uiState.addressError
                                ?: "No saved addresses yet. Add where this order should be delivered.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MyDistroTheme.colors.textSecondary
                        )
                    } else {
                        DeliveryAddressList(
                            addresses = uiState.addresses,
                            selectedId = uiState.selectedAddress?.id,
                            onSelect = {
                                viewModel.selectAddress(it)
                                showAddressSheet = false
                            }
                        )
                    }
                    if (uiState.addressError != null && uiState.addresses.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(Spacing.sm))
                        Text(
                            text = uiState.addressError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.height(Spacing.lg))
                    MyDistroPrimaryButton(
                        text = "Add new address",
                        onClick = { showAddAddress = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showPaymentSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showPaymentSheet = false
                viewModel.resetCheckoutState()
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.screenPadding)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (paymentMethod == CustomerPaymentMethod.CARD) "Pay with card" else "Pay with M-Pesa",
                    style = MaterialTheme.typography.titleLarge,
                    color = MyDistroTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(Spacing.md))
                Text(
                    text = if (paymentMethod == CustomerPaymentMethod.CARD) {
                        "This uses the card you selected. The order leaves the warehouse only after the card payment succeeds."
                    } else {
                        "This uses the M-Pesa number you enter. The order leaves the warehouse only after that payment succeeds."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MyDistroTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(Spacing.md))
                uiState.selectedAddress?.let { address ->
                    Text(
                        text = "Deliver to ${address.label}: ${address.summary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MyDistroTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))
                }
                if (paymentMethod == CustomerPaymentMethod.MPESA) {
                    MyDistroTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        placeholder = "07XXXXXXXX",
                        label = "Phone Number",
                        keyboardType = KeyboardType.Phone
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxl))
                }
                if (uiState.paymentConfirmed) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Payment received",
                        tint = Color(0xFF16A34A),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))
                    Text(
                        text = "Payment received",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF16A34A),
                        textAlign = TextAlign.Center
                    )
                } else if (uiState.isCheckingOut) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(Spacing.md))
                    Text(
                        text = if (paymentMethod == CustomerPaymentMethod.CARD) {
                            "Finish the card payment in the browser. This screen updates when Paystack confirms it."
                        } else {
                            "Waiting for M-Pesa. The check appears as soon as the payment is confirmed."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MyDistroTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                } else {
                    val cardReady = paymentMethod == CustomerPaymentMethod.CARD
                    MyDistroPrimaryButton(
                        text = if (cardReady) {
                            "Pay KSh %,d with card".format(uiState.grandTotal)
                        } else {
                            "Pay KSh %,d with M-Pesa".format(uiState.grandTotal)
                        },
                        enabled = (cardReady || phoneNumber.length >= 10) && uiState.canCheckout,
                        onClick = {
                            viewModel.onCheckout(
                                phoneNumber = phoneNumber,
                                method = paymentMethod,
                                onAuthorizationUrl = { url ->
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                },
                                onComplete = onCheckoutSuccess
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (uiState.checkoutError != null) {
                    Spacer(modifier = Modifier.height(Spacing.md))
                    Text(
                        text = uiState.checkoutError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerCartScreen(
    uiState: CartUiState,
    paymentMethod: CustomerPaymentMethod,
    onPaymentMethodChange: (CustomerPaymentMethod) -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveProduct: (String) -> Unit,
    onCheckout: () -> Unit,
    onChangeAddress: () -> Unit,
    onAddMoreProducts: () -> Unit
) {
    Scaffold(
        topBar = {
            MyDistroTopBar(
                title = "Create Order",
                onBack = null
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (uiState.items.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.screenPadding)
                ) {
                    Column {
                        if (uiState.deliveryFeeKes == null && uiState.checkoutError != null) {
                            Text(
                                text = uiState.checkoutError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = Spacing.sm)
                            )
                        }
                        if (uiState.deliveryFeeKes != null && uiState.deliveryFeeKes > 0 && uiState.supplierCount > 0) {
                            Text(
                                text = "Includes KSh %,d delivery for each distributor".format(uiState.deliveryFeeKes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MyDistroTheme.colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = Spacing.sm)
                            )
                        }
                        MyDistroPrimaryButton(
                            text = "Checkout - KSh %,d".format(uiState.grandTotal),
                            onClick = onCheckout,
                            enabled = uiState.canCheckout,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (uiState.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Your cart is empty.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MyDistroTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))
                    TextButton(onClick = onAddMoreProducts) {
                        Text("Browse Products", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = Dimens.screenPadding)
            ) {
                item {
                    SectionHeader(title = "Order Items", actionText = "Add more products", onAction = onAddMoreProducts)
                    Spacer(modifier = Modifier.height(Spacing.sm))
                }

                items(uiState.items, key = { it.product.id }) { item ->
                    CartItemCard(
                        item = item,
                        onUpdateQuantity = { qty -> onUpdateQuantity(item.product.id, qty) },
                        onRemove = { onRemoveProduct(item.product.id) },
                        modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Spacing.xs)
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(Spacing.md))
                    AddProductButton(onClick = onAddMoreProducts)
                    Spacer(modifier = Modifier.height(Spacing.xl))
                }

                item {
                    SectionHeader(
                        title = "Delivery Address",
                        actionText = if (uiState.addresses.isEmpty()) "Add" else "Change",
                        onAction = onChangeAddress
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    MyDistroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.screenPadding)
                            .clickable(onClick = onChangeAddress),
                        contentPadding = Spacing.lg
                    ) {
                        val selected = uiState.selectedAddress
                        when {
                            uiState.addressesLoading && selected == null -> {
                                Text(
                                    text = "Loading addresses…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MyDistroTheme.colors.textSecondary
                                )
                            }
                            selected != null -> {
                                Text(
                                    text = selected.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MyDistroTheme.colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = selected.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MyDistroTheme.colors.textSecondary
                                )
                            }
                            else -> {
                                Text(
                                    text = uiState.addressError
                                        ?: "Tap to choose or add a delivery address",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MyDistroTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(Spacing.xl))
                }

                item {
                    SectionHeader(title = "Payment Method", actionText = null, onAction = null)
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Column(
                        modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        CheckoutPaymentOption(
                            title = "M-Pesa (via Daraja)",
                            detail = "Order leaves only after payment succeeds",
                            selected = paymentMethod == CustomerPaymentMethod.MPESA,
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF25D366)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Payments,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            },
                            onClick = { onPaymentMethodChange(CustomerPaymentMethod.MPESA) }
                        )
                        CheckoutPaymentOption(
                            title = "Pay with card",
                            detail = "Order leaves only after the card payment succeeds",
                            selected = paymentMethod == CustomerPaymentMethod.CARD,
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF1A1F71)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Payments,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            },
                            onClick = { onPaymentMethodChange(CustomerPaymentMethod.CARD) },
                            footer = { CardBrandMarks() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutPaymentOption(
    title: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    footer: (@Composable () -> Unit)? = null
) {
    MyDistroCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else MyDistroTheme.colors.border,
        contentPadding = Spacing.lg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            icon()
            Spacer(modifier = Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MyDistroTheme.colors.textPrimary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MyDistroTheme.colors.textSecondary
                )
            }
            SelectionDot(selected = selected)
        }
        if (footer != null) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            footer()
        }
    }
}

@Composable
private fun SelectionDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun CardBrandMarks() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        Text(
            text = "VISA",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic
            ),
            color = Color(0xFF1A1F71)
        )
        Box(modifier = Modifier.size(width = 36.dp, height = 22.dp)) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEB001B))
            )
            Box(
                modifier = Modifier
                    .padding(start = 14.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF79E1B))
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String?, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MyDistroTheme.colors.textPrimary
        )
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onAction).padding(Spacing.xs)
            )
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItemUiModel,
    onUpdateQuantity: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    MyDistroCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = Spacing.md
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MyDistroTheme.colors.neutralContainer),
                contentAlignment = Alignment.Center
            ) {
                if (item.product.imageUrl != null) {
                    AsyncImage(
                        model = item.product.imageUrl,
                        contentDescription = item.product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(Spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.product.name} ${item.product.unitLabel}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MyDistroTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "KSh %,d".format(item.product.priceKes),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MyDistroTheme.colors.textPrimary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onRemove, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove",
                        tint = MyDistroTheme.colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(Spacing.sm))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MyDistroTheme.colors.neutralContainer)
                ) {
                    IconButton(
                        onClick = { onUpdateQuantity(item.quantity - 1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "-", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = item.quantity.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Spacing.xs)
                    )
                    IconButton(
                        onClick = { onUpdateQuantity(item.quantity + 1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "+", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddProductButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MyDistroTheme.colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(Spacing.xs))
            Text(
                text = "Add Product",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
