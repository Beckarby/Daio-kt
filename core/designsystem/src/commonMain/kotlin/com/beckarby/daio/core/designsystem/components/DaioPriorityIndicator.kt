package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme

enum class PriorityLevel {
    Low,
    Medium,
    High,
    Urgent,
}

@Composable
fun DaioPriorityIndicator(
    level: PriorityLevel,
    label: String,
    modifier: Modifier = Modifier,
    showContainer: Boolean = true,
) {
    val dotColor = when (level) {
        PriorityLevel.Low -> DaioTheme.colors.priorityLow
        PriorityLevel.Medium -> DaioTheme.colors.priorityMedium
        PriorityLevel.High -> DaioTheme.colors.priorityHigh
        PriorityLevel.Urgent -> DaioTheme.colors.priorityUrgent
    }

    Row(
        modifier = if (showContainer) {
            modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = DaioSpacing.sm, vertical = 4.dp)
        } else {
            modifier
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
