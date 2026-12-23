package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import com.beckarby.daio.core.designsystem.theme.DaioSpacing

@Composable
fun DaioSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val onToggle: (Boolean) -> Unit = { next ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onCheckedChange(next)
    }
    if (label == null) {
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = modifier,
            enabled = enabled,
            colors = daioSwitchColors(),
        )
    } else {
        Row(
            modifier = modifier
                .heightIn(min = DaioSpacing.minTouchTarget)
                .clickable(
                    enabled = enabled,
                    role = Role.Switch,
                    onClick = { onToggle(!checked) },
                )
                .padding(horizontal = DaioSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(DaioSpacing.md))
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                colors = daioSwitchColors(),
            )
        }
    }
}

@Composable
fun DaioCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val onToggle: (Boolean) -> Unit = { next ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onCheckedChange(next)
    }
    if (label == null) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = modifier,
            enabled = enabled,
            colors = daioCheckboxColors(),
        )
    } else {
        Row(
            modifier = modifier
                .heightIn(min = DaioSpacing.minTouchTarget)
                .clickable(
                    enabled = enabled,
                    role = Role.Checkbox,
                    onClick = { onToggle(!checked) },
                )
                .padding(horizontal = DaioSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                colors = daioCheckboxColors(),
            )
            Spacer(Modifier.width(DaioSpacing.sm))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DaioRadio(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    if (label == null) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = daioRadioColors(),
        )
    } else {
        Row(
            modifier = modifier
                .heightIn(min = DaioSpacing.minTouchTarget)
                .clickable(
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
                .padding(horizontal = DaioSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                enabled = enabled,
                colors = daioRadioColors(),
            )
            Spacer(Modifier.width(DaioSpacing.sm))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun daioSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
)

@Composable
private fun daioCheckboxColors() = CheckboxDefaults.colors(
    checkedColor = MaterialTheme.colorScheme.primary,
    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
    uncheckedColor = MaterialTheme.colorScheme.outline,
)

@Composable
private fun daioRadioColors() = RadioButtonDefaults.colors(
    selectedColor = MaterialTheme.colorScheme.primary,
    unselectedColor = MaterialTheme.colorScheme.outline,
)
