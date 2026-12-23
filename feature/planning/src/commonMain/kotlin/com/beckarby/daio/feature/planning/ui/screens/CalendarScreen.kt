package com.beckarby.daio.feature.planning.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.presentation.CalendarUiState
import com.beckarby.daio.feature.planning.presentation.CalendarViewMode
import com.beckarby.daio.feature.planning.ui.components.AgendaItemCard
import com.beckarby.daio.feature.planning.ui.components.MonthCalendar
import com.beckarby.daio.feature.planning.ui.components.WeekStrip

/**
 * 15_Calendario
 */
@Composable
internal fun CalendarScreen(
    state: CalendarUiState,
    googleConnected: Boolean,
    onSyncGoogleClick: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onViewModeSelected: (CalendarViewMode) -> Unit,
    onDateSelected: (String) -> Unit,
    onCreateEventClick: () -> Unit,
    onOpenScheduleClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onTaskClick: (String) -> Unit,
    onSubjectClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = DaioTheme.strings
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DaioSpacing.lg,
                end = DaioSpacing.lg,
                top = DaioSpacing.sm,
                bottom = DaioSpacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
        ) {
            // Google Calendar Sync Card (matching 15_Calendario)
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = DaioIcons.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(DaioSpacing.sm))
                            Column {
                                Text(
                                    text = if (googleConnected) {
                                        strings.googleSyncedTitle
                                    } else {
                                        strings.googleUnlinkedTitle
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = if (googleConnected) {
                                        strings.googleSyncedSubtitle
                                    } else {
                                        strings.googleUnlinkedSubtitle
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(onClick = onSyncGoogleClick) {
                            Text(strings.syncAction)
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onPreviousMonth) {
                            Text("‹", style = MaterialTheme.typography.headlineSmall)
                        }
                        Text(
                            text = state.monthTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onNextMonth) {
                            Text("›", style = MaterialTheme.typography.headlineSmall)
                        }
                    }

                    DaioSegmentedControl(
                        options = listOf(strings.monthModeLabel, strings.weekModeLabel),
                        selectedIndex = CalendarViewMode.entries.indexOf(state.viewMode),
                        onOptionSelected = { idx -> onViewModeSelected(CalendarViewMode.entries[idx]) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    DaioButton(
                        text = strings.createEventButton,
                        onClick = onCreateEventClick,
                        variant = DaioButtonVariant.Primary,
                        fillMaxWidth = false,
                        modifier = Modifier.weight(1f),
                    )
                    DaioButton(
                        text = strings.scheduleButton,
                        onClick = onOpenScheduleClick,
                        variant = DaioButtonVariant.Secondary,
                        fillMaxWidth = false,
                        leadingIcon = { Icon(DaioIcons.Clock, null, Modifier.size(18.dp)) },
                    )
                }
            }

            item {
                when (state.viewMode) {
                    CalendarViewMode.Month -> MonthCalendar(
                        cells = state.monthCells,
                        selectedIsoDate = state.selectedDateIso,
                        onDateSelected = onDateSelected,
                    )
                    CalendarViewMode.Week -> WeekStrip(
                        weekCells = state.weekCells,
                        selectedIsoDate = state.selectedDateIso,
                        onDateSelected = onDateSelected,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.selectedDateTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    DaioStatusBadge(
                        level = DaioStatusLevel.Neutral,
                        label = "${state.agendaItems.size} Actividades",
                    )
                }
            }

            if (state.agendaItems.isEmpty()) {
                item {
                    DaioEmptyState(
                        title = "Día libre",
                        description = "No hay eventos, entregas ni clases programadas para esta fecha.",
                        icon = { Icon(DaioIcons.Calendar, contentDescription = null) },
                    )
                }
            } else {
                items(state.agendaItems, key = { it.key }) { item ->
                    val onItemClick: (() -> Unit)? = when {
                        item.clickableEventId != null -> { { onEventClick(item.clickableEventId) } }
                        item.clickableTaskId != null -> { { onTaskClick(item.clickableTaskId) } }
                        item.clickableSubjectId != null -> { { onSubjectClick(item.clickableSubjectId) } }
                        else -> null
                    }
                    AgendaItemCard(
                        item = item,
                        onClick = onItemClick,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}
