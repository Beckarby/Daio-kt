package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing

enum class DaioCardVariant {
    Filled,
    Elevated,
    Outlined,
}

@Composable
fun DaioCard(
    modifier: Modifier = Modifier,
    variant: DaioCardVariant = DaioCardVariant.Filled,
    contentPadding: PaddingValues = PaddingValues(DaioSpacing.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val innerContent: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }

    when (variant) {
        DaioCardVariant.Filled -> {
            val colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
            if (onClick != null) {
                Card(
                    onClick = onClick,
                    modifier = modifier,
                    shape = shape,
                    colors = colors,
                    content = innerContent,
                )
            } else {
                Card(
                    modifier = modifier,
                    shape = shape,
                    colors = colors,
                    content = innerContent,
                )
            }
        }

        DaioCardVariant.Elevated -> {
            val colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
            if (onClick != null) {
                ElevatedCard(
                    onClick = onClick,
                    modifier = modifier,
                    shape = shape,
                    colors = colors,
                    content = innerContent,
                )
            } else {
                ElevatedCard(
                    modifier = modifier,
                    shape = shape,
                    colors = colors,
                    content = innerContent,
                )
            }
        }

        DaioCardVariant.Outlined -> {
            val colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
            val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            if (onClick != null) {
                OutlinedCard(
                    onClick = onClick,
                    modifier = modifier,
                    shape = shape,
                    colors = colors,
                    border = border,
                    content = innerContent,
                )
            } else {
                OutlinedCard(
                    modifier = modifier,
                    shape = shape,
                    colors = colors,
                    border = border,
                    content = innerContent,
                )
            }
        }
    }
}
