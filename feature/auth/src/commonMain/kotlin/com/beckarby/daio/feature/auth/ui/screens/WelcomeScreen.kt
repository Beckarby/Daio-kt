package com.beckarby.daio.feature.auth.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beckarby.daio.core.designsystem.components.DaioBrandLogo
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.daioBrandFontFamily

/**
 * 01_Inicio: Rendered in Monochrome Light via AuthFlow.
 */
@Composable
internal fun WelcomeScreen(
    onCreateAccountClick: () -> Unit,
    onLoginClick: () -> Unit,
    onContinueOfflineClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brandFont = daioBrandFontFamily()
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = DaioSpacing.xl, vertical = DaioSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(DaioSpacing.xxl))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DaioBrandLogo(size = 104.dp, contentDescription = "Daio")
                    Spacer(Modifier.height(DaioSpacing.lg))
                    Text(
                        text = "Daio",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = brandFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 40.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(DaioSpacing.xs))
                    Text(
                        text = "Gestión académica",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MaterialTheme(
                        typography = MaterialTheme.typography.copy(
                            labelLarge = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = brandFont,
                            ),
                        ),
                    ) {
                        DaioButton(
                            text = "Crear cuenta",
                            onClick = onCreateAccountClick,
                            variant = DaioButtonVariant.Primary,
                        )
                        Spacer(Modifier.height(DaioSpacing.md))
                        DaioButton(
                            text = "Iniciar sesión",
                            onClick = onLoginClick,
                            variant = DaioButtonVariant.Secondary,
                        )
                    }
                    Spacer(Modifier.height(DaioSpacing.sm))
                    androidx.compose.material3.TextButton(
                        onClick = onContinueOfflineClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Continuar offline",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
}
