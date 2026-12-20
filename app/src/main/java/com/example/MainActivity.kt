package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.model.NavigationStyle
import com.example.core.model.ProfileType
import com.example.presentation.navigation.AppDestination
import com.example.presentation.screens.ClickEngineScreen
import com.example.presentation.screens.HistoryScreen
import com.example.presentation.screens.HomeScreen
import com.example.presentation.screens.PermissionCenterScreen
import com.example.presentation.screens.ProfilesScreen
import com.example.presentation.screens.SettingsScreen
import com.example.presentation.screens.SwipeEngineScreen
import com.example.presentation.screens.phase2.AnalyticsScreen
import com.example.presentation.screens.phase2.BackupScreen
import com.example.presentation.screens.phase2.CustomBlocksScreen
import com.example.presentation.screens.phase2.SchedulerScreen
import com.example.presentation.screens.phase2.StudioHubScreen
import com.example.presentation.screens.phase2.TemplateGalleryScreen
import com.example.presentation.screens.phase2.VariablesScreen
import com.example.presentation.screens.phase2.VersionHistoryScreen
import com.example.presentation.screens.phase2.VisualStudioScreen
import com.example.ecosystem.shortcuts.CommandShortcutManager
import com.example.intelligence.ai.configureAppCheck
import com.example.presentation.screens.phase3.CapabilityMatrixScreen
import com.example.presentation.screens.phase3.DiagnosticsScreen
import com.example.presentation.screens.phase3.IntegrationsScreen
import com.example.presentation.screens.phase3.RootDashboardScreen
import com.example.presentation.screens.phase4.AdaptiveAndSuggestionsScreen
import com.example.presentation.screens.phase4.AiAssistantScreen
import com.example.presentation.screens.phase4.DependencyReportScreen
import com.example.presentation.screens.phase4.OcrAndVisionScreen
import com.example.presentation.screens.phase4.RecorderAndTimelineScreen
import com.example.presentation.screens.phase4.VersionCompareScreen
import com.example.presentation.screens.phase5.ActionQueueScreen
import com.example.presentation.screens.phase5.DebuggerAndReplayScreen
import com.example.presentation.screens.phase5.MonitoringHubScreen
import com.example.presentation.screens.phase5.MultiWorkflowScreen
import com.example.presentation.screens.phase5.RecoveryAndProfilerScreen
import com.example.presentation.screens.phase6.CompatibilityLabScreen
import com.example.presentation.screens.phase6.DashboardCustomizeScreen
import com.example.presentation.screens.phase6.MarketplaceScreen
import com.example.presentation.screens.phase6.PluginSdkScreen
import com.example.presentation.screens.phase6.PrivacyCenterScreen
import com.example.presentation.screens.phase6.ShortcutsPaletteScreen
import com.example.crossplace.DeepLinkHandoffHub
import com.example.crossplace.DeepLinkTarget
import com.example.presentation.screens.supermaster.CinematicStudioScreen
import com.example.presentation.screens.supermaster.ExpressionLabScreen
import com.example.presentation.screens.supermaster.LocalHelpScreen
import com.example.presentation.screens.supermaster.PromoVideoScreen
import com.example.presentation.screens.supermaster.RelayHubScreen
import com.example.presentation.screens.supermaster.StarPlasterScreen
import com.example.presentation.screens.supermaster.SuperMasterHubScreen
import com.example.presentation.screens.supermaster.TransitionsLabScreen
import com.example.presentation.viewmodel.EcosystemViewModel
import com.example.presentation.viewmodel.MainViewModel
import com.example.presentation.viewmodel.StudioViewModel
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.MotionSpecConfig
import com.example.ui.theme.AnamolAutoClickerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val shortcutRoute = intent
            ?.getStringExtra(CommandShortcutManager.EXTRA_TARGET_ROUTE)
            ?.takeIf { route -> AppDestination.entries.any { it.route == route } }
        val deepLinkRoute = intent?.dataString?.let { raw ->
            when (val target = DeepLinkHandoffHub.parse(raw)) {
                is DeepLinkTarget.OpenRoute -> AppDestination.entries.firstOrNull {
                    it.name.equals(target.routeName, ignoreCase = true)
                }?.route
                else -> null
            }
        }
        val initialShortcutRoute = shortcutRoute ?: deepLinkRoute
        setContent {
            val viewModel: MainViewModel = viewModel()
            val studioViewModel: StudioViewModel = viewModel()
            val ecoViewModel: EcosystemViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            CompositionLocalProvider(
                LocalMotionConfig provides MotionSpecConfig(
                    mode = settings.motionMode,
                    calmMode = settings.calmMode
                )
            ) {
                AnamolAutoClickerTheme(themeMode = settings.themeMode) {
                    AnamolRootApp(
                        viewModel = viewModel,
                        studioViewModel = studioViewModel,
                        ecoViewModel = ecoViewModel,
                        initialShortcutRoute = initialShortcutRoute
                    )
                }
            }
        }
    }
}

@Composable
fun AnamolRootApp(
    viewModel: MainViewModel,
    studioViewModel: StudioViewModel,
    ecoViewModel: EcosystemViewModel,
    initialShortcutRoute: String? = null
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.HOME.route

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val recentProfiles by viewModel.recentProfiles.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val clickConfig by viewModel.clickConfig.collectAsStateWithLifecycle()
    val swipeConfig by viewModel.swipeConfig.collectAsStateWithLifecycle()
    val isOverlayRunning by viewModel.isOverlayRunning.collectAsStateWithLifecycle()
    val uiNotice by viewModel.uiNotice.collectAsStateWithLifecycle()

    // Phase 2 & Phase 3 state
    val workflows by studioViewModel.workflows.collectAsStateWithLifecycle()
    val customBlocks by studioViewModel.customBlocks.collectAsStateWithLifecycle()
    val variables by studioViewModel.variables.collectAsStateWithLifecycle()
    val recentVersions by studioViewModel.recentVersions.collectAsStateWithLifecycle()
    val scheduledTasks by studioViewModel.scheduledTasks.collectAsStateWithLifecycle()
    val incompleteCheckpoint by studioViewModel.incompleteCheckpoint.collectAsStateWithLifecycle()
    val backupRecords by studioViewModel.backupRecords.collectAsStateWithLifecycle()
    val editorWorkflow by studioViewModel.editorWorkflow.collectAsStateWithLifecycle()
    val selectedNodeIds by studioViewModel.selectedNodeIds.collectAsStateWithLifecycle()
    val pendingFromPort by studioViewModel.pendingFromPort.collectAsStateWithLifecycle()
    val canUndo by studioViewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by studioViewModel.canRedo.collectAsStateWithLifecycle()
    val debugSnapshot by studioViewModel.debugSnapshot.collectAsStateWithLifecycle()
    val validationReport by studioViewModel.validationReport.collectAsStateWithLifecycle()
    val activeConflicts by studioViewModel.activeConflicts.collectAsStateWithLifecycle()
    val activeMode by studioViewModel.activeMode.collectAsStateWithLifecycle()
    val capabilityMatrix by studioViewModel.capabilityMatrix.collectAsStateWithLifecycle()
    val latestDiagnosticReport by studioViewModel.latestDiagnosticReport.collectAsStateWithLifecycle()
    val diagnosticHistory by studioViewModel.diagnosticHistory.collectAsStateWithLifecycle()
    val pendingRestore by studioViewModel.pendingRestore.collectAsStateWithLifecycle()
    val studioNotice by studioViewModel.notice.collectAsStateWithLifecycle()
    val shizukuSnapshot by studioViewModel.shizukuManager.snapshot.collectAsStateWithLifecycle()
    val shizukuLogs by studioViewModel.shizukuManager.logs.collectAsStateWithLifecycle()
    val rootSnapshot by studioViewModel.rootManager.snapshot.collectAsStateWithLifecycle()
    val rootLogs by studioViewModel.rootManager.logs.collectAsStateWithLifecycle()

    // Phase 4–6 ecosystem state
    val aiConsentGranted by ecoViewModel.aiConsentGranted.collectAsStateWithLifecycle()
    val aiState by ecoViewModel.aiState.collectAsStateWithLifecycle()
    val ocrOutcome by ecoViewModel.ocrOutcome.collectAsStateWithLifecycle()
    val visualOutcome by ecoViewModel.visualOutcome.collectAsStateWithLifecycle()
    val refImageLabel by ecoViewModel.selectedRefImageLabel.collectAsStateWithLifecycle()
    val recalibrationPreview by ecoViewModel.recalibrationPreview.collectAsStateWithLifecycle()
    val suggestions by ecoViewModel.suggestions.collectAsStateWithLifecycle()
    val recordingSession by ecoViewModel.recordingSession.collectAsStateWithLifecycle()
    val timelineEntries by ecoViewModel.timelineEntries.collectAsStateWithLifecycle()
    val timelineDurationMs by ecoViewModel.timelineDurationMs.collectAsStateWithLifecycle()
    val diffReport by ecoViewModel.diffReport.collectAsStateWithLifecycle()
    val dependencyReport by ecoViewModel.dependencyReport.collectAsStateWithLifecycle()
    val queueState by ecoViewModel.queueState.collectAsStateWithLifecycle()
    val battery by ecoViewModel.battery.collectAsStateWithLifecycle()
    val batteryThreshold by ecoViewModel.batteryThreshold.collectAsStateWithLifecycle()
    val batteryPolicy by ecoViewModel.batteryPolicy.collectAsStateWithLifecycle()
    val network by ecoViewModel.network.collectAsStateWithLifecycle()
    val healthItems by ecoViewModel.healthItems.collectAsStateWithLifecycle()
    val replays by ecoViewModel.replays.collectAsStateWithLifecycle()
    val recoveryHistory by ecoViewModel.recoveryHistory.collectAsStateWithLifecycle()
    val perfSnapshot by ecoViewModel.perfSnapshot.collectAsStateWithLifecycle()
    val lastErrorExplanation by ecoViewModel.lastErrorExplanation.collectAsStateWithLifecycle()
    val savedShortcuts by ecoViewModel.shortcuts.collectAsStateWithLifecycle()
    val importPreview by ecoViewModel.importPreview.collectAsStateWithLifecycle()
    val plugins by ecoViewModel.plugins.collectAsStateWithLifecycle()
    val pluginPreview by ecoViewModel.pluginPreview.collectAsStateWithLifecycle()
    val privacyOverview by ecoViewModel.privacyOverview.collectAsStateWithLifecycle()
    val privacyAuditLogs by ecoViewModel.privacyAuditLogs.collectAsStateWithLifecycle()
    val compatReport by ecoViewModel.compatReport.collectAsStateWithLifecycle()
    val ecoNotice by ecoViewModel.notice.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(initialShortcutRoute) {
        if (initialShortcutRoute != null && initialShortcutRoute != AppDestination.HOME.route) {
            navController.navigate(initialShortcutRoute) { launchSingleTop = true }
        }
    }

    // Refresh permissions, storage, diagnostics & mode statuses whenever user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                viewModel.refreshStorage()
                studioViewModel.refreshDiagnosticsAndMatrix()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiNotice) {
        uiNotice?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearNotice()
        }
    }

    LaunchedEffect(studioNotice) {
        studioNotice?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearNotice()
        }
    }

    LaunchedEffect(ecoNotice) {
        ecoNotice?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            ecoViewModel.clearNotice()
        }
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(AppDestination.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showLabels = settings.layout.navigationStyle == NavigationStyle.LABELS_AND_ICONS
    val isTopLevelRoute = AppDestination.topLevelDestinations.any { it.route == currentRoute }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && isTopLevelRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp
                    ) {
                        AppDestination.topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = if (showLabels) {
                                    {
                                        Text(
                                            text = dest.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                } else null,
                                alwaysShowLabel = showLabels,
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopLevelRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        AppDestination.topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = if (showLabels) {
                                    { Text(dest.shortLabel, maxLines = 1) }
                                } else null,
                                modifier = Modifier.testTag("rail_${dest.route}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppDestination.HOME.route
                    ) {
                        composable(AppDestination.HOME.route) {
                            HomeScreen(
                                telemetry = telemetry,
                                stats = stats,
                                permissions = permissions,
                                recentProfiles = recentProfiles,
                                recentHistory = recentHistory,
                                layoutConfig = settings.layout,
                                isOverlayRunning = isOverlayRunning,
                                onQuickStartClick = { viewModel.startClickAutomation("Quick Click") },
                                onPause = viewModel::pauseAutomation,
                                onResume = viewModel::resumeAutomation,
                                onStop = viewModel::stopAutomation,
                                onEmergencyStop = viewModel::emergencyStop,
                                onToggleOverlay = viewModel::toggleFloatingPanel,
                                onNavigateClicker = { navigateTopLevel(AppDestination.CLICKER.route) },
                                onNavigateSwipe = { navigateTopLevel(AppDestination.SWIPE.route) },
                                onNavigateProfiles = { navigateTopLevel(AppDestination.PROFILES.route) },
                                onNavigateHistory = { navigateTopLevel(AppDestination.HISTORY.route) },
                                onNavigatePermissions = {
                                    navController.navigate(AppDestination.PERMISSIONS.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateSettings = { navigateTopLevel(AppDestination.SETTINGS.route) },
                                onLoadProfile = { profile ->
                                    viewModel.loadProfile(profile)
                                    navigateTopLevel(
                                        if (profile.type == ProfileType.CLICK) AppDestination.CLICKER.route
                                        else AppDestination.SWIPE.route
                                    )
                                },
                                activeModeLabel = activeMode.label,
                                incompleteCheckpoint = incompleteCheckpoint,
                                onResumeCheckpoint = { cp ->
                                    studioViewModel.resumeFromCheckpoint(cp)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onDiscardCheckpoint = studioViewModel::discardCrashCheckpoint,
                                onNavigateStudio = {
                                    navController.navigate(AppDestination.STUDIO_HUB.route) { launchSingleTop = true }
                                },
                                onNavigateIntegrations = {
                                    navController.navigate(AppDestination.INTEGRATIONS.route) { launchSingleTop = true }
                                },
                                onNavigateDiagnostics = {
                                    studioViewModel.refreshDiagnosticsAndMatrix()
                                    navController.navigate(AppDestination.DIAGNOSTICS.route) { launchSingleTop = true }
                                },
                                onNavigateShortcuts = {
                                    navController.navigate(AppDestination.SHORTCUTS_PALETTE.route) { launchSingleTop = true }
                                },
                                onNavigateSuperMasterHub = {
                                    navController.navigate(AppDestination.SUPER_MASTER_HUB.route) { launchSingleTop = true }
                                },
                                onNavigatePromoVideo = {
                                    navController.navigate(AppDestination.PROMO_VIDEO.route) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(AppDestination.CLICKER.route) {
                            ClickEngineScreen(
                                config = clickConfig,
                                telemetry = telemetry,
                                safety = settings.safety,
                                permissions = permissions,
                                onUpdateConfig = viewModel::updateClickConfig,
                                onAddPoint = viewModel::addClickPoint,
                                onUpdatePoint = viewModel::updateClickPoint,
                                onRemovePoint = viewModel::removeClickPoint,
                                onMovePoint = viewModel::moveClickPoint,
                                onLaunchOverlayPicker = viewModel::launchPointPickerOverlay,
                                onSaveProfile = viewModel::saveCurrentClickAsProfile,
                                onStart = { viewModel.startClickAutomation("Click Session") },
                                onPause = viewModel::pauseAutomation,
                                onResume = viewModel::resumeAutomation,
                                onStop = viewModel::stopAutomation,
                                onEmergencyStop = viewModel::emergencyStop,
                                onNavigatePermissions = {
                                    navController.navigate(AppDestination.PERMISSIONS.route) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(AppDestination.SWIPE.route) {
                            SwipeEngineScreen(
                                config = swipeConfig,
                                telemetry = telemetry,
                                safety = settings.safety,
                                permissions = permissions,
                                onApplyDirectionPreset = viewModel::applySwipeDirectionPreset,
                                onUpdateConfig = viewModel::updateSwipeConfig,
                                onAddSegment = viewModel::addSwipeSegment,
                                onUpdateSegment = viewModel::updateSwipeSegment,
                                onRemoveSegment = viewModel::removeSwipeSegment,
                                onSaveProfile = viewModel::saveCurrentSwipeAsProfile,
                                onStart = { viewModel.startSwipeAutomation("Swipe Session") },
                                onPause = viewModel::pauseAutomation,
                                onResume = viewModel::resumeAutomation,
                                onStop = viewModel::stopAutomation,
                                onEmergencyStop = viewModel::emergencyStop,
                                onNavigatePermissions = {
                                    navController.navigate(AppDestination.PERMISSIONS.route) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(AppDestination.PROFILES.route) {
                            ProfilesScreen(
                                profiles = profiles,
                                onCreateProfile = viewModel::createEmptyProfile,
                                onEditProfile = viewModel::renameAndEditProfile,
                                onToggleFavorite = viewModel::toggleProfileFavorite,
                                onDuplicate = viewModel::duplicateProfile,
                                onDelete = viewModel::deleteProfile,
                                onLoadProfile = { profile ->
                                    viewModel.loadProfile(profile)
                                    navigateTopLevel(
                                        if (profile.type == ProfileType.CLICK) AppDestination.CLICKER.route
                                        else AppDestination.SWIPE.route
                                    )
                                }
                            )
                        }

                        composable(AppDestination.HISTORY.route) {
                            HistoryScreen(
                                records = history,
                                onDeleteRecord = viewModel::deleteHistoryRecord,
                                onClearAll = viewModel::clearHistory,
                                onOpenAnalytics = {
                                    navController.navigate(AppDestination.ANALYTICS.route) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(AppDestination.SETTINGS.route) {
                            SettingsScreen(
                                settings = settings,
                                permissions = permissions,
                                storageSummary = storageSummary,
                                isOverlayRunning = isOverlayRunning,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                onSetHapticFeedback = viewModel::setHapticFeedback,
                                onUpdateClickDefaults = viewModel::updateClickDefaults,
                                onUpdateSwipeDefaults = viewModel::updateSwipeDefaults,
                                onUpdateFloatingPanel = viewModel::updateFloatingPanelConfig,
                                onToggleOverlay = viewModel::toggleFloatingPanel,
                                onApplySafetyPreset = viewModel::applySafetyPreset,
                                onUpdateSafety = viewModel::updateSafetyLimits,
                                onApplyLayoutPreset = viewModel::applyLayoutPreset,
                                onUpdateLayout = viewModel::updateLayoutConfig,
                                onNavigatePermissions = {
                                    navController.navigate(AppDestination.PERMISSIONS.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onClearCache = viewModel::clearCache,
                                onClearHistory = viewModel::clearHistory,
                                onResetToDefaults = viewModel::resetSettingsToDefault,
                                onNavigateStudio = {
                                    navController.navigate(AppDestination.STUDIO_HUB.route) { launchSingleTop = true }
                                },
                                onNavigateBackup = {
                                    navController.navigate(AppDestination.BACKUP.route) { launchSingleTop = true }
                                },
                                onNavigateIntegrations = {
                                    navController.navigate(AppDestination.INTEGRATIONS.route) { launchSingleTop = true }
                                },
                                onNavigateDiagnostics = {
                                    studioViewModel.refreshDiagnosticsAndMatrix()
                                    navController.navigate(AppDestination.DIAGNOSTICS.route) { launchSingleTop = true }
                                },
                                onNavigatePrivacy = {
                                    ecoViewModel.refreshSystemMonitors(activeMode, isOverlayRunning)
                                    navController.navigate(AppDestination.PRIVACY_CENTER.route) { launchSingleTop = true }
                                },
                                onNavigateCompatibility = {
                                    ecoViewModel.runCompatibilityCheck(
                                        workflow = editorWorkflow,
                                        globalVars = variables,
                                        allWorkflows = workflows.associateBy { it.id },
                                        allCustomBlocks = customBlocks.associateBy { it.id },
                                        activeMode = activeMode
                                    )
                                    navController.navigate(AppDestination.COMPATIBILITY_LAB.route) { launchSingleTop = true }
                                },
                                onSetLanguage = viewModel::setLanguage,
                                onSetMotionMode = viewModel::setMotionMode,
                                onSetCalmMode = viewModel::setCalmMode,
                                onSignOutLocalAccount = viewModel::signOutLocalAccount,
                                onNavigatePromoVideo = {
                                    navController.navigate(AppDestination.PROMO_VIDEO.route) { launchSingleTop = true }
                                },
                                onNavigateLocalHelp = {
                                    navController.navigate(AppDestination.LOCAL_HELP.route) { launchSingleTop = true }
                                },
                                onNavigateStarPlaster = {
                                    navController.navigate(AppDestination.STAR_PLASTER.route) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(AppDestination.PERMISSIONS.route) {
                            PermissionCenterScreen(
                                permissions = permissions,
                                onRefresh = viewModel::refreshPermissions,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // ---- Phase 2 Studio Routes ----
                        composable(AppDestination.STUDIO_HUB.route) {
                            StudioHubScreen(
                                activeMode = activeMode,
                                workflows = workflows,
                                incompleteCheckpoint = incompleteCheckpoint,
                                onBack = { navController.popBackStack() },
                                onCreateWorkflow = {
                                    studioViewModel.createNewWorkflow()
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onOpenWorkflow = { wf ->
                                    studioViewModel.openWorkflowInEditor(wf)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onToggleFavorite = studioViewModel::toggleWorkflowFavorite,
                                onDuplicateWorkflow = studioViewModel::duplicateWorkflow,
                                onDeleteWorkflow = studioViewModel::deleteWorkflow,
                                onOpenTemplates = {
                                    navController.navigate(AppDestination.TEMPLATES.route) { launchSingleTop = true }
                                },
                                onOpenCustomBlocks = {
                                    navController.navigate(AppDestination.CUSTOM_BLOCKS.route) { launchSingleTop = true }
                                },
                                onOpenVariables = {
                                    navController.navigate(AppDestination.VARIABLES.route) { launchSingleTop = true }
                                },
                                onOpenScheduler = {
                                    navController.navigate(AppDestination.SCHEDULER.route) { launchSingleTop = true }
                                },
                                onOpenAnalytics = {
                                    navController.navigate(AppDestination.ANALYTICS.route) { launchSingleTop = true }
                                },
                                onOpenBackup = {
                                    navController.navigate(AppDestination.BACKUP.route) { launchSingleTop = true }
                                },
                                onOpenVersions = {
                                    navController.navigate(AppDestination.VERSIONS.route) { launchSingleTop = true }
                                },
                                onOpenIntegrations = {
                                    navController.navigate(AppDestination.INTEGRATIONS.route) { launchSingleTop = true }
                                },
                                onOpenMatrix = {
                                    studioViewModel.refreshDiagnosticsAndMatrix()
                                    navController.navigate(AppDestination.CAPABILITY_MATRIX.route) { launchSingleTop = true }
                                },
                                onOpenDiagnostics = {
                                    studioViewModel.refreshDiagnosticsAndMatrix()
                                    navController.navigate(AppDestination.DIAGNOSTICS.route) { launchSingleTop = true }
                                },
                                onResumeCheckpoint = { cp ->
                                    studioViewModel.resumeFromCheckpoint(cp)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onDiscardCheckpoint = studioViewModel::discardCrashCheckpoint,
                                onOpenAiAssistant = {
                                    navController.navigate(AppDestination.AI_ASSISTANT.route) { launchSingleTop = true }
                                },
                                onOpenOcrVision = {
                                    navController.navigate(AppDestination.OCR_VISION.route) { launchSingleTop = true }
                                },
                                onOpenAdaptiveSuggestions = {
                                    navController.navigate(AppDestination.ADAPTIVE_SUGGESTIONS.route) { launchSingleTop = true }
                                },
                                onOpenRecorderTimeline = {
                                    ecoViewModel.loadTimeline(editorWorkflow)
                                    navController.navigate(AppDestination.RECORDER_TIMELINE.route) { launchSingleTop = true }
                                },
                                onOpenVersionCompare = {
                                    navController.navigate(AppDestination.VERSION_COMPARE.route) { launchSingleTop = true }
                                },
                                onOpenDependencies = {
                                    ecoViewModel.runDependencyCheck(
                                        workflow = editorWorkflow,
                                        globalVars = variables,
                                        allWorkflows = workflows.associateBy { it.id },
                                        allCustomBlocks = customBlocks.associateBy { it.id },
                                        activeMode = activeMode
                                    )
                                    navController.navigate(AppDestination.DEPENDENCY_REPORT.route) { launchSingleTop = true }
                                },
                                onOpenMultiWorkflow = {
                                    navController.navigate(AppDestination.MULTI_WORKFLOW.route) { launchSingleTop = true }
                                },
                                onOpenActionQueue = {
                                    navController.navigate(AppDestination.ACTION_QUEUE.route) { launchSingleTop = true }
                                },
                                onOpenMonitoringHub = {
                                    ecoViewModel.refreshSystemMonitors(activeMode, isOverlayRunning)
                                    navController.navigate(AppDestination.MONITORING_HUB.route) { launchSingleTop = true }
                                },
                                onOpenDebuggerReplay = {
                                    navController.navigate(AppDestination.DEBUGGER_REPLAY.route) { launchSingleTop = true }
                                },
                                onOpenRecoveryProfiler = {
                                    ecoViewModel.refreshSystemMonitors(activeMode, isOverlayRunning)
                                    navController.navigate(AppDestination.RECOVERY_PROFILER.route) { launchSingleTop = true }
                                },
                                onOpenDashboardCustomize = {
                                    navController.navigate(AppDestination.DASHBOARD_CUSTOMIZE.route) { launchSingleTop = true }
                                },
                                onOpenShortcutsPalette = {
                                    navController.navigate(AppDestination.SHORTCUTS_PALETTE.route) { launchSingleTop = true }
                                },
                                onOpenMarketplace = {
                                    navController.navigate(AppDestination.MARKETPLACE.route) { launchSingleTop = true }
                                },
                                onOpenPlugins = {
                                    navController.navigate(AppDestination.PLUGINS.route) { launchSingleTop = true }
                                },
                                onOpenPrivacyCenter = {
                                    ecoViewModel.refreshSystemMonitors(activeMode, isOverlayRunning)
                                    navController.navigate(AppDestination.PRIVACY_CENTER.route) { launchSingleTop = true }
                                },
                                onOpenCompatibilityLab = {
                                    ecoViewModel.runCompatibilityCheck(
                                        workflow = editorWorkflow,
                                        globalVars = variables,
                                        allWorkflows = workflows.associateBy { it.id },
                                        allCustomBlocks = customBlocks.associateBy { it.id },
                                        activeMode = activeMode
                                    )
                                    navController.navigate(AppDestination.COMPATIBILITY_LAB.route) { launchSingleTop = true }
                                },
                                onOpenSuperMasterHub = {
                                    navController.navigate(AppDestination.SUPER_MASTER_HUB.route) { launchSingleTop = true }
                                },
                                onOpenExpressionLab = {
                                    navController.navigate(AppDestination.EXPRESSION_LAB.route) { launchSingleTop = true }
                                },
                                onOpenRelayHub = {
                                    navController.navigate(AppDestination.RELAY_HUB.route) { launchSingleTop = true }
                                },
                                onOpenCinematicStudio = {
                                    navController.navigate(AppDestination.CINEMATIC_STUDIO.route) { launchSingleTop = true }
                                },
                                onOpenTransitionsLab = {
                                    navController.navigate(AppDestination.TRANSITIONS_LAB.route) { launchSingleTop = true }
                                },
                                onOpenPromoVideo = {
                                    navController.navigate(AppDestination.PROMO_VIDEO.route) { launchSingleTop = true }
                                },
                                onOpenStarPlaster = {
                                    navController.navigate(AppDestination.STAR_PLASTER.route) { launchSingleTop = true }
                                },
                                onOpenLocalHelp = {
                                    navController.navigate(AppDestination.LOCAL_HELP.route) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(AppDestination.VISUAL_STUDIO.route) {
                            VisualStudioScreen(
                                workflow = editorWorkflow,
                                selectedNodeIds = selectedNodeIds,
                                pendingFromPort = pendingFromPort,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                customBlocks = customBlocks,
                                validationReport = validationReport,
                                debugSnapshot = debugSnapshot,
                                conflicts = activeConflicts,
                                onBack = { navController.popBackStack() },
                                onRenameWorkflow = { studioViewModel.renameEditorWorkflow(it) },
                                onUndo = studioViewModel::undo,
                                onRedo = studioViewModel::redo,
                                onAutoArrange = studioViewModel::autoArrangeNodes,
                                onValidate = studioViewModel::validateCurrentWorkflow,
                                onSave = { studioViewModel.saveCurrentWorkflow() },
                                onSaveSnapshot = studioViewModel::saveManualSnapshot,
                                onAddBlock = studioViewModel::addBlockToEditor,
                                onAddCustomBlock = studioViewModel::addCustomBlockToEditor,
                                onMoveNode = studioViewModel::moveNode,
                                onSelectNode = studioViewModel::toggleSelectNode,
                                onClearSelection = studioViewModel::clearSelection,
                                onPortClick = studioViewModel::startOrFinishConnection,
                                onDeleteConnection = studioViewModel::deleteConnection,
                                onUpdateNodeParams = studioViewModel::updateNodeParams,
                                onToggleBreakpoint = studioViewModel::toggleNodeBreakpoint,
                                onDuplicateSelected = studioViewModel::duplicateSelectedNodes,
                                onDeleteSelected = studioViewModel::deleteSelectedNodes,
                                onGroupSelected = { studioViewModel.groupSelectedNodes() },
                                onRunSimulation = { studioViewModel.runWorkflow(isSimulation = true, stepMode = false) },
                                onRunDebugStep = { studioViewModel.runWorkflow(isSimulation = true, stepMode = true) },
                                onRunReal = { studioViewModel.runWorkflow(isSimulation = false, stepMode = false) },
                                onStepNext = studioViewModel::stepDebuggerNext,
                                onStopRun = studioViewModel::stopWorkflow,
                                onClearConflicts = studioViewModel::clearConflicts,
                                onUpdateSafety = studioViewModel::updateEditorSafety
                            )
                        }

                        composable(AppDestination.CUSTOM_BLOCKS.route) {
                            CustomBlocksScreen(
                                blocks = customBlocks,
                                workflows = workflows,
                                onBack = { navController.popBackStack() },
                                onSaveBlock = studioViewModel::saveCustomBlock,
                                onToggleFavorite = studioViewModel::toggleCustomBlockFavorite,
                                onDuplicate = studioViewModel::duplicateCustomBlock,
                                onDelete = studioViewModel::deleteCustomBlock
                            )
                        }

                        composable(AppDestination.TEMPLATES.route) {
                            TemplateGalleryScreen(
                                personalTemplates = workflows,
                                onBack = { navController.popBackStack() },
                                onUseTemplate = { tpl ->
                                    studioViewModel.useTemplate(tpl)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(AppDestination.VARIABLES.route) {
                            VariablesScreen(
                                variables = variables,
                                onBack = { navController.popBackStack() },
                                onSave = studioViewModel::saveVariable,
                                onDelete = studioViewModel::deleteVariable
                            )
                        }

                        composable(AppDestination.SCHEDULER.route) {
                            SchedulerScreen(
                                tasks = scheduledTasks,
                                workflows = workflows,
                                onBack = { navController.popBackStack() },
                                onSaveTask = studioViewModel::saveScheduledTask,
                                onToggleEnabled = studioViewModel::toggleScheduledTask,
                                onDeleteTask = studioViewModel::deleteScheduledTask
                            )
                        }

                        composable(AppDestination.ANALYTICS.route) {
                            AnalyticsScreen(
                                records = history,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.BACKUP.route) {
                            BackupScreen(
                                records = backupRecords,
                                pendingRestore = pendingRestore,
                                suggestedFileName = studioViewModel.suggestedBackupFileName(),
                                onBack = { navController.popBackStack() },
                                onExportToUri = studioViewModel::exportBackupToUri,
                                onCreateAutoLocalBackup = studioViewModel::createAutoLocalBackup,
                                onPickRestoreUri = studioViewModel::previewRestoreFromUri,
                                onConfirmRestore = studioViewModel::confirmRestorePendingBackup,
                                onCancelRestore = studioViewModel::cancelPendingRestore
                            )
                        }

                        composable(AppDestination.VERSIONS.route) {
                            VersionHistoryScreen(
                                versions = recentVersions,
                                onBack = { navController.popBackStack() },
                                onRestore = { snap ->
                                    studioViewModel.restoreVersion(snap)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onRename = studioViewModel::renameVersion,
                                onDelete = studioViewModel::deleteVersion
                            )
                        }

                        // ---- Phase 3 Integration & Diagnostics Routes ----
                        composable(AppDestination.INTEGRATIONS.route) {
                            IntegrationsScreen(
                                activeMode = activeMode,
                                shizukuSnapshot = shizukuSnapshot,
                                shizukuLogs = shizukuLogs,
                                rootSnapshot = rootSnapshot,
                                onBack = { navController.popBackStack() },
                                onSelectMode = studioViewModel::selectMode,
                                onRefreshShizuku = studioViewModel::refreshDiagnosticsAndMatrix,
                                onRequestShizukuAuth = studioViewModel::requestShizukuAuth,
                                onOpenShizukuApp = studioViewModel::openShizukuApp,
                                onOpenRootDashboard = {
                                    navController.navigate(AppDestination.ROOT_DASHBOARD.route) { launchSingleTop = true }
                                },
                                onOpenCapabilityMatrix = {
                                    studioViewModel.refreshDiagnosticsAndMatrix()
                                    navController.navigate(AppDestination.CAPABILITY_MATRIX.route) { launchSingleTop = true }
                                },
                                onOpenDiagnostics = {
                                    studioViewModel.refreshDiagnosticsAndMatrix()
                                    navController.navigate(AppDestination.DIAGNOSTICS.route) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(AppDestination.ROOT_DASHBOARD.route) {
                            RootDashboardScreen(
                                snapshot = rootSnapshot,
                                logs = rootLogs,
                                onBack = { navController.popBackStack() },
                                onRefresh = studioViewModel::refreshDiagnosticsAndMatrix,
                                onToggleRootEnabled = studioViewModel::toggleRootMode,
                                onRequestAuth = studioViewModel::requestRootAuth,
                                onRevokeAuth = studioViewModel::revokeRootAuth
                            )
                        }

                        composable(AppDestination.CAPABILITY_MATRIX.route) {
                            CapabilityMatrixScreen(
                                activeMode = activeMode,
                                rows = capabilityMatrix,
                                onBack = { navController.popBackStack() },
                                onRefresh = studioViewModel::refreshDiagnosticsAndMatrix
                            )
                        }

                        composable(AppDestination.DIAGNOSTICS.route) {
                            DiagnosticsScreen(
                                report = latestDiagnosticReport,
                                historyCount = diagnosticHistory.size,
                                onBack = { navController.popBackStack() },
                                onRunDiagnostics = studioViewModel::refreshDiagnosticsAndMatrix,
                                onClearHistory = studioViewModel::clearDiagnosticHistory,
                                onOpenIntegrations = {
                                    navController.navigate(AppDestination.INTEGRATIONS.route) { launchSingleTop = true }
                                },
                                onOpenRootDashboard = {
                                    navController.navigate(AppDestination.ROOT_DASHBOARD.route) { launchSingleTop = true }
                                },
                                onReportCopied = {
                                    // Copy succeeded via clipboard
                                }
                            )
                        }

                        // ---- Phase 4: Smart Intelligence & Advanced Workflow Routes ----
                        composable(AppDestination.AI_ASSISTANT.route) {
                            AiAssistantScreen(
                                consentGranted = aiConsentGranted,
                                aiState = aiState,
                                onSetConsent = ecoViewModel::setAiConsent,
                                onGenerate = ecoViewModel::generateAiDraft,
                                onSaveDraftToEditor = { wf ->
                                    studioViewModel.openWorkflowInEditor(wf)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onReset = ecoViewModel::resetAiState,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.OCR_VISION.route) {
                            OcrAndVisionScreen(
                                ocrOutcome = ocrOutcome,
                                visualOutcome = visualOutcome,
                                refImageLabel = refImageLabel,
                                onRunOcr = ecoViewModel::runOcrTest,
                                onPickImageUri = ecoViewModel::loadReferenceImageFromUri,
                                onRunVisualTest = ecoViewModel::runVisualMatchSelfTest,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.ADAPTIVE_SUGGESTIONS.route) {
                            AdaptiveAndSuggestionsScreen(
                                workflow = editorWorkflow,
                                preview = recalibrationPreview,
                                suggestions = suggestions,
                                onPreviewRecalibration = { w, h ->
                                    ecoViewModel.runAdaptivePreview(editorWorkflow, w, h)
                                },
                                onApplyRecalibration = { updated ->
                                    studioViewModel.openWorkflowInEditor(updated)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onSaveCalibration = ecoViewModel::saveCurrentCalibration,
                                onAnalyzeSuggestions = {
                                    ecoViewModel.analyzeSuggestions(
                                        workflow = editorWorkflow,
                                        allWorkflows = workflows.associateBy { it.id },
                                        allCustomBlocks = customBlocks.associateBy { it.id }
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.RECORDER_TIMELINE.route) {
                            RecorderAndTimelineScreen(
                                recording = recordingSession,
                                timelineEntries = timelineEntries,
                                totalDurationMs = timelineDurationMs,
                                onStartRecording = ecoViewModel::startRecording,
                                onStopRecording = ecoViewModel::stopRecording,
                                onRecordTap = { x, y -> ecoViewModel.recordTapSample(x, y) },
                                onRecordSwipe = { sx, sy, ex, ey -> ecoViewModel.recordSwipeSample(sx, sy, ex, ey) },
                                onDeleteRecorded = ecoViewModel::deleteRecordedAction,
                                onSaveRecordingAsWorkflow = {
                                    ecoViewModel.saveRecordingAsWorkflow { saved ->
                                        studioViewModel.openWorkflowInEditor(saved)
                                    }
                                },
                                onSaveRecordingAsComponent = ecoViewModel::saveRecordingAsCustomBlock,
                                onTimelineMove = ecoViewModel::timelineMove,
                                onTimelineDuplicate = ecoViewModel::timelineDuplicate,
                                onTimelineDelete = ecoViewModel::timelineDelete,
                                onTimelineUndo = ecoViewModel::timelineUndo,
                                onTimelineRedo = ecoViewModel::timelineRedo,
                                onSyncTimelineToEditor = {
                                    studioViewModel.openWorkflowInEditor(ecoViewModel.timelineWorkflow())
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.VERSION_COMPARE.route) {
                            VersionCompareScreen(
                                versions = recentVersions,
                                diffReport = diffReport,
                                onCompare = ecoViewModel::compareVersions,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.DEPENDENCY_REPORT.route) {
                            DependencyReportScreen(
                                workflow = editorWorkflow,
                                report = dependencyReport,
                                onRunCheck = {
                                    ecoViewModel.runDependencyCheck(
                                        workflow = editorWorkflow,
                                        globalVars = variables,
                                        allWorkflows = workflows.associateBy { it.id },
                                        allCustomBlocks = customBlocks.associateBy { it.id },
                                        activeMode = activeMode
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // ---- Phase 5: Advanced Control & Monitoring Routes ----
                        composable(AppDestination.MULTI_WORKFLOW.route) {
                            MultiWorkflowScreen(
                                workflows = workflows,
                                onOpenWorkflow = { wf ->
                                    studioViewModel.openWorkflowInEditor(wf)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onEnqueueWorkflow = ecoViewModel::enqueueWorkflow,
                                onOpenQueue = {
                                    navController.navigate(AppDestination.ACTION_QUEUE.route) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.ACTION_QUEUE.route) {
                            ActionQueueScreen(
                                queueState = queueState,
                                onReorder = ecoViewModel::queueReorder,
                                onPause = ecoViewModel::queuePause,
                                onResume = ecoViewModel::queueResume,
                                onCancel = ecoViewModel::queueCancel,
                                onEmergencyStop = ecoViewModel::queueEmergencyStop,
                                onClearFinished = ecoViewModel::queueClearFinished,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.MONITORING_HUB.route) {
                            MonitoringHubScreen(
                                battery = battery,
                                batteryThreshold = batteryThreshold,
                                batteryPolicy = batteryPolicy,
                                network = network,
                                healthItems = healthItems,
                                onThresholdChange = ecoViewModel::setBatteryThreshold,
                                onPolicyChange = ecoViewModel::setBatteryPolicy,
                                onRefresh = { ecoViewModel.refreshSystemMonitors(activeMode, isOverlayRunning) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.DEBUGGER_REPLAY.route) {
                            DebuggerAndReplayScreen(
                                debugSnapshot = debugSnapshot,
                                replays = replays,
                                onStepNext = studioViewModel::stepDebuggerNext,
                                onStop = studioViewModel::stopWorkflow,
                                onClearReplays = ecoViewModel::deleteAllReplays,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.RECOVERY_PROFILER.route) {
                            RecoveryAndProfilerScreen(
                                perf = perfSnapshot,
                                recoveryHistory = recoveryHistory,
                                lastError = lastErrorExplanation,
                                onRefresh = { ecoViewModel.refreshSystemMonitors(activeMode, isOverlayRunning) },
                                onExplainSampleError = { ecoViewModel.explainError(it, "Diagnostics") },
                                onClearRecoveryHistory = ecoViewModel::deleteAllRecoveryHistory,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // ---- Phase 6: Ecosystem, Privacy & Compatibility Routes ----
                        composable(AppDestination.DASHBOARD_CUSTOMIZE.route) {
                            DashboardCustomizeScreen(
                                layoutConfig = settings.layout,
                                onUpdateLayout = viewModel::updateLayoutConfig,
                                onApplyPreset = viewModel::applyLayoutPreset,
                                onResetDefault = {
                                    viewModel.updateLayoutConfig(com.example.core.model.DashboardLayoutConfig())
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.SHORTCUTS_PALETTE.route) {
                            ShortcutsPaletteScreen(
                                savedShortcuts = savedShortcuts,
                                onNavigateRoute = { route ->
                                    if (AppDestination.topLevelDestinations.any { it.route == route }) {
                                        navigateTopLevel(route)
                                    } else {
                                        navController.navigate(route) { launchSingleTop = true }
                                    }
                                },
                                onAddShortcut = { cmd -> ecoViewModel.addShortcut(cmd.title, cmd) },
                                onRecordShortcutUse = ecoViewModel::recordShortcutUse,
                                onToggleFavorite = ecoViewModel::toggleShortcutFavorite,
                                onDeleteShortcut = ecoViewModel::deleteShortcut,
                                onPinHome = ecoViewModel::pinShortcutToHome,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.MARKETPLACE.route) {
                            MarketplaceScreen(
                                templates = ecoViewModel.marketplaceTemplates,
                                importPreview = importPreview,
                                onPreviewImportJson = ecoViewModel::previewImportTemplate,
                                onConfirmImport = { wf ->
                                    ecoViewModel.saveValidatedImport(wf) { saved ->
                                        studioViewModel.openWorkflowInEditor(saved)
                                    }
                                },
                                onClearImportPreview = ecoViewModel::clearImportPreview,
                                onUseTemplate = { wf ->
                                    studioViewModel.useTemplate(wf)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onTemplateExported = ecoViewModel::logTemplateExport,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.PLUGINS.route) {
                            PluginSdkScreen(
                                plugins = plugins,
                                preview = pluginPreview,
                                onValidateManifest = ecoViewModel::validatePluginManifest,
                                onInstallPlugin = ecoViewModel::installValidatedPlugin,
                                onToggleEnabled = ecoViewModel::setPluginEnabled,
                                onRemovePlugin = ecoViewModel::removePlugin,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.PRIVACY_CENTER.route) {
                            PrivacyCenterScreen(
                                overview = privacyOverview,
                                auditLogs = privacyAuditLogs,
                                workflows = workflows,
                                backupCount = backupRecords.size,
                                onRefresh = { ecoViewModel.refreshSystemMonitors(activeMode, isOverlayRunning) },
                                onClearHistory = ecoViewModel::clearAllHistory,
                                onDeleteRecordings = ecoViewModel::deleteAllRecordings,
                                onDeleteWorkflow = studioViewModel::deleteWorkflow,
                                onOpenBackups = {
                                    navController.navigate(AppDestination.BACKUP.route) { launchSingleTop = true }
                                },
                                onClearAuditLogs = ecoViewModel::clearAuditLogs,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.COMPATIBILITY_LAB.route) {
                            CompatibilityLabScreen(
                                report = compatReport,
                                onRunCheck = {
                                    ecoViewModel.runCompatibilityCheck(
                                        workflow = editorWorkflow,
                                        globalVars = variables,
                                        allWorkflows = workflows.associateBy { it.id },
                                        allCustomBlocks = customBlocks.associateBy { it.id },
                                        activeMode = activeMode
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // ---- Super Master Platform Routes (Phases 7–10) ----
                        composable(AppDestination.SUPER_MASTER_HUB.route) {
                            SuperMasterHubScreen(
                                settings = settings,
                                onOpenExpressionLab = {
                                    navController.navigate(AppDestination.EXPRESSION_LAB.route) { launchSingleTop = true }
                                },
                                onOpenRelayHub = {
                                    navController.navigate(AppDestination.RELAY_HUB.route) { launchSingleTop = true }
                                },
                                onOpenCinematicStudio = {
                                    navController.navigate(AppDestination.CINEMATIC_STUDIO.route) { launchSingleTop = true }
                                },
                                onOpenTransitionsLab = {
                                    navController.navigate(AppDestination.TRANSITIONS_LAB.route) { launchSingleTop = true }
                                },
                                onOpenPromoVideo = {
                                    navController.navigate(AppDestination.PROMO_VIDEO.route) { launchSingleTop = true }
                                },
                                onOpenStarPlaster = {
                                    navController.navigate(AppDestination.STAR_PLASTER.route) { launchSingleTop = true }
                                },
                                onOpenLocalHelp = {
                                    navController.navigate(AppDestination.LOCAL_HELP.route) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.EXPRESSION_LAB.route) {
                            ExpressionLabScreen(onBack = { navController.popBackStack() })
                        }

                        composable(AppDestination.RELAY_HUB.route) {
                            RelayHubScreen(onBack = { navController.popBackStack() })
                        }

                        composable(AppDestination.STAR_PLASTER.route) {
                            StarPlasterScreen(
                                settings = settings,
                                onEnableLocalAccount = viewModel::enableLocalAccount,
                                onEmergencyStop = viewModel::emergencyStop,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.PROMO_VIDEO.route) {
                            PromoVideoScreen(
                                settings = settings,
                                onMarkSeen = viewModel::markPromoSeen,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.CINEMATIC_STUDIO.route) {
                            CinematicStudioScreen(
                                settings = settings,
                                workflowCount = workflows.size,
                                profileCount = profiles.size,
                                onSelectScenePack = viewModel::setActiveScenePack,
                                onUnlockStarEasterEgg = viewModel::unlockStarEasterEgg,
                                onSaveConstellationWorkflow = { wf ->
                                    studioViewModel.useTemplate(wf)
                                    navController.navigate(AppDestination.VISUAL_STUDIO.route) { launchSingleTop = true }
                                },
                                onOpenStarPlaster = {
                                    navController.navigate(AppDestination.STAR_PLASTER.route) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.TRANSITIONS_LAB.route) {
                            TransitionsLabScreen(
                                settings = settings,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppDestination.LOCAL_HELP.route) {
                            LocalHelpScreen(
                                initialLanguage = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
