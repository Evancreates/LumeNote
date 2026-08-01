package com.lumenote.app

import android.Manifest
import android.app.NotificationManager
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumenote.app.data.preferences.ThemeMode
import com.lumenote.app.reminder.BackgroundActivityManager
import com.lumenote.app.reminder.OemStartupManager
import com.lumenote.app.ui.LumeNoteApp
import com.lumenote.app.ui.LumeNoteViewModel
import com.lumenote.app.ui.theme.LocalLumeDarkTheme
import com.lumenote.app.ui.theme.LumePurple
import com.lumenote.app.ui.theme.LumeNoteTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val requestedReminderId = MutableStateFlow<String?>(null)
    private val requestedUpdate = MutableStateFlow(false)
    private val backgroundActivityAllowed = MutableStateFlow(true)
    private val notificationPermissionAllowed = MutableStateFlow(true)
    private val exactAlarmAllowed = MutableStateFlow(true)
    private val fullScreenReminderAllowed = MutableStateFlow(true)
    private val oemStartupProtectionConfirmed = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyReminderWindowBehavior(intent)
        refreshReminderCapabilities()
        oemStartupProtectionConfirmed.value = getSharedPreferences(SETUP_PREFERENCES, MODE_PRIVATE)
            .getBoolean(KEY_OEM_STARTUP_PROTECTION, false)
        requestedReminderId.value = reminderIdFrom(intent)
        requestedUpdate.value = isUpdateRequest(intent)
        enableEdgeToEdge()
        setContent {
            val application = application as LumeNoteApplication
            val settings by application.container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = null)
            val deepLinkedReminderId by requestedReminderId.collectAsStateWithLifecycle()
            val deepLinkedUpdate by requestedUpdate.collectAsStateWithLifecycle()
            val backgroundAllowed by backgroundActivityAllowed.collectAsStateWithLifecycle()
            val notificationsAllowed by notificationPermissionAllowed.collectAsStateWithLifecycle()
            val exactAlarmsAllowed by exactAlarmAllowed.collectAsStateWithLifecycle()
            val fullScreenAllowed by fullScreenReminderAllowed.collectAsStateWithLifecycle()
            val oemStartupConfirmed by oemStartupProtectionConfirmed.collectAsStateWithLifecycle()
            val backgroundActivityManager = remember { BackgroundActivityManager(applicationContext) }
            val oemStartupManager = remember { OemStartupManager(applicationContext) }
            val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                notificationPermissionAllowed.value = granted
                if (granted) {
                    application.applicationScope.launch {
                        application.container.settingsRepository.setNotificationsEnabled(true)
                        application.container.reminderCoordinator.restoreSchedules(
                            publishExistingNotifications = false,
                        )
                    }
                }
            }
            var showLaunchAnimation by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(800)
                showLaunchAnimation = false
            }

            LaunchedEffect(settings?.language) {
                val language = settings?.language ?: return@LaunchedEffect
                val desiredLocales = language.languageTag?.let(LocaleListCompat::forLanguageTags)
                    ?: LocaleListCompat.getEmptyLocaleList()
                if (AppCompatDelegate.getApplicationLocales() != desiredLocales) {
                    AppCompatDelegate.setApplicationLocales(desiredLocales)
                }
            }

            LumeNoteTheme(themeMode = settings?.themeMode ?: ThemeMode.SYSTEM) {
                val darkTheme = LocalLumeDarkTheme.current
                val view = LocalView.current
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !darkTheme
                        isAppearanceLightNavigationBars = !darkTheme
                        systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(WindowInsetsCompat.Type.navigationBars())
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    LumeNoteApp(
                        viewModelFactory = LumeNoteViewModel.factory(application.container),
                        requestedReminderId = deepLinkedReminderId,
                        onReminderRequestHandled = { requestedReminderId.value = null },
                        requestedUpdate = deepLinkedUpdate,
                        onUpdateRequestHandled = { requestedUpdate.value = false },
                    )
                    AnimatedVisibility(
                        visible = showLaunchAnimation,
                        enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)),
                        exit = fadeOut(tween(200)) + scaleOut(targetScale = 1.02f, animationSpec = tween(200)),
                    ) {
                        LaunchScreen()
                    }
                }
                if (!showLaunchAnimation) {
                    when {
                        !notificationsAllowed -> SystemRequirementDialog(
                            title = stringResource(R.string.notification_permission_title),
                            message = stringResource(R.string.notification_permission_message),
                            action = stringResource(R.string.system_requirement_action),
                            onOpenSystemSettings = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                        )
                        !exactAlarmsAllowed -> SystemRequirementDialog(
                            title = stringResource(R.string.exact_alarm_permission_title),
                            message = stringResource(R.string.exact_alarm_permission_message),
                            action = stringResource(R.string.system_requirement_action),
                            onOpenSystemSettings = { openSystemSettings(exactAlarmSettingsIntent()) },
                        )
                        !backgroundAllowed -> SystemRequirementDialog(
                            title = stringResource(R.string.background_activity_title),
                            message = stringResource(R.string.background_activity_message),
                            action = stringResource(R.string.system_requirement_action),
                            onOpenSystemSettings = {
                                openSystemSettings(backgroundActivityManager.requestIntent())
                            },
                        )
                        !fullScreenAllowed -> SystemRequirementDialog(
                            title = stringResource(R.string.full_screen_permission_title),
                            message = stringResource(R.string.full_screen_permission_message),
                            action = stringResource(R.string.system_requirement_action),
                            onOpenSystemSettings = { openSystemSettings(fullScreenSettingsIntent()) },
                        )
                        oemStartupManager.needsManualStartupSetup() && !oemStartupConfirmed ->
                            ManualSystemRequirementDialog(
                                title = stringResource(R.string.oem_startup_title),
                                message = stringResource(R.string.oem_startup_message),
                                action = stringResource(R.string.system_requirement_action),
                                completeAction = stringResource(R.string.system_requirement_completed),
                                onOpenSystemSettings = {
                                    openSystemSettings(oemStartupManager.settingsIntent())
                                },
                                onCompleted = {
                                    getSharedPreferences(SETUP_PREFERENCES, MODE_PRIVATE)
                                        .edit()
                                        .putBoolean(KEY_OEM_STARTUP_PROTECTION, true)
                                        .apply()
                                    oemStartupProtectionConfirmed.value = true
                                },
                            )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshReminderCapabilities()
        // A special-access page (exact alarms, battery optimization, full-screen
        // reminders, or OEM startup) may have changed while this activity was
        // paused. Rebuild alarms immediately instead of waiting for another app
        // launch or the next reminder edit.
        (application as LumeNoteApplication).applicationScope.launch {
            (application as LumeNoteApplication).container.reminderCoordinator.restoreSchedules(
                publishExistingNotifications = false,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyReminderWindowBehavior(intent)
        requestedReminderId.value = reminderIdFrom(intent)
        requestedUpdate.value = isUpdateRequest(intent)
    }

    private fun reminderIdFrom(intent: Intent?): String? =
        intent?.getStringExtra(EXTRA_REMINDER_ID)
            ?: intent?.data?.pathSegments?.firstOrNull()

    private fun isUpdateRequest(intent: Intent?): Boolean =
        intent?.action == ACTION_OPEN_UPDATE

    private fun applyReminderWindowBehavior(intent: Intent?) {
        val openedFromReminder = reminderIdFrom(intent) != null ||
            intent?.action == ACTION_OPEN_REMINDER
        setShowWhenLocked(openedFromReminder)
        setTurnScreenOn(openedFromReminder)
    }

    private fun refreshReminderCapabilities() {
        backgroundActivityAllowed.value = BackgroundActivityManager(this).isAllowed()
        notificationPermissionAllowed.value =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        exactAlarmAllowed.value = (application as LumeNoteApplication)
            .container.alarmScheduler.canScheduleExactAlarms()
        fullScreenReminderAllowed.value =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    }

    /** Some OEM builds omit optional Settings activities. Never let that crash the app. */
    private fun openSystemSettings(intent: Intent) {
        val target = intent.takeIf { it.resolveActivity(packageManager) != null }
            ?: appDetailsSettingsIntent()
        runCatching { startActivity(target) }
            .onFailure {
                // There is no useful fallback when the device has no Settings app;
                // keeping the prompt visible is safer than terminating the process.
            }
    }

    private fun exactAlarmSettingsIntent(): Intent =
        (application as LumeNoteApplication).container.alarmScheduler.exactAlarmSettingsIntent()
            ?: appDetailsSettingsIntent()

    private fun fullScreenSettingsIntent(): Intent = Intent(
        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
        Uri.parse("package:$packageName"),
    )

    private fun appDetailsSettingsIntent(): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:$packageName"),
    )

    companion object {
        const val ACTION_OPEN_REMINDER = "com.lumenote.app.action.OPEN_REMINDER"
        const val ACTION_OPEN_UPDATE = "com.lumenote.app.action.OPEN_UPDATE"
        const val EXTRA_REMINDER_ID = "reminder_id"
        private const val SETUP_PREFERENCES = "lumenote_reminder_setup"
        private const val KEY_OEM_STARTUP_PROTECTION = "oem_startup_protection_confirmed"
    }
}

@androidx.compose.runtime.Composable
private fun LaunchScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F7FA)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(88.dp),
            )
            androidx.compose.material3.Text(
                text = stringResource(R.string.product_name),
                color = Color(0xFF1D1B20),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            androidx.compose.material3.Text(
                text = stringResource(R.string.app_tagline),
                color = LumePurple,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun SystemRequirementDialog(
    title: String,
    message: String,
    action: String,
    onOpenSystemSettings: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        containerColor = Color.White,
        titleContentColor = Color(0xFF1D1B20),
        textContentColor = Color(0xFF5F5A66),
        title = { androidx.compose.material3.Text(title) },
        text = { androidx.compose.material3.Text(message) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onOpenSystemSettings) {
                androidx.compose.material3.Text(action)
            }
        },
    )
}

@androidx.compose.runtime.Composable
private fun ManualSystemRequirementDialog(
    title: String,
    message: String,
    action: String,
    completeAction: String,
    onOpenSystemSettings: () -> Unit,
    onCompleted: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        containerColor = Color.White,
        titleContentColor = Color(0xFF1D1B20),
        textContentColor = Color(0xFF5F5A66),
        title = { androidx.compose.material3.Text(title) },
        text = { androidx.compose.material3.Text(message) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onOpenSystemSettings) {
                androidx.compose.material3.Text(action)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onCompleted) {
                androidx.compose.material3.Text(completeAction)
            }
        },
    )
}
