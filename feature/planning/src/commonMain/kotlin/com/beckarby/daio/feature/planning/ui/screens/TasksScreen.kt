package com.beckarby.daio.feature.planning.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioDialog
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useTwoColumns = maxWidth >= 700.dp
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
                val strings = DaioTheme.strings
                val filters = TaskFilter.entries
                val filterLabels = filters.map { filter ->
                    when (filter) {
                        TaskFilter.All -> strings.filterAllLabel
                        TaskFilter.Pending -> strings.filterPendingLabel
                        TaskFilter.Completed -> strings.filterCompletedLabel
                    }
                }
                DaioSegmentedControl(
                    options = filterLabels,
                    selectedIndex = filters.indexOf(state.filter).coerceAtLeast(0),
                    onOptionSelected = { idx -> onFilterSelected(filters[idx]) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.tasks.isEmpty()) {
                item {
                    DaioEmptyState(
                        title = DaioTheme.strings.noTasksTitle,
                        description = DaioTheme.strings.noTasksDesc,
                        icon = { Icon(DaioIcons.TaskCheck, contentDescription = null) },
                    )
                }
            } else if (useTwoColumns) {
                items(state.tasks.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                    ) {
                        pair.forEach { task ->
                            TaskCard(
                                item = task,
                                onClick = { onTaskClick(task.id) },
                                onToggleDone = { onToggleTaskDone(task.id, task.status) },
                                onEditClick = { onEditTaskClick(task.id) },
                                onDeleteClick = { pendingDelete = task },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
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
