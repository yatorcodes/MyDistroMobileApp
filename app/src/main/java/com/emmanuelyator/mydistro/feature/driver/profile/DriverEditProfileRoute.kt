package com.emmanuelyator.mydistro.feature.driver.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroPrimaryButton
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTextField
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing
import kotlinx.coroutines.launch

@Composable
fun DriverEditProfileRoute(
    onBack: () -> Unit,
    viewModel: DriverProfileViewModel = hiltViewModel()
) {
    val profile by viewModel.uiState.collectAsStateWithLifecycle()
    DriverEditProfileScreen(
        profile = profile,
        onBack = onBack,
        onSave = { firstName, lastName, phone, email, onFinished ->
            viewModel.save(firstName, lastName, phone, email, onFinished)
        }
    )
}

@Composable
fun DriverEditProfileScreen(
    profile: DriverProfileUiState,
    onBack: () -> Unit,
    onSave: (String, String, String, String, (Boolean, String) -> Unit) -> Unit
) {
    val nameParts = profile.fullName.trim().split(" ").filter { it.isNotBlank() }
    var firstName by remember(profile.fullName) {
        mutableStateOf(nameParts.firstOrNull().orEmpty())
    }
    var lastName by remember(profile.fullName) {
        mutableStateOf(nameParts.drop(1).joinToString(" "))
    }
    var phone by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            MyDistroTopBar(
                title = "Edit Profile",
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding, vertical = Spacing.lg)
        ) {
            MyDistroTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = "First Name",
                placeholder = "Enter your first name",
                leadingIcon = Icons.Outlined.Person,
                imeAction = ImeAction.Next
            )
            
            Spacer(modifier = Modifier.height(Spacing.lg))
            
            MyDistroTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = "Last Name",
                placeholder = "Enter your last name",
                leadingIcon = Icons.Outlined.Person,
                imeAction = ImeAction.Next
            )
            
            Spacer(modifier = Modifier.height(Spacing.lg))
            
            MyDistroTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                placeholder = "Enter your phone number",
                leadingIcon = Icons.Outlined.Phone,
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )
            
            Spacer(modifier = Modifier.height(Spacing.lg))
            
            MyDistroTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email Address",
                placeholder = "Enter your email address",
                leadingIcon = Icons.Outlined.Email,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )

            Spacer(modifier = Modifier.height(Spacing.lg))
            
            // Read-only field for Driver ID
            MyDistroTextField(
                value = profile.vehicleLabel,
                onValueChange = { },
                label = "Vehicle (Read Only)",
                placeholder = "Assigned by your organization",
                leadingIcon = Icons.Outlined.Badge,
                enabled = false
            )

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(Spacing.xxl))
            
            MyDistroPrimaryButton(
                text = "Save Changes",
                loading = profile.isSaving,
                onClick = {
                    onSave(firstName, lastName, phone, email) { saved, message ->
                        scope.launch {
                            snackbarHostState.showSnackbar(message)
                            if (saved) onBack()
                        }
                    }
                }
            )
        }
    }
}
