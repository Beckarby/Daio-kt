package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme

enum class DaioBannerVariant {
    Info,
    Success,
    Warning,
    Error,
}

@Composable
fun DaioBanner(
    message: String,
    modifier: Modifier = Modifier,
    variant: DaioBannerVariant = DaioBannerVariant.Info,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val (containerColor, contentColor, icon) = when (variant) {
        DaioBannerVariant.Info -> Triple(
            DaioTheme.colors.infoContainer,
            DaioTheme.colors.onInfoContainer,
            DaioIcons.Info,
        )
        DaioBannerVariant.Success -> Triple(
            DaioTheme.colors.successContainer,
            DaioTheme.colors.onSuccessContainer,
            DaioIcons.Check,
        )
        DaioBannerVariant.Warning -> Triple(
            DaioTheme.colors.warningContainer,
            DaioTheme.colors.onWarningContainer,
            DaioIcons.Warning,
        )
        DaioBannerVariant.Error -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            DaioIcons.Warning,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor)
            .padding(horizontal = DaioSpacing.md, vertical = DaioSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(DaioSpacing.sm))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(Modifier.width(DaioSpacing.sm))
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                )
            }
        }
    }
}
