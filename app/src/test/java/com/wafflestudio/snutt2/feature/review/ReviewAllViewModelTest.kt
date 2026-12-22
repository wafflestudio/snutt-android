package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.SavedStateHandle
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewPagingException
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.review.ReviewFeed
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewLike
import com.wafflestudio.snutt2.fake.FakeDisplayMessageResolver
import com.wafflestudio.snutt2.fake.FakeReviewRepository
import com.wafflestudio.snutt2.fake.FakeUserRepository
import com.wafflestudio.snutt2.fixture.TestFixtures.review
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewCourse
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewWithCourse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** toRoute 가 Bundle 을 쓰므로 Robolectric 이 필요하다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class ReviewAllViewModelTest {

    private lateinit var fakeReviewRepository: FakeReviewRepository
    private lateinit var fakeUserRepository: FakeUserRepository
    private lateinit var fakeDisplayMessageResolver: FakeDisplayMessageResolver

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeReviewRepository = FakeReviewRepository()
        fakeUserRepository = FakeUserRepository()
        fakeDisplayMessageResolver = FakeDisplayMessageResolver()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(feed: ReviewFeed = ReviewFeed.RECENT) = ReviewAllViewModel(
        savedStateHandle = SavedStateHandle(mapOf("feed" to feed)),
        reviewRepository = fakeReviewRepository,
        errorHandler = ReviewErrorHandler(fakeUserRepository, fakeDisplayMessageResolver),
    )

    // region init

    @Test
    fun `init 시 nav arg의 피드로 시작한다`() = runTest {
        val viewModel = createViewModel(feed = ReviewFeed.RECENT)

        assertEquals(ReviewAllUiState(feed = ReviewFeed.RECENT), viewModel.uiState.value)
    }

    @Test
    fun `강의평 목록은 nav arg의 피드로 조회한다`() = runTest {
        fakeReviewRepository.feedReviews = listOf(reviewWithCourse())
        val viewModel = createViewModel(feed = ReviewFeed.RECENT)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.reviews.collect {} }

        assertEquals(listOf(ReviewFeed.RECENT), fakeReviewRepository.getFeedReviewStreamCalledWith)
    }

    // endregion

    // region setFeed

    @Test
    fun `setFeed 시 피드가 바뀐다`() = runTest {
        val viewModel = createViewModel(feed = ReviewFeed.RECENT)
        val before = viewModel.uiState.value

        viewModel.setFeed(ReviewFeed.RECOMMENDED)

        assertEquals(before.copy(feed = ReviewFeed.RECOMMENDED), viewModel.uiState.value)
    }

    @Test
    fun `setFeed 시 바뀐 피드로 강의평 목록을 다시 조회한다`() = runTest {
        fakeReviewRepository.feedReviews = listOf(reviewWithCourse())
        val viewModel = createViewModel(feed = ReviewFeed.RECENT)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.reviews.collect {} }

        viewModel.setFeed(ReviewFeed.RECOMMENDED)

        assertEquals(listOf(ReviewFeed.RECENT, ReviewFeed.RECOMMENDED), fakeReviewRepository.getFeedReviewStreamCalledWith)
    }

    @Test
    fun `setFeed 시 같은 피드면 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.feedReviews = listOf(reviewWithCourse())
        val viewModel = createViewModel(feed = ReviewFeed.RECENT)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.reviews.collect {} }

        viewModel.setFeed(ReviewFeed.RECENT)

        assertEquals(listOf(ReviewFeed.RECENT), fakeReviewRepository.getFeedReviewStreamCalledWith)
    }

    @Test
    fun `setFeed 시 이미 본 피드로 돌아오면 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.feedReviews = listOf(reviewWithCourse())
        val viewModel = createViewModel(feed = ReviewFeed.RECENT)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.reviews.collect {} }
        viewModel.setFeed(ReviewFeed.RECOMMENDED)

        viewModel.setFeed(ReviewFeed.RECENT)

        assertEquals(listOf(ReviewFeed.RECENT, ReviewFeed.RECOMMENDED), fakeReviewRepository.getFeedReviewStreamCalledWith)
    }

    // endregion

    // region source: reviewLikes

    @Test
    fun `강의평 목록에는 reviewLikes의 좋아요 상태가 덮어쓰인다`() = runTest {
        fakeReviewRepository.feedReviews = listOf(
            reviewWithCourse(review = review(id = 1, likeCount = 3, isLiked = false), course = reviewCourse(id = 7)),
            reviewWithCourse(review = review(id = 2, likeCount = 5, isLiked = true), course = reviewCourse(id = 8)),
        )
        fakeReviewRepository.reviewLikes.value = mapOf(ReviewId(2) to ReviewLike(likeCount = 4, isLiked = false))
        val viewModel = createViewModel()

        assertEquals(
            listOf(
                reviewWithCourse(review = review(id = 1, likeCount = 3, isLiked = false), course = reviewCourse(id = 7)),
                reviewWithCourse(review = review(id = 2, likeCount = 4, isLiked = false), course = reviewCourse(id = 8)),
            ),
            viewModel.reviews.asSnapshot(),
        )
    }

    @Test
    fun `목록을 받은 뒤 reviewLikes가 바뀌면 목록에 반영된다`() = runTest {
        fakeReviewRepository.feedReviews = listOf(
            reviewWithCourse(review = review(id = 1, likeCount = 3, isLiked = false), course = reviewCourse(id = 7)),
            reviewWithCourse(review = review(id = 2, likeCount = 5, isLiked = true), course = reviewCourse(id = 8)),
        )
        fakeReviewRepository.reviewLikes.value = emptyMap()
        val viewModel = createViewModel()

        val snapshot = viewModel.reviews.asSnapshot {
            fakeReviewRepository.reviewLikes.value = mapOf(ReviewId(2) to ReviewLike(likeCount = 4, isLiked = false))
        }

        assertEquals(
            listOf(
                reviewWithCourse(review = review(id = 1, likeCount = 3, isLiked = false), course = reviewCourse(id = 7)),
                reviewWithCourse(review = review(id = 2, likeCount = 4, isLiked = false), course = reviewCourse(id = 8)),
            ),
            snapshot,
        )
    }

    @Test
    fun `reviewLikes가 바뀌어도 강의평 목록을 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.feedReviews = listOf(reviewWithCourse(review = review(id = 1, likeCount = 3, isLiked = false)))
        fakeReviewRepository.reviewLikes.value = emptyMap()
        val viewModel = createViewModel(feed = ReviewFeed.RECENT)

        viewModel.reviews.asSnapshot {
            fakeReviewRepository.reviewLikes.value = mapOf(ReviewId(1) to ReviewLike(likeCount = 4, isLiked = true))
        }

        assertEquals(listOf(ReviewFeed.RECENT), fakeReviewRepository.getFeedReviewStreamCalledWith)
    }

    // endregion

    // region toggleLike

    @Test
    fun `toggleLike 시 좋아요하지 않은 강의평이면 좋아요한다`() = runTest {
        fakeReviewRepository.likeReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()

        viewModel.toggleLike(review(id = 100, isLiked = false))

        assertEquals(ReviewId(100), fakeReviewRepository.likeReviewCalledWith)
    }

    @Test
    fun `toggleLike 시 좋아요한 강의평이면 좋아요를 취소한다`() = runTest {
        fakeReviewRepository.unlikeReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()

        viewModel.toggleLike(review(id = 100, isLiked = true))

        assertEquals(ReviewId(100), fakeReviewRepository.unlikeReviewCalledWith)
    }

    @Test
    fun `toggleLike 실패 시 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.likeReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.toggleLike(review(isLiked = false))
            assertEquals(ReviewAllUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `toggleLike 시 좋아요 취소가 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.unlikeReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.toggleLike(review(isLiked = true))
            assertEquals(ReviewAllUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    // endregion

    // region onLoadError

    @Test
    fun `onLoadError 시 강의평 페이징 실패면 Error 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.onLoadError(ReviewPagingException(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewAllUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    // endregion
}
