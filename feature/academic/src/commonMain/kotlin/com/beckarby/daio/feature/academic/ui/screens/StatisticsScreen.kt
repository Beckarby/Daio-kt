package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioFilterChip
import com.beckarby.daio.core.designsystem.components.DaioLineChart
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioStatCard
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.presentation.StatisticsUiState

/**
 * 19_Estadisticas_de_rendimiento
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatisticsScreen(
    state: StatisticsUiState,
    onBackClick: () -> Unit,
    onPeriodSelected: (String?) -> Unit,
    onTargetAverageChange: (String) -> Unit,
    onRemainingCreditsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = DaioTheme.strings
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = s.statisticsTitle,
                onBackClick = onBackClick,
                backContentDescription = s.backLabel,
                centered = false,
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(DaioSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(
                            text = DaioTheme.strings.activeTermHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = state.activePeriodLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                    ) {
                        DaioFilterChip(
                            label = DaioTheme.strings.allPeriodsLabel,
                            selected = state.selectedPeriodId == null,
                            onClick = { onPeriodSelected(null) },
                        )
                        state.periodFilters.forEach { period ->
                            DaioFilterChip(
                                label = period.name,
                                selected = state.selectedPeriodId == period.id,
                                onClick = { onPeriodSelected(period.id) },
                            )
                        }
                    }
                }

                // Historical Average + Approval Rate
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(
                            text = DaioTheme.strings.historicalAverageHeader,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = state.historicalAverageLabel,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = " / 20",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                        ) {
                            DaioStatCard(
                                label = s.tr("Créditos", "Credits"),
                                value = state.totalCreditsLabel,
                                subtitle = s.tr("En el filtro actual", "In current filter"),
                                modifier = Modifier.weight(1f),
                                variant = DaioCardVariant.Outlined,
                            )
                            DaioStatCard(
                                label = s.tr("Tasa de Aprobación", "Approval Rate"),
                                value = state.approvalRateLabel,
                                subtitle = state.approvedSubjectsSubtitle,
                                modifier = Modifier.weight(1f),
                                variant = DaioCardVariant.Outlined,
                            )
                        }
                    }
                }

                // Evolution Chart
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.tr("Evolución Semestral", "Semester Evolution"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = s.tr("Escala 0 - 20", "Scale 0 - 20"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        if (state.evolutionPoints.isEmpty()) {
                            Text(
                                text = s.tr("Aún no hay calificaciones registradas para graficar.", "No recorded grades to chart yet."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            DaioLineChart(
                                points = state.evolutionPoints,
                                minValue = 0f,
                                maxValue = 20f,
                            )
                            Spacer(Modifier.height(DaioSpacing.sm))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = s.tr("— Promedio Ponderado", "— Weighted Average"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${s.tr("Máximo", "Peak")}: ${state.bestPeriodLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }
                }

                // Performance by Subject
                item {
                    Text(s.tr("Rendimiento por Asignatura", "Performance by Subject"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioCard(variant = DaioCardVariant.Filled) {
                        if (state.subjectPerformances.isEmpty()) {
                            Text(
                                text = s.tr("Sin asignaturas en este período.", "No subjects in this term."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.md)) {
                                state.subjectPerformances.forEach { row ->
                                    DaioProgressBar(
                                        progress = row.progress,
                                        label = "${row.title} · ${row.performanceLabel}",
                                        valueText = row.gradeLabel,
                                    )
                                }
                            }
                        }
                    }
                }

                // Task Efficiency
                item {
                    Text(s.tr("Eficiencia en Tareas y Entregas", "Task & Delivery Efficiency"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioStatCard(
                        label = s.tr("Cumplimiento de entregas", "On-time completion"),
                        value = state.onTimeRateLabel,
                        subtitle = state.tasksEfficiencySubtitle,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Academic Goal Simulator
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.tr("Simulador de Meta Académica", "Academic Goal Simulator"), style = MaterialTheme.typography.titleMedium)
                            DaioStatusBadge(
                                level = if (state.isGoalAchievable) DaioStatusLevel.Success else DaioStatusLevel.Warning,
                                label = if (state.isGoalAchievable) s.tr("Alcanzable", "Achievable") else s.tr("Exigente", "Ambitious"),
                            )
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                        ) {
                            DaioTextField(
                                value = state.targetAverageInput,
                                onValueChange = onTargetAverageChange,
                                label = s.tr("Meta deseada (/20)", "Target average (/20)"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            DaioTextField(
                                value = state.remainingCreditsInput,
                                onValueChange = onRemainingCreditsChange,
                                label = s.tr("Créditos por cursar", "Remaining credits"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(DaioSpacing.md))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(DaioSpacing.md),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = s.tr("Nota proyectada necesaria:", "Projected grade needed:"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = state.simulatedRequiredGradeLabel,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                        Spacer(Modifier.height(DaioSpacing.xs))
                        Text(
                            text = state.simulationMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
