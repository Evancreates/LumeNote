package com.lumenote.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.data.preferences.AppSettings
import com.lumenote.app.reminder.reminderLimit
import com.lumenote.app.ui.components.CompactActionButton
import com.lumenote.app.ui.components.EmptyState
import com.lumenote.app.ui.components.IconCircle
import com.lumenote.app.ui.components.LumeBackground
import com.lumenote.app.ui.components.LumeGlassDialog
import com.lumenote.app.ui.components.LumeCard
import com.lumenote.app.ui.components.lumeGlassPanel
import com.lumenote.app.ui.components.lumeGlassSource
import com.lumenote.app.ui.components.SectionHeader
import com.lumenote.app.ui.components.ThinDivider
import com.lumenote.app.ui.theme.LumeDanger
import com.lumenote.app.ui.theme.LumeSuccess
import com.lumenote.app.ui.theme.LumeWarning
import com.lumenote.app.ui.util.categoryLabel
import com.lumenote.app.ui.util.formatDateTime
import com.lumenote.app.ui.util.formatReminderDay
import com.lumenote.app.ui.util.formatTime
import com.lumenote.app.ui.util.repeatLabel

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ReminderDetailScreen(
    reminder: Reminder?,
    settings: AppSettings,
    archived: Boolean,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onReschedule: (String, Boolean) -> Unit,
    onComplete: (String) -> Unit,
    onSnooze: (String) -> Unit,
    onStop: (String) -> Unit,
    onCancel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCompleteDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

    LumeBackground(modifier = modifier.lumeGlassSource("detail-content")) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text(stringResource(R.string.reminder_details)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        if (reminder?.isOpen == true && !archived) {
                            IconButton(onClick = { showCancelDialog = true }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    stringResource(R.string.cancel_reminder),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    },
                )
            },
        ) { padding ->
            if (reminder == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(stringResource(R.string.reminder_not_found))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    ReminderHero(reminder, settings)
                    ReminderActions(
                        reminder = reminder,
                        archived = archived,
                        onComplete = { showCompleteDialog = true },
                        onSnooze = {
                            onSnooze(reminder.id)
                            onBack()
                        },
                        onStop = {
                            onStop(reminder.id)
                            onBack()
                        },
                        onEdit = { onEdit(reminder.id) },
                        onReschedule = { onReschedule(reminder.id, archived) },
                    )
                    ReminderDetailsCard(reminder)
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }

    if (showCompleteDialog && reminder != null) {
        LumeGlassDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = {
                Text(
                    stringResource(R.string.complete_confirm_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Normal,
                )
            },
            content = {
                Text(
                    reminder.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            actions = {
                TextButton(onClick = { showCompleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
                TextButton(onClick = {
                    onComplete(reminder.id)
                    showCompleteDialog = false
                    onBack()
                }) { Text(stringResource(R.string.action_confirm)) }
            },
        )
    }

    if (showCancelDialog && reminder != null) {
        LumeGlassDialog(
            onDismissRequest = { showCancelDialog = false },
            title = {
                Text(
                    stringResource(R.string.delete_reminder),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Normal,
                )
            },
            content = {
                Text(
                    stringResource(R.string.delete_reminder_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            actions = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
                TextButton(onClick = {
                    onCancel(reminder.id)
                    showCancelDialog = false
                    onBack()
                }) { Text(stringResource(R.string.action_confirm), color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

@Composable
private fun ReminderHero(reminder: Reminder, settings: AppSettings) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconCircle(Icons.Outlined.NotificationsActive, statusColor(reminder), size = 72)
        Text(
            reminder.title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            "${formatReminderDay(reminder.triggerTime)} · ${formatTime(reminder.triggerTime)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val color = statusColor(reminder)
        Text(
            statusPillText(reminder, settings),
            modifier = Modifier
                .background(color.copy(alpha = 0.12f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
private fun ReminderActions(
    reminder: Reminder,
    archived: Boolean,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onStop: () -> Unit,
    onEdit: () -> Unit,
    onReschedule: () -> Unit,
) {
    if (archived) {
        LumeCard(modifier = Modifier.fillMaxWidth(), padding = 12, cornerRadius = 16) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.size(7.dp))
                Text(
                    stringResource(R.string.archived),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (reminder.status != ReminderStatus.CANCELLED) {
                Spacer(Modifier.height(10.dp))
                Button(onClick = onReschedule, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.size(7.dp))
                    Text(stringResource(R.string.reschedule_reminder))
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (reminder.isOpen) {
                CompactActionButton(
                    stringResource(R.string.action_complete),
                    Icons.Outlined.Check,
                    LumeSuccess,
                    onComplete,
                )
            }
            if (reminder.status == ReminderStatus.TRIGGERED) {
                CompactActionButton(
                    stringResource(R.string.action_snooze_short),
                    Icons.Outlined.Snooze,
                    LumeWarning,
                    onSnooze,
                )
                CompactActionButton(
                    stringResource(R.string.action_stop_short),
                    Icons.Outlined.Stop,
                    LumeDanger,
                    onStop,
                )
            }
            Spacer(Modifier.weight(1f))
            val overdue = reminder.status == ReminderStatus.OVERDUE
            CompactActionButton(
                title = stringResource(if (overdue) R.string.reschedule_reminder else R.string.action_edit),
                icon = if (overdue) Icons.Outlined.Refresh else Icons.Outlined.Edit,
                color = MaterialTheme.colorScheme.primary,
                onClick = if (overdue) onReschedule else onEdit,
            )
        }
    }
}

@Composable
private fun ReminderDetailsCard(reminder: Reminder) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(stringResource(R.string.details), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 0.dp,
        ) {
            Column {
                DetailRow(stringResource(R.string.field_category), categoryLabel(reminder.category))
                ThinDivider()
                DetailRow(stringResource(R.string.field_reminder_time), formatDateTime(reminder.triggerTime))
                reminder.deadlineTime?.let {
                    ThinDivider()
                    DetailRow(stringResource(R.string.field_deadline_time), formatDateTime(it))
                } ?: reminder.eventTime?.let {
                    ThinDivider()
                    DetailRow(stringResource(R.string.field_event_time), formatDateTime(it))
                }
                ThinDivider()
                DetailRow(
                    stringResource(R.string.field_importance),
                    stringResource(
                        if (reminder.importance == ReminderImportance.IMPORTANT) {
                            R.string.importance_important
                        } else {
                            R.string.importance_normal
                        },
                    ),
                )
                reminder.location?.takeIf { it.isNotBlank() }?.let {
                    ThinDivider()
                    DetailRow(stringResource(R.string.field_location), it)
                }
                ThinDivider()
                DetailRow(stringResource(R.string.field_repeat), repeatLabel(reminder.repeatRule))
                ThinDivider()
                DetailRow(stringResource(R.string.created_at), formatDateTime(reminder.createdAt))
                if (reminder.rawText != reminder.title) {
                    ThinDivider()
                    DetailRow(stringResource(R.string.field_original_text), reminder.rawText)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun statusPillText(reminder: Reminder, settings: AppSettings): String = when (reminder.status) {
    ReminderStatus.PENDING,
    ReminderStatus.READY -> stringResource(R.string.upcoming_reminder)
    ReminderStatus.TRIGGERED -> stringResource(
        R.string.reminders_sent_format,
        maxOf(reminder.nagCount, 1).coerceAtMost(reminder.reminderLimit(settings)),
        reminder.reminderLimit(settings),
    )
    ReminderStatus.OVERDUE -> stringResource(R.string.status_overdue)
    ReminderStatus.ACKNOWLEDGED -> stringResource(R.string.status_acknowledged)
    ReminderStatus.COMPLETED -> stringResource(R.string.status_completed)
    ReminderStatus.CANCELLED -> stringResource(R.string.status_cancelled)
}

@Composable
private fun statusColor(reminder: Reminder): Color = when (reminder.status) {
    ReminderStatus.PENDING,
    ReminderStatus.READY -> MaterialTheme.colorScheme.primary
    ReminderStatus.TRIGGERED -> LumeDanger
    ReminderStatus.OVERDUE -> LumeWarning
    ReminderStatus.ACKNOWLEDGED -> MaterialTheme.colorScheme.onSurfaceVariant
    ReminderStatus.COMPLETED -> LumeSuccess
    ReminderStatus.CANCELLED -> MaterialTheme.colorScheme.error
}
