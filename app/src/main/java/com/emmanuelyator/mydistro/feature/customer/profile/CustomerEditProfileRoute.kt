package com.emmanuelyator.mydistro.feature.customer.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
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
fun CustomerEditProfileRoute(
    onBack: () -> Unit,
    viewModel: CustomerProfileViewModel = hiltViewModel()
) {
    val profile by viewModel.uiState.collectAsStateWithLifecycle()
    CustomerEditProfileScreen(
        profile = profile,
        onBack = onBack,
        onSave = { firstName, lastName, phone, email, shopName, onFinished ->
            viewModel.save(firstName, lastName, phone, email, shopName, onFinished)
        }
    )
}

@Composable
fun CustomerEditProfileScreen(
    profile: CustomerProfileUiState,
    onBack: () -> Unit,
    onSave: (String, String, String, String, String, (Boolean, String) -> Unit) -> Unit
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
    var shopName by remember(profile.shopTitle) { mutableStateOf(profile.shopTitle) }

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

            MyDistroTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = "Shop Name",
                placeholder = "Enter your shop's name",
                leadingIcon = Icons.Outlined.Storefront,
                imeAction = ImeAction.Done
            )

            Spacer(modifier = Modifier.height(Spacing.xxl))
            
            MyDistroPrimaryButton(
                text = "Save Changes",
                loading = profile.isSaving,
                onClick = {
                    onSave(firstName, lastName, phone, email, shopName) { saved, message ->
                        scope.launch {
                            snackbarHostState.showSnackbar(message)
                            if (saved) onBack()
                        }
                    }
                }
            )
            
            // Extra spacing at the bottom since the user can scroll
            Spacer(modifier = Modifier.height(Spacing.xxl))
        }
    }
}
