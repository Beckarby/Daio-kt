package com.beckarby.daio.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing

@Composable
fun DaioStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Int = 1,
    maxValue: Int = 20,
    decrementContentDescription: String = "Disminuir",
    incrementContentDescription: String = "Aumentar",
) {
    Surface(
        modifier = modifier.heightIn(min = DaioSpacing.minTouchTarget),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { if (value > minValue) onValueChange(value - 1) },
                enabled = value > minValue,
                modifier = Modifier
                    .size(DaioSpacing.minTouchTarget)
                    .semantics { contentDescription = decrementContentDescription },
            ) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = DaioSpacing.sm),
            )
            IconButton(
                onClick = { if (value < maxValue) onValueChange(value + 1) },
                enabled = value < maxValue,
                modifier = Modifier
                    .size(DaioSpacing.minTouchTarget)
                    .semantics { contentDescription = incrementContentDescription },
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

@Composable
fun DaioDayPicker(
    days: List<String>,
    selectedDays: Set<String>,
    onToggleDay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
    ) {
        days.forEach { day ->
            val selected = day in selectedDays
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = DaioSpacing.minTouchTarget)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onToggleDay(day) },
                shape = MaterialTheme.shapes.medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun DaioSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val gap = 2.dp
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            val count = options.size
            val segmentWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(0.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = (segmentWidth + gap) * clampedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "segmentedIndicatorOffset",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                Surface(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                ) {}

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    options.forEachIndexed { index, label ->
                        val selected = index == clampedIndex
                        val interactionSource = remember { MutableInteractionSource() }
                        val textColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "segmentedTextColor",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = DaioSpacing.minTouchTarget)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                ) {
                                    if (index != clampedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onOptionSelected(index)
                                }
                                .padding(horizontal = 2.dp, vertical = DaioSpacing.xs),
                            contentAlignment = Alignment.Center,
                        ) {
                            val baseStyle = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            var adjustedStyle by remember(label, baseStyle.fontSize) { mutableStateOf<TextStyle?>(null) }
                            val activeStyle = adjustedStyle ?: baseStyle
                            Text(
                                text = label,
                                style = activeStyle,
                                color = textColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                onTextLayout = { result ->
                                    if (result.hasVisualOverflow && activeStyle.fontSize > 9.sp) {
                                        adjustedStyle = activeStyle.copy(fontSize = (activeStyle.fontSize.value - 0.5f).sp)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> DaioSelect(
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        DaioTextField(
            value = selectedLabel,
            onValueChange = {},
            label = label,
            readOnly = true,
            trailingIcon = {
                Text(
                    text = "▾",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = DaioSpacing.sm),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
        )
        // Transparent overlay to ensure full-field tap opens dropdown reliably
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (value, optionLabel) ->
                DropdownMenuItem(
                    text = { Text(optionLabel) },
                    onClick = {
                        expanded = false
                        onOptionSelected(value)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaioDateField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "YYYY-MM-DD",
    errorText: String? = null,
) {
    var showPicker by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        DaioTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            label = label,
            placeholder = placeholder,
            errorText = errorText,
            readOnly = true,
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(
                        imageVector = DaioIcons.Calendar,
                        contentDescription = "Elegir fecha",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showPicker = true },
        )
    }

    if (showPicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onValueChange(formatUtcMillisAsIsoDate(millis))
                        }
                        showPicker = false
                    },
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaioTimeField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "11:59 PM",
    errorText: String? = null,
) {
    var showPicker by remember { mutableStateOf(false) }
    val initialParts = remember(value) { parseTime12Or24(value) }

    Box(modifier = modifier) {
        DaioTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            label = label,
            placeholder = placeholder,
            errorText = errorText,
            readOnly = true,
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(
                        imageVector = DaioIcons.Clock,
                        contentDescription = "Elegir hora",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showPicker = true },
        )
    }

    if (showPicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = initialParts.first,
            initialMinute = initialParts.second,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Seleccionar hora") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onValueChange(formatTime12Hour(timePickerState.hour, timePickerState.minute))
                        showPicker = false
                    },
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

private fun parseTime12Or24(raw: String): Pair<Int, Int> {
    val trimmed = raw.trim().uppercase()
    val isPm = trimmed.endsWith("PM")
    val isAm = trimmed.endsWith("AM")
    val numeric = trimmed.removeSuffix("AM").removeSuffix("PM").trim()
    val parts = numeric.split(":")
    var hour = parts.getOrNull(0)?.toIntOrNull() ?: 12
    val minute = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
    if (isPm && hour in 1..11) hour += 12
    if (isAm && hour == 12) hour = 0
    return hour.coerceIn(0, 23) to minute
}

private fun formatTime12Hour(hour24: Int, minute: Int): String {
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    return "${hour12.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')} $period"
}

private fun formatUtcMillisAsIsoDate(utcMillis: Long): String {
    // Howard Hinnant's civil-from-days algorithm in pure Kotlin (UTC)
    val days = utcMillis.floorDiv(86_400_000L) + 719_468L
    val era = (if (days >= 0) days else days - 146_096L) / 146_097L
    val doe = days - era * 146_097L
    val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = doy - (153L * mp + 2L) / 5L + 1L
    val m = mp + (if (mp < 10L) 3L else -9L)
    val year = y + (if (m <= 2L) 1L else 0L)
    return "${year.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

@Immutable
data class DaioAutocompleteSuggestion(
    val id: String,
    val title: String,
    val subtitle: String? = null,
)

@Composable
fun DaioAutocomplete(
    query: String,
    onQueryChange: (String) -> Unit,
    suggestions: List<DaioAutocompleteSuggestion>,
    selectedId: String?,
    onSuggestionSelected: (DaioAutocompleteSuggestion) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    suggestionsHeader: String? = null,
    emptyActionLabel: String? = null,
    onEmptyActionClick: (() -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        DaioTextField(
            value = query,
            onValueChange = onQueryChange,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
        )
        if (suggestions.isNotEmpty() || (query.isNotBlank() && emptyActionLabel != null && onEmptyActionClick != null)) {
            Spacer(Modifier.heightIn(min = DaioSpacing.sm))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(vertical = DaioSpacing.xs)) {
                    if (suggestionsHeader != null) {
                        Text(
                            text = suggestionsHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = DaioSpacing.md, vertical = DaioSpacing.xs),
                        )
                    }
                    suggestions.forEachIndexed { index, item ->
                        val isSelected = item.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = DaioSpacing.minTouchTarget)
                                .clickable { onSuggestionSelected(item) }
                                .padding(horizontal = DaioSpacing.md, vertical = DaioSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = DaioIcons.Person,
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(DaioSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!item.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isSelected) DaioIcons.Check else DaioIcons.Add,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (index < suggestions.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                    }
                    if (suggestions.isEmpty() && emptyActionLabel != null && onEmptyActionClick != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = DaioSpacing.minTouchTarget)
                                .clickable(onClick = onEmptyActionClick)
                                .padding(horizontal = DaioSpacing.md, vertical = DaioSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = DaioIcons.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(DaioSpacing.sm))
                            Text(
                                text = emptyActionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
