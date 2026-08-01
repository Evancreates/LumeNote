package com.lumenote.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.ui.LumeNoteUiState
import com.lumenote.app.ui.components.CompactActionButton
import com.lumenote.app.ui.components.CountedSectionHeader
import com.lumenote.app.ui.components.EmptyState
import com.lumenote.app.ui.components.IconCircle
import com.lumenote.app.ui.components.ImportanceBadge
import com.lumenote.app.ui.components.LumeBackground
import com.lumenote.app.ui.components.LumeGlassDialog
import com.lumenote.app.ui.components.LumeBackgroundVariant
import com.lumenote.app.ui.components.lumeGlassPanel
import com.lumenote.app.ui.components.lumeGlassSource
import com.lumenote.app.ui.components.PageHeader
import com.lumenote.app.ui.components.ReminderTimeSummary
import com.lumenote.app.ui.components.ThinDivider
import com.lumenote.app.ui.components.categoryIcon
import com.lumenote.app.ui.components.categoryColor
import com.lumenote.app.ui.theme.LumeDanger
import com.lumenote.app.ui.theme.LumeSuccess
import com.lumenote.app.ui.theme.LumeWarning
import com.lumenote.app.ui.util.formatHeaderDate
import com.lumenote.app.ui.util.formatReminderDay
import com.lumenote.app.ui.util.formatTime
import com.lumenote.app.reminder.isAlertingAt
import com.lumenote.app.reminder.isPastUnresolvedAt
import com.lumenote.app.reminder.reminderLimit
import java.time.ZoneId
import kotlinx.coroutines.delay

@Composable
fun TodayScreen(
    state: LumeNoteUiState,
    temporarilyHiddenReminderId: String? = null,
    onQuickEntry: (String) -> Unit,
    onOpenReminder: (String) -> Unit,
    onComplete: (String) -> Unit,
    onSnooze: (String) -> Unit,
    onStop: (String) -> Unit,
    onToggleImportance: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var quickText by rememberSaveable { mutableStateOf("") }
    var completionCandidate by rememberSaveable { mutableStateOf<String?>(null) }
    var snoozeNoticeSequence by rememberSaveable { mutableIntStateOf(0) }
    var showSnoozeNotice by rememberSaveable { mutableStateOf(false) }
    val zoneId = ZoneId.systemDefault()
    val today = state.now.atZone(zoneId).toLocalDate()
    val visibleReminders = state.reminders.filter { it.id != temporarilyHiddenReminderId }
    val active = visibleReminders
        .filter { it.isAlertingAt(state.settings, state.now) }
        .sortedBy { it.triggerTime }
    val timeline = visibleReminders
        .filter {
            it.isScheduled && it.triggerTime.isAfter(state.now) &&
                it.triggerTime.atZone(zoneId).toLocalDate() == today
        }
        .sortedBy { it.triggerTime }
    val overdue = visibleReminders
        .filter {
            // Today must never become an all-history inbox. Older overdue reminders
            // remain available in Review/History; this section is only for items
            // whose reminder time falls on the current calendar day.
            it.triggerTime.atZone(zoneId).toLocalDate() == today &&
                (
                    it.status == ReminderStatus.OVERDUE ||
                        it.isPastUnresolvedAt(state.settings, state.now)
                    )
        }
        .sortedBy { it.triggerTime }
    val completed = visibleReminders
        .filter {
            it.status == ReminderStatus.COMPLETED &&
                !it.triggerTime.isAfter(state.now) &&
                // A task from an earlier day remains in Review even if the user
                // completes it today. The Today tab contains today's calendar work.
                it.triggerTime.atZone(zoneId).toLocalDate() == today
        }
        .sortedByDescending { it.completedAt ?: it.triggerTime }

    LaunchedEffect(snoozeNoticeSequence) {
        if (snoozeNoticeSequence == 0) return@LaunchedEffect
        showSnoozeNotice = true
        delay(1_000)
        showSnoozeNotice = false
    }

    LumeBackground(modifier = modifier, variant = LumeBackgroundVariant.LAVENDER) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .lumeGlassSource("today-content"),
                contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    PageHeader(
                        title = stringResource(R.string.today_heading),
                        subtitle = formatHeaderDate(state.now, state.settings.language),
                    )
                }
                item {
                    ReminderSection(
                        title = stringResource(R.string.section_active),
                        count = active.size,
                        color = LumeDanger,
                        emptyText = stringResource(R.string.no_active_alerts),
                        emptyIcon = Icons.Outlined.AlarmOff,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            active.forEach { reminder ->
                                ActiveReminderCard(
                                    reminder = reminder,
                                    reminderLimit = reminder.reminderLimit(state.settings),
                                    onOpen = { onOpenReminder(reminder.id) },
                                    onComplete = { completionCandidate = reminder.id },
                                    onSnooze = {
                                        onSnooze(reminder.id)
                                        snoozeNoticeSequence += 1
                                    },
                                    onStop = { onStop(reminder.id) },
                                    onToggleImportance = { onToggleImportance(reminder.id) },
                                )
                            }
                        }
                    }
                }
                item {
                    ReminderSection(
                        title = stringResource(R.string.section_timeline),
                        count = timeline.size,
                        color = MaterialTheme.colorScheme.primary,
                        emptyText = stringResource(R.string.no_upcoming),
                        emptyIcon = Icons.Outlined.CalendarMonth,
                    ) {
                        TimelineCard(
                            reminders = timeline,
                            onOpenReminder = onOpenReminder,
                            onToggleImportance = onToggleImportance,
                        )
                    }
                }
                if (overdue.isNotEmpty()) {
                    item {
                        ReminderSection(
                            title = stringResource(R.string.section_overdue),
                            count = overdue.size,
                            color = LumeWarning,
                            emptyText = stringResource(R.string.no_overdue),
                            emptyIcon = Icons.Outlined.Schedule,
                        ) {
                            OverdueCard(
                                reminders = overdue,
                                onOpenReminder = onOpenReminder,
                                onToggleImportance = onToggleImportance,
                            )
                        }
                    }
                }
                if (completed.isNotEmpty()) {
                    item {
                        ReminderSection(
                            title = stringResource(R.string.section_completed),
                            count = completed.size,
                            color = LumeSuccess,
                            emptyText = stringResource(R.string.no_completed_today),
                            emptyIcon = Icons.Outlined.CheckCircle,
                        ) {
                            CompletedCard(reminders = completed, onOpenReminder = onOpenReminder)
                        }
                    }
                }
            }

            QuickComposer(
                value = quickText,
                onValueChange = { quickText = it },
                onSubmit = {
                    onQuickEntry(quickText.trim())
                    if (quickText.isNotBlank()) quickText = ""
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
            AnimatedVisibility(
                visible = showSnoozeNotice,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 72.dp),
                enter = fadeIn(tween(100)),
                exit = fadeOut(tween(180)),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 8.dp,
                ) {
                    Text(
                        text = stringResource(R.string.snooze_confirmation),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }

    val candidate = completionCandidate?.let { id -> state.reminders.firstOrNull { it.id == id } }
    if (candidate != null) {
        LumeGlassDialog(
            onDismissRequest = { completionCandidate = null },
            title = {
                Text(
                    stringResource(R.string.complete_confirm_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Normal,
                )
            },
            content = {
                Text(
                    candidate.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            actions = {
                TextButton(onClick = { completionCandidate = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
                TextButton(onClick = {
                    onComplete(candidate.id)
                    completionCandidate = null
                }) { Text(stringResource(R.string.action_confirm)) }
            },
        )
    }
}

@Composable
private fun ReminderSection(
    title: String,
    count: Int,
    color: Color,
    emptyText: String,
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CountedSectionHeader(title = title, count = count, color = color)
        if (count == 0) {
            EmptyState(text = emptyText, icon = emptyIcon)
        } else {
            content()
        }
    }
}

@Composable
private fun ActiveReminderCard(
    reminder: Reminder,
    reminderLimit: Int,
    onOpen: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onStop: () -> Unit,
    onToggleImportance: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(LumeDanger.copy(alpha = 0.12f))
            // 6 dp is about 1 mm on Android's density-independent scale. The
            // extra vertical air keeps the larger active-card type from feeling cramped.
            .padding(horizontal = 14.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IconCircle(icon = categoryIcon(reminder.category), color = categoryColor(reminder.category))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    reminder.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ReminderTimeSummary(reminder)
                reminder.location?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ImportanceBadge(importance = reminder.importance, onClick = onToggleImportance)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompactActionButton(
                title = stringResource(R.string.action_complete),
                icon = Icons.Outlined.Check,
                color = LumeSuccess,
                onClick = onComplete,
                height = 34.dp,
            )
            if (reminder.status == ReminderStatus.TRIGGERED) {
                CompactActionButton(
                    title = stringResource(R.string.action_snooze_short),
                    icon = Icons.Outlined.Snooze,
                    color = LumeWarning,
                    onClick = onSnooze,
                    height = 34.dp,
                )
            }
            CompactActionButton(
                title = stringResource(R.string.action_stop_short),
                icon = Icons.Outlined.Stop,
                color = LumeDanger,
                onClick = onStop,
                height = 34.dp,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(
                    R.string.reminders_sent_format,
                    maxOf(reminder.nagCount, 1).coerceAtMost(reminderLimit),
                    reminderLimit,
                ),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(LumeDanger, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TimelineCard(
    reminders: List<Reminder>,
    onOpenReminder: (String) -> Unit,
    onToggleImportance: (String) -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.surface,
                    ),
                ),
            ),
    ) {
        reminders.forEachIndexed { index, reminder ->
            ReminderListRow(
                reminder = reminder,
                onOpen = { onOpenReminder(reminder.id) },
                onToggleImportance = { onToggleImportance(reminder.id) },
            )
            if (index < reminders.lastIndex) {
                ThinDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            }
        }
    }
}

@Composable
private fun OverdueCard(
    reminders: List<Reminder>,
    onOpenReminder: (String) -> Unit,
    onToggleImportance: (String) -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(LumeWarning.copy(alpha = 0.16f), MaterialTheme.colorScheme.surface),
                ),
            ),
    ) {
        reminders.forEachIndexed { index, reminder ->
            ReminderListRow(
                reminder = reminder,
                iconColor = LumeWarning,
                onOpen = { onOpenReminder(reminder.id) },
                onToggleImportance = { onToggleImportance(reminder.id) },
            )
            if (index < reminders.lastIndex) ThinDivider(color = LumeWarning.copy(alpha = 0.18f))
        }
    }
}

@Composable
private fun ReminderListRow(
    reminder: Reminder,
    onOpen: () -> Unit,
    onToggleImportance: () -> Unit,
    iconColor: Color = categoryColor(reminder.category),
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconCircle(icon = categoryIcon(reminder.category), color = iconColor, size = 30)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(reminder.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ReminderTimeSummary(reminder)
        }
        ImportanceBadge(importance = reminder.importance, onClick = onToggleImportance)
    }
}

@Composable
private fun CompletedCard(
    reminders: List<Reminder>,
    onOpenReminder: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumeSuccess.copy(alpha = 0.13f)),
    ) {
        reminders.forEachIndexed { index, reminder ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenReminder(reminder.id) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconCircle(icon = Icons.Outlined.CheckCircle, color = LumeSuccess, size = 30)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(reminder.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        stringResource(
                            R.string.completed_time_format,
                            formatReminderDay(reminder.completedAt ?: reminder.triggerTime),
                            formatTime(reminder.completedAt ?: reminder.triggerTime),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ImportanceBadge(reminder.importance)
            }
            if (index < reminders.lastIndex) ThinDivider()
        }
    }
}

@Composable
private fun QuickComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .onFocusChanged { focused = it.isFocused }
                .lumeGlassPanel(
                    shape = RoundedCornerShape(26.dp),
                    topAlpha = 0.96f,
                    bottomAlpha = 0.93f,
                    outlineAlpha = 0f,
                    elevation = 12.dp,
                )
                .border(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
                    shape = RoundedCornerShape(26.dp),
                ),
            placeholder = {
                Text(
                    text = stringResource(
                        if (focused) R.string.quick_entry_hint_focused else R.string.quick_entry_hint_idle,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = if (focused) 0.42f else 0.68f,
                    ),
                    maxLines = 1,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSubmit() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        Surface(
            onClick = onSubmit,
            modifier = Modifier
                .size(52.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.quick_entry_action),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}
