package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme

enum class DaioStatusLevel {
    Neutral,
    Info,
    Success,
    Warning,
    Error,
}

@Composable
fun DaioStatusBadge(
    level: DaioStatusLevel,
    label: String,
    modifier: Modifier = Modifier,
) {
    val (containerColor, contentColor) = when (level) {
        DaioStatusLevel.Neutral -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        DaioStatusLevel.Info -> DaioTheme.colors.infoContainer to DaioTheme.colors.onInfoContainer
        DaioStatusLevel.Success -> DaioTheme.colors.successContainer to DaioTheme.colors.onSuccessContainer
        DaioStatusLevel.Warning -> DaioTheme.colors.warningContainer to DaioTheme.colors.onWarningContainer
        DaioStatusLevel.Error -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(containerColor)
            .padding(horizontal = DaioSpacing.sm, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}
