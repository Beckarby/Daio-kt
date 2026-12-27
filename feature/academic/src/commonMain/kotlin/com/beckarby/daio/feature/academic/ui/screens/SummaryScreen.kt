package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioCheckbox
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioStatCard
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.presentation.SummaryUiState

/**
 * 07_Resumen
 */
@Composable
internal fun SummaryScreen(
    state: SummaryUiState,
    onMarkTaskDone: (String) -> Unit,
    onOpenStatisticsClick: () -> Unit,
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
            val localizedPeriodLabel = if (state.activePeriodName.isNotBlank() && state.activePeriodTotalWeeks > 0) {
                "${state.activePeriodName} · ${strings.tr("Semana", "Week")} ${state.activePeriodCurrentWeek} ${strings.tr("de", "of")} ${state.activePeriodTotalWeeks}"
            } else {
                state.activePeriodLabel
            }
            if (localizedPeriodLabel.isNotBlank()) {
                item {
                    DaioStatusBadge(
                        level = DaioStatusLevel.Info,
                        label = localizedPeriodLabel,
                    )
                }
            }

            // Top KPI Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                ) {
                    DaioStatCard(
                        label = strings.currentAverageLabel,
                        value = state.currentAverageLabel,
                        unitSuffix = "/ 20",
                        progress = state.currentAverageProgress,
                        modifier = Modifier.weight(1f),
                    )
                    DaioStatCard(
                        label = strings.tasksCompletedLabel,
                        value = "${state.completedTasks}",
                        unitSuffix = "/ ${state.totalTasks}",
                        progress = state.tasksProgress,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                DaioStatCard(
                    label = strings.globalAverageLabel,
                    value = state.globalAverageLabel,
                    unitSuffix = strings.accumulatedSuffix,
                    progress = state.globalAverageProgress,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Subject Grades
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = strings.gradesBySubjectTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    if (state.subjectGrades.isEmpty()) {
                        Text(
                            text = strings.gradesEmptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.md)) {
                            state.subjectGrades.forEach { row ->
                                DaioProgressBar(
                                    progress = row.progress,
                                    label = row.title,
                                    valueText = row.gradeLabel,
                                )
                            }
                        }
                    }
                }
            }

            // Pending Tasks
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.pendingDeliverablesTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    DaioStatusBadge(
                        level = DaioStatusLevel.Neutral,
                        label = "${state.pendingTasks.size}",
                    )
                }
            }

            if (state.pendingTasks.isEmpty()) {
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(
                            text = strings.noPendingDeliverablesHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(state.pendingTasks, key = { it.id }) { task ->
                    DaioCard(
                        variant = DaioCardVariant.Filled,
                        modifier = Modifier.animateItem(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DaioCheckbox(
                                checked = false,
                                onCheckedChange = { onMarkTaskDone(task.id) },
                            )
                            Spacer(Modifier.width(DaioSpacing.xs))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(DaioSpacing.sm))
                                    DaioStatusBadge(DaioStatusLevel.Neutral, task.statusLabel)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${task.subjectCode} · ${task.dueLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Events
            if (state.upcomingEvents.isNotEmpty()) {
                item {
                    Text(
                        text = strings.upcomingSessionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(state.upcomingEvents, key = { it.id }) { event ->
                    DaioCard(
                        variant = DaioCardVariant.Filled,
                        modifier = Modifier.animateItem(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = DaioIcons.Calendar,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(DaioSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                DaioStatusBadge(DaioStatusLevel.Success, event.typeLabel)
                                Spacer(Modifier.height(4.dp))
                                Text(event.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${event.dateLabel} · ${event.timeLabel} · ${event.locationLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Curricular Progress & CTA to Statistics
            item {
                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(strings.curricularProgressTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                    ) {
                        DaioStatCard(
                            label = strings.enrolledCreditsLabel,
                            value = "${state.activeCredits}",
                            modifier = Modifier.weight(1f),
                            variant = DaioCardVariant.Outlined,
                        )
                        DaioStatCard(
                            label = strings.activeSubjectsLabel,
                            value = "${state.activeSubjectsCount}",
                            modifier = Modifier.weight(1f),
                            variant = DaioCardVariant.Outlined,
                        )
                    }
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioButton(
                        text = strings.viewHistoryAndStatsButton,
                        onClick = onOpenStatisticsClick,
                        variant = DaioButtonVariant.Primary,
                    )
                }
            }
        }
    }
}
