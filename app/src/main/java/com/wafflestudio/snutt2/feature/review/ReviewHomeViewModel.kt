package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.data.user.UserRepository
import com.wafflestudio.snutt2.domain.AuthError
import com.wafflestudio.snutt2.domain.DisplayMessageResolver
import com.wafflestudio.snutt2.domain.model.review.LectureReview
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewHomeViewModel @Inject constructor(
    private val repository: ReviewRepository,
    private val userRepository: UserRepository,
    private val displayMessageResolver: DisplayMessageResolver,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReviewHomeUiState())
    val uiState = _uiState.asStateFlow()
    private val events = Channel<ReviewHomeUiEvent>(Channel.BUFFERED)
    val uiEvent = events.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                uiState.map { it.orderBy }.distinctUntilChanged(),
                flow {
                    emit(null)
                    val result = repository.getHomeReviewPreviews()
                    emit(result)
                    if (result is Result.Fail && result.error is AuthError) {
                        events.send(ReviewHomeUiEvent.ShowToast(displayMessageResolver.getDisplayMessage(result.error)))
                        userRepository.postForceLogout()
                        events.send(ReviewHomeUiEvent.NavigateToOnboard)
                    }
                },
            ) { orderBy, result -> orderBy to result }.collect { (orderBy, result) ->
                _uiState.update {
                    it.copy(
                        status = when (result) {
                            null -> ReviewHomeUiState.Status.Loading
                            is Result.Success -> ReviewHomeUiState.Status.Loaded(result.data.getValue(orderBy))
                            is Result.Fail -> ReviewHomeUiState.Status.Error
                        },
                    )
                }
            }
        }
    }

    fun selectOrderBy(orderBy: ReviewOrderBy) {
        _uiState.update { it.copy(orderBy = orderBy) }
    }
}

data class ReviewHomeUiState(
    val orderBy: ReviewOrderBy = ReviewOrderBy.RECOMMENDED,
    val status: Status = Status.Loading,
) {
    sealed interface Status {
        data object Loading : Status
        data object Error : Status
        data class Loaded(val reviews: List<LectureReview>) : Status
    }
}

sealed interface ReviewHomeUiEvent {
    data class ShowToast(val message: String) : ReviewHomeUiEvent
    data object NavigateToOnboard : ReviewHomeUiEvent
}
