package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import daio_kt.core.designsystem.generated.resources.Res
import daio_kt.core.designsystem.generated.resources.daio_icono
import org.jetbrains.compose.resources.painterResource

/**
 * Renders the fixed black DAIO brand icon regardless of the active theme.
 */
@Composable
fun DaioBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(Res.drawable.daio_icono),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
    )
}
