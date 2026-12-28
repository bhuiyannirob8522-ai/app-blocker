package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.blocking.PermissionHelper
import com.example.ui.MainUiState
import com.example.ui.components.FocusShieldArtwork
import com.example.ui.components.PermissionSetupCard

@Composable
fun PermissionsScreen(
    uiState: MainUiState,
    isOnboardingMode: Boolean,
    onRefreshPermissions: () -> Unit,
    onToggleSettingsProtection: (Boolean) -> Unit,
    onContinueOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val perms = uiState.permissionStatus
    val isLocked = uiState.isSessionCurrentlyRunning
    val scrollState = rememberScrollState()

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        onRefreshPermissions()
    }

    val adminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { _ ->
        onRefreshPermissions()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (isOnboardingMode) Modifier.safeDrawingPadding() else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isOnboardingMode) {
                FocusShieldArtwork(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                )
            }

            Text(
                text = stringResource(R.string.setup_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.setup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(2.dp))

            // 1. Accessibility Service
            PermissionSetupCard(
                icon = Icons.Filled.AccessibilityNew,
                title = stringResource(R.string.perm_accessibility_title),
                badge = stringResource(R.string.perm_accessibility_badge),
                description = stringResource(R.string.perm_accessibility_desc),
                isGranted = perms.accessibilityEnabled,
                isRequired = true,
                testTag = "perm_accessibility_button",
                onActionClick = {
                    PermissionHelper.launchSettingsSafely(
                        context,
                        PermissionHelper.accessibilitySettingsIntent(),
                    )
                },
            )

            // 2. Usage Access
            PermissionSetupCard(
                icon = Icons.Filled.DataUsage,
                title = stringResource(R.string.perm_usage_title),
                badge = stringResource(R.string.perm_usage_badge),
                description = stringResource(R.string.perm_usage_desc),
                isGranted = perms.usageAccessEnabled,
                isRequired = true,
                testTag = "perm_usage_button",
                onActionClick = {
                    PermissionHelper.launchSettingsSafely(
                        context,
                        PermissionHelper.usageAccessSettingsIntent(context),
                        fallback = PermissionHelper.usageAccessFallbackIntent(),
                    )
                },
            )

            // 3. Device Admin
            PermissionSetupCard(
                icon = Icons.Filled.AdminPanelSettings,
                title = stringResource(R.string.perm_admin_title),
                badge = stringResource(R.string.perm_admin_badge),
                description = stringResource(R.string.perm_admin_desc),
                isGranted = perms.deviceAdminEnabled,
                isRequired = false,
                testTag = "perm_admin_button",
                onActionClick = {
                    try {
                        adminLauncher.launch(PermissionHelper.deviceAdminActivationIntent(context))
                    } catch (_: Exception) {
                    }
                },
            )

            // 4. Notifications
            PermissionSetupCard(
                icon = Icons.Filled.NotificationsActive,
                title = stringResource(R.string.perm_notif_title),
                badge = stringResource(R.string.perm_notif_badge),
                description = stringResource(R.string.perm_notif_desc),
                isGranted = perms.notificationsEnabled,
                isRequired = false,
                testTag = "perm_notif_button",
                onActionClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionHelper.launchSettingsSafely(
                            context,
                            PermissionHelper.appNotificationSettingsIntent(context),
                        )
                    }
                },
            )

            // 5. Battery optimization (optional, shown inside Permissions tab)
            if (!isOnboardingMode) {
                PermissionSetupCard(
                    icon = Icons.Filled.BatterySaver,
                    title = stringResource(R.string.perm_battery_title),
                    badge = stringResource(R.string.perm_battery_badge),
                    description = stringResource(R.string.perm_battery_desc),
                    isGranted = perms.batteryUnrestricted,
                    isRequired = false,
                    testTag = "perm_battery_button",
                    onActionClick = {
                        PermissionHelper.launchSettingsSafely(
                            context,
                            PermissionHelper.batteryOptimizationIntent(context),
                        )
                    },
                )

                // Settings protection toggle (locked when timer is active)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.perm_settings_protection_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.perm_settings_protection_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.session.protectSettings,
                            onCheckedChange = if (!isLocked) onToggleSettingsProtection else null,
                            enabled = !isLocked,
                            modifier = Modifier.testTag("settings_protection_switch"),
                        )
                    }
                }
            }

            // Important Android limitations card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.perm_guide_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.perm_guide_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!isOnboardingMode) {
                // Offline privacy badge card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.privacy_card_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.privacy_card_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            if (isOnboardingMode) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onContinueOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_continue_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.perm_continue),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (!perms.canBlockApps) {
                    TextButton(
                        onClick = onContinueOnboarding,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("onboarding_skip_button"),
                    ) {
                        Text(stringResource(R.string.perm_skip_for_now))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
