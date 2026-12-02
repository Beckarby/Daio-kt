package com.beckarby.daio.feature.academic.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.designsystem.theme.daioSlideSpec
import com.beckarby.daio.feature.academic.domain.repository.AcademicSummaryRepository
import com.beckarby.daio.feature.academic.presentation.StatisticsViewModel
import com.beckarby.daio.feature.academic.presentation.SummaryViewModel
import com.beckarby.daio.feature.academic.ui.screens.StatisticsScreen
import com.beckarby.daio.feature.academic.ui.screens.SummaryScreen

@Composable
fun SummaryFlow(
    userId: String,
    summaryRepository: AcademicSummaryRepository,
    activePeriodStore: ActivePeriodStore,
    onSubScreenChanged: (Boolean) -> Unit = {},
) {
    var showStatistics by remember { mutableStateOf(false) }

    LaunchedEffect(showStatistics) {
        onSubScreenChanged(showStatistics)
    }

    AnimatedContent(
        targetState = showStatistics,
        transitionSpec = { daioSlideSpec(isForward = targetState) },
        label = "SummaryFlowTransition",
    ) { isStats ->
        if (!isStats) {
            val viewModel: SummaryViewModel = viewModel(key = "summary-$userId") {
                SummaryViewModel(userId, summaryRepository, activePeriodStore)
            }
            val state by viewModel.uiState.collectAsState()
            SummaryScreen(
                state = state,
                onMarkTaskDone = viewModel::markTaskDone,
                onOpenStatisticsClick = { showStatistics = true },
            )
        } else {
            val viewModel: StatisticsViewModel = viewModel(key = "stats-$userId") {
                StatisticsViewModel(userId, summaryRepository, activePeriodStore)
            }
            val state by viewModel.uiState.collectAsState()
            StatisticsScreen(
                state = state,
                onBackClick = { showStatistics = false },
                onPeriodSelected = viewModel::selectPeriod,
                onTargetAverageChange = viewModel::onTargetAverageChange,
                onRemainingCreditsChange = viewModel::onRemainingCreditsChange,
            )
        }
    }
}
