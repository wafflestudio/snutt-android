package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.onFailure
import com.wafflestudio.snutt2.data.onSuccess
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.CourseSummary
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.domain.model.review.withLike
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReviewDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reviewRepository: ReviewRepository,
    private val errorHandler: ReviewErrorHandler,
) : ViewModel() {

    /** NavigationDestination.Review / ReviewPage 의 courseId. */
    private val courseId = CourseId(checkNotNull(savedStateHandle.get<Long>("courseId")))

    private val _uiState = MutableStateFlow(ReviewDetailUiState())
    val uiState: StateFlow<ReviewDetailUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ReviewDetailUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    /** 정렬별 목록. 한 번 본 정렬은 불러온 목록을 들고 있어, 정렬을 오갈 때 다시 조회하지 않는다. */
    private val reviewsByOrder = mutableMapOf<ReviewOrderBy, Flow<PagingData<Review>>>()

    /** 좋아요 오버레이는 cachedIn 뒤에 얹는다. */
    val reviews: Flow<PagingData<Review>> = _uiState
        .map { it.orderBy }
        .distinctUntilChanged()
        .flatMapLatest { orderBy ->
            reviewsByOrder.getOrPut(orderBy) { reviewRepository.getCourseReviewStream(courseId, orderBy).cachedIn(viewModelScope) }
        }
        .combine(reviewRepository.reviewLikes) { data, likes -> data.map { it.withLike(likes) } }

    private var contentJob: Job? = null

    init {
        loadContent()
    }

    /** 실패 후 다시 시도. 앞의 구독을 버리고 새로 구독한다. */
    fun retry() {
        _uiState.update { it.copy(contentState = ReviewDetailUiState.ContentState.Loading) }
        loadContent()
    }

    fun setOrderBy(orderBy: ReviewOrderBy) {
        _uiState.update { it.copy(orderBy = orderBy) }
    }

    fun onLoadError(error: Throwable) {
        viewModelScope.launch { errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewDetailUiEvent.Error(it)) } }
    }

    fun toggleLike(review: Review) {
        viewModelScope.launch {
            reviewRepository.toggleLike(review).onFailure { handleError(it) }
        }
    }

    fun openMenu(review: Review) {
        _uiState.update { it.copy(dialogState = ReviewDialogState.Menu(ReviewMenuTarget(courseId, review))) }
    }

    fun onEditClick() {
        val target = (_uiState.value.dialogState as? ReviewDialogState.Menu)?.target ?: return
        dismissDialog()
        viewModelScope.launch { _uiEvent.emit(ReviewDetailUiEvent.NavigateEdit(target.review.id)) }
    }

    fun onDeleteClick() {
        _uiState.update { it.copy(dialogState = it.dialogState.toConfirmDelete()) }
    }

    fun confirmDelete() {
        val target = (_uiState.value.dialogState as? ReviewDialogState.ConfirmDelete)?.target ?: return
        dismissDialog()
        viewModelScope.launch {
            reviewRepository.deleteReview(target.review.id)
                .onSuccess { _uiEvent.emit(ReviewDetailUiEvent.ReviewDeleted) }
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
                .onSuccess { _uiEvent.emit(ReviewDetailUiEvent.ReviewReported) }
                .onFailure { handleError(it) }
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(dialogState = ReviewDialogState.None) }
    }

    /** B-1: 요약과 학기 목록이 모두 와야 Loaded. 이후 "변경" 으로 재조회되면 갱신된다. */
    private fun loadContent() {
        contentJob?.cancel()
        contentJob = viewModelScope.launch {
            combine(
                reviewRepository.getCourseSummary(courseId),
                reviewRepository.getCourseSemesterLectures(courseId),
            ) { summary, lectures ->
                when {
                    summary is Result.Fail -> summary
                    lectures is Result.Fail -> lectures
                    else -> Result.Success(
                        ReviewDetailUiState.ContentState.Loaded(
                            summary = (summary as Result.Success).data,
                            canWriteReview = (lectures as Result.Success).data.canWriteReview,
                        ),
                    )
                }
            }.collect { result ->
                when (result) {
                    is Result.Success -> _uiState.update { it.copy(contentState = result.data) }
                    is Result.Fail -> {
                        // 이미 보이는 내용이 있으면 유지하고 에러만 알린다.
                        _uiState.update {
                            if (it.contentState is ReviewDetailUiState.ContentState.Loaded) it else it.copy(contentState = ReviewDetailUiState.ContentState.Error)
                        }
                        handleError(result.error)
                    }
                }
            }
        }
    }

    private suspend fun handleError(error: DomainError) {
        errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewDetailUiEvent.Error(it)) }
    }
}

data class ReviewDetailUiState(
    val orderBy: ReviewOrderBy = ReviewOrderBy.RECOMMENDED,
    val contentState: ContentState = ContentState.Loading,
    val dialogState: ReviewDialogState = ReviewDialogState.None,
) {
    sealed interface ContentState {
        data object Loading : ContentState
        data object Error : ContentState
        data class Loaded(
            val summary: CourseSummary,
            /** 아직 강의평을 쓰지 않은 학기가 남아 있는지 */
            val canWriteReview: Boolean,
        ) : ContentState
    }
}

sealed interface ReviewDetailUiEvent {
    data class NavigateEdit(val reviewId: ReviewId) : ReviewDetailUiEvent
    data object ReviewDeleted : ReviewDetailUiEvent
    data object ReviewReported : ReviewDetailUiEvent
    data class Error(val action: ReviewErrorAction) : ReviewDetailUiEvent
}
