package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.wafflestudio.snutt2.data.onFailure
import com.wafflestudio.snutt2.data.onSuccess
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.domain.model.review.RatedCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterGroup
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterType
import com.wafflestudio.snutt2.domain.model.review.sortedForDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReviewSearchViewModel @Inject constructor(
    private val reviewRepository: ReviewRepository,
    private val errorHandler: ReviewErrorHandler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewSearchUiState())
    val uiState: StateFlow<ReviewSearchUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ReviewSearchUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    /**
     * 검색을 한 뒤에는 검색어나 필터가 바뀔 때마다 다시 검색한다. 검색 전에는 빈 목록.
     * 같은 검색어를 다시 제출해도 다시 검색하도록 제출 횟수까지 키로 쓴다.
     */
    val results: Flow<PagingData<RatedCourse>> = combine(
        _uiState.map { it.submittedQuery to it.submitCount }.distinctUntilChanged(),
        reviewRepository.selectedFilters,
    ) { (query, _), filters -> query to filters }
        .flatMapLatest { (query, filters) ->
            if (query == null) flowOf(PagingData.empty()) else reviewRepository.getCourseSearchResultStream(query, filters)
        }
        .cachedIn(viewModelScope)

    private var filterGroups: List<ReviewFilterGroup> = emptyList()

    init {
        viewModelScope.launch { loadFilterGroups() }
        // A: 선택 필터가 바뀌면 칩을 다시 그린다.
        viewModelScope.launch {
            reviewRepository.selectedFilters.collect { filters ->
                _uiState.update { it.copy(selectedFilters = filters.sortedForDisplay(filterGroups)) }
            }
        }
    }

    fun setQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun search() {
        _uiState.update { it.copy(submittedQuery = it.query.trim(), submitCount = it.submitCount + 1) }
    }

    fun clearQuery() {
        _uiState.update { it.copy(query = "", submittedQuery = null) }
    }

    fun onLoadError(error: Throwable) {
        viewModelScope.launch { errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewSearchUiEvent.Error(it)) } }
    }

    // 필터

    /** 필터 그룹을 아직 못 받았으면 다시 받기만 하고 시트는 열지 않는다. 응답을 기다렸다 여는 사이 화면을 떠나면 열기 이벤트가 사라지기 때문이다. */
    fun openFilterSheet() {
        val sheet = ReviewSheetType.Filter.open(filterGroups, reviewRepository.selectedFilters.value)
        if (sheet == null) {
            viewModelScope.launch { loadFilterGroups() }
            return
        }
        _uiState.update { it.copy(sheetType = sheet) }
        viewModelScope.launch { _uiEvent.emit(ReviewSearchUiEvent.OpenSheet) }
    }

    fun selectFilterGroup(type: ReviewFilterType) {
        _uiState.update { state -> (state.sheetType as? ReviewSheetType.Filter)?.let { state.copy(sheetType = it.selectGroup(type)) } ?: state }
    }

    fun toggleFilter(filter: ReviewFilter) {
        _uiState.update { state -> (state.sheetType as? ReviewSheetType.Filter)?.let { state.copy(sheetType = it.toggle(filter)) } ?: state }
    }

    /** 필터 고정. 임시 선택을 반영하고 시트를 닫는다. */
    fun applyFilter() {
        val sheet = _uiState.value.sheetType as? ReviewSheetType.Filter ?: return
        reviewRepository.setSelectedFilters(sheet.draft)
        closeSheet()
    }

    /** 닫기. 임시 선택은 시트가 닫힌 뒤 [onSheetDismissed] 에서 버린다. */
    fun closeSheet() {
        viewModelScope.launch { _uiEvent.emit(ReviewSearchUiEvent.CloseSheet) }
    }

    fun onSheetDismissed() {
        _uiState.update { it.copy(sheetType = ReviewSheetType.None) }
    }

    fun removeFilter(filter: ReviewFilter) {
        reviewRepository.setSelectedFilters(reviewRepository.selectedFilters.value - filter)
    }

    /** B-2: 필터 그룹. 받으면 선택된 필터의 칩을 그룹 순서대로 다시 그린다. */
    private suspend fun loadFilterGroups() {
        reviewRepository.getFilterGroups()
            .onSuccess { groups ->
                filterGroups = groups
                _uiState.update { it.copy(selectedFilters = reviewRepository.selectedFilters.value.sortedForDisplay(groups)) }
            }
            .onFailure { handleError(it) }
    }

    private suspend fun handleError(error: DomainError) {
        errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewSearchUiEvent.Error(it)) }
    }
}

data class ReviewSearchUiState(
    val query: String = "",
    /** 마지막으로 검색한 검색어. null 이면 아직 검색하지 않았다. */
    val submittedQuery: String? = null,
    /** 검색 제출 횟수. 같은 검색어를 다시 제출했을 때 재검색하는 데 쓴다. */
    val submitCount: Int = 0,
    val selectedFilters: List<ReviewFilter> = emptyList(),
    val sheetType: ReviewSheetType = ReviewSheetType.None,
)

sealed interface ReviewSearchUiEvent {
    data object OpenSheet : ReviewSearchUiEvent
    data object CloseSheet : ReviewSearchUiEvent
    data class Error(val action: ReviewErrorAction) : ReviewSearchUiEvent
}
