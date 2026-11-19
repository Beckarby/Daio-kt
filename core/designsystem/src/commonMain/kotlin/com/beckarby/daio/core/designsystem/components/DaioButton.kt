package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing

enum class DaioButtonVariant {
    Primary,
    Secondary,
    Destructive,
}

@Composable
fun DaioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: DaioButtonVariant = DaioButtonVariant.Primary,
    enabled: Boolean = true,
    fillMaxWidth: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val sizedModifier = modifier
        .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
        .height(DaioSpacing.buttonHeight)

    when (variant) {
        DaioButtonVariant.Primary -> Button(
            onClick = onClick,
            modifier = sizedModifier,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            DaioButtonContent(text = text, leadingIcon = leadingIcon)
        }

        DaioButtonVariant.Secondary -> OutlinedButton(
            onClick = onClick,
            modifier = sizedModifier,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            DaioButtonContent(text = text, leadingIcon = leadingIcon)
        }

        DaioButtonVariant.Destructive -> Button(
            onClick = onClick,
            modifier = sizedModifier,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
            DaioButtonContent(text = text, leadingIcon = leadingIcon)
        }
    }
}

@Composable
private fun DaioButtonContent(
    text: String,
    leadingIcon: (@Composable () -> Unit)?,
) {
    if (leadingIcon != null) {
        leadingIcon()
        Spacer(Modifier.width(DaioSpacing.sm))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
    )
}
