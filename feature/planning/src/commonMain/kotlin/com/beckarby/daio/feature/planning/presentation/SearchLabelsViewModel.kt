package com.beckarby.daio.feature.planning.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.feature.planning.domain.model.PlanningLabel
import com.beckarby.daio.feature.planning.domain.model.SearchHit
import com.beckarby.daio.feature.planning.domain.model.SearchHitKind
import com.beckarby.daio.feature.planning.domain.repository.IntegrationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SearchLabelsUiState(
    val query: String = "",
    val selectedKind: SearchHitKind? = null,
    val hits: List<SearchHit> = emptyList(),
    val labels: List<PlanningLabel> = emptyList(),
)

class SearchLabelsViewModel(
    private val userId: String,
    private val repository: IntegrationsRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selectedKind = MutableStateFlow<SearchHitKind?>(null)
    private val rawHits = MutableStateFlow<List<SearchHit>>(emptyList())

    val uiState: StateFlow<SearchLabelsUiState> = combine(
        query,
        selectedKind,
        rawHits,
        repository.observeLabels(userId),
    ) { q, kind, hits, labels ->
        val filtered = if (kind == null) hits else hits.filter { it.kind == kind }
        SearchLabelsUiState(
            query = q,
            selectedKind = kind,
            hits = filtered,
            labels = labels,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchLabelsUiState(),
    )

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
        viewModelScope.launch {
            rawHits.value = repository.searchUnified(userId, newQuery)
        }
    }

    fun selectKind(kind: SearchHitKind?) {
        selectedKind.value = kind
    }

    fun createLabel(name: String, colorHex: String) {
        viewModelScope.launch {
            repository.createLabel(userId, name, colorHex)
        }
    }

    fun deleteLabel(labelId: String) {
        viewModelScope.launch {
            repository.deleteLabel(userId, labelId)
        }
    }
}
