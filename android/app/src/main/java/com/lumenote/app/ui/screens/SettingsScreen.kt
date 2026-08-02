package com.lumenote.app.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumenote.app.BuildConfig
import com.lumenote.app.R
import com.lumenote.app.data.preferences.AppLanguage
import com.lumenote.app.data.preferences.AppSettings
import com.lumenote.app.data.preferences.ReminderSound
import com.lumenote.app.data.preferences.ThemeMode
import com.lumenote.app.reminder.OemStartupManager
import com.lumenote.app.ui.components.IconCircle
import com.lumenote.app.ui.components.LumeBackground
import com.lumenote.app.ui.components.LumeGlassDialog
import com.lumenote.app.ui.components.LumeCard
import com.lumenote.app.ui.components.LumeLogoMark
import com.lumenote.app.ui.components.SettingsRow
import com.lumenote.app.ui.components.ThinDivider
import com.lumenote.app.ui.components.lumeGlassPanel
import com.lumenote.app.ui.components.lumeGlassSource
import com.lumenote.app.ui.theme.LumeBlue
import com.lumenote.app.ui.theme.LumeDanger
import com.lumenote.app.ui.theme.LumeSuccess
import com.lumenote.app.ui.theme.LumeWarning
import com.lumenote.app.update.AppUpdateError
import com.lumenote.app.update.AppUpdateState
import kotlinx.coroutines.delay

private enum class SettingsPage {
    MAIN,
    REMINDER_METHOD,
    IMPORTANT_RULE,
    NORMAL_RULE,
    SOUND,
    UPDATE,
    ABOUT,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    exactAlarmsAvailable: Boolean,
    fullScreenRemindersAvailable: Boolean,
    notificationPermissionGranted: Boolean,
    onBack: () -> Unit,
    onRequestNotifications: () -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenFullScreenReminderSettings: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSoundChange: (ReminderSound) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onSnoozeMinutesChange: (Int) -> Unit,
    onNormalRuleChange: (Int, Int) -> Unit,
    onImportantRuleChange: (Int, Int) -> Unit,
    onResetSettings: () -> Unit,
    onDeleteData: () -> Unit,
    updateState: AppUpdateState,
    onCheckForUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    openUpdatePage: Boolean = false,
    onUpdatePageOpened: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    var selectionDialog by remember { mutableStateOf<SelectionDialogType?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var deleteConfirmationStep by rememberSaveable { mutableIntStateOf(0) }
    var showDisableNotificationsDialog by remember { mutableStateOf(false) }
    LaunchedEffect(openUpdatePage) {
        if (openUpdatePage) {
            page = SettingsPage.UPDATE
            onUpdatePageOpened()
        }
    }
    val goBack = {
        if (page == SettingsPage.MAIN) onBack() else page = when (page) {
            SettingsPage.IMPORTANT_RULE,
            SettingsPage.NORMAL_RULE -> SettingsPage.REMINDER_METHOD
            else -> SettingsPage.MAIN
        }
    }
    BackHandler(onBack = goBack)

    LumeBackground(modifier = modifier.lumeGlassSource("settings-content")) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text(settingsPageTitle(page)) },
                    navigationIcon = {
                        IconButton(onClick = goBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (page) {
                    SettingsPage.MAIN -> SettingsMain(
                        settings = settings,
                        hasPendingUpdate = updateState is AppUpdateState.Available ||
                            updateState is AppUpdateState.Downloading ||
                            updateState is AppUpdateState.ReadyToInstall,
                        exactAlarmsAvailable = exactAlarmsAvailable,
                        fullScreenRemindersAvailable = fullScreenRemindersAvailable,
                        notificationsAvailable = notificationPermissionGranted,
                        onNotificationsChanged = { enabled ->
                            if (enabled) onRequestNotifications() else showDisableNotificationsDialog = true
                        },
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                        onOpenFullScreenReminderSettings = onOpenFullScreenReminderSettings,
                        onSelectTheme = { selectionDialog = SelectionDialogType.THEME },
                        onSelectLanguage = { selectionDialog = SelectionDialogType.LANGUAGE },
                        onOpenReminderMethod = { page = SettingsPage.REMINDER_METHOD },
                        onOpenSound = { page = SettingsPage.SOUND },
                        onOpenUpdate = { page = SettingsPage.UPDATE },
                        onOpenAbout = { page = SettingsPage.ABOUT },
                        onReset = { showResetDialog = true },
                        onDeleteData = { deleteConfirmationStep = 1 },
                    )
                    SettingsPage.REMINDER_METHOD -> ReminderMethodPage(
                        settings = settings,
                        onSnoozeMinutesChange = onSnoozeMinutesChange,
                        onOpenImportant = { page = SettingsPage.IMPORTANT_RULE },
                        onOpenNormal = { page = SettingsPage.NORMAL_RULE },
                    )
                    SettingsPage.IMPORTANT_RULE -> RuleDetailPage(
                        count = settings.importantNagCount,
                        interval = settings.importantNagIntervalMinutes,
                        color = LumeWarning,
                        onChange = onImportantRuleChange,
                    )
                    SettingsPage.NORMAL_RULE -> RuleDetailPage(
                        count = settings.normalNagCount,
                        interval = settings.normalNagIntervalMinutes,
                        color = MaterialTheme.colorScheme.primary,
                        onChange = onNormalRuleChange,
                    )
                    SettingsPage.SOUND -> SoundPage(
                        selected = settings.sound,
                        vibrationEnabled = settings.vibrationEnabled,
                        onSelect = onSoundChange,
                        onVibrationChange = onVibrationChange,
                    )
                    SettingsPage.UPDATE -> UpdatePage(
                        state = updateState,
                        hasPendingUpdate = updateState is AppUpdateState.Available ||
                            updateState is AppUpdateState.Downloading ||
                            updateState is AppUpdateState.ReadyToInstall,
                        onCheck = onCheckForUpdate,
                        onDownload = onDownloadUpdate,
                        onInstall = onInstallUpdate,
                    )
                    SettingsPage.ABOUT -> AboutPage()
                }
            }
        }
    }

    when (selectionDialog) {
        SelectionDialogType.THEME -> SelectionDialog(
            title = stringResource(R.string.theme),
            values = ThemeMode.entries,
            selected = settings.themeMode,
            label = { themeLabel(it) },
            onSelect = {
                onThemeChange(it)
                selectionDialog = null
            },
            onDismiss = { selectionDialog = null },
        )
        SelectionDialogType.LANGUAGE -> SelectionDialog(
            title = stringResource(R.string.language),
            values = listOf(
                AppLanguage.SIMPLIFIED_CHINESE,
                AppLanguage.TRADITIONAL_CHINESE,
                AppLanguage.ENGLISH,
            ),
            selected = settings.language,
            label = { languageLabel(it) },
            onSelect = {
                onLanguageChange(it)
                selectionDialog = null
            },
            onDismiss = { selectionDialog = null },
        )
        null -> Unit
    }

    if (showDisableNotificationsDialog) {
        SystemSettingsDialog(
            onDismissRequest = { showDisableNotificationsDialog = false },
            title = { Text(stringResource(R.string.notification_off_title)) },
            text = { Text(stringResource(R.string.notification_off_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onSetNotificationsEnabled(false)
                    showDisableNotificationsDialog = false
                }) { Text(stringResource(R.string.action_confirm), color = LumeBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showDisableNotificationsDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = LumeBlue)
                }
            },
        )
    }

    if (showResetDialog) {
        SystemSettingsDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.reset_settings_title)) },
            text = { Text(stringResource(R.string.reset_settings_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onResetSettings()
                    showResetDialog = false
                }) { Text(stringResource(R.string.action_reset), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = LumeBlue)
                }
            },
        )
    }

    if (deleteConfirmationStep == 1) {
        SystemSettingsDialog(
            onDismissRequest = { deleteConfirmationStep = 0 },
            title = { Text(stringResource(R.string.delete_data_first_title)) },
            text = { Text(stringResource(R.string.delete_data_first_message)) },
            confirmButton = {
                TextButton(onClick = { deleteConfirmationStep = 2 }) {
                    Text(stringResource(R.string.action_continue), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmationStep = 0 }) {
                    Text(stringResource(R.string.action_cancel), color = LumeBlue)
                }
            },
        )
    }

    if (deleteConfirmationStep == 2) {
        SystemSettingsDialog(
            onDismissRequest = { deleteConfirmationStep = 0 },
            title = { Text(stringResource(R.string.delete_data_second_title)) },
            text = { Text(stringResource(R.string.delete_data_second_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteData()
                    deleteConfirmationStep = 0
                }) {
                    Text(
                        stringResource(R.string.action_delete_permanently),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmationStep = 0 }) {
                    Text(stringResource(R.string.action_cancel), color = LumeBlue)
                }
            },
        )
    }
}

private enum class SelectionDialogType { THEME, LANGUAGE }

@Composable
private fun SettingsMain(
    settings: AppSettings,
    hasPendingUpdate: Boolean,
    exactAlarmsAvailable: Boolean,
    fullScreenRemindersAvailable: Boolean,
    notificationsAvailable: Boolean,
    onNotificationsChanged: (Boolean) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenFullScreenReminderSettings: () -> Unit,
    onSelectTheme: () -> Unit,
    onSelectLanguage: () -> Unit,
    onOpenReminderMethod: () -> Unit,
    onOpenSound: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenAbout: () -> Unit,
    onReset: () -> Unit,
    onDeleteData: () -> Unit,
) {
    val context = LocalContext.current
    val oemStartupManager = remember(context.applicationContext) {
        OemStartupManager(context.applicationContext)
    }
    var showOemProtectionDialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SettingsGroup {
            SettingsRow(
                title = stringResource(R.string.notifications),
                subtitle = if (!notificationsAvailable) stringResource(R.string.notification_permission_denied) else null,
                icon = Icons.Outlined.Notifications,
                iconColor = LumeDanger,
            ) {
                Switch(
                    checked = settings.notificationsEnabled && notificationsAvailable,
                    onCheckedChange = onNotificationsChanged,
                )
            }
            if (!exactAlarmsAvailable) {
                ThinDivider()
                SettingsRow(
                    title = stringResource(R.string.exact_alarm_title),
                    subtitle = stringResource(R.string.exact_alarm_description_short),
                    icon = Icons.Outlined.Alarm,
                    iconColor = LumeWarning,
                    onClick = onOpenExactAlarmSettings,
                ) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
            if (!fullScreenRemindersAvailable) {
                ThinDivider()
                SettingsRow(
                    title = stringResource(R.string.full_screen_reminder_title),
                    subtitle = stringResource(R.string.full_screen_reminder_description),
                    icon = Icons.Outlined.NotificationsActive,
                    iconColor = LumeWarning,
                    onClick = onOpenFullScreenReminderSettings,
                ) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
            if (oemStartupManager.needsManualStartupSetup()) {
                ThinDivider()
                SettingsRow(
                    title = stringResource(R.string.background_protection_title),
                    subtitle = stringResource(R.string.background_protection_description),
                    icon = Icons.Outlined.SettingsSuggest,
                    iconColor = LumeSuccess,
                    onClick = { showOemProtectionDialog = true },
                ) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.theme),
                icon = Icons.Outlined.Palette,
                iconColor = LumeBlue,
                onClick = onSelectTheme,
            ) { RowValue(themeLabel(settings.themeMode)) }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.language),
                icon = Icons.Outlined.Language,
                iconColor = LumeBlue,
                onClick = onSelectLanguage,
            ) { RowValue(languageLabel(settings.language)) }
        }

        SettingsGroup {
            SettingsRow(
                title = stringResource(R.string.reminder_method),
                icon = Icons.Outlined.NotificationsActive,
                iconColor = LumeWarning,
                onClick = onOpenReminderMethod,
            ) { Chevron() }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.reminder_sound),
                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                iconColor = LumeSuccess,
                onClick = onOpenSound,
            ) { RowValue(soundLabel(settings.sound)) }
        }

        SettingsGroup {
            SettingsRow(
                title = stringResource(R.string.software_update),
                icon = Icons.Outlined.SystemUpdate,
                iconColor = LumeBlue,
                onClick = onOpenUpdate,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasPendingUpdate) UpdateBadge()
                    Chevron()
                }
            }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.about),
                icon = Icons.Outlined.Info,
                iconColor = LumeBlue,
                onClick = onOpenAbout,
            ) { Chevron() }
        }

        SettingsGroup {
            SettingsRow(
                title = stringResource(R.string.reset_app),
                icon = Icons.Outlined.Refresh,
                iconColor = LumeBlue,
                onClick = onReset,
            ) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = null)
            }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.delete_data),
                icon = Icons.Outlined.DeleteOutline,
                iconColor = MaterialTheme.colorScheme.error,
                onClick = onDeleteData,
            ) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    if (showOemProtectionDialog) {
        AlertDialog(
            onDismissRequest = { showOemProtectionDialog = false },
            title = { Text(stringResource(R.string.oem_startup_title)) },
            text = { Text(stringResource(oemStartupManager.setupMessageResource)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOemProtectionDialog = false
                        runCatching { context.startActivity(oemStartupManager.settingsIntent()) }
                    },
                ) {
                    Text(stringResource(R.string.system_requirement_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showOemProtectionDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ReminderMethodPage(
    settings: AppSettings,
    onSnoozeMinutesChange: (Int) -> Unit,
    onOpenImportant: () -> Unit,
    onOpenNormal: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SettingsGroup {
            SettingsRow(
                title = stringResource(R.string.snooze_duration),
                icon = Icons.Outlined.Schedule,
                iconColor = MaterialTheme.colorScheme.primary,
            ) {
                StepperValue(
                    value = settings.snoozeMinutes,
                    range = 1..60,
                    onChange = onSnoozeMinutesChange,
                )
            }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.important_reminder_method),
                subtitle = stringResource(
                    R.string.nag_summary,
                    settings.importantNagCount,
                    settings.importantNagIntervalMinutes,
                ),
                icon = Icons.Outlined.AutoAwesome,
                iconColor = LumeWarning,
                onClick = onOpenImportant,
            ) { Chevron() }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.normal_reminder_method),
                subtitle = stringResource(
                    R.string.nag_summary,
                    settings.normalNagCount,
                    settings.normalNagIntervalMinutes,
                ),
                icon = Icons.Outlined.Notifications,
                iconColor = LumeBlue,
                onClick = onOpenNormal,
            ) { Chevron() }
        }
    }
}

@Composable
private fun StepperValue(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.width(132.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = { if (value > range.first) onChange(value - 1) },
            modifier = Modifier.size(34.dp),
        ) {
            Text("-", style = MaterialTheme.typography.titleSmall)
        }
        Box {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier
                    .width(64.dp)
                    .height(34.dp),
                shape = RoundedCornerShape(11.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.minutes_format, value),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            NumberPickerMenu(
                expanded = expanded,
                range = range,
                selected = value,
                label = { stringResource(R.string.minutes_format, it) },
                onDismiss = { expanded = false },
                onSelect = {
                    expanded = false
                    onChange(it)
                },
            )
        }
        IconButton(
            onClick = { if (value < range.last) onChange(value + 1) },
            modifier = Modifier.size(34.dp),
        ) {
            Text("+", style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun RuleDetailPage(
    count: Int,
    interval: Int,
    color: Color,
    onChange: (Int, Int) -> Unit,
) {
    var localCount by remember(count) { mutableIntStateOf(count.coerceIn(1, 5)) }
    var localInterval by remember(interval) { mutableIntStateOf(interval.coerceIn(1, 60)) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        SettingsGroup {
            RuleMenuRow(
                title = stringResource(R.string.nag_count),
                icon = Icons.Outlined.NotificationsActive,
                color = color,
                value = localCount,
                range = 1..5,
                label = { stringResource(R.string.count_format, it) },
                onChange = { next ->
                    if (next != localCount) {
                        localCount = next
                        onChange(next, localInterval)
                    }
                },
            )
            ThinDivider()
            RuleMenuRow(
                title = stringResource(R.string.nag_interval),
                icon = Icons.Outlined.Tune,
                color = color,
                value = localInterval,
                range = 1..60,
                label = { stringResource(R.string.minutes_format, it) },
                onChange = { next ->
                    if (next != localInterval) {
                        localInterval = next
                        onChange(localCount, next)
                    }
                },
            )
        }
    }
}

@Composable
private fun RuleMenuRow(
    title: String,
    icon: ImageVector,
    color: Color,
    value: Int,
    range: IntRange,
    label: @Composable (Int) -> String,
    onChange: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    SettingsRow(
        title = title,
        icon = icon,
        iconColor = color,
    ) {
        Box {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier
                    .width(108.dp)
                    .height(38.dp),
                shape = RoundedCornerShape(10.dp),
                color = color.copy(alpha = 0.14f),
                contentColor = color,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        label(value),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            NumberPickerMenu(
                expanded = expanded,
                range = range,
                selected = value,
                label = label,
                onDismiss = { expanded = false },
                onSelect = {
                    expanded = false
                    onChange(it)
                },
            )
        }
    }
}

@Composable
private fun RuleStepperSection(
    title: String,
    icon: ImageVector,
    valueText: String,
    color: Color,
    value: Int,
    range: IntRange,
    label: @Composable (Int) -> String,
    onChange: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val minimumText = label(range.first)
    val maximumText = label(range.last)
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconCircle(icon, color, size = 38)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$minimumText — $maximumText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                Surface(
                    onClick = { expanded = true },
                    modifier = Modifier
                        .width(80.dp)
                        .height(34.dp),
                    shape = RoundedCornerShape(11.dp),
                    color = color.copy(alpha = 0.13f),
                    contentColor = color,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
                NumberPickerMenu(
                    expanded = expanded,
                    range = range,
                    selected = value,
                    label = label,
                    onDismiss = { expanded = false },
                    onSelect = {
                        expanded = false
                        onChange(it)
                    },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { if (value > range.first) onChange(value - 1) },
                modifier = Modifier.size(40.dp),
                enabled = value > range.first,
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(
                text = valueText,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                color = color,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            IconButton(
                onClick = { if (value < range.last) onChange(value + 1) },
                modifier = Modifier.size(40.dp),
                enabled = value < range.last,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp),
        ) {
            Text(
                minimumText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                maximumText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NumberPickerMenu(
    expanded: Boolean,
    range: IntRange,
    selected: Int,
    label: @Composable (Int) -> String,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(min = 112.dp, max = 156.dp)
            .heightIn(max = 288.dp)
            .lumeGlassPanel(RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        range.forEach { option ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = label(option),
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        color = if (option == selected) LumeBlue else MaterialTheme.colorScheme.onSurface,
                    )
                },
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun SoundPage(
    selected: ReminderSound,
    vibrationEnabled: Boolean,
    onSelect: (ReminderSound) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var playingSound by remember { mutableStateOf<ReminderSound?>(null) }
    var activeRingtone by remember { mutableStateOf<Ringtone?>(null) }
    val stopPreview = {
        activeRingtone?.stop()
        activeRingtone = null
        playingSound = null
    }
    val preview = { sound: ReminderSound ->
        if (playingSound == sound) {
            stopPreview()
        } else {
            stopPreview()
            val ringtone = resolvedSystemSoundUri(context, sound)?.let { uri ->
                runCatching { RingtoneManager.getRingtone(context, uri) }.getOrNull()
            }
            if (ringtone != null) {
                runCatching {
                    ringtone.audioAttributes = previewAudioAttributes(sound)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ringtone.isLooping = false
                    }
                    ringtone.play()
                }.onSuccess {
                    // Do not show a false playing state when the platform fails
                    // to create the selected system sound.
                    activeRingtone = ringtone
                    playingSound = sound
                }.onFailure {
                    ringtone.stop()
                }
            }
        }
    }

    LaunchedEffect(activeRingtone) {
        val ringtone = activeRingtone ?: return@LaunchedEffect
        // Notification and ringtone previews can take roughly half a second to
        // start on some Android devices. Checking isPlaying immediately used to
        // stop those sounds before playback began.
        delay(900)
        if (activeRingtone !== ringtone) return@LaunchedEffect
        while (activeRingtone === ringtone && ringtone.isPlaying) {
            delay(200)
        }
        if (activeRingtone === ringtone) {
            stopPreview()
        }
    }
    DisposableEffect(Unit) {
        onDispose { activeRingtone?.stop() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        SettingsGroup {
            val selectableSounds = ReminderSound.entries
            selectableSounds.forEachIndexed { index, sound ->
                SoundOptionRow(
                    sound = sound,
                    selected = sound == selected,
                    playing = playingSound == sound,
                    onSelect = {
                        stopPreview()
                        onSelect(sound)
                    },
                    onPreview = { preview(sound) },
                )
                if (index < selectableSounds.lastIndex) ThinDivider()
            }
        }
        Spacer(Modifier.height(14.dp))
        SettingsGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spacer(Modifier.width(20.dp))
                IconCircle(Icons.Outlined.Vibration, LumeBlue, size = 32)
                Text(
                    text = stringResource(R.string.vibration),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onVibrationChange(!vibrationEnabled) },
                    style = MaterialTheme.typography.titleMedium,
                )
                Switch(
                    checked = vibrationEnabled,
                    onCheckedChange = onVibrationChange,
                )
            }
        }
    }
}

@Composable
private fun SoundOptionRow(
    sound: ReminderSound,
    selected: Boolean,
    playing: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
) {
    val color = soundColor(sound)
    val selectionInteraction = remember { MutableInteractionSource() }
    val selectionPressed by selectionInteraction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(
                if (selectionPressed) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                } else {
                    Color.Transparent
                },
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(
                    interactionSource = selectionInteraction,
                    indication = null,
                    onClick = onSelect,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                if (selected) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconCircle(soundIcon(sound), color, size = 32)
            Text(
                text = soundLabel(sound),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (sound != ReminderSound.SILENT) {
            IconButton(onClick = onPreview, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = stringResource(
                        if (playing) R.string.action_previewing else R.string.action_preview,
                    ),
                    modifier = Modifier.size(24.dp),
                    tint = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Spacer(Modifier.width(40.dp))
        }
    }
}

@Composable
private fun UpdatePage(
    state: AppUpdateState,
    hasPendingUpdate: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        LumeLogoMark(Modifier.size(76.dp))
        Text(stringResource(R.string.product_name), style = MaterialTheme.typography.headlineMedium)
        Text(
            BuildConfig.VERSION_NAME,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LumeCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
            when (state) {
                AppUpdateState.Idle -> UpdateStatusText(stringResource(R.string.update_ready_to_check))
                AppUpdateState.Checking -> UpdateStatusText(stringResource(R.string.checking_for_updates))
                AppUpdateState.UpToDate -> UpdateStatusText(
                    text = stringResource(R.string.update_up_to_date),
                    color = LumeSuccess,
                )
                is AppUpdateState.Available -> {
                    UpdateStatusText(
                        text = stringResource(R.string.new_version_available, state.update.versionName),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    state.update.releaseNotes?.let { notes ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is AppUpdateState.Downloading -> {
                    UpdateStatusText(stringResource(R.string.downloading_update, state.progress))
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { state.progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is AppUpdateState.ReadyToInstall -> {
                    UpdateStatusText(
                        text = stringResource(R.string.update_ready_to_install, state.update.versionName),
                        color = LumeSuccess,
                    )
                }
                is AppUpdateState.Error -> UpdateStatusText(
                    text = updateErrorText(state.reason),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        val checking = state == AppUpdateState.Checking
        val downloading = state is AppUpdateState.Downloading
        Button(
            onClick = {
                when (state) {
                    is AppUpdateState.Available -> onDownload()
                    is AppUpdateState.ReadyToInstall -> onInstall()
                    else -> onCheck()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !checking && !downloading,
        ) {
            when {
                checking || downloading -> CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                state is AppUpdateState.Available -> Icon(Icons.Outlined.Download, contentDescription = null)
                state is AppUpdateState.ReadyToInstall -> Icon(Icons.Outlined.SystemUpdate, contentDescription = null)
                else -> Icon(Icons.Outlined.Refresh, contentDescription = null)
            }
            Spacer(Modifier.size(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(
                        when (state) {
                            AppUpdateState.Checking -> R.string.checking_for_updates
                            is AppUpdateState.Available -> R.string.download_update
                            is AppUpdateState.Downloading -> R.string.downloading_update_short
                            is AppUpdateState.ReadyToInstall -> R.string.install_update
                            else -> R.string.check_for_updates
                        },
                    ),
                )
                if (hasPendingUpdate) UpdateBadge()
            }
        }
    }
}

@Composable
private fun UpdateBadge() {
    Box(
        modifier = Modifier
            .padding(start = 6.dp)
            .size(8.dp)
            .background(LumeDanger, CircleShape),
    )
}

@Composable
private fun UpdateStatusText(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = color)
}

@Composable
private fun updateErrorText(error: AppUpdateError): String = stringResource(
    when (error) {
        AppUpdateError.NOT_CONFIGURED -> R.string.update_error_not_configured
        AppUpdateError.NETWORK -> R.string.update_error_network
        AppUpdateError.INVALID_MANIFEST -> R.string.update_error_invalid_manifest
        AppUpdateError.DOWNLOAD_FAILED -> R.string.update_error_download
        AppUpdateError.CHECKSUM_MISMATCH -> R.string.update_error_checksum
        AppUpdateError.PACKAGE_MISMATCH -> R.string.update_error_package
        AppUpdateError.FILE_MISSING -> R.string.update_error_file_missing
    },
)

@Composable
private fun AboutPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        LumeCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LumeLogoMark(Modifier.size(64.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(R.string.product_name), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.app_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SettingsGroup {
            SettingsRow(
                title = stringResource(R.string.version),
                icon = Icons.Outlined.Info,
                iconColor = LumeBlue,
            ) { Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.labelLarge) }
            ThinDivider()
            SettingsRow(
                title = stringResource(R.string.features),
                subtitle = stringResource(R.string.key_features),
                icon = Icons.Outlined.AutoAwesome,
            )
        }
    }
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp,
    ) {
        Column(content = { content() })
    }
}

@Composable
private fun Chevron() {
    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun RowValue(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Chevron()
    }
}

@Composable
private fun <T> SelectionDialog(
    title: String,
    values: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    SystemSettingsDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                values.forEach { value ->
                    Surface(onClick = { onSelect(value) }, color = Color.Transparent) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                            .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = value == selected,
                                onClick = { onSelect(value) },
                                colors = androidx.compose.material3.RadioButtonDefaults.colors(
                                    selectedColor = LumeBlue,
                                ),
                            )
                            Text(
                                label(value),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close), color = LumeBlue) }
        },
    )
}

@Composable
private fun SystemSettingsDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
) {
    LumeGlassDialog(
        onDismissRequest = onDismissRequest,
        title = {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Normal,
                ),
                content = title,
            )
        },
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.bodyLarge,
                content = text,
            )
        },
        actions = {
            dismissButton?.invoke()
            confirmButton()
        },
    )
}

@Composable
private fun settingsPageTitle(page: SettingsPage): String = stringResource(
    when (page) {
        SettingsPage.MAIN -> R.string.settings_heading
        SettingsPage.REMINDER_METHOD -> R.string.reminder_method
        SettingsPage.IMPORTANT_RULE -> R.string.important_reminder_method
        SettingsPage.NORMAL_RULE -> R.string.normal_reminder_method
        SettingsPage.SOUND -> R.string.reminder_sound
        SettingsPage.UPDATE -> R.string.software_update
        SettingsPage.ABOUT -> R.string.about
    },
)

@Composable
private fun themeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    },
)

@Composable
private fun languageLabel(language: AppLanguage): String = stringResource(
    when (language) {
        AppLanguage.SYSTEM -> R.string.language_system
        AppLanguage.SIMPLIFIED_CHINESE -> R.string.language_simplified
        AppLanguage.TRADITIONAL_CHINESE -> R.string.language_traditional
        AppLanguage.ENGLISH -> R.string.language_english
    },
)

@Composable
private fun soundLabel(sound: ReminderSound): String = stringResource(
    when (sound) {
        ReminderSound.SYSTEM_NOTIFICATION -> R.string.sound_system_notification
        ReminderSound.SYSTEM_RINGTONE -> R.string.sound_system_ringtone
        ReminderSound.SYSTEM_ALARM -> R.string.sound_system_alarm
        ReminderSound.SILENT -> R.string.sound_silent
    },
)

private fun soundIcon(sound: ReminderSound): ImageVector = when (sound) {
    ReminderSound.SYSTEM_NOTIFICATION -> Icons.AutoMirrored.Outlined.VolumeUp
    ReminderSound.SYSTEM_RINGTONE -> Icons.Outlined.PhoneInTalk
    ReminderSound.SYSTEM_ALARM -> Icons.Outlined.Alarm
    ReminderSound.SILENT -> Icons.AutoMirrored.Outlined.VolumeOff
}

@Composable
private fun soundColor(sound: ReminderSound): Color = when (sound) {
    ReminderSound.SYSTEM_NOTIFICATION -> LumeBlue
    ReminderSound.SYSTEM_RINGTONE -> MaterialTheme.colorScheme.primary
    ReminderSound.SYSTEM_ALARM -> LumeWarning
    ReminderSound.SILENT -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun systemSoundUri(sound: ReminderSound): Uri? = when (sound) {
    ReminderSound.SYSTEM_NOTIFICATION -> android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
    ReminderSound.SYSTEM_RINGTONE -> android.provider.Settings.System.DEFAULT_RINGTONE_URI
    ReminderSound.SYSTEM_ALARM -> android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI
    ReminderSound.SILENT -> null
}

private fun resolvedSystemSoundUri(context: Context, sound: ReminderSound): Uri? {
    val type = when (sound) {
        ReminderSound.SYSTEM_NOTIFICATION -> RingtoneManager.TYPE_NOTIFICATION
        ReminderSound.SYSTEM_RINGTONE -> RingtoneManager.TYPE_RINGTONE
        ReminderSound.SYSTEM_ALARM -> RingtoneManager.TYPE_ALARM
        ReminderSound.SILENT -> return null
    }
    return RingtoneManager.getActualDefaultRingtoneUri(context, type) ?: systemSoundUri(sound)
}

private fun previewAudioAttributes(sound: ReminderSound): AudioAttributes =
    AudioAttributes.Builder()
        .setUsage(
            when (sound) {
                ReminderSound.SYSTEM_NOTIFICATION -> AudioAttributes.USAGE_NOTIFICATION
                ReminderSound.SYSTEM_RINGTONE -> AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                ReminderSound.SYSTEM_ALARM -> AudioAttributes.USAGE_ALARM
                ReminderSound.SILENT -> AudioAttributes.USAGE_UNKNOWN
            },
        )
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
