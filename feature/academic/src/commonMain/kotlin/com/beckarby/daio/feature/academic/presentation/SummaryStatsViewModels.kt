package com.beckarby.daio.feature.academic.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.designsystem.components.DaioChartPoint
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.Subject
import com.beckarby.daio.feature.academic.domain.repository.AcademicSummaryRepository
import com.beckarby.daio.feature.academic.domain.repository.PendingTaskSummary
import com.beckarby.daio.feature.academic.domain.repository.PeriodSummaryInfo
import com.beckarby.daio.feature.academic.domain.repository.UpcomingEventSummary
import com.beckarby.daio.feature.academic.domain.usecase.AcademicStatsCalculator
import com.beckarby.daio.feature.academic.domain.usecase.GradeCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SubjectGradeRowUi(
    val id: String,
    val title: String,
    val gradeLabel: String,
    val performanceLabel: String,
    val progress: Float,
)

@Immutable
data class SummaryUiState(
    val activePeriodLabel: String = "",
    val activePeriodName: String = "",
    val activePeriodCurrentWeek: Int = 0,
    val activePeriodTotalWeeks: Int = 0,
    val currentAverageLabel: String = "0.00",
    val globalAverageLabel: String = "0.00",
    val currentAverageProgress: Float = 0f,
    val globalAverageProgress: Float = 0f,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val tasksProgress: Float = 0f,
    val subjectGrades: List<SubjectGradeRowUi> = emptyList(),
    val pendingTasks: List<PendingTaskSummary> = emptyList(),
    val upcomingEvents: List<UpcomingEventSummary> = emptyList(),
    val activeCredits: Int = 0,
    val activeSubjectsCount: Int = 0,
)

@Immutable
data class StatisticsUiState(
    val activePeriodLabel: String = "",
    val periodFilters: List<PeriodSummaryInfo> = emptyList(),
    val selectedPeriodId: String? = null, // null = All periods
    val historicalAverageLabel: String = "0.00",
    val approvalRateLabel: String = "0%",
    val approvedSubjectsSubtitle: String = "0 de 0 asignaturas",
    val totalCreditsLabel: String = "0",
    val evolutionPoints: List<DaioChartPoint> = emptyList(),
    val bestPeriodLabel: String = "--",
    val subjectPerformances: List<SubjectGradeRowUi> = emptyList(),
    val onTimeRateLabel: String = "0%",
    val tasksEfficiencySubtitle: String = "0 de 0 entregas",
    val targetAverageInput: String = "16.0",
    val remainingCreditsInput: String = "4",
    val simulatedRequiredGradeLabel: String = "--",
    val simulationMessage: String = "",
    val isGoalAchievable: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModel(
    private val userId: String,
    private val repository: AcademicSummaryRepository,
    private val activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    val uiState: StateFlow<SummaryUiState> = activePeriodStore.activePeriod.flatMapLatest { period ->
        if (period == null) {
            flowOf(SummaryUiState())
        } else {
            repository.observeSummary(userId, period.id).combine(flowOf(period)) { snapshot, activePeriod ->
                val currentAvg = AcademicStatsCalculator.calculateWeightedAverage(snapshot.activeSubjects)
                val globalAvg = AcademicStatsCalculator.calculateWeightedAverage(snapshot.allSubjects)
                val taskTotal = snapshot.taskSummary.totalTasks
                val taskDone = snapshot.taskSummary.completedTasks

                SummaryUiState(
                    activePeriodLabel = "${activePeriod.name} · Semana ${activePeriod.currentWeek} de ${activePeriod.totalWeeks}",
                    activePeriodName = activePeriod.name,
                    activePeriodCurrentWeek = activePeriod.currentWeek,
                    activePeriodTotalWeeks = activePeriod.totalWeeks,
                    currentAverageLabel = GradeCalculator.formatGrade(currentAvg, GradingScale.Scale20),
                    globalAverageLabel = GradeCalculator.formatGrade(globalAvg, GradingScale.Scale20),
                    currentAverageProgress = (currentAvg / 20.0).toFloat().coerceIn(0f, 1f),
                    globalAverageProgress = (globalAvg / 20.0).toFloat().coerceIn(0f, 1f),
                    completedTasks = taskDone,
                    totalTasks = taskTotal,
                    tasksProgress = if (taskTotal == 0) 0f else (taskDone.toFloat() / taskTotal).coerceIn(0f, 1f),
                    subjectGrades = snapshot.activeSubjects.map { it.toGradeRowUi() },
                    pendingTasks = snapshot.taskSummary.pendingTasks,
                    upcomingEvents = snapshot.upcomingEvents,
                    activeCredits = snapshot.activeSubjects.sumOf { it.credits },
                    activeSubjectsCount = snapshot.activeSubjects.size,
                )
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SummaryUiState(),
    )

    fun markTaskDone(taskId: String) {
        viewModelScope.launch {
            repository.markTaskCompleted(userId, taskId)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(
    private val userId: String,
    private val repository: AcademicSummaryRepository,
    private val activePeriodStore: ActivePeriodStore,
) : ViewModel() {

    private val selectedPeriodId = MutableStateFlow<String?>(null)
    private val targetAverageInput = MutableStateFlow("16.0")
    private val remainingCreditsInput = MutableStateFlow("4")

    private val summaryFlow = activePeriodStore.activePeriod.flatMapLatest { period ->
        if (period == null) flowOf(null)
        else repository.observeSummary(userId, period.id)
    }

    val uiState: StateFlow<StatisticsUiState> = combine(
        summaryFlow,
        activePeriodStore.activePeriod,
        selectedPeriodId,
        targetAverageInput,
        remainingCreditsInput,
    ) { snapshot, activePeriod, periodFilter, targetStr, remainingStr ->
        if (snapshot == null || activePeriod == null) {
            return@combine StatisticsUiState()
        }

        val subjectsScope = if (periodFilter == null) {
            snapshot.allSubjects
        } else {
            snapshot.allSubjects.filter { it.periodId == periodFilter }
        }

        val historicalAvg = AcademicStatsCalculator.calculateWeightedAverage(subjectsScope)
        val totalCredits = subjectsScope.sumOf { it.credits }
        val approvedCount = subjectsScope.count { subj ->
            val projected = AcademicStatsCalculator.subjectProjectedGrade(subj)
            projected >= subj.passingGrade
        }
        val approvalRate = if (subjectsScope.isEmpty()) 0 else (approvedCount * 100) / subjectsScope.size

        // Evolution points per period
        val chartPoints = snapshot.periods
            .reversed()
            .mapNotNull { periodInfo ->
                val periodSubjects = snapshot.allSubjects.filter { it.periodId == periodInfo.id }
                if (periodSubjects.isEmpty()) null
                else {
                    val avg = AcademicStatsCalculator.calculateWeightedAverage(periodSubjects)
                    DaioChartPoint(
                        label = periodInfo.name.take(10),
                        value = avg.toFloat(),
                        formattedValue = GradeCalculator.formatGrade(avg, GradingScale.Scale20),
                    )
                }
            }

        val bestPoint = chartPoints.maxByOrNull { it.value }
        val bestLabel = bestPoint?.let { "${it.formattedValue} (${it.label})" } ?: "--"

        val taskTotal = snapshot.taskSummary.totalTasks
        val taskDone = snapshot.taskSummary.completedTasks
        val efficiencyPct = if (taskTotal == 0) 100 else (taskDone * 100) / taskTotal

        val target = targetStr.toDoubleOrNull() ?: 16.0
        val remaining = remainingStr.toIntOrNull() ?: 4
        val sim = AcademicStatsCalculator.simulateGoal(
            currentAverage = historicalAvg,
            completedCredits = totalCredits.coerceAtLeast(1),
            remainingCredits = remaining,
            targetAverage = target,
            maxScale = 20.0,
        )

        val simMessage = when {
            sim.isAlreadyAchieved -> "Meta ya alcanzada con tu promedio actual."
            sim.isAchievable -> "Necesitas mantener al menos ${GradeCalculator.formatGrade(sim.requiredGrade, GradingScale.Scale20)} / 20 en tus próximos $remaining créditos."
            else -> "Supera el máximo de la escala (20.00). Prueba ajustando tu meta o créditos."
        }

        StatisticsUiState(
            activePeriodLabel = activePeriod.name,
            periodFilters = snapshot.periods,
            selectedPeriodId = periodFilter,
            historicalAverageLabel = GradeCalculator.formatGrade(historicalAvg, GradingScale.Scale20),
            approvalRateLabel = "$approvalRate%",
            approvedSubjectsSubtitle = "$approvedCount de ${subjectsScope.size} asignaturas",
            totalCreditsLabel = totalCredits.toString(),
            evolutionPoints = chartPoints,
            bestPeriodLabel = bestLabel,
            subjectPerformances = subjectsScope
                .sortedByDescending { AcademicStatsCalculator.subjectProjectedGrade(it) }
                .map { it.toGradeRowUi() },
            onTimeRateLabel = "$efficiencyPct%",
            tasksEfficiencySubtitle = "$taskDone de $taskTotal entregas completadas",
            targetAverageInput = targetStr,
            remainingCreditsInput = remainingStr,
            simulatedRequiredGradeLabel = "${GradeCalculator.formatGrade(sim.requiredGrade, GradingScale.Scale20)} / 20",
            simulationMessage = simMessage,
            isGoalAchievable = sim.isAchievable,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState(),
    )

    fun selectPeriod(periodId: String?) {
        selectedPeriodId.value = periodId
    }

    fun onTargetAverageChange(value: String) {
        targetAverageInput.value = value.filter { it.isDigit() || it == '.' }
    }

    fun onRemainingCreditsChange(value: String) {
        remainingCreditsInput.value = value.filter { it.isDigit() }.take(2)
    }
}

private fun Subject.toGradeRowUi(): SubjectGradeRowUi {
    val projected = AcademicStatsCalculator.subjectProjectedGrade(this)
    val progress = if (gradingScale == GradingScale.PassFail) {
        if (projected >= 1.0) 1f else 0f
    } else {
        (projected / gradingScale.maxGrade).toFloat().coerceIn(0f, 1f)
    }
    return SubjectGradeRowUi(
        id = id,
        title = "$name ($code)",
        gradeLabel = GradeCalculator.formatGrade(projected, gradingScale),
        performanceLabel = AcademicStatsCalculator.performanceLabel(projected, gradingScale),
        progress = progress,
    )
}
