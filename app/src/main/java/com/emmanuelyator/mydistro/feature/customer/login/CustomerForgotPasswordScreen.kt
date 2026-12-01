package com.emmanuelyator.mydistro.feature.customer.login

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroPrimaryButton
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTextField
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.component.OtpInput
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing

@Composable
fun CustomerForgotPasswordRoute(
    onBackClick: () -> Unit,
    viewModel: CustomerForgotPasswordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CustomerForgotPasswordScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onIdentifierChange = viewModel::updateIdentifier,
        onOtpChange = viewModel::updateOtp,
        onNewPasswordChange = viewModel::updateNewPassword,
        onConfirmPasswordChange = viewModel::updateConfirmPassword,
        onRequestCode = viewModel::requestResetCode,
        onSubmitNewPassword = viewModel::submitNewPassword
    )
}

@Composable
fun CustomerForgotPasswordScreen(
    uiState: ForgotPasswordUiState,
    onBackClick: () -> Unit,
    onIdentifierChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onRequestCode: () -> Unit,
    onSubmitNewPassword: () -> Unit
) {
    Scaffold(
        topBar = {
            MyDistroTopBar(
                title = "Reset Password",
                onBack = onBackClick
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimens.screenPadding)
        ) {
            when (uiState.step) {
                ForgotPasswordStep.REQUEST_CODE -> {
                    Text(
                        text = "Enter the phone number or email on the account. The 6-digit code is emailed when the account has an email address.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(Spacing.xl))
                    MyDistroTextField(
                        value = uiState.identifier,
                        onValueChange = onIdentifierChange,
                        label = "Phone number or email",
                        placeholder = "07XXXXXXXX",
                        keyboardType = KeyboardType.Email,
                        enabled = !uiState.isLoading
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxl))
                    ForgotPasswordError(uiState.errorMessage)
                    if (uiState.isLoading) {
                        CircularProgressIndicator()
                    } else {
                        MyDistroPrimaryButton(
                            text = "Send reset code",
                            onClick = onRequestCode,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = uiState.identifier.isNotBlank()
                        )
                    }
                }

                ForgotPasswordStep.ENTER_CODE -> {
                    Text(
                        text = "Enter the 6-digit code sent for ${uiState.identifier}, then choose a new password.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(Spacing.xl))
                    OtpInput(
                        value = uiState.otp,
                        onValueChange = onOtpChange,
                        length = 6,
                        enabled = !uiState.isLoading
                    )
                    Spacer(modifier = Modifier.height(Spacing.xl))
                    MyDistroTextField(
                        value = uiState.newPassword,
                        onValueChange = onNewPasswordChange,
                        label = "New password",
                        placeholder = "At least 8 characters",
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = !uiState.isLoading
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))
                    MyDistroTextField(
                        value = uiState.confirmPassword,
                        onValueChange = onConfirmPasswordChange,
                        label = "Confirm password",
                        placeholder = "Re-enter your password",
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = !uiState.isLoading
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxl))
                    ForgotPasswordError(uiState.errorMessage)
                    if (uiState.isLoading) {
                        CircularProgressIndicator()
                    } else {
                        MyDistroPrimaryButton(
                            text = "Update password",
                            onClick = onSubmitNewPassword,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = uiState.otp.length == 6 &&
                                uiState.newPassword.isNotBlank() &&
                                uiState.confirmPassword.isNotBlank()
                        )
                    }
                }

                ForgotPasswordStep.DONE -> {
                    Text(
                        text = "Password updated. Log in with your new password.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(Spacing.xl))
                    MyDistroPrimaryButton(
                        text = "Back to Login",
                        onClick = onBackClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordError(message: String?) {
    if (message == null) return
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(modifier = Modifier.height(Spacing.md))
}
