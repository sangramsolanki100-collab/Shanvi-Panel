package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.CyberGridBackground
import com.example.ui.screens.PanelScreen
import com.example.ui.screens.PracticePadScreen
import com.example.ui.screens.SetupScreen

const val ROUTE_PANEL = "panel"
const val ROUTE_PRACTICE = "practice"
const val ROUTE_SETUP = "setup"

private enum class TopDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    PANEL(ROUTE_PANEL, R.string.nav_panel, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    PRACTICE(ROUTE_PRACTICE, R.string.nav_practice, Icons.Filled.TouchApp, Icons.Outlined.TouchApp),
    SETUP(ROUTE_SETUP, R.string.nav_setup, Icons.Filled.Tune, Icons.Outlined.Tune),
}

@Composable
fun ShanviPanelApp(
    viewModel: PanelViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_PANEL
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PanelEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(event.messageRes),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CyberGridBackground(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val cyan = MaterialTheme.colorScheme.primary
            val navBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            val outline = MaterialTheme.colorScheme.outline

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail(
                        containerColor = navBg,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(84.dp),
                    ) {
                        Spacer(modifier = Modifier.statusBarsPadding().height(16.dp))
                        TopDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = cyan,
                                    selectedTextColor = cyan,
                                    indicatorColor = cyan.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.route}"),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                    VerticalDivider(color = outline.copy(alpha = 0.6f))
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                actionColor = cyan,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWide) {
                            androidx.compose.foundation.layout.Column {
                                HorizontalDivider(color = outline.copy(alpha = 0.7f), thickness = 1.dp)
                                NavigationBar(
                                    containerColor = navBg,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars,
                                ) {
                                    TopDestination.entries.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTo(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(dest.labelRes),
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = cyan,
                                                selectedTextColor = cyan,
                                                indicatorColor = cyan.copy(alpha = 0.16f),
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            modifier = Modifier.testTag("nav_bar_${dest.route}"),
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_PANEL,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(ROUTE_PANEL) {
                            PanelScreen(
                                uiState = uiState,
                                isWideLayout = isWide,
                                contentPadding = innerPadding,
                                onToggleAutoAim = viewModel::setAutoAimTrainingEnabled,
                                onToggleHaptics = viewModel::setHapticFeedbackEnabled,
                                onToggleGhostGuide = viewModel::setShowGhostGuide,
                                onSelectTipCategory = viewModel::selectTipCategory,
                                onOpenExercise = viewModel::openExercise,
                                onCloseExercise = viewModel::closeExercise,
                                onToggleDrillTimer = viewModel::toggleDrillTimer,
                                onResetDrillTimer = viewModel::resetDrillTimer,
                                onToggleExerciseComplete = viewModel::toggleExerciseCompleted,
                                onNavigateToPractice = { mode ->
                                    if (mode != null) {
                                        viewModel.selectPracticeMode(mode)
                                    }
                                    navigateTo(ROUTE_PRACTICE)
                                },
                            )
                        }
                        composable(ROUTE_PRACTICE) {
                            PracticePadScreen(
                                uiState = uiState,
                                contentPadding = innerPadding,
                                onSelectMode = viewModel::selectPracticeMode,
                                onRecordShot = viewModel::recordPracticeShot,
                                onToggleGhostGuide = viewModel::setShowGhostGuide,
                                onResetSession = viewModel::resetPracticeSession,
                            )
                        }
                        composable(ROUTE_SETUP) {
                            SetupScreen(
                                uiState = uiState,
                                contentPadding = innerPadding,
                                onApplyPreset = viewModel::applyPreset,
                                onResetPreset = viewModel::resetCurrentPreset,
                                onUpdateSensitivity = viewModel::updateSensitivity,
                                onSetFireButtonSize = viewModel::setFireButtonSize,
                                onSetCrosshairStyle = viewModel::setCrosshairStyle,
                                onSetCrosshairColor = viewModel::setCrosshairColor,
                                onToggleAutoAim = viewModel::setAutoAimTrainingEnabled,
                                onToggleHaptics = viewModel::setHapticFeedbackEnabled,
                                onToggleGhostGuide = viewModel::setShowGhostGuide,
                                onSetupCopied = viewModel::notifySetupCopied,
                            )
                        }
                    }
                }
            }
        }
    }
}
