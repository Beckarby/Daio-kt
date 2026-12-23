package com.beckarby.daio.feature.academic.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal expect fun DocumentPreviewSurface(
    localPath: String?,
    fileExtension: String,
    modifier: Modifier = Modifier,
)
