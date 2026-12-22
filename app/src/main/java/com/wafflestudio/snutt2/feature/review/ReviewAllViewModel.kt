package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.wafflestudio.snutt2.data.onFailure
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewFeed
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.withLike
import com.wafflestudio.snutt2.navigation.NavigationDestination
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 강의평 전체보기. 필터는 검색 결과에만 적용되므로 여기서는 쓰지 않는다. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReviewAllViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reviewRepository: ReviewRepository,
    private val errorHandler: ReviewErrorHandler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewAllUiState(feed = savedStateHandle.toRoute<NavigationDestination.ReviewAll>().feed))
    val uiState: StateFlow<ReviewAllUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ReviewAllUiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    /** 피드별 목록. 한 번 본 피드는 불러온 목록을 들고 있어, 피드를 오갈 때 다시 조회하지 않는다. */
    private val reviewsByFeed = mutableMapOf<ReviewFeed, Flow<PagingData<ReviewWithCourse>>>()

    /** 좋아요 오버레이는 cachedIn 뒤에 얹는다. */
    val reviews: Flow<PagingData<ReviewWithCourse>> = _uiState
        .map { it.feed }
        .distinctUntilChanged()
        .flatMapLatest { feed ->
            reviewsByFeed.getOrPut(feed) { reviewRepository.getFeedReviewStream(feed).cachedIn(viewModelScope) }
        }
        .combine(reviewRepository.reviewLikes) { data, likes -> data.map { it.copy(review = it.review.withLike(likes)) } }

    fun setFeed(feed: ReviewFeed) {
        _uiState.update { it.copy(feed = feed) }
    }

    fun toggleLike(review: Review) {
        viewModelScope.launch { reviewRepository.toggleLike(review).onFailure { handleError(it) } }
    }

    fun onLoadError(error: Throwable) {
        viewModelScope.launch { errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewAllUiEvent.Error(it)) } }
    }

    private suspend fun handleError(error: DomainError) {
        errorHandler.resolve(error)?.let { _uiEvent.emit(ReviewAllUiEvent.Error(it)) }
    }
}

data class ReviewAllUiState(
    val feed: ReviewFeed = ReviewFeed.RECOMMENDED,
)

sealed interface ReviewAllUiEvent {
    data class Error(val action: ReviewErrorAction) : ReviewAllUiEvent
}
