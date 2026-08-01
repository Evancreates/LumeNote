package com.lumenote.app.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.RepeatRule
import com.lumenote.app.core.model.selectableReminderCategories
import com.lumenote.app.core.model.selectableRepeatRules
import com.lumenote.app.ui.ReminderEditorMode
import com.lumenote.app.ui.ReminderEditorState
import com.lumenote.app.ui.components.ImportanceBadge
import com.lumenote.app.ui.components.LumeBackground
import com.lumenote.app.ui.components.LumeCard
import com.lumenote.app.ui.components.LumeDatePickerDialog
import com.lumenote.app.ui.components.LumeGlassDialog
import com.lumenote.app.ui.components.LumeWheelTimePickerDialog
import com.lumenote.app.ui.components.LumeNumberWheelDialog
import com.lumenote.app.ui.components.SectionHeader
import com.lumenote.app.ui.components.SettingsRow
import com.lumenote.app.ui.components.ThinDivider
import com.lumenote.app.ui.components.categoryIcon
import com.lumenote.app.ui.components.categoryColor
import com.lumenote.app.ui.components.lumeGlassPanel
import com.lumenote.app.ui.components.lumeGlassSource
import com.lumenote.app.ui.theme.LumeWarning
import com.lumenote.app.ui.theme.LumeWarningText
import com.lumenote.app.ui.util.categoryLabel
import com.lumenote.app.ui.util.formatDate
import com.lumenote.app.ui.util.formatDateTime
import com.lumenote.app.ui.util.formatTime
import com.lumenote.app.ui.util.repeatLabel
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorScreen(
    editor: ReminderEditorState,
    onEditorChange: (ReminderEditorState) -> Unit,
    onRawTextChange: (String) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSave = when (editor.mode) {
        ReminderEditorMode.NEW -> editor.rawText.isNotBlank()
        else -> editor.title.isNotBlank()
    }
    LumeBackground(modifier = modifier.lumeGlassSource("editor-content")) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = { Text(editorTitle(editor.mode)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        if (editor.mode != ReminderEditorMode.QUICK_CONFIRM) {
                            TextButton(onClick = onSave, enabled = canSave) {
                                Text(stringResource(R.string.save_reminder), fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                )
            },
        ) { padding ->
            when (editor.mode) {
                ReminderEditorMode.QUICK_CONFIRM -> QuickConfirmation(
                    editor = editor,
                    onEditorChange = onEditorChange,
                    onCancel = onBack,
                    onConfirm = onSave,
                    modifier = Modifier.padding(padding),
                )
                ReminderEditorMode.NEW -> NewReminderForm(
                    editor = editor,
                    onEditorChange = onEditorChange,
                    onRawTextChange = onRawTextChange,
                    onSave = onSave,
                    modifier = Modifier.padding(padding),
                )
                else -> EditReminderForm(
                    editor = editor,
                    onEditorChange = onEditorChange,
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }
}

@Composable
private fun NewReminderForm(
    editor: ReminderEditorState,
    onEditorChange: (ReminderEditorState) -> Unit,
    onRawTextChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        LumeCard(cornerRadius = 22, padding = 14) {
            Box {
                TextField(
                    value = editor.rawText,
                    onValueChange = onRawTextChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp),
                    placeholder = { Text(stringResource(R.string.quick_entry_hint_short)) },
                    textStyle = MaterialTheme.typography.headlineSmall,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
                Surface(
                    onClick = onSave,
                    enabled = editor.rawText.isNotBlank(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.save_reminder))
                    }
                }
            }
        }

        EditorSection(stringResource(R.string.parsed_information), MaterialTheme.colorScheme.primary) {
            DetailGroup {
                DetailRow(stringResource(R.string.field_title), editor.title.ifBlank { stringResource(R.string.quick_add_fallback) })
                ThinDivider()
                DetailRow(stringResource(R.string.field_reminder_time), formatDateTime(editor.triggerTime))
                editor.deadlineTime?.let {
                    ThinDivider()
                    DetailRow(stringResource(R.string.field_deadline_time), formatDateTime(it))
                } ?: editor.eventTime?.let {
                    if (kotlin.math.abs(it.epochSecond - editor.triggerTime.epochSecond) >= 60) {
                        ThinDivider()
                        DetailRow(stringResource(R.string.field_event_time), formatDateTime(it))
                    }
                }
                ThinDivider()
                DetailRow(stringResource(R.string.field_category), categoryLabel(editor.category))
            }
        }

        EditorSection(stringResource(R.string.field_reminder_time), MaterialTheme.colorScheme.onSurfaceVariant) {
            DateTimeControl(editor.triggerTime) {
                onEditorChange(editor.copy(triggerTime = it))
            }
        }

        EditorSection(stringResource(R.string.editor_options), MaterialTheme.colorScheme.onSurfaceVariant) {
            ReminderOptions(editor, onEditorChange)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun QuickConfirmation(
    editor: ReminderEditorState,
    onEditorChange: (ReminderEditorState) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionHeader(stringResource(R.string.confirm_reminder))
        ReminderTimeHighlight(editor.triggerTime)
        DetailGroup {
            EditableTextRow(
                title = stringResource(R.string.field_title),
                icon = Icons.Outlined.TextFields,
                value = editor.title,
                onValueChange = { onEditorChange(editor.copy(title = it)) },
            )
            ThinDivider()
            EditableDateTimeRow(
                title = stringResource(R.string.field_reminder_time),
                icon = Icons.Outlined.Notifications,
                value = editor.triggerTime,
                onValueChange = { onEditorChange(editor.copy(triggerTime = it)) },
            )
            editor.eventTime?.let { eventTime ->
                ThinDivider()
                EditableDateTimeRow(
                    title = stringResource(R.string.field_event_time),
                    icon = Icons.Outlined.CalendarMonth,
                    value = eventTime,
                    onValueChange = { onEditorChange(editor.copy(eventTime = it)) },
                )
            }
            editor.deadlineTime?.let { deadlineTime ->
                ThinDivider()
                EditableDateTimeRow(
                    title = stringResource(R.string.field_deadline_time),
                    icon = Icons.Outlined.Flag,
                    value = deadlineTime,
                    onValueChange = { onEditorChange(editor.copy(deadlineTime = it)) },
                )
            }
            ThinDivider()
            CategoryRow(editor.category) { onEditorChange(editor.copy(category = it)) }
            ThinDivider()
            ImportanceRow(editor.importance) { onEditorChange(editor.copy(importance = it)) }
            ThinDivider()
            RemindBeforeRow(editor.remindBeforeMinutes) { minutes ->
                val target = editor.eventTime ?: editor.deadlineTime
                val trigger = target?.minus(Duration.ofMinutes(minutes.toLong())) ?: editor.triggerTime
                onEditorChange(editor.copy(remindBeforeMinutes = minutes, triggerTime = trigger))
            }
            if (editor.location.isNotBlank()) {
                ThinDivider()
                EditableTextRow(
                    title = stringResource(R.string.field_location),
                    icon = Icons.Outlined.LocationOn,
                    value = editor.location,
                    onValueChange = { onEditorChange(editor.copy(location = it)) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.action_cancel), fontWeight = FontWeight.Bold)
                }
            }
            Button(
                onClick = onConfirm,
                enabled = editor.title.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(15.dp),
            ) {
                Text(stringResource(R.string.action_confirm), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReminderTimeHighlight(value: Instant) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.field_reminder_time),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = formatTime(value),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = formatDate(value),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun EditReminderForm(
    editor: ReminderEditorState,
    onEditorChange: (ReminderEditorState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        EditorSection(stringResource(R.string.field_title), MaterialTheme.colorScheme.onSurfaceVariant) {
            TextField(
                value = editor.title,
                onValueChange = { onEditorChange(editor.copy(title = it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }
        EditorSection(stringResource(R.string.field_reminder_time), MaterialTheme.colorScheme.primary) {
            DateTimeControl(editor.triggerTime) { onEditorChange(editor.copy(triggerTime = it)) }
        }
        EditorSection(stringResource(R.string.editor_options), MaterialTheme.colorScheme.onSurfaceVariant) {
            ReminderOptions(editor, onEditorChange)
        }
    }
}

@Composable
private fun EditorSection(title: String, color: Color, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title, color = color)
        content()
    }
}

@Composable
private fun DetailGroup(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp,
    ) {
        Column { content() }
    }
}

@Composable
private fun ReminderOptions(editor: ReminderEditorState, onEditorChange: (ReminderEditorState) -> Unit) {
    DetailGroup {
        CategoryRow(editor.category) { onEditorChange(editor.copy(category = it)) }
        ThinDivider()
        SettingsRow(
            title = stringResource(R.string.field_importance),
            icon = Icons.Outlined.NotificationsActive,
            iconColor = LumeWarning,
        ) {
            Switch(
                checked = editor.importance == ReminderImportance.IMPORTANT,
                onCheckedChange = {
                    onEditorChange(
                        editor.copy(
                            importance = if (it) ReminderImportance.IMPORTANT else ReminderImportance.NORMAL,
                        ),
                    )
                },
            )
        }
        ThinDivider()
        RemindBeforeRow(editor.remindBeforeMinutes) {
            onEditorChange(editor.copy(remindBeforeMinutes = it))
        }
        ThinDivider()
        RepeatRow(editor.repeatRule) { onEditorChange(editor.copy(repeatRule = it)) }
        ThinDivider()
        SettingsRow(
            title = stringResource(R.string.field_location),
            icon = Icons.Outlined.LocationOn,
        ) {
            TextField(
                value = editor.location,
                onValueChange = { onEditorChange(editor.copy(location = it)) },
                modifier = Modifier.width(150.dp),
                placeholder = { Text(stringResource(R.string.field_location_optional)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.End),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }
    }
}

@Composable
private fun CategoryRow(category: ReminderCategory, onSelect: (ReminderCategory) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    SettingsRow(
        title = stringResource(R.string.field_category),
        icon = categoryIcon(category),
        onClick = { expanded = true },
    ) {
        RowValue(categoryLabel(category))
    }
    if (expanded) {
        EditorSelectionDialog(
            title = stringResource(R.string.field_category),
            onDismiss = { expanded = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                selectableReminderCategories.forEachIndexed { index, item ->
                    EditorSelectionOption(
                        text = categoryLabel(item),
                        selected = item == category,
                        icon = categoryIcon(item),
                        iconTint = categoryColor(item),
                        onClick = {
                            onSelect(item)
                            expanded = false
                        },
                    )
                    if (index < selectableReminderCategories.lastIndex) ThinDivider()
                }
            }
        }
    }
}

@Composable
private fun ImportanceRow(importance: ReminderImportance, onSelect: (ReminderImportance) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    SettingsRow(
        title = stringResource(R.string.field_importance),
        icon = Icons.Outlined.NotificationsActive,
        iconColor = LumeWarning,
        onClick = { expanded = true },
    ) {
        ImportanceBadge(importance)
    }
    if (expanded) {
        EditorSelectionDialog(
            title = stringResource(R.string.field_importance),
            onDismiss = { expanded = false },
        ) {
            Column(Modifier.fillMaxWidth()) {
                ReminderImportance.entries.forEachIndexed { index, item ->
                    val important = item == ReminderImportance.IMPORTANT
                    EditorSelectionOption(
                        text = stringResource(
                            if (important) R.string.importance_important else R.string.importance_normal,
                        ),
                        selected = item == importance,
                        icon = if (important) Icons.Outlined.NotificationsActive else Icons.Outlined.Schedule,
                        iconTint = if (important) LumeWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = {
                            onSelect(item)
                            expanded = false
                        },
                    )
                    if (index < ReminderImportance.entries.lastIndex) ThinDivider()
                }
            }
        }
    }
}

@Composable
private fun RemindBeforeRow(minutes: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    SettingsRow(
        title = stringResource(R.string.remind_before),
        icon = Icons.Outlined.Schedule,
        onClick = { expanded = true },
    ) {
        RowValue(stringResource(R.string.minutes_format, minutes))
    }
    if (expanded) {
        EditorSelectionDialog(
            title = stringResource(R.string.remind_before),
            onDismiss = { expanded = false },
        ) {
            Column(Modifier.fillMaxWidth()) {
                val options = listOf(0, 5, 10, 15, 30, 60)
                options.forEach { option ->
                    EditorSelectionOption(
                        text = stringResource(R.string.minutes_format, option),
                        selected = option == minutes,
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                    )
                    ThinDivider()
                }
                EditorSelectionOption(
                    text = stringResource(R.string.custom_minutes),
                    selected = minutes !in options,
                    onClick = {
                        expanded = false
                        showCustom = true
                    },
                )
            }
        }
    }
    if (showCustom) {
        LumeNumberWheelDialog(
            initialValue = minutes.coerceIn(0, 60),
            values = 0..60,
            title = stringResource(R.string.custom_minutes),
            label = stringResource(R.string.time_picker_minute),
            onDismiss = { showCustom = false },
            onConfirm = {
                onSelect(it)
                showCustom = false
            },
        )
    }
}

@Composable
private fun RepeatRow(rule: RepeatRule, onSelect: (RepeatRule) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    SettingsRow(
        title = stringResource(R.string.field_repeat),
        icon = Icons.Outlined.Repeat,
        onClick = { expanded = true },
    ) {
        RowValue(repeatLabel(rule))
    }
    if (expanded) {
        EditorSelectionDialog(
            title = stringResource(R.string.field_repeat),
            onDismiss = { expanded = false },
        ) {
            Column(Modifier.fillMaxWidth()) {
                selectableRepeatRules.forEachIndexed { index, item ->
                    EditorSelectionOption(
                        text = repeatLabel(item),
                        selected = item == rule,
                        onClick = {
                            onSelect(item)
                            expanded = false
                        },
                    )
                    if (index < selectableRepeatRules.lastIndex) ThinDivider()
                }
            }
        }
    }
}

@Composable
private fun EditorSelectionDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    LumeGlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Normal,
            )
        },
        content = content,
        actions = {},
    )
}

@Composable
private fun EditorSelectionOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(22.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun DateTimeControl(
    value: Instant,
    compact: Boolean = false,
    onValueChange: (Instant) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val local = value.atZone(zone)
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    if (compact) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CompactDateTimeButton("${local.monthValue}/${local.dayOfMonth}") { showDatePicker = true }
            CompactDateTimeButton(formatTime(value)) { showTimePicker = true }
        }
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            contentColor = MaterialTheme.colorScheme.primary,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(formatDate(value))
                }
                TextButton(onClick = { showTimePicker = true }) {
                    Icon(Icons.Outlined.AccessTime, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(formatTime(value))
                }
            }
        }
    }

    if (showDatePicker) {
        LumeDatePickerDialog(
            initialDate = local.toLocalDate(),
            onDismiss = { showDatePicker = false },
            onConfirm = { date ->
                onValueChange(
                    LocalDateTime.of(date, local.toLocalTime())
                        .atZone(zone)
                        .toInstant(),
                )
                showDatePicker = false
            },
        )
    }
    if (showTimePicker) {
        LumeWheelTimePickerDialog(
            initialTime = local.toLocalTime(),
            onDismiss = { showTimePicker = false },
            onConfirm = { time ->
                onValueChange(
                    LocalDateTime.of(local.toLocalDate(), time)
                        .atZone(zone)
                        .toInstant(),
                )
                showTimePicker = false
            },
        )
    }
}

@Composable
private fun CompactDateTimeButton(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(78.dp)
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EditableDateTimeRow(
    title: String,
    icon: ImageVector,
    value: Instant,
    onValueChange: (Instant) -> Unit,
) {
    SettingsRow(title = title, icon = icon) {
        DateTimeControl(value, compact = true, onValueChange = onValueChange)
    }
}

@Composable
private fun EditableTextRow(
    title: String,
    icon: ImageVector,
    value: String,
    onValueChange: (String) -> Unit,
) {
    SettingsRow(title = title, icon = icon) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.width(180.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.End),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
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
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}

@Composable
private fun RowValue(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun DropdownOptionText(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Normal,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun editorTitle(mode: ReminderEditorMode): String = stringResource(
    when (mode) {
        ReminderEditorMode.NEW,
        ReminderEditorMode.QUICK_CONFIRM -> R.string.new_reminder
        ReminderEditorMode.EDIT -> R.string.edit_reminder
        ReminderEditorMode.RESCHEDULE_CURRENT,
        ReminderEditorMode.RESCHEDULE_COPY -> R.string.reschedule_reminder
    },
)
