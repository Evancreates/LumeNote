package com.lumenote.app.ui.components

import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.ui.util.formatMonthTitle
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.WeekFields
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

@Composable
fun LumeDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    var visibleMonthKey by rememberSaveable(initialDate) {
        mutableStateOf(YearMonth.from(initialDate).toString())
    }
    var selectedEpochDay by rememberSaveable(initialDate) {
        mutableLongStateOf(initialDate.toEpochDay())
    }
    val visibleMonth = YearMonth.parse(visibleMonthKey)
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
    val locale = LocalConfiguration.current.locales[0]
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
    val weekdays = (0 until 7).map { firstDayOfWeek.plus(it.toLong()) }
    val firstDate = visibleMonth.atDay(1)
    val leading = (firstDate.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val cells = List<LocalDate?>(leading) { null } +
        (1..visibleMonth.lengthOfMonth()).map(visibleMonth::atDay)

    LumeGlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.action_choose_date),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Normal,
            )
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonthNavigationButton(
                        icon = Icons.Outlined.ChevronLeft,
                        contentDescription = stringResource(R.string.previous_month),
                        onClick = { visibleMonthKey = visibleMonth.minusMonths(1).toString() },
                    )
                    Text(
                        text = formatMonthTitle(visibleMonth),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Normal,
                    )
                    MonthNavigationButton(
                        icon = Icons.Outlined.ChevronRight,
                        contentDescription = stringResource(R.string.next_month),
                        onClick = { visibleMonthKey = visibleMonth.plusMonths(1).toString() },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { weekday ->
                        Text(
                            text = weekday.getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, locale),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                cells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            if (day == null) {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                DateCell(
                                    day = day,
                                    selected = day == selectedDate,
                                    today = day == LocalDate.now(),
                                    onClick = { selectedEpochDay = day.toEpochDay() },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f).aspectRatio(1f)) }
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
            TextButton(
                onClick = { onConfirm(selectedDate) },
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
    )
}

@Composable
private fun MonthNavigationButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(36.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun DateCell(
    day: LocalDate,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = when {
            selected -> Color.White
            today -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun LumeWheelTimePickerDialog(
    initialTime: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    var selectedHour by remember(initialTime) { mutableIntStateOf(initialTime.hour) }
    var selectedMinute by remember(initialTime) { mutableIntStateOf(initialTime.minute) }

    LumeGlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.action_choose_time),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Normal,
            )
        },
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                NumberWheel(
                    values = 0..23,
                    initialValue = initialTime.hour,
                    label = stringResource(R.string.time_picker_hour),
                    onSelectionChanged = { selectedHour = it },
                )
                Text(
                    text = ":",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 68.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.primary,
                )
                NumberWheel(
                    values = 0..59,
                    initialValue = initialTime.minute,
                    label = stringResource(R.string.time_picker_minute),
                    onSelectionChanged = { selectedMinute = it },
                )
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
            TextButton(onClick = { onConfirm(LocalTime.of(selectedHour, selectedMinute)) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
    )
}

@Composable
fun LumeNumberWheelDialog(
    initialValue: Int,
    values: IntRange,
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var selectedValue by remember(initialValue, values) {
        mutableIntStateOf(initialValue.coerceIn(values))
    }
    LumeGlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Normal,
            )
        },
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                NumberWheel(
                    values = values,
                    initialValue = selectedValue,
                    label = label,
                    onSelectionChanged = { selectedValue = it },
                )
            }
        },
        actions = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
            TextButton(onClick = { onConfirm(selectedValue) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
    )
}

@Composable
private fun NumberWheel(
    values: IntRange,
    initialValue: Int,
    label: String,
    onSelectionChanged: (Int) -> Unit,
) {
    val itemHeight = 48.dp
    val itemHeightPx = with(LocalDensity.current) { itemHeight.toPx() }
    val maximumIndex = values.count() - 1
    val state = rememberLazyListState(
        initialFirstVisibleItemIndex = (initialValue - values.first).coerceIn(0, maximumIndex),
    )
    val selectedIndex by remember(state, values) {
        derivedStateOf {
            val nearest = state.firstVisibleItemIndex +
                if (state.firstVisibleItemScrollOffset >= itemHeightPx / 2f) 1 else 0
            nearest.coerceIn(0, maximumIndex)
        }
    }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }

    LaunchedEffect(state) {
        snapshotFlow { selectedIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { index ->
                onSelectionChanged(values.first + index)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.12f)
            }
    }
    LaunchedEffect(state.isScrollInProgress) {
        if (!state.isScrollInProgress && state.firstVisibleItemScrollOffset != 0) {
            state.animateScrollToItem(selectedIndex)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .width(88.dp)
                .height(itemHeight * 3),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                    ),
            )
            LazyColumn(
                state = state,
                modifier = Modifier.matchParentSize(),
                contentPadding = PaddingValues(vertical = itemHeight),
            ) {
                items(values.count()) { index ->
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (values.first + index).toString().padStart(2, '0'),
                            style = if (selected) {
                                MaterialTheme.typography.titleLarge
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            fontWeight = FontWeight.Normal,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            },
                        )
                    }
                }
            }
        }
    }
}
