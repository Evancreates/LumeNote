package com.lumenote.app.ui

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.lumenote.app.R
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.data.preferences.ReminderSound
import com.lumenote.app.reminder.OemStartupManager
import com.lumenote.app.reminder.ReminderPermissionPreferences
import com.lumenote.app.reminder.ReminderPermissionStep
import com.lumenote.app.reminder.reminderChannelId
import com.lumenote.app.reminder.reminderPermissionSteps
import com.lumenote.app.update.AppUpdateInfo
import com.lumenote.app.ui.components.IconCircle
import com.lumenote.app.ui.components.LumeGlassDialog
import com.lumenote.app.ui.components.ProvideLumeGlass
import com.lumenote.app.ui.components.lumeGlassPanel
import com.lumenote.app.ui.screens.MyScreen
import com.lumenote.app.ui.screens.RecordsScreen
import com.lumenote.app.ui.screens.ReminderDetailScreen
import com.lumenote.app.ui.screens.ReminderEditorScreen
import com.lumenote.app.ui.screens.ScheduleScreen
import com.lumenote.app.ui.screens.SettingsScreen
import com.lumenote.app.ui.screens.TodayScreen
import com.lumenote.app.ui.util.formatScheduleDay
import com.lumenote.app.ui.util.formatTime
import com.lumenote.app.ui.theme.LumeBlue
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private object Routes {
    const val TODAY = "today"
    const val SCHEDULE = "schedule"
    const val MY = "my"
    const val RECORDS = "records"
    const val SETTINGS = "settings"
    const val EDITOR = "editor"
    const val DETAIL = "reminder/{reminderId}/{archived}"

    fun detail(reminderId: String, archived: Boolean = false) = "reminder/$reminderId/$archived"
}

private enum class PermissionGuideMode {
    INITIAL_INSTALL,
    REMINDER_REPAIR,
}

private data class TopLevelDestination(
    val route: String,
    val label: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.TODAY, R.string.tab_today, Icons.Filled.Today, Icons.Outlined.Today),
    TopLevelDestination(
        Routes.SCHEDULE,
        R.string.tab_schedule,
        Icons.Filled.CalendarMonth,
        Icons.Outlined.CalendarMonth,
    ),
    TopLevelDestination(Routes.MY, R.string.tab_my, Icons.Filled.Person, Icons.Outlined.Person),
)

private val WeChatTabGray = Color(0xFF7D7E80)

@Composable
fun LumeNoteApp(
    viewModelFactory: androidx.lifecycle.ViewModelProvider.Factory,
    requestedReminderId: String?,
    onReminderRequestHandled: () -> Unit,
    requestedUpdate: Boolean,
    onUpdateRequestHandled: () -> Unit,
) {
    val viewModel: LumeNoteViewModel = viewModel(factory = viewModelFactory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val updatePrompt by viewModel.updatePrompt.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    var insertionReminder by remember { mutableStateOf<Reminder?>(null) }
    var hiddenUntilInsertedReminderId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val oemStartupManager = remember(context.applicationContext) {
        OemStartupManager(context.applicationContext)
    }
    val permissionPreferences = remember(context.applicationContext) {
        ReminderPermissionPreferences(context.applicationContext)
    }
    var notificationPermissionGranted by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var fullScreenRemindersAvailable by remember {
        mutableStateOf(canUseFullScreenReminders(context))
    }
    var configuredNotificationChannelAvailable by remember {
        mutableStateOf(isConfiguredReminderChannelAvailable(context, state.settings.sound, state.settings.vibrationEnabled))
    }
    var notificationPermissionWasRequested by remember {
        mutableStateOf(permissionPreferences.notificationPermissionRequested)
    }
    var backgroundProtectionConfirmed by remember {
        mutableStateOf(permissionPreferences.backgroundProtectionConfirmed)
    }
    var permissionGuideModeName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPermissionStepNames by rememberSaveable {
        mutableStateOf(emptyList<String>())
    }
    var backgroundPermissionWarningVisible by rememberSaveable { mutableStateOf(false) }
    var initialPermissionGuideEvaluated by rememberSaveable { mutableStateOf(false) }
    var reminderPermissionRepairRequested by rememberSaveable { mutableStateOf(false) }
    var openUpdatePage by rememberSaveable { mutableStateOf(false) }
    val permissionGuideMode = permissionGuideModeName?.let { storedName ->
        PermissionGuideMode.entries.firstOrNull { it.name == storedName }
    }
    val currentPermissionStep = pendingPermissionStepNames.firstOrNull()?.let { storedName ->
        ReminderPermissionStep.entries.firstOrNull { it.name == storedName }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationPermissionGranted = hasNotificationPermission(context)
        viewModel.setNotificationsEnabled(granted)
    }
    val systemSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        notificationPermissionGranted = hasNotificationPermission(context)
        if (notificationPermissionGranted) {
            viewModel.setNotificationsEnabled(true)
        }
        configuredNotificationChannelAvailable = isConfiguredReminderChannelAvailable(
            context,
            state.settings.sound,
            state.settings.vibrationEnabled,
        )
        viewModel.refreshSystemCapabilities()
        fullScreenRemindersAvailable = canUseFullScreenReminders(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationPermissionGranted = hasNotificationPermission(context)
                configuredNotificationChannelAvailable = isConfiguredReminderChannelAvailable(
                    context,
                    state.settings.sound,
                    state.settings.vibrationEnabled,
                )
                fullScreenRemindersAvailable = canUseFullScreenReminders(context)
                viewModel.refreshSystemCapabilities()
                viewModel.checkForUpdateIfStale()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val savedMessage = stringResource(R.string.snackbar_saved)
    LaunchedEffect(
        viewModel,
        savedMessage,
    ) {
        viewModel.events.collect { event ->
            when (event) {
                is LumeNoteEvent.ReminderSaved -> {
                    if (navController.currentDestination?.route == Routes.EDITOR) {
                        if (event.createdNew) {
                            navController.popBackStack(Routes.TODAY, inclusive = false)
                        } else {
                            navController.popBackStack()
                        }
                    }
                    if (event.createdNew) {
                        hiddenUntilInsertedReminderId = event.reminder.id
                        insertionReminder = event.reminder
                        reminderPermissionRepairRequested = true
                    } else {
                        snackbarHostState.showSnackbar(savedMessage)
                    }
                }
            }
        }
    }

    LaunchedEffect(requestedReminderId, state.isLoading, state.reminders) {
        val reminderId = requestedReminderId ?: return@LaunchedEffect
        if (!state.isLoading) {
            if (state.reminders.any { it.id == reminderId }) {
                navController.navigate(Routes.detail(reminderId)) { launchSingleTop = true }
            }
            onReminderRequestHandled()
        }
    }

    LaunchedEffect(requestedUpdate, state.isLoading) {
        if (requestedUpdate && !state.isLoading) {
            openUpdatePage = true
            navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
            viewModel.checkForUpdate()
            onUpdateRequestHandled()
        }
    }

    // Check on initial composition as a fallback for lifecycle edge cases. The
    // resumed-app observer above repeats this check with a short network throttle.
    LaunchedEffect(Unit) {
        viewModel.checkForUpdateIfStale()
    }

    val currentlyNeededPermissionSteps = reminderPermissionSteps(
        notificationsAvailable = state.settings.notificationsEnabled && notificationPermissionGranted,
        notificationChannelAvailable = configuredNotificationChannelAvailable,
        exactAlarmsAvailable = state.exactAlarmsAvailable,
        fullScreenAvailable = fullScreenRemindersAvailable,
        manualBackgroundSetupRequired = oemStartupManager.needsManualStartupSetup(),
        backgroundSetupConfirmed = backgroundProtectionConfirmed,
    )

    LaunchedEffect(state.isLoading, initialPermissionGuideEvaluated) {
        if (!state.isLoading && !initialPermissionGuideEvaluated) {
            initialPermissionGuideEvaluated = true
            if (
                isFreshInstallation(context) &&
                !permissionPreferences.initialPermissionGuideCompleted
            ) {
                if (currentlyNeededPermissionSteps.isEmpty()) {
                    permissionPreferences.initialPermissionGuideCompleted = true
                } else {
                    permissionGuideModeName = PermissionGuideMode.INITIAL_INSTALL.name
                    pendingPermissionStepNames = currentlyNeededPermissionSteps.map { it.name }
                }
            }
        }
    }

    LaunchedEffect(
        reminderPermissionRepairRequested,
        currentlyNeededPermissionSteps,
        permissionGuideModeName,
    ) {
        if (reminderPermissionRepairRequested && permissionGuideModeName == null) {
            reminderPermissionRepairRequested = false
            if (currentlyNeededPermissionSteps.isNotEmpty()) {
                permissionGuideModeName = PermissionGuideMode.REMINDER_REPAIR.name
                pendingPermissionStepNames = currentlyNeededPermissionSteps.map { it.name }
            }
        }
    }

    val finishPermissionGuide = {
        if (permissionGuideMode == PermissionGuideMode.INITIAL_INSTALL) {
            permissionPreferences.initialPermissionGuideCompleted = true
        }
        backgroundPermissionWarningVisible = false
        permissionGuideModeName = null
        pendingPermissionStepNames = emptyList()
    }
    val advancePermissionGuide: (Boolean) -> Unit = { completedCurrentStep ->
        backgroundPermissionWarningVisible = false
        if (
            completedCurrentStep &&
            currentPermissionStep == ReminderPermissionStep.BACKGROUND_STARTUP
        ) {
            permissionPreferences.backgroundProtectionConfirmed = true
            backgroundProtectionConfirmed = true
        }
        val remainingSteps = pendingPermissionStepNames.drop(1)
        if (remainingSteps.isEmpty()) {
            finishPermissionGuide()
        } else {
            pendingPermissionStepNames = remainingSteps
        }
    }

    val requestNotificationAccess = {
        when {
            hasNotificationPermission(context) -> {
                notificationPermissionGranted = true
                viewModel.setNotificationsEnabled(true)
            }
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> {
                launchSystemSettings(
                    context = context,
                    launcher = systemSettingsLauncher,
                    preferredIntent = notificationSettingsIntent(context),
                )
            }
            !hasPostNotificationsPermission(context) &&
                (
                    !notificationPermissionWasRequested ||
                        activity?.let {
                            ActivityCompat.shouldShowRequestPermissionRationale(
                                it,
                                Manifest.permission.POST_NOTIFICATIONS,
                            )
                        } == true
                    ) -> {
                permissionPreferences.notificationPermissionRequested = true
                notificationPermissionWasRequested = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> {
                launchSystemSettings(
                    context = context,
                    launcher = systemSettingsLauncher,
                    preferredIntent = notificationSettingsIntent(context),
                )
            }
        }
    }

    LaunchedEffect(state.settings.sound, state.settings.vibrationEnabled) {
        configuredNotificationChannelAvailable = isConfiguredReminderChannelAvailable(
            context,
            state.settings.sound,
            state.settings.vibrationEnabled,
        )
    }

    // On a fresh Android 13+ install the system notification dialog is already
    // the shortest and clearest explanation. Launch it directly and avoid an
    // extra app dialog/tap. If the user declines, later reminder creation uses
    // the precise app-notification settings page instead of repeating blindly.
    LaunchedEffect(
        permissionGuideMode,
        currentPermissionStep,
        notificationPermissionWasRequested,
        notificationPermissionGranted,
    ) {
        val canRequestDirectly =
            permissionGuideMode == PermissionGuideMode.INITIAL_INSTALL &&
                currentPermissionStep == ReminderPermissionStep.NOTIFICATIONS &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !hasPostNotificationsPermission(context) &&
                !notificationPermissionWasRequested &&
                activity?.let {
                    !ActivityCompat.shouldShowRequestPermissionRationale(
                        it,
                        Manifest.permission.POST_NOTIFICATIONS,
                    )
                } == true
        if (canRequestDirectly) {
            permissionPreferences.notificationPermissionRequested = true
            notificationPermissionWasRequested = true
            advancePermissionGuide(true)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showBottomNavigation =
        !imeVisible &&
            currentDestination?.route in setOf(
                Routes.TODAY,
                Routes.SCHEDULE,
                Routes.MY,
            )

    ProvideLumeGlass {
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .border(
                            width = 0.5.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(20.dp),
                        ),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    actionColor = MaterialTheme.colorScheme.primary,
                    actionContentColor = MaterialTheme.colorScheme.primary,
                    dismissActionContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(20.dp),
                )
            }
        },
        bottomBar = {
            if (showBottomNavigation) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .lumeGlassPanel(
                            shape = RectangleShape,
                            topAlpha = 0.58f,
                            bottomAlpha = 0.48f,
                            outlineAlpha = 0f,
                            elevation = 0.dp,
                        ),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                    topLevelDestinations.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        val tabColor = if (selected) MaterialTheme.colorScheme.primary else WeChatTabGray
                        Surface(
                            onClick = {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                if (!selected) {
                                    navController.navigate(destination.route) {
                                        // Top-level tabs are destinations, not a history stack.
                                        // Restoring a previously saved tab can leave the first tap
                                        // targeting a stale back-stack entry on some devices.
                                        popUpTo(Routes.TODAY) {
                                            saveState = false
                                        }
                                        launchSingleTop = false
                                        restoreState = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            color = Color.Transparent,
                            contentColor = tabColor,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (selected) {
                                        destination.selectedIcon
                                    } else {
                                        destination.unselectedIcon
                                    },
                                    contentDescription = stringResource(destination.label),
                                    modifier = Modifier.size(24.dp),
                                )
                                Text(
                                    text = stringResource(destination.label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tabColor,
                                )
                            }
                        }
                    }
                }
            }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { contentPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            NavHost(
                navController = navController,
                startDestination = Routes.TODAY,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                composable(Routes.TODAY) {
                    TodayScreen(
                        state = state,
                        temporarilyHiddenReminderId = hiddenUntilInsertedReminderId,
                        onQuickEntry = { text ->
                            if (text.isBlank()) {
                                viewModel.beginNewReminder()
                                navController.navigate(Routes.EDITOR)
                            } else if (viewModel.beginQuickEntry(text)) {
                                navController.navigate(Routes.EDITOR)
                            }
                        },
                        onOpenReminder = { navController.navigate(Routes.detail(it, archived = false)) },
                        onComplete = viewModel::complete,
                        onSnooze = viewModel::snooze,
                        onStop = viewModel::stop,
                        onToggleImportance = viewModel::toggleImportance,
                    )
                }
                composable(Routes.SCHEDULE) {
                    ScheduleScreen(
                        state = state,
                        onOpenReminder = { navController.navigate(Routes.detail(it, archived = false)) },
                        onToggleImportance = viewModel::toggleImportance,
                        onDeleteReminder = viewModel::deletePermanently,
                    )
                }
                composable(Routes.MY) {
                    MyScreen(
                        onOpenRecords = { navController.navigate(Routes.RECORDS) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }
                composable(Routes.RECORDS) {
                    RecordsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenReminder = { navController.navigate(Routes.detail(it, archived = true)) },
                        onDeleteReminder = viewModel::deletePermanently,
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = state.settings,
                        exactAlarmsAvailable = state.exactAlarmsAvailable,
                        fullScreenRemindersAvailable = fullScreenRemindersAvailable,
                        notificationPermissionGranted = notificationPermissionGranted,
                        onBack = { navController.popBackStack() },
                        onRequestNotifications = requestNotificationAccess,
                        onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                        onOpenExactAlarmSettings = {
                            launchSystemSettings(
                                context = context,
                                launcher = systemSettingsLauncher,
                                preferredIntent = viewModel.exactAlarmSettingsIntent(),
                            )
                        },
                        onOpenFullScreenReminderSettings = {
                            if (Build.VERSION.SDK_INT >= 34) {
                                launchSystemSettings(
                                    context = context,
                                    launcher = systemSettingsLauncher,
                                    preferredIntent = Intent(
                                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                        "package:${context.packageName}".toUri(),
                                    ),
                                )
                            }
                        },
                        onThemeChange = viewModel::setThemeMode,
                        onLanguageChange = { language ->
                            val locales = language.languageTag?.let(LocaleListCompat::forLanguageTags)
                                ?: LocaleListCompat.getEmptyLocaleList()
                            if (AppCompatDelegate.getApplicationLocales() != locales) {
                                AppCompatDelegate.setApplicationLocales(locales)
                            }
                            viewModel.setLanguage(language)
                        },
                        onSoundChange = viewModel::setSound,
                        onVibrationChange = viewModel::setVibrationEnabled,
                        onSnoozeMinutesChange = viewModel::setSnoozeMinutes,
                        onNormalRuleChange = viewModel::setNormalNagRule,
                        onImportantRuleChange = viewModel::setImportantNagRule,
                        onResetSettings = viewModel::resetSettings,
                        onDeleteData = viewModel::deleteAllReminderData,
                        updateState = updateState,
                        onCheckForUpdate = viewModel::checkForUpdate,
                        onDownloadUpdate = viewModel::downloadUpdate,
                        onInstallUpdate = viewModel::installDownloadedUpdate,
                        openUpdatePage = openUpdatePage,
                        onUpdatePageOpened = { openUpdatePage = false },
                    )
                }
                composable(Routes.EDITOR) {
                    val editor = state.editor
                    BackHandler {
                        viewModel.closeEditor()
                        navController.popBackStack()
                    }
                    if (editor != null) {
                        ReminderEditorScreen(
                            editor = editor,
                            onEditorChange = viewModel::updateEditor,
                            onRawTextChange = viewModel::updateEditorRawText,
                            onBack = {
                                viewModel.closeEditor()
                                navController.popBackStack()
                            },
                            onSave = viewModel::saveEditor,
                        )
                    }
                }
                composable(
                    route = Routes.DETAIL,
                    arguments = listOf(
                        navArgument("reminderId") { type = NavType.StringType },
                        navArgument("archived") { type = NavType.BoolType },
                    ),
                ) { entry ->
                    val reminderId = entry.arguments?.getString("reminderId")
                    val archived = entry.arguments?.getBoolean("archived") ?: false
                    val reminder = state.reminders.firstOrNull { it.id == reminderId }
                    ReminderDetailScreen(
                        reminder = reminder,
                        settings = state.settings,
                        archived = archived,
                        onBack = { navController.popBackStack() },
                        onEdit = { id ->
                            if (viewModel.beginEdit(id)) navController.navigate(Routes.EDITOR)
                        },
                        onReschedule = { id, copyAsNew ->
                            if (viewModel.beginReschedule(id, copyAsNew)) {
                                navController.navigate(Routes.EDITOR)
                            }
                        },
                        onComplete = viewModel::complete,
                        onSnooze = viewModel::snooze,
                        onStop = viewModel::stop,
                        onCancel = viewModel::cancel,
                    )
                }
            }
        }
    }
        insertionReminder?.let { reminder ->
            ReminderInsertionOverlay(
                reminder = reminder,
                onInserted = { hiddenUntilInsertedReminderId = null },
                onFinished = { insertionReminder = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 18.dp, end = 18.dp, bottom = 122.dp),
            )
        }
    }
    if (permissionGuideMode != null) {
        currentPermissionStep?.let { step ->
            val enablePermissionStep: (ReminderPermissionStep) -> Unit = { permissionStep ->
                advancePermissionGuide(true)
                when (permissionStep) {
                    ReminderPermissionStep.NOTIFICATIONS -> requestNotificationAccess()
                    ReminderPermissionStep.NOTIFICATION_CHANNEL -> launchSystemSettings(
                        context = context,
                        launcher = systemSettingsLauncher,
                        preferredIntent = reminderChannelSettingsIntent(
                            context = context,
                            sound = state.settings.sound,
                            vibrationEnabled = state.settings.vibrationEnabled,
                        ),
                    )
                    ReminderPermissionStep.EXACT_ALARMS -> launchSystemSettings(
                        context = context,
                        launcher = systemSettingsLauncher,
                        preferredIntent = viewModel.exactAlarmSettingsIntent(),
                    )
                    ReminderPermissionStep.FULL_SCREEN -> launchSystemSettings(
                        context = context,
                        launcher = systemSettingsLauncher,
                        preferredIntent = if (Build.VERSION.SDK_INT >= 34) {
                            Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                "package:${context.packageName}".toUri(),
                            )
                        } else {
                            null
                        },
                    )
                    ReminderPermissionStep.BACKGROUND_STARTUP -> launchSystemSettings(
                        context = context,
                        launcher = systemSettingsLauncher,
                        preferredIntent = oemStartupManager.settingsIntent(),
                    )
                }
            }
            if (
                step == ReminderPermissionStep.BACKGROUND_STARTUP &&
                backgroundPermissionWarningVisible
            ) {
                BackgroundPermissionWarningDialog(
                    onOpenSettings = {
                        enablePermissionStep(ReminderPermissionStep.BACKGROUND_STARTUP)
                    },
                    onIgnore = {
                        if (permissionGuideMode == PermissionGuideMode.INITIAL_INSTALL) {
                            advancePermissionGuide(false)
                        } else {
                            finishPermissionGuide()
                        }
                    },
                )
            } else {
                ReminderPermissionDialog(
                    step = step,
                    onEnable = { enablePermissionStep(step) },
                    onLater = {
                        if (step == ReminderPermissionStep.BACKGROUND_STARTUP) {
                            backgroundPermissionWarningVisible = true
                        } else if (permissionGuideMode == PermissionGuideMode.INITIAL_INSTALL) {
                            advancePermissionGuide(false)
                        } else {
                            finishPermissionGuide()
                        }
                    },
                )
            }
        }
    } else {
        updatePrompt?.let { update ->
            UpdateAvailableDialog(
                update = update,
                onOpenUpdate = {
                    viewModel.dismissUpdatePrompt(update)
                    openUpdatePage = true
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                onDismiss = { viewModel.dismissUpdatePrompt(update) },
            )
        }
    }
    }
}

@Composable
private fun ReminderPermissionDialog(
    step: ReminderPermissionStep,
    onEnable: () -> Unit,
    onLater: () -> Unit,
) {
    val title = stringResource(
        when (step) {
            ReminderPermissionStep.NOTIFICATIONS -> R.string.notification_permission_title
            ReminderPermissionStep.NOTIFICATION_CHANNEL -> R.string.reminder_channel_permission_title
            ReminderPermissionStep.EXACT_ALARMS -> R.string.exact_alarm_permission_title
            ReminderPermissionStep.FULL_SCREEN -> R.string.full_screen_permission_title
            ReminderPermissionStep.BACKGROUND_STARTUP -> R.string.oem_startup_title
        },
    )
    val message = stringResource(
        when (step) {
            ReminderPermissionStep.NOTIFICATIONS -> R.string.notification_permission_message
            ReminderPermissionStep.NOTIFICATION_CHANNEL -> R.string.reminder_channel_permission_message
            ReminderPermissionStep.EXACT_ALARMS -> R.string.exact_alarm_permission_message
            ReminderPermissionStep.FULL_SCREEN -> R.string.full_screen_permission_message
            ReminderPermissionStep.BACKGROUND_STARTUP -> R.string.oem_startup_message
        },
    )

    LumeGlassDialog(
        onDismissRequest = onLater,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (step == ReminderPermissionStep.BACKGROUND_STARTUP) {
                    Text(
                        text = stringResource(R.string.oem_startup_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    )
                }
            }
        },
        actions = {
            TextButton(onClick = onLater) {
                Text(stringResource(R.string.permission_guide_later), color = LumeBlue)
            }
            TextButton(onClick = onEnable) {
                Text(
                    text = stringResource(
                        if (step == ReminderPermissionStep.BACKGROUND_STARTUP) {
                            R.string.permission_guide_go_to_settings
                        } else {
                            R.string.system_requirement_action
                        },
                    ),
                    color = LumeBlue,
                )
            }
        },
    )
}

@Composable
private fun BackgroundPermissionWarningDialog(
    onOpenSettings: () -> Unit,
    onIgnore: () -> Unit,
) {
    LumeGlassDialog(
        onDismissRequest = onIgnore,
        title = {
            Text(
                text = stringResource(R.string.background_permission_warning_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        },
        content = {
            Text(
                text = stringResource(R.string.background_permission_warning_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        actions = {
            TextButton(onClick = onOpenSettings) {
                Text(stringResource(R.string.permission_guide_go_to_settings), color = LumeBlue)
            }
            TextButton(onClick = onIgnore) {
                Text(stringResource(R.string.permission_guide_ignore), color = LumeBlue)
            }
        },
    )
}

@Composable
private fun UpdateAvailableDialog(
    update: AppUpdateInfo,
    onOpenUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    LumeGlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.update_prompt_title),
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.update_prompt_message, update.versionName))
                update.releaseNotes?.let { notes ->
                    Text(notes, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        actions = {
            TextButton(onClick = onOpenUpdate) {
                Text(stringResource(R.string.update_prompt_action), color = LumeBlue)
            }
        },
    )
}

@Composable
private fun ReminderInsertionOverlay(
    reminder: Reminder,
    onInserted: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var visible by remember(reminder.id) { mutableStateOf(true) }
    val triggerDate = reminder.triggerTime.atZone(ZoneId.systemDefault()).toLocalDate()
    val targetDay = formatScheduleDay(triggerDate)
    val insertsIntoToday = triggerDate == LocalDate.now()

    LaunchedEffect(reminder.id) {
        delay(1_000)
        onInserted()
        visible = false
        delay(380)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)) +
            slideInVertically(animationSpec = tween(180)) { it / 2 },
        exit = fadeOut(tween(380)) + scaleOut(targetScale = 0.96f, animationSpec = tween(380)) +
            if (insertsIntoToday) {
                slideOutVertically(animationSpec = tween(380)) { -it * 5 }
            } else {
                slideOutHorizontally(animationSpec = tween(380)) { it * 4 }
            },
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
        ) {
            Box(modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
                ) {
                    IconCircle(Icons.Outlined.CalendarMonth, MaterialTheme.colorScheme.primary, size = 50)
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            reminder.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            text = "${targetDay} · ${formatTime(reminder.triggerTime)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        )
                    }
                }
            }
        }
    }
}

private fun isFreshInstallation(context: android.content.Context): Boolean = runCatching {
    val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(0L),
        )
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    packageInfo.lastUpdateTime == packageInfo.firstInstallTime
}.getOrDefault(false)

private fun hasPostNotificationsPermission(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private fun hasNotificationPermission(context: android.content.Context): Boolean =
    hasPostNotificationsPermission(context) &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun canUseFullScreenReminders(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < 34 ||
        context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

private fun notificationSettingsIntent(context: android.content.Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        data = "package:${context.packageName}".toUri()
    }

private fun reminderChannelSettingsIntent(
    context: android.content.Context,
    sound: ReminderSound,
    vibrationEnabled: Boolean,
): Intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    putExtra(Settings.EXTRA_CHANNEL_ID, reminderChannelId(sound, vibrationEnabled))
}

private fun isConfiguredReminderChannelAvailable(
    context: android.content.Context,
    sound: ReminderSound,
    vibrationEnabled: Boolean,
): Boolean {
    val channel = context.getSystemService(NotificationManager::class.java)
        .getNotificationChannel(reminderChannelId(sound, vibrationEnabled))
        ?: return false
    val popupAvailable = channel.importance >= NotificationManager.IMPORTANCE_HIGH
    val soundAvailable = sound == ReminderSound.SILENT || channel.sound != null
    val vibrationAvailable = !vibrationEnabled || channel.shouldVibrate()
    return popupAvailable && soundAvailable && vibrationAvailable
}

private fun appDetailsSettingsIntent(context: android.content.Context): Intent =
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri(),
    )

/** Every private OEM destination has a public per-app Settings fallback. */
private fun launchSystemSettings(
    context: android.content.Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
    preferredIntent: Intent?,
) {
    val fallback = appDetailsSettingsIntent(context)
    val target = preferredIntent?.takeIf {
        runCatching { it.resolveActivity(context.packageManager) != null }.getOrDefault(false)
    } ?: fallback
    runCatching { launcher.launch(target) }
        .onFailure {
            if (target !== fallback) {
                runCatching { launcher.launch(fallback) }
            }
        }
}
