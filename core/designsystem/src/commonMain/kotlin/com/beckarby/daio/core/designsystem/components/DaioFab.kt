package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.beckarby.daio.core.designsystem.theme.DaioSpacing

@Composable
fun DaioFab(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {
        Icon(
            imageVector = DaioIcons.Add,
            contentDescription = contentDescription,
        )
    },
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(DaioSpacing.fabSize),
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        icon()
    }
}
