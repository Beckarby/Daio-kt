package com.beckarby.daio.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioBottomBar
import com.beckarby.daio.core.designsystem.components.DaioBottomBarItem
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioCheckbox
import com.beckarby.daio.core.designsystem.components.DaioChip
import com.beckarby.daio.core.designsystem.components.DaioDialog
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioFab
import com.beckarby.daio.core.designsystem.components.DaioFilterChip
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioPriorityIndicator
import com.beckarby.daio.core.designsystem.components.DaioProgressBar
import com.beckarby.daio.core.designsystem.components.DaioRadio
import com.beckarby.daio.core.designsystem.components.DaioSnackbarHost
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioSwitch
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.components.PriorityLevel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.designsystem.theme.DaioThemeId
import com.beckarby.daio.core.designsystem.theme.DaioThemeMode
import kotlinx.coroutines.launch

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "DAIO Design System Catalog",
        state = rememberWindowState(width = 1120.dp, height = 820.dp),
    ) {
        CatalogApp()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogApp() {
    var selectedTheme by remember { mutableStateOf(DaioThemeId.Monochrome) }
    var selectedMode by remember { mutableStateOf(DaioThemeMode.Light) }
    var selectedTab by remember { mutableStateOf("summary") }

    var textValue by remember { mutableStateOf("Cálculo III") }
    var passwordValue by remember { mutableStateOf("secreto123") }
    var switchChecked by remember { mutableStateOf(true) }
    var checkboxChecked by remember { mutableStateOf(true) }
    var radioSelection by remember { mutableStateOf(0) }
    var filterSelected by remember { mutableStateOf(true) }
    var showDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val bottomItems = remember {
        listOf(
            DaioBottomBarItem("summary", "Resumen") { Icon(DaioIcons.SummaryGrid, contentDescription = null) },
            DaioBottomBarItem("subjects", "Materias") { Icon(DaioIcons.BookOpen, contentDescription = null) },
            DaioBottomBarItem("tasks", "Tareas") { Icon(DaioIcons.TaskCheck, contentDescription = null) },
            DaioBottomBarItem("calendar", "Calendario") { Icon(DaioIcons.Calendar, contentDescription = null) },
            DaioBottomBarItem("settings", "Ajustes") { Icon(DaioIcons.Settings, contentDescription = null) },
        )
    }

    DaioTheme(
        themeId = selectedTheme,
        themeMode = selectedMode,
    ) {
        Scaffold(
            topBar = {
                DaioTopBar(
                    title = "DAIO Component Catalog",
                    centered = true,
                )
            },
            bottomBar = {
                DaioBottomBar(
                    items = bottomItems,
                    selectedId = selectedTab,
                    onItemSelected = { selectedTab = it },
                )
            },
            floatingActionButton = {
                DaioFab(
                    onClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar("FAB presionado en tema ${selectedTheme.name}")
                        }
                    },
                    contentDescription = "Agregar",
                )
            },
            snackbarHost = { DaioSnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(DaioSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.lg),
                ) {
                    // Theme & Mode Switcher
                    DaioCard(variant = DaioCardVariant.Outlined) {
                        Text("Tema y Modo", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(DaioSpacing.sm))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                            DaioThemeId.entries.forEach { themeId ->
                                DaioFilterChip(
                                    label = themeId.name,
                                    selected = selectedTheme == themeId,
                                    onClick = { selectedTheme = themeId },
                                )
                            }
                        }
                        Spacer(Modifier.height(DaioSpacing.sm))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                            DaioThemeMode.entries.forEach { mode ->
                                DaioFilterChip(
                                    label = mode.name,
                                    selected = selectedMode == mode,
                                    onClick = { selectedMode = mode },
                                )
                            }
                        }
                    }

                    // Buttons
                    CatalogSection("Botones") {
                        DaioButton(
                            text = "Botón Primario",
                            onClick = {
                                scope.launch { snackbarHostState.showSnackbar("Acción primaria") }
                            },
                            variant = DaioButtonVariant.Primary,
                        )
                        DaioButton(
                            text = "Botón Secundario",
                            onClick = {},
                            variant = DaioButtonVariant.Secondary,
                        )
                        DaioButton(
                            text = "Botón Destructivo",
                            onClick = { showDialog = true },
                            variant = DaioButtonVariant.Destructive,
                        )
                    }

                    // Text Fields
                    CatalogSection("Campos de Texto") {
                        DaioTextField(
                            value = textValue,
                            onValueChange = { textValue = it },
                            label = "Nombre de materia",
                            placeholder = "Ej. Algoritmos",
                            maxLength = 40,
                        )
                        DaioTextField(
                            value = passwordValue,
                            onValueChange = { passwordValue = it },
                            label = "Contraseña",
                            isPassword = true,
                            passwordToggleContentDescription = "Mostrar u ocultar contraseña",
                        )
                        DaioTextField(
                            value = "valor@",
                            onValueChange = {},
                            label = "Correo con error",
                            errorText = "Formato de correo inválido",
                        )
                    }

                    // Chips & Selection Controls
                    CatalogSection("Chips y Controles de Selección") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                            DaioChip(label = "Acción rápida", onClick = {})
                            DaioFilterChip(
                                label = "Pendientes",
                                selected = filterSelected,
                                onClick = { filterSelected = !filterSelected },
                            )
                        }
                        DaioSwitch(
                            checked = switchChecked,
                            onCheckedChange = { switchChecked = it },
                            label = "Sincronización automática",
                        )
                        DaioCheckbox(
                            checked = checkboxChecked,
                            onCheckedChange = { checkboxChecked = it },
                            label = "Recordatorio 1 hora antes",
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md)) {
                            DaioRadio(
                                selected = radioSelection == 0,
                                onClick = { radioSelection = 0 },
                                label = "Teoría",
                            )
                            DaioRadio(
                                selected = radioSelection == 1,
                                onClick = { radioSelection = 1 },
                                label = "Práctica",
                            )
                        }
                    }

                    // Status Badges, Priority Indicators & Progress
                    CatalogSection("Estados, Prioridades y Progreso") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                        ) {
                            DaioStatusBadge(DaioStatusLevel.Neutral, "Pendiente")
                            DaioStatusBadge(DaioStatusLevel.Info, "En curso")
                            DaioStatusBadge(DaioStatusLevel.Success, "Completado")
                            DaioStatusBadge(DaioStatusLevel.Warning, "Por entregar")
                            DaioStatusBadge(DaioStatusLevel.Error, "Atrasada")
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.lg)) {
                            DaioPriorityIndicator(PriorityLevel.Low, "Baja")
                            DaioPriorityIndicator(PriorityLevel.Medium, "Media")
                            DaioPriorityIndicator(PriorityLevel.High, "Alta")
                            DaioPriorityIndicator(PriorityLevel.Urgent, "Urgente")
                        }
                        DaioProgressBar(
                            progress = 0.68f,
                            label = "Avance del pensum",
                            valueText = "68 %",
                        )
                    }

                    // Cards & Banners
                    CatalogSection("Tarjetas y Banners") {
                        DaioBanner(
                            message = "2 cambios pendientes por sincronizar",
                            variant = DaioBannerVariant.Warning,
                            actionLabel = "Sincronizar",
                            onActionClick = {
                                scope.launch { snackbarHostState.showSnackbar("Sincronizando...") }
                            },
                        )
                        DaioBanner(
                            message = "Todo sincronizado correctamente",
                            variant = DaioBannerVariant.Success,
                        )
                        DaioBanner(
                            message = "Error de conexión con el servidor",
                            variant = DaioBannerVariant.Error,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                        ) {
                            DaioCard(
                                modifier = Modifier.weight(1f),
                                variant = DaioCardVariant.Filled,
                            ) {
                                Text("Filled Card", style = MaterialTheme.typography.titleSmall)
                                Text("Contenido de ejemplo", style = MaterialTheme.typography.bodySmall)
                            }
                            DaioCard(
                                modifier = Modifier.weight(1f),
                                variant = DaioCardVariant.Elevated,
                            ) {
                                Text("Elevated Card", style = MaterialTheme.typography.titleSmall)
                                Text("Contenido de ejemplo", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Empty State
                    CatalogSection("Estado Vacío") {
                        DaioEmptyState(
                            title = "Sin tareas pendientes",
                            description = "Crea una nueva tarea para comenzar a organizar tu semana.",
                            icon = { Icon(DaioIcons.Check, contentDescription = null) },
                            actionLabel = "Crear tarea",
                            onActionClick = {
                                scope.launch { snackbarHostState.showSnackbar("Crear tarea") }
                            },
                        )
                    }
                }
            }
        }

        if (showDialog) {
            DaioDialog(
                title = "Confirmar eliminación",
                message = "¿Seguro que deseas eliminar este elemento? Esta acción se sincronizará con tu cuenta.",
                confirmLabel = "Eliminar",
                dismissLabel = "Cancelar",
                isDestructive = true,
                onConfirm = { showDialog = false },
                onDismiss = { showDialog = false },
            )
        }
    }
}

@Composable
private fun CatalogSection(
    title: String,
    content: @Composable () -> Unit,
) {
    DaioCard(
        modifier = Modifier.fillMaxWidth(),
        variant = DaioCardVariant.Filled,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(DaioSpacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.md)) {
            content()
        }
    }
}
