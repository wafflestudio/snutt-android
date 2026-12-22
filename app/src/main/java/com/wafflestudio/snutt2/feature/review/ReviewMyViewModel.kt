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
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewSemesterSection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewMyViewModel @Inject constructor(
    private val reviewRepository: ReviewRepository,
    private val errorHandler: ReviewErrorHandler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewMyUiState())
    val uiState: StateFlow<ReviewMyUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ReviewMyUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    private var sectionsJob: Job? = null

    init {
        loadSections()
    }

    fun retry() {
        _uiState.update { it.copy(contentState = ReviewMyUiState.ContentState.Loading) }
        loadSections()
    }

    fun toggleLike(review: Review) {
        viewModelScope.launch { reviewRepository.toggleLike(review).onFailure { handleError(it) } }
    }

    fun openMenu(course: ReviewCourse, review: Review) {
        _uiState.update { it.copy(dialogState = ReviewDialogState.Menu(ReviewMenuTarget(course.id, review))) }
    }

    fun onEditClick() {
        val target = (_uiState.value.dialogState as? ReviewDialogState.Menu)?.target ?: return
        dismissDialog()
        viewModelScope.launch { _uiEvent.emit(ReviewMyUiEvent.NavigateEdit(target.courseId, target.review.id)) }
    }

    fun onDeleteClick() {
        _uiState.update { it.copy(dialogState = it.dialogState.toConfirmDelete()) }
    }

    fun confirmDelete() {
        val target = (_uiState.value.dialogState as? ReviewDialogState.ConfirmDelete)?.target ?: return
        dismissDialog()
        viewModelScope.launch {
            reviewRepository.deleteReview(target.review.id)
                .onSuccess { _uiEvent.emit(ReviewMyUiEvent.ReviewDeleted) }
                .onFailure { handleError(it) }
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(dialogState = ReviewDialogState.None) }
    }

    /** B-1: 첫 응답 전까지 Loading. 이후 좋아요·"변경" 으로 다시 내보내면 갱신한다. */
    private fun loadSections() {
        sectionsJob?.cancel()
        sectionsJob = viewModelScope.launch {
            reviewRepository.getMyReviewSections().collect { result ->
                when (result) {
                    is Result.Success -> _uiState.update {
                        it.copy(
                            contentState = if (result.data.isEmpty()) {
                                ReviewMyUiState.ContentState.Empty
                            } else {
                                ReviewMyUiState.ContentState.Loaded(result.data)
                            },
                        )
                    }
                    is Result.Fail -> {
                        _uiState.update { it.copy(contentState = ReviewMyUiState.ContentState.Error) }
                        handleError(result.error)
                    }
                }
            }
        }
    }

    private suspend fun handleError(error: DomainError) {
        errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewMyUiEvent.Error(it)) }
    }
}

data class ReviewMyUiState(
    val contentState: ContentState = ContentState.Loading,
    val dialogState: ReviewDialogState = ReviewDialogState.None,
) {
    sealed interface ContentState {
        data object Loading : ContentState
        data object Error : ContentState
        data object Empty : ContentState

        /** 최신 학기부터 */
        data class Loaded(val sections: List<ReviewSemesterSection>) : ContentState
    }
}

sealed interface ReviewMyUiEvent {
    data class NavigateEdit(val courseId: CourseId, val reviewId: ReviewId) : ReviewMyUiEvent
    data object ReviewDeleted : ReviewMyUiEvent
    data class Error(val action: ReviewErrorAction) : ReviewMyUiEvent
}
