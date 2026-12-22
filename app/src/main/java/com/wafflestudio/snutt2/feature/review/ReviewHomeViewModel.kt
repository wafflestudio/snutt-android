package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.onFailure
import com.wafflestudio.snutt2.data.onSuccess
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewFeed
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterGroup
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterType
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.TakenCourse
import com.wafflestudio.snutt2.domain.model.review.sortedForDisplay
import com.wafflestudio.snutt2.feature.review.ReviewHomeUiState.SectionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReviewHomeViewModel @Inject constructor(
    private val reviewRepository: ReviewRepository,
    private val errorHandler: ReviewErrorHandler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewHomeUiState())
    val uiState: StateFlow<ReviewHomeUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ReviewHomeUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    /** 필터 시트와 칩 순서에 쓴다. 비어 있으면 아직 못 받았거나 실패했다. */
    private var filterGroups: List<ReviewFilterGroup> = emptyList()

    private var previewsJob: Job? = null
    private var takenCoursesJob: Job? = null

    init {
        loadPreviews()
        loadTakenCourses()
        viewModelScope.launch { loadFilterGroups() }
        // A: 선택 필터가 바뀌면 칩을 다시 그린다.
        viewModelScope.launch {
            reviewRepository.selectedFilters.collect { filters ->
                _uiState.update { it.copy(selectedFilters = filters.sortedForDisplay(filterGroups)) }
            }
        }
    }

    /** 실패한 섹션만 다시 구독한다. */
    fun retry() {
        val state = _uiState.value
        if (state.previews is SectionState.Error) {
            _uiState.update { it.copy(previews = SectionState.Loading) }
            loadPreviews()
        }
        if (state.takenCourses is SectionState.Error) loadTakenCourses()
        if (filterGroups.isEmpty()) viewModelScope.launch { loadFilterGroups() }
    }

    fun setFeed(feed: ReviewFeed) {
        _uiState.update { it.copy(feed = feed) }
    }

    fun toggleLike(review: Review) {
        viewModelScope.launch { reviewRepository.toggleLike(review).onFailure { handleError(it) } }
    }

    // 더보기(⋮)

    fun openMenu(course: ReviewCourse, review: Review) {
        _uiState.update { it.copy(dialogState = ReviewDialogState.Menu(ReviewMenuTarget(course.id, review))) }
    }

    fun onEditClick() {
        val target = (_uiState.value.dialogState as? ReviewDialogState.Menu)?.target ?: return
        dismissDialog()
        viewModelScope.launch { _uiEvent.emit(ReviewHomeUiEvent.NavigateEdit(target.courseId, target.review.id)) }
    }

    fun onDeleteClick() {
        _uiState.update { it.copy(dialogState = it.dialogState.toConfirmDelete()) }
    }

    fun confirmDelete() {
        val target = (_uiState.value.dialogState as? ReviewDialogState.ConfirmDelete)?.target ?: return
        dismissDialog()
        viewModelScope.launch {
            reviewRepository.deleteReview(target.review.id)
                .onSuccess { _uiEvent.emit(ReviewHomeUiEvent.ReviewDeleted) }
                .onFailure { handleError(it) }
        }
    }

    fun onReportClick() {
        _uiState.update { it.copy(dialogState = it.dialogState.toReport()) }
    }

    fun setReportContent(content: String) {
        _uiState.update { it.copy(dialogState = it.dialogState.withReportContent(content)) }
    }

    fun submitReport() {
        val report = _uiState.value.dialogState as? ReviewDialogState.Report ?: return
        if (!report.canSubmit) return
        dismissDialog()
        viewModelScope.launch {
            reviewRepository.reportReview(report.target.review.id, report.content.trim())
                .onSuccess { _uiEvent.emit(ReviewHomeUiEvent.ReviewReported) }
                .onFailure { handleError(it) }
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(dialogState = ReviewDialogState.None) }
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
        viewModelScope.launch { _uiEvent.emit(ReviewHomeUiEvent.OpenSheet) }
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
        viewModelScope.launch { _uiEvent.emit(ReviewHomeUiEvent.CloseSheet) }
    }

    fun onSheetDismissed() {
        _uiState.update { it.copy(sheetType = ReviewSheetType.None) }
    }

    fun removeFilter(filter: ReviewFilter) {
        reviewRepository.setSelectedFilters(reviewRepository.selectedFilters.value - filter)
    }

    /** C-2: 피드가 바뀌면 그 피드의 미리보기를 구독한다. 새 미리보기가 올 때까지 보이던 것을 그대로 두어 목록이 깜빡이지 않게 한다. */
    private fun loadPreviews() {
        previewsJob?.cancel()
        previewsJob = viewModelScope.launch {
            _uiState.map { it.feed }
                .distinctUntilChanged()
                .flatMapLatest { feed -> reviewRepository.getFeedPreview(feed) }
                .collect { result ->
                    _uiState.update { it.copy(previews = result.toSectionState()) }
                    result.handleFailure()
                }
        }
    }

    private fun loadTakenCourses() {
        takenCoursesJob?.cancel()
        takenCoursesJob = viewModelScope.launch {
            _uiState.update { it.copy(takenCourses = SectionState.Loading) }
            reviewRepository.getTakenCourses().collect { result ->
                _uiState.update { it.copy(takenCourses = result.toSectionState()) }
                result.handleFailure()
            }
        }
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

    /**
     * 순수 변환이어야 한다. `_uiState.update` 의 람다는 경합 시 다시 실행되므로,
     * 여기서 이벤트를 내보내면 같은 에러가 여러 번 나간다. 에러 처리는 [handleFailure] 로 따로 한다.
     */
    private fun <T> Result<T>.toSectionState(): SectionState<T> = when (this) {
        is Result.Success -> SectionState.Loaded(data)
        is Result.Fail -> SectionState.Error
    }

    private suspend fun Result<*>.handleFailure() {
        if (this is Result.Fail) handleError(error)
    }

    private suspend fun handleError(error: DomainError) {
        errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewHomeUiEvent.Error(it)) }
    }
}

data class ReviewHomeUiState(
    val feed: ReviewFeed = ReviewFeed.RECOMMENDED,
    val previews: SectionState<List<ReviewWithCourse>> = SectionState.Loading,
    val takenCourses: SectionState<List<TakenCourse>> = SectionState.Loading,
    val selectedFilters: List<ReviewFilter> = emptyList(),
    val sheetType: ReviewSheetType = ReviewSheetType.None,
    val dialogState: ReviewDialogState = ReviewDialogState.None,
) {
    /** 홈은 섹션마다 따로 불러오고 따로 실패한다. */
    sealed interface SectionState<out T> {
        data object Loading : SectionState<Nothing>
        data object Error : SectionState<Nothing>
        data class Loaded<T>(val data: T) : SectionState<T>
    }
}

sealed interface ReviewHomeUiEvent {
    data class NavigateEdit(val courseId: CourseId, val reviewId: ReviewId) : ReviewHomeUiEvent
    data object ReviewDeleted : ReviewHomeUiEvent
    data object ReviewReported : ReviewHomeUiEvent
    data object OpenSheet : ReviewHomeUiEvent
    data object CloseSheet : ReviewHomeUiEvent
    data class Error(val action: ReviewErrorAction) : ReviewHomeUiEvent
}
