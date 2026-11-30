package com.emmanuelyator.mydistro.feature.customer.signup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroPrimaryButton
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.component.OtpInput
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing
import kotlinx.coroutines.launch

@Composable
fun CustomerOtpRoute(
    identifier: String,
    onBackClick: () -> Unit,
    onVerificationSuccess: () -> Unit,
    viewModel: CustomerOtpViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(identifier) {
        viewModel.setIdentifier(identifier)
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            viewModel.consumeSuccess()
            onVerificationSuccess()
        }
    }

    CustomerOtpScreen(
        uiState = uiState,
        identifier = identifier,
        onBackClick = onBackClick,
        onOtpChange = viewModel::updateOtp,
        onVerifyClick = viewModel::verifyOtp,
        onResendClick = viewModel::resendOtp,
        onErrorDismiss = viewModel::consumeError,
        onResendSuccessConsumed = viewModel::consumeResendSuccess
    )
}

@Composable
fun CustomerOtpScreen(
    uiState: OtpUiState,
    identifier: String,
    onBackClick: () -> Unit,
    onOtpChange: (String) -> Unit,
    onVerifyClick: () -> Unit,
    onResendClick: () -> Unit,
    onErrorDismiss: () -> Unit,
    onResendSuccessConsumed: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Show success snackbar when a code is resent
    LaunchedEffect(uiState.resendSuccessMessage) {
        val message = uiState.resendSuccessMessage ?: return@LaunchedEffect
        scope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long
            )
        }
        onResendSuccessConsumed()
    }

    Scaffold(
        topBar = {
            MyDistroTopBar(
                title = "Verify Account",
                onBack = onBackClick
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimens.screenPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Enter the 6-digit code sent to $identifier. Check your spam folder if you don't see it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(Spacing.xxl))

            OtpInput(
                value = uiState.otp,
                onValueChange = onOtpChange,
                length = 6,
                enabled = !uiState.isLoading
            )

            Spacer(modifier = Modifier.height(Spacing.xxl))

            if (uiState.errorMessage != null) {
                Text(
                    text = uiState.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.padding(Spacing.md))
            } else {
                MyDistroPrimaryButton(
                    text = "Verify",
                    onClick = onVerifyClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.otp.length == 6
                )
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            // Resend row — shown regardless of verify-loading state
            when {
                uiState.isResendLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(Spacing.xl),
                        strokeWidth = Spacing.xxs
                    )
                }
                uiState.resendCooldownSeconds > 0 -> {
                    val minutes = uiState.resendCooldownSeconds / 60
                    val seconds = uiState.resendCooldownSeconds % 60
                    Text(
                        text = "Resend code in $minutes:${seconds.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    TextButton(onClick = onResendClick) {
                        Text("Resend code")
                    }
                }
            }
        }
    }
}
