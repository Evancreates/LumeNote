package com.lumenote.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.ui.LumeNoteUiState
import com.lumenote.app.ui.components.EmptyState
import com.lumenote.app.ui.components.IconCircle
import com.lumenote.app.ui.components.ImportanceBadge
import com.lumenote.app.ui.components.LumeBackground
import com.lumenote.app.ui.components.LumeBackgroundVariant
import com.lumenote.app.ui.components.LumeCard
import com.lumenote.app.ui.components.LumeGlassDialog
import com.lumenote.app.ui.components.LumeDatePickerDialog
import com.lumenote.app.ui.components.lumeGlassPanel
import com.lumenote.app.ui.components.lumeGlassSource
import com.lumenote.app.ui.components.LumeSegmentedControl
import com.lumenote.app.ui.components.MetricTile
import com.lumenote.app.ui.components.StatusBadge
import com.lumenote.app.ui.components.ThinDivider
import com.lumenote.app.ui.components.categoryIcon
import com.lumenote.app.ui.components.categoryColor
import com.lumenote.app.ui.theme.LumeBlue
import com.lumenote.app.ui.theme.LumeDanger
import com.lumenote.app.ui.theme.LumeSuccess
import com.lumenote.app.ui.theme.LumeWarning
import com.lumenote.app.ui.util.formatFullDate
import com.lumenote.app.ui.util.formatMonthTitle
import com.lumenote.app.ui.util.formatReminderDay
import com.lumenote.app.ui.util.formatTime
import com.lumenote.app.ui.util.categoryLabel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.WeekFields
import kotlin.math.roundToInt

private enum class RecordsMode { HISTORY, INSIGHTS }
private enum class InsightRange {
    TODAY,
    LAST_SEVEN_DAYS,
    LAST_MONTH,
    LAST_THREE_MONTHS,
    THIS_YEAR,
    CUSTOM,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    state: LumeNoteUiState,
    onBack: () -> Unit,
    onOpenReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by rememberSaveable { mutableStateOf(RecordsMode.HISTORY) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var selectedDayEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    var monthValue by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var reminderToDelete by remember { mutableStateOf<Reminder?>(null) }
    val history = state.reminders.filter { it.isHistoryItem }.sortedByDescending { it.triggerTime }

    LumeBackground(
        modifier = modifier.lumeGlassSource("records-content"),
        variant = LumeBackgroundVariant.LAVENDER,
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text(stringResource(R.string.records_heading)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            isSearching = !isSearching
                            if (!isSearching) searchText = ""
                        }) {
                            Icon(
                                if (isSearching) Icons.Outlined.Close else Icons.Outlined.Search,
                                stringResource(R.string.cd_search),
                                modifier = Modifier.size(29.dp),
                            )
                        }
                    },
                )
            },
        ) { scaffoldPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding),
                contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    AnimatedVisibility(visible = isSearching) {
                        RecordSearchField(searchText, onValueChange = { searchText = it })
                    }
                }
                item {
                    LumeSegmentedControl(
                        labels = listOf(
                            stringResource(R.string.records_history),
                            stringResource(R.string.records_insights),
                        ),
                        selectedIndex = mode.ordinal,
                        onSelected = { mode = RecordsMode.entries[it] },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (mode == RecordsMode.HISTORY) {
                    if (history.isEmpty()) {
                        item { EmptyState(stringResource(R.string.records_empty), icon = Icons.Outlined.Schedule) }
                    } else {
                        val selectedDay = selectedDayEpoch?.let(LocalDate::ofEpochDay)
                        val filtered = history.filter { reminder ->
                            val matchesQuery = searchText.isBlank() ||
                                reminder.title.contains(searchText.trim(), ignoreCase = true) ||
                                reminder.rawText.contains(searchText.trim(), ignoreCase = true)
                            val reminderDay = reminder.triggerTime.atZone(ZoneId.systemDefault()).toLocalDate()
                            matchesQuery && (selectedDay == null || reminderDay == selectedDay)
                        }
                        val recordDays = history
                            .filter {
                                searchText.isBlank() || it.title.contains(searchText.trim(), ignoreCase = true) ||
                                    it.rawText.contains(searchText.trim(), ignoreCase = true)
                            }
                            .map { it.triggerTime.atZone(ZoneId.systemDefault()).toLocalDate() }
                            .toSet()
                        item {
                            HistoryCalendar(
                                month = YearMonth.parse(monthValue),
                                selectedDay = selectedDay,
                                recordDays = recordDays,
                                onPreviousMonth = { monthValue = YearMonth.parse(monthValue).minusMonths(1).toString() },
                                onNextMonth = { monthValue = YearMonth.parse(monthValue).plusMonths(1).toString() },
                                onSelectDay = { selectedDayEpoch = it.toEpochDay() },
                                onClearSelection = { selectedDayEpoch = null },
                            )
                        }
                        if (filtered.isEmpty()) {
                            item { EmptyState(stringResource(R.string.records_empty), icon = Icons.Outlined.Search) }
                        } else {
                            filtered
                                .groupBy { it.triggerTime.atZone(ZoneId.systemDefault()).toLocalDate() }
                                .toSortedMap(compareByDescending { it })
                                .forEach { (day, reminders) ->
                                    item(key = "history-${day.toEpochDay()}") {
                                        HistoryDayGroup(
                                            day = day,
                                            reminders = reminders,
                                            onOpenReminder = onOpenReminder,
                                            onDeleteReminder = { reminderToDelete = it },
                                        )
                                    }
                                }
                        }
                    }
                } else {
                    item {
                        InsightsPanel(reminders = state.reminders, now = state.now)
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
private fun RecordSearchField(value: String, onValueChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_placeholder)) },
        leadingIcon = {
            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(28.dp))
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
private fun HistoryCalendar(
    month: YearMonth,
    selectedDay: LocalDate?,
    recordDays: Set<LocalDate>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onClearSelection: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val weekdays = (0 until 7).map { firstDay.plus(it.toLong()) }
    val firstDate = month.atDay(1)
    val leading = (firstDate.dayOfWeek.value - firstDay.value + 7) % 7
    val cells = List<LocalDate?>(leading) { null } + (1..month.lengthOfMonth()).map(month::atDay)

    LumeCard(padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Outlined.ChevronLeft, stringResource(R.string.previous_month))
            }
            Spacer(Modifier.weight(1f))
            Text(formatMonthTitle(month), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Outlined.ChevronRight, stringResource(R.string.next_month))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { weekday ->
                Text(
                    text = weekdayShortName(weekday),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        CalendarDay(
                            day = day,
                            hasRecord = day in recordDays,
                            selected = day == selectedDay,
                            onClick = { onSelectDay(day) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f).aspectRatio(1f)) }
            }
        }
        if (selectedDay != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = onClearSelection,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    stringResource(R.string.filter_all),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun CalendarDay(
    day: LocalDate,
    hasRecord: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = when {
            selected -> Color.White
            hasRecord -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .background(
                        if (hasRecord) {
                            if (selected) Color.White else MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun weekdayShortName(dayOfWeek: DayOfWeek): String {
    val locale = LocalConfiguration.current.locales[0]
    return dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT_STANDALONE, locale)
}

@Composable
private fun HistoryDayGroup(
    day: LocalDate,
    reminders: List<Reminder>,
    onOpenReminder: (String) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(formatFullDate(day), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 0.dp,
        ) {
            Column {
                reminders.forEachIndexed { index, reminder ->
                    HistoryRow(
                        reminder = reminder,
                        onClick = { onOpenReminder(reminder.id) },
                        onDelete = { onDeleteReminder(reminder) },
                    )
                    if (index < reminders.lastIndex) ThinDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(reminder: Reminder, onClick: () -> Unit, onDelete: () -> Unit) {
    val color = when (reminder.status) {
        ReminderStatus.COMPLETED -> LumeSuccess
        ReminderStatus.OVERDUE -> LumeWarning
        ReminderStatus.CANCELLED,
        ReminderStatus.ACKNOWLEDGED -> LumeDanger
        else -> LumeBlue
    }
    Surface(color = Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onDelete)
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconCircle(categoryIcon(reminder.category), color, size = 32)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StatusBadge(reminder.status)
                    Text(
                        "${formatReminderDay(reminder.triggerTime)} ${formatTime(reminder.triggerTime)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ImportanceBadge(reminder.importance)
        }
    }
}

@Composable
private fun InsightsPanel(reminders: List<Reminder>, now: Instant) {
    var range by rememberSaveable { mutableStateOf(InsightRange.LAST_MONTH) }
    var customStartEpoch by rememberSaveable { mutableStateOf(LocalDate.now().minusDays(7).toEpochDay()) }
    var customEndEpoch by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var rangeMenuExpanded by remember { mutableStateOf(false) }
    val zone = ZoneId.systemDefault()
    val today = now.atZone(zone).toLocalDate()
    val customStart = LocalDate.ofEpochDay(customStartEpoch)
    val customEnd = LocalDate.ofEpochDay(customEndEpoch)
    val (start, endExclusive) = insightInterval(range, today, customStart, customEnd, zone)
    val periodReminders = reminders.filter { !it.createdAt.isBefore(start) && it.createdAt.isBefore(endExclusive) }
    val completed = periodReminders.count { it.status == ReminderStatus.COMPLETED }
    val overdue = periodReminders.count { it.status == ReminderStatus.OVERDUE }
    val completionRate = if (periodReminders.isEmpty()) 0 else (completed * 100f / periodReminders.size).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Surface(
                onClick = { rangeMenuExpanded = true },
                // Let the selector follow its current label instead of reserving a
                // wide empty capsule for short choices such as "自定义".
                modifier = Modifier.widthIn(max = 260.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                ),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(insightRangeTitle(range), style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            DropdownMenu(
                expanded = rangeMenuExpanded,
                onDismissRequest = { rangeMenuExpanded = false },
                modifier = Modifier
                    .widthIn(min = 156.dp, max = 184.dp)
                    .lumeGlassPanel(RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                InsightRange.entries.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                insightRangeTitle(item),
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                            )
                        },
                        onClick = {
                            range = item
                            rangeMenuExpanded = false
                        },
                    )
                }
            }
        }

        if (range == InsightRange.CUSTOM) {
            CustomDateRange(
                start = customStart,
                end = customEnd,
                onStartChange = { customStartEpoch = it.toEpochDay() },
                onEndChange = { customEndEpoch = it.toEpochDay() },
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile(periodReminders.size.toString(), stringResource(R.string.metric_created), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            MetricTile(completed.toString(), stringResource(R.string.metric_completed), LumeSuccess, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile(overdue.toString(), stringResource(R.string.metric_overdue), LumeWarning, Modifier.weight(1f))
            MetricTile("$completionRate%", stringResource(R.string.metric_completion_rate), LumeBlue, Modifier.weight(1f))
        }

        if (periodReminders.isEmpty()) {
            EmptyState(stringResource(R.string.no_insights), icon = Icons.Outlined.Lightbulb)
        } else {
            LumeCard {
                Text(stringResource(R.string.task_distribution), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                val distribution = distribution(periodReminders)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    distribution.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { slice ->
                                DistributionLegend(
                                    slice = slice,
                                    total = periodReminders.size,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomDateRange(
    start: LocalDate,
    end: LocalDate,
    onStartChange: (LocalDate) -> Unit,
    onEndChange: (LocalDate) -> Unit,
) {
    var chooseStart by remember { mutableStateOf(false) }
    var chooseEnd by remember { mutableStateOf(false) }
    LumeCard(padding = 0) {
        SettingsDateRow(stringResource(R.string.start_date), start) {
            chooseStart = true
        }
        ThinDivider()
        SettingsDateRow(stringResource(R.string.end_date), end) {
            chooseEnd = true
        }
    }
    if (chooseStart) {
        LumeDatePickerDialog(
            initialDate = start,
            onDismiss = { chooseStart = false },
            onConfirm = { date ->
                onStartChange(date)
                chooseStart = false
            },
        )
    }
    if (chooseEnd) {
        LumeDatePickerDialog(
            initialDate = end,
            onDismiss = { chooseEnd = false },
            onConfirm = { date ->
                onEndChange(date)
                chooseEnd = false
            },
        )
    }
}

@Composable
private fun SettingsDateRow(title: String, date: LocalDate, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            Text(formatFullDate(date), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DistributionLegend(
    slice: CategoryDistribution,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val color = categoryColor(slice.category)
    Row(
        modifier = modifier
            .height(42.dp)
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(
            categoryLabel(slice.category),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.widthIn(max = 80.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = slice.count.toString(),
            modifier = Modifier
                .background(color.copy(alpha = 0.12f), CircleShape)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Text(
            percent(slice.count, total),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
    }
}

private data class CategoryDistribution(
    val category: ReminderCategory,
    val count: Int,
)

private fun distribution(reminders: List<Reminder>): List<CategoryDistribution> =
    ReminderCategory.entries.map { category ->
        CategoryDistribution(category, reminders.count { it.category == category })
    }.filter { it.count > 0 }
        .sortedWith(
            compareByDescending<CategoryDistribution> { it.count }
                .thenBy { it.category.ordinal },
        )

private fun percent(value: Int, total: Int): String =
    if (total == 0) "0%" else "${(value * 100f / total).roundToInt()}%"

@Composable
private fun insightRangeTitle(range: InsightRange): String = stringResource(
    when (range) {
        InsightRange.TODAY -> R.string.range_today
        InsightRange.LAST_SEVEN_DAYS -> R.string.range_seven_days
        InsightRange.LAST_MONTH -> R.string.range_month
        InsightRange.LAST_THREE_MONTHS -> R.string.range_week
        InsightRange.THIS_YEAR -> R.string.range_year
        InsightRange.CUSTOM -> R.string.range_custom
    },
)

private fun insightInterval(
    range: InsightRange,
    today: LocalDate,
    customStart: LocalDate,
    customEnd: LocalDate,
    zone: ZoneId,
): Pair<Instant, Instant> {
    val startDate: LocalDate
    val endDateExclusive: LocalDate
    when (range) {
        InsightRange.TODAY -> {
            startDate = today
            endDateExclusive = today.plusDays(1)
        }
        InsightRange.LAST_SEVEN_DAYS -> {
            startDate = today.minusDays(6)
            endDateExclusive = today.plusDays(1)
        }
        InsightRange.LAST_MONTH -> {
            startDate = today.minusMonths(1)
            endDateExclusive = today.plusDays(1)
        }
        InsightRange.LAST_THREE_MONTHS -> {
            startDate = today.minusMonths(3)
            endDateExclusive = today.plusDays(1)
        }
        InsightRange.THIS_YEAR -> {
            startDate = today.withDayOfYear(1)
            endDateExclusive = today.plusDays(1)
        }
        InsightRange.CUSTOM -> {
            startDate = minOf(customStart, customEnd)
            endDateExclusive = maxOf(customStart, customEnd).plusDays(1)
        }
    }
    return startDate.atStartOfDay(zone).toInstant() to endDateExclusive.atStartOfDay(zone).toInstant()
}
