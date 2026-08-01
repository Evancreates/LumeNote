package com.lumenote.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.ui.LumeNoteUiState
import com.lumenote.app.ui.components.EmptyState
import com.lumenote.app.ui.components.FilterPill
import com.lumenote.app.ui.components.IconCircle
import com.lumenote.app.ui.components.ImportanceBadge
import com.lumenote.app.ui.components.LumeBackground
import com.lumenote.app.ui.components.LumeBackgroundVariant
import com.lumenote.app.ui.components.LumeGlassDialog
import com.lumenote.app.ui.components.lumeGlassSource
import com.lumenote.app.ui.components.PageHeader
import com.lumenote.app.ui.components.ReminderTimeSummary
import com.lumenote.app.ui.components.ThinDivider
import com.lumenote.app.ui.components.categoryColor
import com.lumenote.app.ui.components.categoryIcon
import com.lumenote.app.ui.util.formatScheduleDay
import com.lumenote.app.ui.util.formatFullDate
import java.time.LocalDate
import java.time.ZoneId

private enum class ScheduleFilter { ALL, IMPORTANT, NORMAL }

@Composable
fun ScheduleScreen(
    state: LumeNoteUiState,
    onOpenReminder: (String) -> Unit,
    onToggleImportance: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable { mutableStateOf(ScheduleFilter.ALL) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var collapsedDays by remember { mutableStateOf(setOf<LocalDate>()) }
    var reminderToDelete by remember { mutableStateOf<Reminder?>(null) }
    val zoneId = ZoneId.systemDefault()
    val reminders = state.reminders
        .asSequence()
        .filter { it.isScheduled && it.triggerTime.isAfter(state.now) }
        .filter {
            when (filter) {
                ScheduleFilter.ALL -> true
                ScheduleFilter.IMPORTANT -> it.importance == ReminderImportance.IMPORTANT
                ScheduleFilter.NORMAL -> it.importance == ReminderImportance.NORMAL
            }
        }
        .filter { reminder ->
            val keywords = searchText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            keywords.isEmpty() || keywords.all { reminder.title.contains(it, ignoreCase = true) }
        }
        .sortedBy { it.triggerTime }
        .toList()
    val grouped = reminders.groupBy { it.triggerTime.atZone(zoneId).toLocalDate() }

    LumeBackground(
        modifier = modifier.lumeGlassSource("schedule-content"),
        variant = LumeBackgroundVariant.LAVENDER,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    PageHeader(title = stringResource(R.string.schedule_heading)) {
                        Surface(
                            onClick = {
                                isSearching = !isSearching
                                if (!isSearching) searchText = ""
                            },
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSearching) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.cd_search),
                                    modifier = Modifier.size(29.dp),
                                )
                            }
                        }
                    }
                }
                item {
                    AnimatedVisibility(
                        visible = isSearching,
                        enter = fadeIn() + slideInVertically { -it / 3 },
                        exit = fadeOut() + slideOutVertically { -it / 3 },
                    ) {
                        SearchField(value = searchText, onValueChange = { searchText = it })
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ScheduleFilter.entries.forEach { item ->
                            FilterPill(
                                title = stringResource(
                                    when (item) {
                                        ScheduleFilter.ALL -> R.string.filter_all
                                        ScheduleFilter.IMPORTANT -> R.string.filter_important
                                        ScheduleFilter.NORMAL -> R.string.filter_normal
                                    },
                                ),
                                selected = filter == item,
                                onClick = { filter = item },
                            )
                        }
                    }
                }

                if (reminders.isEmpty()) {
                    item {
                        EmptyState(
                            text = stringResource(
                                when (filter) {
                                    ScheduleFilter.ALL -> R.string.no_upcoming
                                    ScheduleFilter.IMPORTANT -> R.string.no_important_reminders
                                    ScheduleFilter.NORMAL -> R.string.no_normal_reminders
                                },
                            ),
                            icon = Icons.Outlined.CalendarMonth,
                        )
                    }
                } else {
                    grouped.forEach { (day, dayReminders) ->
                        item(key = day.toEpochDay()) {
                            ScheduleDayGroup(
                                day = day,
                                reminders = dayReminders,
                                collapsed = day in collapsedDays,
                                onToggleCollapsed = {
                                    collapsedDays = if (day in collapsedDays) {
                                        collapsedDays - day
                                    } else {
                                        collapsedDays + day
                                    }
                                },
                                onOpenReminder = onOpenReminder,
                                onToggleImportance = onToggleImportance,
                                onDeleteReminder = { reminderToDelete = it },
                            )
                        }
                    }
                }
            }
        }
    }
    reminderToDelete?.let { reminder ->
        LumeGlassDialog(
            onDismissRequest = { reminderToDelete = null },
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
                TextButton(onClick = { reminderToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
                TextButton(
                    onClick = {
                        onDeleteReminder(reminder.id)
                        reminderToDelete = null
                    },
                ) {
                    Text(stringResource(R.string.delete_reminder), color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_placeholder)) },
        leadingIcon = {
            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(28.dp))
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_clear))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun ScheduleDayGroup(
    day: LocalDate,
    reminders: List<Reminder>,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onOpenReminder: (String) -> Unit,
    onToggleImportance: (String) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
) {
    Column(
        modifier = Modifier.animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatScheduleDay(day),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = formatFullDate(day),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = onToggleCollapsed,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    if (collapsed) Icons.Outlined.ChevronRight else Icons.Outlined.ExpandMore,
                    contentDescription = stringResource(R.string.action_expand_collapse),
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!collapsed) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 0.dp,
            ) {
                Column {
                    reminders.forEachIndexed { index, reminder ->
                        ScheduleRow(
                            reminder = reminder,
                            onOpen = { onOpenReminder(reminder.id) },
                            onToggleImportance = { onToggleImportance(reminder.id) },
                            onDelete = { onDeleteReminder(reminder) },
                        )
                        if (index < reminders.lastIndex) ThinDivider()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduleRow(
    reminder: Reminder,
    onOpen: () -> Unit,
    onToggleImportance: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClick = onDelete)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconCircle(
            icon = categoryIcon(reminder.category),
            color = categoryColor(reminder.category),
            size = 32,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                reminder.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ReminderTimeSummary(reminder)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ImportanceBadge(reminder.importance, onClick = onToggleImportance)
            if (reminder.isRecurring) {
                Text(
                    text = stringResource(R.string.recurring_short),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
