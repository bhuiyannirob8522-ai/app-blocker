package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.components.AppIconImage
import com.example.ui.components.FocusTimerDial
import com.example.ui.theme.FocusSuccessContainer
import com.example.ui.theme.FocusSuccessGreen
import com.example.util.BengaliFormat

private val PRESET_MINUTES = listOf(10, 15, 30, 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    getAppIcon: (String) -> Drawable?,
    onSelectDuration: (Int) -> Unit,
    onStartSession: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showNeedAppsDialog by remember { mutableStateOf(false) }
    var showNeedPermDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = FocusSuccessContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = FocusSuccessGreen,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "অফলাইন",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusSuccessGreen,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Permission Warning Banner (only if core blocking missing)
            if (uiState.permissionStatus.requiredMissingCount > 0 && !uiState.isSessionCurrentlyRunning) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onNavigateToPermissions)
                        .testTag("home_permission_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.home_perm_missing_banner,
                                BengaliFormat.formatInt(uiState.permissionStatus.requiredMissingCount),
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            AnimatedContent(
                targetState = uiState.isSessionCurrentlyRunning,
                label = "focusModeTransition",
            ) { isRunning ->
                if (isRunning) {
                    ActiveFocusContent(
                        uiState = uiState,
                        getAppIcon = getAppIcon,
                    )
                } else {
                    IdleFocusContent(
                        uiState = uiState,
                        getAppIcon = getAppIcon,
                        onSelectDuration = onSelectDuration,
                        onOpenCustomDialog = { showCustomDialog = true },
                        onNavigateToApps = onNavigateToApps,
                        onStartClick = {
                            when {
                                !uiState.permissionStatus.canBlockApps -> showNeedPermDialog = true
                                uiState.blockedApps.isEmpty() -> showNeedAppsDialog = true
                                else -> showConfirmDialog = true
                            }
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showCustomDialog) {
        CustomDurationDialog(
            initialMinutes = uiState.selectedDurationMinutes,
            onDismiss = { showCustomDialog = false },
            onSave = { mins ->
                onSelectDuration(mins)
                showCustomDialog = false
            },
        )
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            },
            title = { Text(stringResource(R.string.home_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.home_confirm_body,
                        BengaliFormat.formatInt(uiState.selectedDurationMinutes),
                        BengaliFormat.formatInt(uiState.blockedApps.size),
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onStartSession()
                    },
                    modifier = Modifier.testTag("confirm_start_focus_button"),
                ) {
                    Text(stringResource(R.string.home_confirm_positive))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(stringResource(R.string.home_confirm_cancel))
                }
            },
        )
    }

    if (showNeedAppsDialog) {
        AlertDialog(
            onDismissRequest = { showNeedAppsDialog = false },
            icon = { Icon(Icons.Filled.Apps, contentDescription = null) },
            title = { Text(stringResource(R.string.home_need_apps_title)) },
            text = { Text(stringResource(R.string.home_need_apps_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showNeedAppsDialog = false
                        onNavigateToApps()
                    },
                    modifier = Modifier.testTag("go_to_apps_dialog_button"),
                ) {
                    Text(stringResource(R.string.home_selected_apps_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNeedAppsDialog = false }) {
                    Text(stringResource(R.string.home_confirm_cancel))
                }
            },
        )
    }

    if (showNeedPermDialog) {
        AlertDialog(
            onDismissRequest = { showNeedPermDialog = false },
            icon = {
                Icon(
                    Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            },
            title = { Text(stringResource(R.string.home_need_perm_title)) },
            text = { Text(stringResource(R.string.home_need_perm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showNeedPermDialog = false
                        onNavigateToPermissions()
                    },
                    modifier = Modifier.testTag("go_to_perms_dialog_button"),
                ) {
                    Text(stringResource(R.string.home_need_perm_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNeedPermDialog = false }) {
                    Text(stringResource(R.string.home_confirm_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdleFocusContent(
    uiState: MainUiState,
    getAppIcon: (String) -> Drawable?,
    onSelectDuration: (Int) -> Unit,
    onOpenCustomDialog: () -> Unit,
    onNavigateToApps: () -> Unit,
    onStartClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        FocusTimerDial(
            displayText = BengaliFormat.formatRemainingTime(
                uiState.selectedDurationMinutes.toLong() * 60_000L
            ),
            subtitle = stringResource(R.string.home_ready_label),
            progress = 0f,
            isActive = false,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Duration Selector
        Text(
            text = stringResource(R.string.home_duration_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))

        val isCustom = uiState.selectedDurationMinutes !in PRESET_MINUTES
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PRESET_MINUTES.forEach { minutes ->
                val selected = uiState.selectedDurationMinutes == minutes
                DurationChip(
                    label = BengaliFormat.formatMinutesCompact(minutes),
                    selected = selected,
                    testTag = "preset_${minutes}_chip",
                    onClick = { onSelectDuration(minutes) },
                )
            }
            DurationChip(
                label = if (isCustom) {
                    "${stringResource(R.string.home_preset_custom)} (${BengaliFormat.formatMinutesCompact(uiState.selectedDurationMinutes)})"
                } else {
                    stringResource(R.string.home_preset_custom)
                },
                selected = isCustom,
                testTag = "preset_custom_chip",
                onClick = onOpenCustomDialog,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Selected Apps Summary Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onNavigateToApps)
                .testTag("home_selected_apps_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_selected_apps_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (uiState.blockedApps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_selected_apps_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            uiState.blockedApps.take(5).forEach { app ->
                                AppIconImage(
                                    drawable = getAppIcon(app.packageName),
                                    fallbackLabel = app.appLabel,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            if (uiState.blockedApps.size > 5) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "+${BengaliFormat.formatInt(uiState.blockedApps.size - 5)}",
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${BengaliFormat.formatInt(uiState.blockedApps.size)} টি",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Start Focus Button
        Button(
            onClick = onStartClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .testTag("start_focus_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.home_start_button),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.home_offline_pill),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ActiveFocusContent(
    uiState: MainUiState,
    getAppIcon: (String) -> Drawable?,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(50.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.cd_locked),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.home_active_badge),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        FocusTimerDial(
            displayText = BengaliFormat.formatRemainingTime(uiState.remainingMillis),
            subtitle = stringResource(R.string.home_remaining_label),
            progress = uiState.sessionProgress,
            isActive = true,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(
                R.string.home_ends_at,
                BengaliFormat.formatClockTime(uiState.session.endEpochMs),
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Locked quote card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = stringResource(R.string.cd_focus_shield),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.home_active_quote),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_active_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Locked apps list preview
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "${stringResource(R.string.home_selected_apps_title)} (${BengaliFormat.formatInt(uiState.blockedApps.size)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                uiState.blockedApps.forEachIndexed { index, app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIconImage(
                            drawable = getAppIcon(app.packageName),
                            fallbackLabel = app.appLabel,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = app.appLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.cd_locked),
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (index < uiState.blockedApps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun CustomDurationDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var minutesText by remember { mutableStateOf(initialMinutes.coerceIn(1, 480).toString()) }
    val parsedMinutes = minutesText.toIntOrNull()?.coerceIn(1, 480) ?: initialMinutes.coerceIn(1, 480)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_timer_title)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconButton(
                        onClick = {
                            val next = (parsedMinutes - 5).coerceAtLeast(1)
                            minutesText = next.toString()
                        },
                        modifier = Modifier.testTag("custom_timer_minus_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_minutes),
                        )
                    }
                    Text(
                        text = BengaliFormat.formatDurationMinutes(parsedMinutes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    IconButton(
                        onClick = {
                            val next = (parsedMinutes + 5).coerceAtMost(480)
                            minutesText = next.toString()
                        },
                        modifier = Modifier.testTag("custom_timer_plus_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_increase_minutes),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Slider(
                    value = parsedMinutes.toFloat(),
                    onValueChange = { minutesText = it.toInt().coerceIn(1, 480).toString() },
                    valueRange = 1f..180f,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { input ->
                        if (input.length <= 3 && input.all { it.isDigit() }) {
                            minutesText = input
                        }
                    },
                    label = { Text(stringResource(R.string.custom_timer_hint)) },
                    suffix = { Text(stringResource(R.string.custom_timer_unit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_timer_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parsedMinutes) },
                modifier = Modifier.testTag("custom_timer_save_button"),
            ) {
                Text(stringResource(R.string.custom_timer_save))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_confirm_cancel))
            }
        },
    )
}
