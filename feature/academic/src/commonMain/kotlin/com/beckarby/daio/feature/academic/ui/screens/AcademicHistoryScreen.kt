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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatCard
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.academic.presentation.PensumUiState

@Composable
internal fun AcademicHistoryScreen(
    state: PensumUiState,
    modifier: Modifier = Modifier,
) {
    val strings = DaioTheme.strings
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(DaioSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                DaioStatCard(
                    label = strings.approvedSubjectsHeader,
                    value = "${state.approvedHistoryCourses.size}",
                    modifier = Modifier.weight(1f),
                )
                DaioStatCard(
                    label = strings.certifiedCreditsHeader,
                    value = "${state.progress.approvedCredits}",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (state.approvedHistoryCourses.isEmpty()) {
            item {
                DaioEmptyState(
                    title = strings.emptyHistoryTitle,
                    description = strings.emptyHistoryDesc,
                    icon = { Icon(DaioIcons.BookOpen, contentDescription = null) },
                )
            }
        } else {
            items(state.approvedHistoryCourses, key = { it.id }) { course ->
                DaioCard(variant = DaioCardVariant.Filled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${course.code} · ${course.name}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Spacer(Modifier.height(DaioSpacing.xs))
                            Text(
                                text = "${course.credits} Créditos" + if (course.isElective) " · Electiva" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DaioStatusBadge(
                            level = DaioStatusLevel.Success,
                            label = course.finalGrade?.let { "Nota: $it" } ?: "Aprobada",
                        )
                    }
                }
            }
        }
    }
}
