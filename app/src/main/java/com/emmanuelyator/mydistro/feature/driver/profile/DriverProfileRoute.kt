package com.emmanuelyator.mydistro.feature.driver.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.emmanuelyator.mydistro.core.designsystem.component.MyDistroTopBar
import com.emmanuelyator.mydistro.core.designsystem.theme.Dimens
import com.emmanuelyator.mydistro.core.designsystem.theme.MyDistroTheme
import com.emmanuelyator.mydistro.core.designsystem.theme.Spacing

@Composable
fun DriverProfileRoute(
    viewModel: DriverProfileViewModel,
    onSignOut: () -> Unit,
    onEditProfile: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacySecurity: () -> Unit,
    onHelpSupport: () -> Unit
) {
    val profile by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    DriverProfileScreen(
        profile = profile,
        onSignOut = onSignOut,
        onEditProfile = onEditProfile,
        onNotifications = onNotifications,
        onPrivacySecurity = onPrivacySecurity,
        onHelpSupport = onHelpSupport
    )
}

@Composable
fun DriverProfileScreen(
    profile: DriverProfileUiState,
    onSignOut: () -> Unit,
    onEditProfile: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacySecurity: () -> Unit,
    onHelpSupport: () -> Unit
) {
    Scaffold(
        topBar = {
            MyDistroTopBar(title = "Profile")
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding, vertical = Spacing.lg)
        ) {
            // Profile Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(Dimens.avatarLg)
                        .clip(CircleShape)
                        .background(MyDistroTheme.colors.heroSurface),
                    contentAlignment = Alignment.Center
                ) {
                    if (profile.avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = "Profile picture",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = profile.initials.ifBlank { "…" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MyDistroTheme.colors.onHeroSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(Spacing.lg))

                Column {
                    Text(
                        text = when {
                            profile.isLoading -> "Loading account…"
                            profile.fullName.isNotBlank() -> profile.fullName
                            else -> "Signed in"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MyDistroTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxs))
                    Text(
                        text = profile.phoneNumber.ifBlank {
                            profile.email.ifBlank { if (profile.isLoading) "" else "Signed in" }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MyDistroTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxs))
                    Text(
                        text = "Your organization manages this photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MyDistroTheme.colors.textTertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xxl))

            // Vehicle Section
            Text(
                text = "Vehicle Information",
                style = MaterialTheme.typography.labelLarge,
                color = MyDistroTheme.colors.textTertiary,
                modifier = Modifier.padding(bottom = Spacing.sm)
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (profile.vehicleImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.vehicleImageUrl,
                            contentDescription = profile.vehicleLabel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(Spacing.lg))
                        Column {
                            Text(
                                text = profile.vehicleLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MyDistroTheme.colors.textPrimary
                            )
                            val details = listOf(profile.vehicleMake, profile.vehicleModel)
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                            Text(
                                text = details.ifBlank {
                                    if (profile.vehicleLabel == "No vehicle assigned") {
                                        "Your organization will assign one"
                                    } else {
                                        "Assigned by your organization"
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MyDistroTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xxl))

            // Settings Section
            Text(
                text = "Settings",
                style = MaterialTheme.typography.labelLarge,
                color = MyDistroTheme.colors.textTertiary,
                modifier = Modifier.padding(bottom = Spacing.sm)
            )
            
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsItem(
                        icon = Icons.Outlined.Edit,
                        title = "Edit Profile",
                        onClick = onEditProfile
                    )
                    HorizontalDivider(color = MyDistroTheme.colors.border, thickness = Dimens.hairline)
                    SettingsItem(
                        icon = Icons.Outlined.NotificationsNone,
                        title = "Notifications",
                        onClick = onNotifications
                    )
                    HorizontalDivider(color = MyDistroTheme.colors.border, thickness = Dimens.hairline)
                    SettingsItem(
                        icon = Icons.Outlined.Security,
                        title = "Privacy & Security",
                        onClick = onPrivacySecurity
                    )
                    HorizontalDivider(color = MyDistroTheme.colors.border, thickness = Dimens.hairline)
                    SettingsItem(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Help & Support",
                        onClick = onHelpSupport
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(Spacing.xxl))

            // Sign Out Button
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.buttonHeight),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text("Sign Out", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MyDistroTheme.colors.textSecondary
        )
        Spacer(modifier = Modifier.width(Spacing.lg))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MyDistroTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MyDistroTheme.colors.textTertiary
        )
    }
}
