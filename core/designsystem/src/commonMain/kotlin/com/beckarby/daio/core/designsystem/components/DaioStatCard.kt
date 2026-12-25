package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing

@Composable
fun DaioStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unitSuffix: String? = null,
    subtitle: String? = null,
    progress: Float? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    variant: DaioCardVariant = DaioCardVariant.Filled,
    contentPadding: PaddingValues = PaddingValues(DaioSpacing.lg),
    labelMinLines: Int = 1,
    labelMaxLines: Int = Int.MAX_VALUE,
) {
    DaioCard(
        modifier = modifier,
        variant = variant,
        contentPadding = contentPadding,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = labelMinLines,
                maxLines = labelMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(DaioSpacing.xs))
                trailingIcon()
            }
        }
        Spacer(Modifier.height(DaioSpacing.xs))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!unitSuffix.isNullOrBlank()) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unitSuffix,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (progress != null) {
            Spacer(Modifier.height(DaioSpacing.sm))
            DaioProgressBar(progress = progress)
        }
    }
}
