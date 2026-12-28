package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.theme.FocusLockTheme

enum class FocusTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    FOCUS("focus", R.string.nav_focus, Icons.Filled.Timer, Icons.Outlined.Timer),
    APPS("apps", R.string.nav_apps, Icons.Filled.Apps, Icons.Outlined.Apps),
    HISTORY("history", R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    PERMISSIONS("permissions", R.string.nav_permissions, Icons.Filled.Security, Icons.Outlined.Security),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FocusLockApplication

        setContent {
            FocusLockTheme {
                val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(app))
                FocusLockApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun FocusLockApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh real system permission states whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (uiState.showOnboarding) {
        PermissionsScreen(
            uiState = uiState,
            isOnboardingMode = true,
            onRefreshPermissions = viewModel::refreshPermissions,
            onToggleSettingsProtection = viewModel::setSettingsProtection,
            onContinueOnboarding = viewModel::completeOnboarding,
        )
        return
    }

    var currentTab by rememberSaveable { mutableStateOf(FocusTab.FOCUS) }

    if (currentTab != FocusTab.FOCUS) {
        BackHandler { currentTab = FocusTab.FOCUS }
    }

    val missingPerms = uiState.permissionStatus.requiredMissingCount

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        FocusTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        missingPerms = missingPerms,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                    TabContent(
                        currentTab = currentTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateToTab = { currentTab = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        FocusTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        missingPerms = missingPerms,
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                TabContent(
                    currentTab = currentTab,
                    uiState = uiState,
                    viewModel = viewModel,
                    onNavigateToTab = { currentTab = it },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: FocusTab,
    selected: Boolean,
    missingPerms: Int,
) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == FocusTab.PERMISSIONS && missingPerms > 0) {
        BadgedBox(badge = { Badge() }) {
            Icon(
                imageVector = iconVector,
                contentDescription = stringResource(tab.labelRes),
            )
        }
    } else {
        Icon(
            imageVector = iconVector,
            contentDescription = stringResource(tab.labelRes),
        )
    }
}

@Composable
private fun TabContent(
    currentTab: FocusTab,
    uiState: com.example.ui.MainUiState,
    viewModel: MainViewModel,
    onNavigateToTab: (FocusTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (currentTab) {
        FocusTab.FOCUS -> HomeScreen(
            uiState = uiState,
            getAppIcon = viewModel::getAppIcon,
            onSelectDuration = viewModel::setDurationMinutes,
            onStartSession = viewModel::startFocusSession,
            onNavigateToApps = { onNavigateToTab(FocusTab.APPS) },
            onNavigateToPermissions = { onNavigateToTab(FocusTab.PERMISSIONS) },
            modifier = modifier,
        )

        FocusTab.APPS -> AppsScreen(
            uiState = uiState,
            getAppIcon = viewModel::getAppIcon,
            onSearchChange = viewModel::updateSearchQuery,
            onFilterChange = viewModel::updateFilterMode,
            onToggleApp = viewModel::toggleApp,
            onClearAll = viewModel::clearAllBlockedApps,
            modifier = modifier,
        )

        FocusTab.HISTORY -> HistoryScreen(
            uiState = uiState,
            modifier = modifier,
        )

        FocusTab.PERMISSIONS -> PermissionsScreen(
            uiState = uiState,
            isOnboardingMode = false,
            onRefreshPermissions = viewModel::refreshPermissions,
            onToggleSettingsProtection = viewModel::setSettingsProtection,
            onContinueOnboarding = viewModel::completeOnboarding,
            modifier = modifier,
        )
    }
}
