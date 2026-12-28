package com.beckarby.daio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.academic.domain.model.GradingScale

@Composable
internal fun FirstUseScreen(
    onComplete: (
        institutionName: String,
        programName: String,
        curriculumName: String,
        periodName: String,
        totalWeeks: Int,
        currentWeek: Int,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var institutionName by remember { mutableStateOf("") }
    var programName by remember { mutableStateOf("") }
    var curriculumName by remember { mutableStateOf("") }
    var gradingScale by remember { mutableStateOf(GradingScale.Scale20) }
    var periodName by remember { mutableStateOf("") }
    var totalWeeksText by remember { mutableStateOf("13") }
    var currentWeekText by remember { mutableStateOf("1") }

    var institutionError by remember { mutableStateOf<String?>(null) }
    var programError by remember { mutableStateOf<String?>(null) }
    var curriculumError by remember { mutableStateOf<String?>(null) }
    var periodError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Primer uso",
                centered = false,
            )
        },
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
                Column {
                    Text(
                        text = "Configura tu espacio académico",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(DaioSpacing.xs))
                    Text(
                        text = "Crea tu pensum inicial y elige el período activo. Podrás editarlo luego en Pensum y Ajustes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = "1. Tu pensum inicial",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = institutionName,
                        onValueChange = {
                            institutionName = it
                            institutionError = null
                        },
                        label = "Institución o universidad",
                        placeholder = "Ej. Universidad Rafael Urdaneta",
                        errorText = institutionError,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = programName,
                        onValueChange = {
                            programName = it
                            programError = null
                        },
                        label = "Carrera o programa",
                        placeholder = "Ej. Ingeniería en Computación",
                        errorText = programError,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = curriculumName,
                        onValueChange = {
                            curriculumName = it
                            curriculumError = null
                        },
                        label = "Nombre del pensum",
                        placeholder = "Ej. Pensum 2024",
                        errorText = curriculumError,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioSelect(
                        selectedLabel = gradingScale.displayName,
                        options = GradingScale.entries.map { it to it.displayName },
                        onOptionSelected = { gradingScale = it },
                        label = "Sistema de calificación del pensum",
                    )
                }

                DaioCard(variant = DaioCardVariant.Filled) {
                    Text(
                        text = "2. Período académico activo",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = periodName,
                        onValueChange = {
                            periodName = it
                            periodError = null
                        },
                        label = "Nombre del período",
                        placeholder = "Ej. 2026-1, Semestre A, Trimestre II",
                        errorText = periodError,
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = totalWeeksText,
                        onValueChange = { totalWeeksText = it.filter(Char::isDigit).take(2) },
                        label = "Duración (semanas)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Spacer(Modifier.height(DaioSpacing.md))
                    DaioTextField(
                        value = currentWeekText,
                        onValueChange = { currentWeekText = it.filter(Char::isDigit).take(2) },
                        label = "Semana actual",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }

                DaioButton(
                    text = "Comenzar en Daio",
                    onClick = {
                        val validInstitution = institutionName.trim().length >= 2
                        val validProgram = programName.trim().length >= 2
                        val validCurriculum = curriculumName.trim().length >= 2
                        val validPeriod = periodName.trim().length >= 2

                        institutionError = if (!validInstitution) "Ingresa tu institución o universidad" else null
                        programError = if (!validProgram) "Ingresa tu carrera o programa" else null
                        curriculumError = if (!validCurriculum) "Ingresa un nombre para el pensum" else null
                        periodError = if (!validPeriod) "Ingresa el período activo" else null

                        if (validInstitution && validProgram && validCurriculum && validPeriod) {
                            val totalWeeks = (totalWeeksText.toIntOrNull() ?: 18).coerceIn(1, 52)
                            val currentWeek = (currentWeekText.toIntOrNull() ?: 1).coerceIn(1, totalWeeks)
                            onComplete(
                                institutionName.trim(),
                                programName.trim(),
                                curriculumName.trim(),
                                periodName.trim(),
                                totalWeeks,
                                currentWeek,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    variant = DaioButtonVariant.Primary,
                )
            }
        }
    }
}
