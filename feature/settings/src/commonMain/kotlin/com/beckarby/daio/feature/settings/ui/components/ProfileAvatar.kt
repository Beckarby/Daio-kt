package com.beckarby.daio.feature.settings.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Composable
internal expect fun ProfileAvatarImage(
    photoPath: String?,
    size: Dp,
    modifier: Modifier = Modifier,
)
