package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewInput
import com.wafflestudio.snutt2.domain.model.review.SemesterLecture
import com.wafflestudio.snutt2.navigation.NavigationDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewWriteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reviewRepository: ReviewRepository,
    private val errorHandler: ReviewErrorHandler,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<NavigationDestination.ReviewWrite>()
    private val courseId = CourseId(route.courseId)

    /** null 이면 새로 작성 */
    private val editingReviewId = route.reviewId?.let { ReviewId(it) }

    /** 최근 수강 강의에서 들어왔을 때 미리 골라 둘 학기 */
    private val initialSemester = if (route.year != null && route.semester != null) CourseBook(semester = route.semester, year = route.year) else null

    private val _uiState = MutableStateFlow(ReviewWriteUiState(isEditing = editingReviewId != null))
    val uiState: StateFlow<ReviewWriteUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ReviewWriteUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    init {
        load()
    }

    fun retry() {
        _uiState.update { it.copy(contentState = ReviewWriteUiState.ContentState.Loading) }
        load()
    }

    fun selectSemester(semester: CourseBook) {
        _uiState.update { state ->
            val loaded = state.contentState as? ReviewWriteUiState.ContentState.Loaded ?: return@update state
            state.copy(selectedLecture = loaded.selectableLectures.find { it.semester == semester } ?: state.selectedLecture)
        }
    }

    fun setRatings(transform: (ReviewWriteRatings) -> ReviewWriteRatings) {
        _uiState.update { it.copy(ratings = transform(it.ratings)) }
    }

    fun setText(text: String) {
        _uiState.update { it.copy(text = text) }
    }

    fun submit() {
        val state = _uiState.value
        if (!state.submitEnabled) return
        val lecture = state.selectedLecture ?: return
        val input = ReviewInput(
            semesterLectureId = lecture.id,
            rating = state.ratings.overall.toDouble(),
            gradeSatisfaction = state.ratings.grade.toDouble(),
            teachingSkill = state.ratings.teaching.toDouble(),
            gains = state.ratings.usefulness.toDouble(),
            lifeBalance = state.ratings.ease.toDouble(),
            content = state.text.trim(),
        )
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val failure = when (val result = editingReviewId?.let { reviewRepository.updateReview(it, input) } ?: reviewRepository.createReview(input)) {
                is Result.Success -> null
                is Result.Fail -> result.error
            }
            _uiState.update { it.copy(isSubmitting = false) }
            if (failure == null) _uiEvent.emit(ReviewWriteUiEvent.Submitted) else handleError(failure)
        }
    }

    /** B-1: 학기 목록(수정이면 기존 강의평까지)이 와야 입력을 받을 수 있다. */
    private fun load() {
        viewModelScope.launch {
            val lectures = when (val result = reviewRepository.getCourseSemesterLectures(courseId).first()) {
                is Result.Success -> result.data
                is Result.Fail -> return@launch fail(result.error)
            }
            val editing: Review? = editingReviewId?.let { id ->
                when (val result = reviewRepository.getReview(id)) {
                    is Result.Success -> result.data
                    is Result.Fail -> return@launch fail(result.error)
                }
            }
            // 이미 쓴 학기는 고를 수 없다. 수정 중이면 그 강의평의 학기는 고를 수 있다.
            val selectable = lectures.semesterLectures.filter { !it.hasMyReview || it.semester == editing?.semester }
            val preferred = editing?.semester ?: initialSemester
            _uiState.update { state ->
                state.copy(
                    contentState = ReviewWriteUiState.ContentState.Loaded(course = lectures.course, selectableLectures = selectable),
                    selectedLecture = selectable.find { it.semester == preferred } ?: selectable.firstOrNull(),
                    ratings = editing?.let { review ->
                        ReviewWriteRatings(
                            overall = review.rating.toFloat(),
                            grade = review.metrics.gradeSatisfaction?.toFloat() ?: 0f,
                            teaching = review.metrics.teachingSkill?.toFloat() ?: 0f,
                            usefulness = review.metrics.gains?.toFloat() ?: 0f,
                            ease = review.metrics.lifeBalance?.toFloat() ?: 0f,
                        )
                    } ?: state.ratings,
                    text = editing?.content ?: state.text,
                )
            }
        }
    }

    private suspend fun fail(error: DomainError) {
        _uiState.update { it.copy(contentState = ReviewWriteUiState.ContentState.Error) }
        handleError(error)
    }

    private suspend fun handleError(error: DomainError) {
        errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewWriteUiEvent.Error(it)) }
    }
}

data class ReviewWriteUiState(
    val isEditing: Boolean = false,
    val contentState: ContentState = ContentState.Loading,
    val selectedLecture: SemesterLecture? = null,
    val ratings: ReviewWriteRatings = ReviewWriteRatings(),
    val text: String = "",
    val isSubmitting: Boolean = false,
) {
    sealed interface ContentState {
        data object Loading : ContentState
        data object Error : ContentState
        data class Loaded(
            val course: ReviewCourse,
            /** 고를 수 있는 학기. 최신 학기부터 */
            val selectableLectures: List<SemesterLecture>,
        ) : ContentState
    }

    val submitEnabled: Boolean
        get() = contentState is ContentState.Loaded &&
            selectedLecture != null &&
            ratings.isComplete &&
            text.trim().length >= MIN_CONTENT_LENGTH &&
            !isSubmitting

    companion object {
        const val MIN_CONTENT_LENGTH = 20
    }
}

sealed interface ReviewWriteUiEvent {
    /** 작성·수정 완료. 진입 직전 화면으로 돌아간다. */
    data object Submitted : ReviewWriteUiEvent
    data class Error(val action: ReviewErrorAction) : ReviewWriteUiEvent
}
