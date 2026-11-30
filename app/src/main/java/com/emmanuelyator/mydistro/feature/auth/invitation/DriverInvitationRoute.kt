package com.emmanuelyator.mydistro.feature.auth.invitation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroPrimaryButton
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.MyDistroTheme
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing

@Composable
fun DriverInvitationRoute(
    onBack: () -> Unit,
    onAccepted: () -> Unit,
    viewModel: DriverInvitationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { MyDistroTopBar(title = "Accept invitation", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding, vertical = Spacing.lg)
        ) {
            Text(
                text = "Paste the invitation token from your distributor, then set your phone and password.",
                style = MaterialTheme.typography.bodyMedium,
                color = MyDistroTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(Spacing.lg))

            OutlinedTextField(
                value = uiState.token,
                onValueChange = viewModel::onTokenChange,
                label = { Text("Invitation token") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            MyDistroPrimaryButton(
                text = if (uiState.isLoading) "Looking up…" else "Look up invitation",
                loading = uiState.isLoading,
                onClick = viewModel::lookup
            )

            uiState.invitation?.let { invite ->
                Spacer(modifier = Modifier.height(Spacing.lg))
                Text(
                    text = "${invite.fullName.orEmpty()} · ${invite.role.orEmpty()} · ${invite.organizationName.orEmpty()}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MyDistroTheme.colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(Spacing.lg))
            OutlinedTextField(
                value = uiState.phoneNumber,
                onValueChange = viewModel::onPhoneChange,
                label = { Text("Phone number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            OutlinedTextField(
                value = uiState.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text("Password") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            uiState.error?.let {
                Spacer(modifier = Modifier.height(Spacing.md))
                Text(text = it, color = MyDistroTheme.colors.warning)
            }
            uiState.successMessage?.let {
                Spacer(modifier = Modifier.height(Spacing.md))
                Text(text = it, color = MyDistroTheme.colors.success)
            }

            Spacer(modifier = Modifier.height(Spacing.xl))
            MyDistroPrimaryButton(
                text = if (uiState.isAccepting) "Accepting…" else "Accept invitation",
                loading = uiState.isAccepting,
                onClick = { viewModel.accept(onAccepted) }
            )
        }
    }
}
