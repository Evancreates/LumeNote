package com.lumenote.app

import android.os.Bundle
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumenote.app.data.preferences.ThemeMode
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyReminderWindowBehavior(intent)
        requestedReminderId.value = reminderIdFrom(intent)
        requestedUpdate.value = isUpdateRequest(intent)
        enableEdgeToEdge()
        setContent {
            val application = application as LumeNoteApplication
            val settings by application.container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = null)
            val deepLinkedReminderId by requestedReminderId.collectAsStateWithLifecycle()
            val deepLinkedUpdate by requestedUpdate.collectAsStateWithLifecycle()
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
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // A system reminder setting may have changed while this activity was
        // paused. Rebuild alarms immediately instead of waiting for the next edit.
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(openedFromReminder)
            setTurnScreenOn(openedFromReminder)
        } else if (openedFromReminder) {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        } else {
            @Suppress("DEPRECATION")
            window.clearFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }

    companion object {
        const val ACTION_OPEN_REMINDER = "com.lumenote.app.action.OPEN_REMINDER"
        const val ACTION_OPEN_UPDATE = "com.lumenote.app.action.OPEN_UPDATE"
        const val EXTRA_REMINDER_ID = "reminder_id"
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
