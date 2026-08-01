package com.lumenote.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.ui.theme.LocalLumeDarkTheme
import com.lumenote.app.ui.theme.LumeBlue
import com.lumenote.app.ui.theme.LumeDanger
import com.lumenote.app.ui.theme.LumeSuccess
import com.lumenote.app.ui.theme.LumeWarning
import com.lumenote.app.ui.theme.LumeWarningText
import com.lumenote.app.ui.util.categoryLabel
import com.lumenote.app.ui.util.formatReminderDay
import com.lumenote.app.ui.util.formatTime
import com.lumenote.app.ui.util.statusLabel

enum class LumeBackgroundVariant {
    STANDARD,
    LAVENDER,
}

@Composable
fun LumeBackground(
    modifier: Modifier = Modifier,
    variant: LumeBackgroundVariant = LumeBackgroundVariant.STANDARD,
    content: @Composable () -> Unit,
) {
    val dark = LocalLumeDarkTheme.current
    val color = when {
        dark -> MaterialTheme.colorScheme.background
        variant == LumeBackgroundVariant.LAVENDER -> Color(0xFFF9F7FD)
        else -> MaterialTheme.colorScheme.background
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(color),
    ) {
        content()
    }
}

@Composable
fun LumeLogoMark(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFF7A5EED),
) {
    Canvas(modifier = modifier) {
        // Ported from the original iOS CueLogo at its 22 pt design grid.
        // The outer 5 pt radius keeps this a conventional rounded square, not a circle.
        // Keeping the mark inside a centered square prevents any distortion when
        // a caller gives it non-square bounds.
        val logoSize = size.minDimension
        val origin = Offset(
            x = (size.width - logoSize) / 2f,
            y = (size.height - logoSize) / 2f,
        )
        val outerRadius = logoSize * 5f / 22f
        drawRoundRect(
            color = backgroundColor,
            topLeft = origin,
            size = Size(logoSize, logoSize),
            cornerRadius = CornerRadius(outerRadius, outerRadius),
        )
        val inset = logoSize * 4f / 22f
        val strokeWidth = logoSize * 2f / 22f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(origin.x + inset, origin.y + inset),
            size = Size(logoSize - inset * 2, logoSize - inset * 2),
            cornerRadius = CornerRadius(inset, inset),
            style = Stroke(width = strokeWidth),
        )
        drawCircle(
            color = Color.White,
            radius = logoSize * 2.5f / 22f,
            center = Offset(
                x = origin.x + logoSize * 15f / 22f,
                y = origin.y + logoSize * 7f / 22f,
            ),
        )
    }
}

@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.width(16.dp))
            action()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text = title,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = color,
    )
}

@Composable
fun CountedSectionHeader(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionHeader(title = title, color = color)
        Text(
            text = count.toString(),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .background(color.copy(alpha = 0.12f), CircleShape)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun LumeCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    cornerRadius: Int = 16,
    padding: Int = 16,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius.dp),
        color = color,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(padding.dp), content = content)
    }
}

@Composable
fun IconCircle(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Int = 38,
) {
    Surface(
        modifier = modifier.size(size.dp),
        shape = CircleShape,
        color = color.copy(alpha = 0.13f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size((size * 0.56f).dp),
                tint = color,
            )
        }
    }
}

@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Schedule,
) {
    LumeCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconCircle(icon = icon, color = MaterialTheme.colorScheme.primary, size = 40)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ThinDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 12.dp),
        thickness = 1.dp,
        color = color,
    )
}

@Composable
fun FilterPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.height(36.dp),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * A compact iOS-style segmented control. The selected state is communicated by
 * the moving color block only, so labels keep their exact position and width.
 */
@Composable
fun LumeSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.76f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
        ) {
            labels.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val containerColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "segmentContainer",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 180),
                    label = "segmentContent",
                )
                Surface(
                    onClick = { onSelected(index) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    shape = RoundedCornerShape(14.dp),
                    color = containerColor,
                    contentColor = contentColor,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBadge(
    category: ReminderCategory,
    modifier: Modifier = Modifier,
) {
    val color = categoryColor(category)
    Row(
        modifier = modifier
            .height(26.dp)
            .background(color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(categoryIcon(category), contentDescription = null, modifier = Modifier.size(13.dp), tint = color)
        Text(
            text = categoryLabel(category),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun ImportanceBadge(
    importance: ReminderImportance,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val important = importance == ReminderImportance.IMPORTANT
    val color = if (important) LumeWarningText else MaterialTheme.colorScheme.onSurfaceVariant
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (important) Icons.Outlined.NotificationsActive else Icons.Outlined.Schedule,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = if (important) LumeWarning else color,
            )
            Text(
                text = stringResource(
                    if (important) R.string.importance_important else R.string.importance_normal,
                ),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.height(28.dp),
            shape = CircleShape,
            color = color.copy(alpha = 0.12f),
            contentColor = color,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier.height(28.dp),
            shape = CircleShape,
            color = color.copy(alpha = 0.12f),
            contentColor = color,
            content = content,
        )
    }
}

@Composable
fun ReminderTimeSummary(
    reminder: Reminder,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(
                R.string.reminder_time_format,
                formatReminderDay(reminder.triggerTime),
                formatTime(reminder.triggerTime),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when {
            reminder.deadlineTime != null -> Text(
                text = stringResource(
                    R.string.deadline_time_format,
                    formatReminderDay(reminder.deadlineTime),
                    formatTime(reminder.deadlineTime),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            reminder.eventTime != null &&
                kotlin.math.abs(reminder.eventTime.epochSecond - reminder.triggerTime.epochSecond) >= 60 -> Text(
                text = stringResource(
                    R.string.event_time_format,
                    formatReminderDay(reminder.eventTime),
                    formatTime(reminder.eventTime),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun CompactActionButton(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = CircleShape,
        color = color.copy(alpha = 0.12f),
        contentColor = color,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
fun ReminderActionIcon(action: ReminderAction): ImageVector = when (action) {
    ReminderAction.COMPLETE -> Icons.Outlined.Check
    ReminderAction.SNOOZE -> Icons.Outlined.Snooze
    ReminderAction.STOP -> Icons.Outlined.Stop
    ReminderAction.SEND -> Icons.AutoMirrored.Outlined.Send
}

enum class ReminderAction { COMPLETE, SNOOZE, STOP, SEND }

@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(9.dp),
                    color = iconColor.copy(alpha = 0.10f),
                    contentColor = iconColor,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing()
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = if (subtitle == null) 60.dp else 70.dp),
            color = Color.Transparent,
            content = content,
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = if (subtitle == null) 60.dp else 70.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
fun MetricTile(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(76.dp)
            .background(color.copy(alpha = 0.11f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatusBadge(status: ReminderStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Text(
        text = statusLabel(status),
        modifier = modifier
            .background(color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
    )
}

@Composable
fun categoryColor(category: ReminderCategory): Color = when (category) {
    ReminderCategory.MEETING -> Color(0xFF7C4DFF)
    ReminderCategory.WORK -> Color(0xFF1E6BDF)
    ReminderCategory.BUSINESS_TRIP -> Color(0xFFF26B21)
    ReminderCategory.TRAVEL -> Color(0xFF009C9A)
    ReminderCategory.APPOINTMENT -> Color(0xFFD93F94)
    ReminderCategory.FINANCE -> Color(0xFF16A56A)
    ReminderCategory.HEALTH -> Color(0xFFE2465A)
    ReminderCategory.LEARNING -> Color(0xFF4E5ED5)
    ReminderCategory.SHOPPING -> Color(0xFFD99400)
    ReminderCategory.HOUSEHOLD -> Color(0xFF3D86B8)
    ReminderCategory.PERSONAL -> Color(0xFFA8663D)
    ReminderCategory.OTHER -> Color(0xFFA35BC1)
}

fun categoryIcon(category: ReminderCategory): ImageVector = when (category) {
    ReminderCategory.MEETING -> Icons.Outlined.Groups
    ReminderCategory.WORK -> Icons.Outlined.Description
    ReminderCategory.BUSINESS_TRIP -> Icons.Outlined.BusinessCenter
    ReminderCategory.TRAVEL -> Icons.Outlined.FlightTakeoff
    ReminderCategory.APPOINTMENT -> Icons.Outlined.PersonSearch
    ReminderCategory.FINANCE -> Icons.Outlined.CreditCard
    ReminderCategory.HEALTH -> Icons.Outlined.Favorite
    ReminderCategory.LEARNING -> Icons.Outlined.School
    ReminderCategory.SHOPPING -> Icons.Outlined.ShoppingBag
    ReminderCategory.HOUSEHOLD -> Icons.Outlined.CleaningServices
    ReminderCategory.PERSONAL -> Icons.Outlined.Person
    ReminderCategory.OTHER -> Icons.Outlined.AutoAwesome
}

@Composable
fun statusColor(status: ReminderStatus): Color = when (status) {
    ReminderStatus.PENDING,
    ReminderStatus.READY -> MaterialTheme.colorScheme.primary
    ReminderStatus.TRIGGERED -> LumeDanger
    ReminderStatus.OVERDUE -> LumeWarning
    ReminderStatus.ACKNOWLEDGED -> LumeDanger
    ReminderStatus.COMPLETED -> LumeSuccess
    ReminderStatus.CANCELLED -> MaterialTheme.colorScheme.error
}
