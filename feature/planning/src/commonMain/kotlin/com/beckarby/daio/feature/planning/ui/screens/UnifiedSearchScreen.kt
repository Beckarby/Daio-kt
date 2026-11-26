package com.beckarby.daio.feature.planning.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioFilterChip
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.planning.domain.model.SearchHitKind
import com.beckarby.daio.feature.planning.presentation.SearchLabelsUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedSearchScreen(
    state: SearchLabelsUiState,
    onBackClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onKindSelected: (SearchHitKind?) -> Unit,
    onCreateLabel: (String, String) -> Unit,
    onDeleteLabel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var newLabelName by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Búsqueda y Etiquetas",
                onBackClick = onBackClick,
                backContentDescription = "Volver",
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
                    DaioTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholder = "Buscar en materias, tareas, eventos y documentos...",
                        leadingIcon = { Icon(DaioIcons.Search, contentDescription = null) },
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs)) {
                        item {
                            DaioFilterChip(
                                label = "Todo",
                                selected = state.selectedKind == null,
                                onClick = { onKindSelected(null) },
                            )
                        }
                        items(SearchHitKind.entries) { kind ->
                            DaioFilterChip(
                                label = kind.label,
                                selected = state.selectedKind == kind,
                                onClick = { onKindSelected(kind) },
                            )
                        }
                    }
                }

                if (state.query.isNotBlank()) {
                    if (state.hits.isEmpty()) {
                        item {
                            DaioEmptyState(
                                title = "Sin resultados",
                                description = "No se encontraron coincidencias locales para \"${state.query}\".",
                            )
                        }
                    } else {
                        items(state.hits, key = { "${it.kind.storageKey}-${it.id}" }) { hit ->
                            DaioCard(variant = DaioCardVariant.Filled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = hit.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f),
                                    )
                                    DaioStatusBadge(
                                        level = DaioStatusLevel.Info,
                                        label = hit.kind.label,
                                    )
                                }
                            }
                        }
                    }
                }

                // Labels section
                item {
                    Spacer(Modifier.height(DaioSpacing.sm))
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(
                            text = "Etiquetas",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DaioTextField(
                                value = newLabelName,
                                onValueChange = { newLabelName = it },
                                placeholder = "Nueva etiqueta (ej. Parciales)",
                                modifier = Modifier.weight(1f),
                            )
                            DaioButton(
                                text = "Crear",
                                onClick = {
                                    if (newLabelName.isNotBlank()) {
                                        onCreateLabel(newLabelName, "#059669")
                                        newLabelName = ""
                                    }
                                },
                                variant = DaioButtonVariant.Primary,
                            )
                        }
                        if (state.labels.isNotEmpty()) {
                            Spacer(Modifier.height(DaioSpacing.sm))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                            ) {
                                state.labels.forEach { label ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        DaioStatusBadge(
                                            level = DaioStatusLevel.Success,
                                            label = label.name,
                                        )
                                        IconButton(onClick = { onDeleteLabel(label.id) }) {
                                            Icon(DaioIcons.Close, contentDescription = "Eliminar etiqueta")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
