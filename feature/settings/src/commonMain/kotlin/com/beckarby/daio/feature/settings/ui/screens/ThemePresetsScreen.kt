package com.beckarby.daio.feature.settings.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.feature.settings.ui.components.ThemePresetCard

private data class PresetSpec(
    val id: DaioThemeId,
    val title: String,
    val subtitle: String,
    val description: String,
    val swatches: List<Color>,
)

private val PRESET_SPECS = listOf(
    PresetSpec(
        id = DaioThemeId.Monochrome,
        title = "Clásico Monocromático",
        subtitle = "Escala de grises (wireframe)",
        description = "Esquema neutro en escala de grises y de alto contraste. Es el tema por defecto de la aplicación.",
        swatches = listOf(Color(0xFF18181B), Color(0xFF52525B), Color(0xFFD4D4D8), Color(0xFFF4F4F5)),
    ),
    PresetSpec(
        id = DaioThemeId.Violet,
        title = "Violeta",
        subtitle = "Paleta Vivid Nightfall",
        description = "Violetas e índigos profundos con acentos suaves en lavanda. Buen contraste sobre fondos claros.",
        swatches = listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFA78BFA), Color(0xFFEDE9FE)),
    ),
    PresetSpec(
        id = DaioThemeId.Green,
        title = "Verde",
        subtitle = "Paleta verde",
        description = "Verdes profundos con buen contraste sobre fondos claros, para barras de avance y acciones principales.",
        swatches = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF34D399), Color(0xFFD1FAE5)),
    ),
)

/**
 * 22_Temas_predefinidos
 */
@Composable
internal fun ThemePresetsScreen(
    activeThemeId: DaioThemeId,
    onBackClick: () -> Unit,
    onApplyTheme: (DaioThemeId) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingSelection by remember(activeThemeId) { mutableStateOf(activeThemeId) }
    val activeSpec = PRESET_SPECS.firstOrNull { it.id == activeThemeId } ?: PRESET_SPECS.first()
    val strings = DaioTheme.strings

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = strings.predefinedThemesTitle,
                onBackClick = onBackClick,
                backContentDescription = strings.backLabel,
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(DaioSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                item {
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(
                            text = "Personaliza la apariencia seleccionando un tema predefinido. Los cambios se aplican al instante y se guardan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Current config banner
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(DaioSpacing.lg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = strings.currentConfigHeader,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                )
                                Text(
                                    text = activeSpec.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Text(
                                    text = activeSpec.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                )
                            }
                            DaioStatusBadge(DaioStatusLevel.Success, strings.inUseBadge)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.availablePresetsHeader,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "${PRESET_SPECS.size} opciones",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                PRESET_SPECS.forEach { spec ->
                    item(key = spec.id.name) {
                        ThemePresetCard(
                            themeId = spec.id,
                            title = spec.title,
                            subtitle = spec.subtitle,
                            description = spec.description,
                            swatches = spec.swatches,
                            selected = pendingSelection == spec.id,
                            isActive = activeThemeId == spec.id,
                            onSelect = {
                                pendingSelection = spec.id
                                onApplyTheme(spec.id)
                            },
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(DaioSpacing.xs))
                    Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                        DaioButton(
                            text = strings.applyThemeButton,
                            onClick = {
                                onApplyTheme(pendingSelection)
                                onBackClick()
                            },
                            variant = DaioButtonVariant.Primary,
                        )
                        DaioButton(
                            text = strings.resetDefaultButton,
                            onClick = {
                                pendingSelection = DaioThemeId.Monochrome
                                onApplyTheme(DaioThemeId.Monochrome)
                            },
                            variant = DaioButtonVariant.Secondary,
                        )
                    }
                }
            }
        }
    }
}
