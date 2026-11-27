package com.beckarby.daio.feature.planning.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioCheckbox
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioPriorityIndicator
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import com.beckarby.daio.feature.planning.presentation.TaskItemUi

/**
 * 12_Tareas item card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskCard(
    item: TaskItemUi,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DaioCard(
        modifier = modifier.fillMaxWidth(),
        variant = DaioCardVariant.Filled,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DaioCheckbox(
                checked = item.isDone,
                onCheckedChange = { onToggleDone() },
            )
            Spacer(Modifier.width(DaioSpacing.xs))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (item.isDone) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(DaioSpacing.xs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                ) {
                    Text(
                        text = item.subjectUpperLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (item.isDone) {
                        DaioStatusBadge(
                            level = DaioStatusLevel.Success,
                            label = item.statusLabel,
                        )
                    } else {
                        DaioPriorityIndicator(
                            level = item.priority,
                            label = item.priorityLabel,
                        )
                    }
                }
            }
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.size(DaioSpacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = DaioIcons.Edit,
                    contentDescription = "Editar tarea",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(DaioSpacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = DaioIcons.Delete,
                    contentDescription = "Eliminar tarea",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.height(DaioSpacing.sm))
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(DaioSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (item.isDone) DaioIcons.Check else DaioIcons.Clock,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(DaioSpacing.xs))
                Text(
                    text = item.dueLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (item.status == TaskStatus.Draft) "Borrador" else item.statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
