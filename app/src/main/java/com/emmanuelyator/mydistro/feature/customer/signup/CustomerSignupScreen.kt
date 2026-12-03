package com.emmanuelyator.mydistro.feature.customer.signup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTextField
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroPrimaryButton
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing

@Composable
fun CustomerSignupRoute(
    onBackClick: () -> Unit,
    onNavigateToOtp: (identifier: String) -> Unit,
    viewModel: CustomerSignupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            val email = uiState.email.trim()
            viewModel.consumeSuccess()
            onNavigateToOtp(email)
        }
    }

    CustomerSignupScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onFullNameChange = viewModel::updateFullName,
        onPhoneNumberChange = viewModel::updatePhoneNumber,
        onEmailChange = viewModel::updateEmail,
        onPasswordChange = viewModel::updatePassword,
        onConfirmPasswordChange = viewModel::updateConfirmPassword,
        onRegisterClick = viewModel::onRegisterClicked
    )
}

@Composable
fun CustomerSignupScreen(
    uiState: SignupUiState,
    onBackClick: () -> Unit,
    onFullNameChange: (String) -> Unit,
    onPhoneNumberChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onRegisterClick: () -> Unit
) {
    Scaffold(
        topBar = {
            MyDistroTopBar(
                title = "Create Account",
                onBack = onBackClick
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimens.screenPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Use the email you can open now. We send a 6-digit code there to finish creating the account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(Spacing.xl))

            if (uiState.errorMessage != null) {
                Text(
                    text = uiState.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }
            
            MyDistroTextField(
                value = uiState.fullName,
                onValueChange = onFullNameChange,
                label = "Full Name",
                placeholder = "e.g. John Doe",
                enabled = !uiState.isLoading
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            
            MyDistroTextField(
                value = uiState.phoneNumber,
                onValueChange = onPhoneNumberChange,
                label = "Phone Number",
                placeholder = "07XXXXXXXX",
                keyboardType = KeyboardType.Phone,
                enabled = !uiState.isLoading
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            
            MyDistroTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = "Email Address",
                placeholder = "e.g. user@example.com",
                keyboardType = KeyboardType.Email,
                enabled = !uiState.isLoading
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            
            MyDistroTextField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                label = "Password",
                placeholder = "8+ characters, upper, lower, and a digit",
                keyboardType = KeyboardType.Password,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !uiState.isLoading
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            
            MyDistroTextField(
                value = uiState.confirmPassword,
                onValueChange = onConfirmPasswordChange,
                label = "Confirm Password",
                placeholder = "Re-enter your password",
                keyboardType = KeyboardType.Password,
                visualTransformation = PasswordVisualTransformation(),
                enabled = !uiState.isLoading
            )
            Spacer(modifier = Modifier.height(Spacing.xxl))
            
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.padding(Spacing.md))
            } else {
                MyDistroPrimaryButton(
                    text = "Create Account",
                    onClick = onRegisterClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.isFormValid
                )
            }
        }
    }
}
