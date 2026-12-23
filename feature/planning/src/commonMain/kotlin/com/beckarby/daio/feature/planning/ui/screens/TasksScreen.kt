package com.beckarby.daio.feature.planning.ui.screens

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioDialog
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioFilterChip
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import com.beckarby.daio.feature.planning.presentation.TaskFilter
import com.beckarby.daio.feature.planning.presentation.TaskItemUi
import com.beckarby.daio.feature.planning.presentation.TasksUiState
import com.beckarby.daio.feature.planning.ui.components.TaskCard

/**
 * 12_Tareas
 */
@Composable
internal fun TasksScreen(
    state: TasksUiState,
    onFilterSelected: (TaskFilter) -> Unit,
    onAddTaskClick: () -> Unit,
    onTaskClick: (String) -> Unit,
    onToggleTaskDone: (String, TaskStatus) -> Unit,
    onEditTaskClick: (String) -> Unit,
    onDeleteTaskConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<TaskItemUi?>(null) }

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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                ) {
                    DaioCard(
                        modifier = Modifier.weight(1f),
                        variant = DaioCardVariant.Filled,
                    ) {
                        Text(
                            text = DaioTheme.strings.toDeliverHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(DaioSpacing.xs))
                        Text(
                            text = "${state.pendingCount} ${DaioTheme.strings.pendingSuffix}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    DaioCard(
                        modifier = Modifier.weight(1f),
                        variant = DaioCardVariant.Filled,
                    ) {
                        Text(
                            text = DaioTheme.strings.weeklyPaceHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(DaioSpacing.xs))
                        Text(
                            text = "${state.completionPercent}% ${DaioTheme.strings.completedSuffix}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    TaskFilter.entries.forEach { filter ->
                        DaioFilterChip(
                            label = filter.label,
                            selected = state.filter == filter,
                            onClick = { onFilterSelected(filter) },
                            centerLabel = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (state.tasks.isEmpty()) {
                item {
                    DaioEmptyState(
                        title = DaioTheme.strings.noTasksTitle,
                        description = DaioTheme.strings.noTasksDesc,
                        icon = { Icon(DaioIcons.TaskCheck, contentDescription = null) },
                    )
                }
            } else {
                items(state.tasks, key = { it.id }) { task ->
                    TaskCard(
                        item = task,
                        onClick = { onTaskClick(task.id) },
                        onToggleDone = { onToggleTaskDone(task.id, task.status) },
                        onEditClick = { onEditTaskClick(task.id) },
                        onDeleteClick = { pendingDelete = task },
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            item {
                Spacer(Modifier.height(DaioSpacing.xs))
                DaioButton(
                    text = DaioTheme.strings.registerTaskButton,
                    onClick = onAddTaskClick,
                    variant = DaioButtonVariant.Primary,
                )
            }
        }
    }

    pendingDelete?.let { target ->
        DaioDialog(
            title = DaioTheme.strings.deleteTaskTitle,
            message = "\"${target.title}\"?",
            confirmLabel = DaioTheme.strings.deleteConfirmLabel,
            dismissLabel = DaioTheme.strings.cancelLabel,
            isDestructive = true,
            onConfirm = {
                onDeleteTaskConfirm(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
