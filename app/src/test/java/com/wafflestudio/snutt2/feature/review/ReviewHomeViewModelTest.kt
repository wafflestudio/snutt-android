package com.wafflestudio.snutt2.feature.review

import app.cash.turbine.test
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.ReviewFeed
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.TakenCourse
import com.wafflestudio.snutt2.fake.FakeDisplayMessageResolver
import com.wafflestudio.snutt2.fake.FakeReviewRepository
import com.wafflestudio.snutt2.fake.FakeUserRepository
import com.wafflestudio.snutt2.feature.review.ReviewHomeUiState.SectionState
import com.wafflestudio.snutt2.fixture.TestFixtures.filterFall2024
import com.wafflestudio.snutt2.fixture.TestFixtures.filterFreshman
import com.wafflestudio.snutt2.fixture.TestFixtures.filterGroupAcademicYear
import com.wafflestudio.snutt2.fixture.TestFixtures.filterGroupCredit
import com.wafflestudio.snutt2.fixture.TestFixtures.filterGroupSemester
import com.wafflestudio.snutt2.fixture.TestFixtures.filterSophomore
import com.wafflestudio.snutt2.fixture.TestFixtures.filterSpring2025
import com.wafflestudio.snutt2.fixture.TestFixtures.filterThreeCredits
import com.wafflestudio.snutt2.fixture.TestFixtures.filterTwoCredits
import com.wafflestudio.snutt2.fixture.TestFixtures.review
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewCourse
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewFilterGroups
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewWithCourse1
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewWithCourse2
import com.wafflestudio.snutt2.fixture.TestFixtures.takenCourse
import com.wafflestudio.snutt2.fixture.TestFixtures.takenCourse1
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewHomeViewModelTest {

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

    private fun createViewModel() = ReviewHomeViewModel(
        reviewRepository = fakeReviewRepository,
        errorHandler = ReviewErrorHandler(fakeUserRepository, fakeDisplayMessageResolver),
    )

    // region init

    @Test
    fun `init 시 모두 성공하면 섹션이 Loaded가 되고 선택 필터가 표시 순서대로 채워진다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterFreshman)

        val viewModel = createViewModel()

        assertEquals(
            ReviewHomeUiState(
                feed = ReviewFeed.RECOMMENDED,
                previews = SectionState.Loaded(listOf(reviewWithCourse1)),
                takenCourses = SectionState.Loaded(listOf(takenCourse1)),
                selectedFilters = listOf(filterFreshman, filterTwoCredits),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 기본 피드의 미리보기를 조회한다`() = runTest {
        createViewModel()

        assertEquals(listOf(ReviewFeed.RECOMMENDED), fakeReviewRepository.getFeedPreviewCalledWith)
    }

    @Test
    fun `init 시 미리보기 조회만 실패하면 미리보기 섹션만 Error가 된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()

        val viewModel = createViewModel()

        assertEquals(
            ReviewHomeUiState(
                previews = SectionState.Error,
                takenCourses = SectionState.Loaded(listOf(takenCourse1)),
                selectedFilters = emptyList(),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 최근 수강 강의 조회만 실패하면 그 섹션만 Error가 된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()

        val viewModel = createViewModel()

        assertEquals(
            ReviewHomeUiState(
                previews = SectionState.Loaded(listOf(reviewWithCourse1)),
                takenCourses = SectionState.Error,
                selectedFilters = emptyList(),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 필터 그룹 조회가 실패해도 선택 필터는 고른 순서대로 보인다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterThreeCredits, filterFreshman)

        val viewModel = createViewModel()

        assertEquals(
            ReviewHomeUiState(
                previews = SectionState.Loaded(listOf(reviewWithCourse1)),
                takenCourses = SectionState.Loaded(listOf(takenCourse1)),
                selectedFilters = listOf(filterFreshman, filterTwoCredits, filterThreeCredits),
            ),
            viewModel.uiState.value,
        )
    }

    // endregion

    // region source: feedPreview, takenCourses

    @Test
    fun `미리보기가 다시 오면 미리보기 섹션이 갱신된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        val updated = listOf(reviewWithCourse1) + listOf(reviewWithCourse2)

        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(updated))

        assertEquals(before.copy(previews = SectionState.Loaded(updated)), viewModel.uiState.value)
    }

    @Test
    fun `미리보기 조회가 실패하면 Error 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `최근 수강 강의가 다시 오면 그 섹션이 갱신된다`() = runTest {
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        val updated = listOf(takenCourse(course = reviewCourse(id = 9), hasMyReview = true))

        fakeReviewRepository.takenCourses.emit(Result.Success(updated))

        assertEquals(before.copy(takenCourses = SectionState.Loaded(updated)), viewModel.uiState.value)
    }

    @Test
    fun `최근 수강 강의 조회가 실패하면 Error 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            fakeReviewRepository.takenCourses.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `두 섹션이 함께 실패하면 이벤트를 받는 쪽이 늦어도 Error 이벤트는 실패마다 한 번씩만 발생한다`() = runTest {
        val viewModel = createViewModel()
        val events = mutableListOf<ReviewHomeUiEvent>()
        // 기본 StandardTestDispatcher 로 받아서, 받기 전까지 ViewModel 의 emit 이 멈춰 있게 한다.
        backgroundScope.launch { viewModel.uiEvent.toList(events) }
        runCurrent()

        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "미리보기 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "수강 강의 에러")))
        runCurrent()

        assertEquals(
            listOf(
                ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("미리보기 에러")),
                ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("수강 강의 에러")),
            ),
            events,
        )
    }

    @Test
    fun `미리보기 조회가 실패하면 이벤트를 받기 전에도 Error가 된다`() = runTest {
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        val events = mutableListOf<ReviewHomeUiEvent>()
        backgroundScope.launch { viewModel.uiEvent.toList(events) }
        runCurrent()
        val before = viewModel.uiState.value

        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))

        assertEquals(before.copy(previews = SectionState.Error), viewModel.uiState.value)
    }

    // endregion

    // region source: selectedFilters

    @Test
    fun `선택 필터가 바뀌면 선택 필터가 표시 순서대로 갱신된다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterSophomore)

        assertEquals(before.copy(selectedFilters = listOf(filterSophomore, filterTwoCredits)), viewModel.uiState.value)
    }

    // endregion

    // region setFeed

    @Test
    fun `setFeed 시 바뀐 피드의 응답이 오기 전까지 미리보기가 Loading이 된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.setFeed(ReviewFeed.RECENT)

        assertEquals(before.copy(feed = ReviewFeed.RECENT, previews = SectionState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `setFeed 시 바뀐 피드의 미리보기로 갱신된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECENT).emit(Result.Success(listOf(reviewWithCourse2)))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.setFeed(ReviewFeed.RECENT)

        assertEquals(before.copy(feed = ReviewFeed.RECENT, previews = SectionState.Loaded(listOf(reviewWithCourse2))), viewModel.uiState.value)
    }

    @Test
    fun `setFeed 시 같은 피드면 다시 조회하지 않는다`() = runTest {
        val viewModel = createViewModel()

        viewModel.setFeed(ReviewFeed.RECOMMENDED)

        assertEquals(listOf(ReviewFeed.RECOMMENDED), fakeReviewRepository.getFeedPreviewCalledWith)
    }

    // endregion

    // region retry

    @Test
    fun `retry 시 미리보기가 실패했으면 다시 조회한다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()

        viewModel.retry()

        assertEquals(listOf(ReviewFeed.RECOMMENDED, ReviewFeed.RECOMMENDED), fakeReviewRepository.getFeedPreviewCalledWith)
    }

    @Test
    fun `retry 시 미리보기가 실패했으면 지금 피드로 다시 조회한다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECENT).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()
        viewModel.setFeed(ReviewFeed.RECENT)

        viewModel.retry()

        assertEquals(listOf(ReviewFeed.RECOMMENDED, ReviewFeed.RECENT, ReviewFeed.RECENT), fakeReviewRepository.getFeedPreviewCalledWith)
    }

    @Test
    fun `retry 시 미리보기의 새 응답이 오기 전까지 Loading이 된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.feedPreview = fakeReviewRepository.feedPreview + (ReviewFeed.RECOMMENDED to MutableSharedFlow(replay = 1))

        viewModel.retry()

        assertEquals(before.copy(previews = SectionState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 미리보기를 다시 받으면 Loaded가 된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        val newPreview = MutableSharedFlow<Result<List<ReviewWithCourse>>>(replay = 1).also { it.emit(Result.Success(listOf(reviewWithCourse1))) }
        fakeReviewRepository.feedPreview = fakeReviewRepository.feedPreview + (ReviewFeed.RECOMMENDED to newPreview)

        viewModel.retry()

        assertEquals(before.copy(previews = SectionState.Loaded(listOf(reviewWithCourse1))), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 미리보기가 성공했으면 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()

        viewModel.retry()

        assertEquals(listOf(ReviewFeed.RECOMMENDED), fakeReviewRepository.getFeedPreviewCalledWith)
    }

    @Test
    fun `retry 시 최근 수강 강의가 실패했으면 다시 조회한다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()

        viewModel.retry()

        assertEquals(2, fakeReviewRepository.getTakenCoursesCallCount)
    }

    @Test
    fun `retry 시 최근 수강 강의의 새 응답이 오기 전까지 Loading이 된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.takenCourses = MutableSharedFlow(replay = 1)

        viewModel.retry()

        assertEquals(before.copy(takenCourses = SectionState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 최근 수강 강의를 다시 받으면 Loaded가 된다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.takenCourses = MutableSharedFlow<Result<List<TakenCourse>>>(replay = 1).also { it.emit(Result.Success(listOf(takenCourse1))) }

        viewModel.retry()

        assertEquals(before.copy(takenCourses = SectionState.Loaded(listOf(takenCourse1))), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 최근 수강 강의가 성공했으면 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()

        viewModel.retry()

        assertEquals(1, fakeReviewRepository.getTakenCoursesCallCount)
    }

    @Test
    fun `retry 시 필터 그룹을 못 받았으면 다시 받아 선택 필터를 그룹 순서대로 둔다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterThreeCredits)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)

        viewModel.retry()

        assertEquals(before.copy(selectedFilters = listOf(filterThreeCredits, filterTwoCredits)), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 필터 그룹을 다시 받다 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Success(listOf(reviewWithCourse1)))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.retry()
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `retry 시 필터 그룹을 받았으면 다시 받지 않는다`() = runTest {
        fakeReviewRepository.feedPreview.getValue(ReviewFeed.RECOMMENDED).emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.takenCourses.emit(Result.Success(listOf(takenCourse1)))
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        val viewModel = createViewModel()

        viewModel.retry()

        assertEquals(1, fakeReviewRepository.getFilterGroupsCallCount)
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
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `toggleLike 시 좋아요 취소가 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.unlikeReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.toggleLike(review(isLiked = true))
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    // endregion

    // region openMenu

    @Test
    fun `openMenu 시 강의평의 강좌와 함께 메뉴가 열린다`() = runTest {
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))

        assertEquals(
            before.copy(dialogState = ReviewDialogState.Menu(ReviewMenuTarget(CourseId(42), review(id = 100, isMine = true)))),
            viewModel.uiState.value,
        )
    }

    // endregion

    // region onEditClick

    @Test
    fun `onEditClick 시 메뉴가 닫힌다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        val before = viewModel.uiState.value

        viewModel.onEditClick()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    @Test
    fun `onEditClick 시 메뉴의 강좌와 강의평으로 NavigateEdit 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))

        viewModel.uiEvent.test {
            viewModel.onEditClick()
            assertEquals(ReviewHomeUiEvent.NavigateEdit(CourseId(42), ReviewId(100)), awaitItem())
        }
    }

    @Test
    fun `onEditClick 시 메뉴가 열려 있지 않으면 이벤트가 없다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.onEditClick()
            expectNoEvents()
        }
    }

    @Test
    fun `onEditClick 시 메뉴가 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        viewModel.onDeleteClick()
        val before = viewModel.uiState.value

        viewModel.onEditClick()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region onDeleteClick

    @Test
    fun `onDeleteClick 시 메뉴가 삭제 확인으로 바뀐다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        val before = viewModel.uiState.value

        viewModel.onDeleteClick()

        assertEquals(
            before.copy(dialogState = ReviewDialogState.ConfirmDelete(ReviewMenuTarget(CourseId(42), review(id = 100, isMine = true)))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `onDeleteClick 시 메뉴가 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        val before = viewModel.uiState.value

        viewModel.onDeleteClick()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region confirmDelete

    @Test
    fun `confirmDelete 시 다이얼로그가 닫힌다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        viewModel.onDeleteClick()
        val before = viewModel.uiState.value

        viewModel.confirmDelete()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    @Test
    fun `confirmDelete 시 확인한 강의평을 삭제한다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        viewModel.onDeleteClick()

        viewModel.confirmDelete()

        assertEquals(ReviewId(100), fakeReviewRepository.deleteReviewCalledWith)
    }

    @Test
    fun `confirmDelete 시 삭제 확인 중이 아니면 삭제하지 않는다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))

        viewModel.confirmDelete()

        assertEquals(null, fakeReviewRepository.deleteReviewCalledWith)
    }

    @Test
    fun `confirmDelete 성공 시 ReviewDeleted 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        viewModel.onDeleteClick()

        viewModel.uiEvent.test {
            viewModel.confirmDelete()
            assertEquals(ReviewHomeUiEvent.ReviewDeleted, awaitItem())
        }
    }

    @Test
    fun `confirmDelete 실패 시 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        viewModel.onDeleteClick()

        viewModel.uiEvent.test {
            viewModel.confirmDelete()
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `confirmDelete 시 삭제 확인 중이 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        val before = viewModel.uiState.value

        viewModel.confirmDelete()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region onReportClick

    @Test
    fun `onReportClick 시 메뉴가 빈 신고 입력으로 바뀐다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        val before = viewModel.uiState.value

        viewModel.onReportClick()

        assertEquals(
            before.copy(dialogState = ReviewDialogState.Report(ReviewMenuTarget(CourseId(42), review(id = 100, isMine = false)), content = "")),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `onReportClick 시 메뉴가 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        viewModel.onDeleteClick()
        val before = viewModel.uiState.value

        viewModel.onReportClick()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region setReportContent

    @Test
    fun `setReportContent 시 신고 사유가 바뀐다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        val before = viewModel.uiState.value

        viewModel.setReportContent("욕설이 있어요")

        assertEquals(
            before.copy(dialogState = ReviewDialogState.Report(ReviewMenuTarget(CourseId(42), review(id = 100, isMine = false)), content = "욕설이 있어요")),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `setReportContent 시 신고 입력 중이 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        val before = viewModel.uiState.value

        viewModel.setReportContent("욕설이 있어요")

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region submitReport

    @Test
    fun `submitReport 시 다이얼로그가 닫힌다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("욕설이 있어요")
        val before = viewModel.uiState.value

        viewModel.submitReport()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    @Test
    fun `submitReport 시 앞뒤 공백을 뗀 사유로 신고한다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("  욕설이 있어요\n")

        viewModel.submitReport()

        assertEquals(ReviewId(100) to "욕설이 있어요", fakeReviewRepository.reportReviewCalledWith)
    }

    @Test
    fun `submitReport 시 사유가 공백뿐이면 신고하지 않는다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("   ")

        viewModel.submitReport()

        assertEquals(null, fakeReviewRepository.reportReviewCalledWith)
    }

    @Test
    fun `submitReport 성공 시 ReviewReported 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("욕설이 있어요")

        viewModel.uiEvent.test {
            viewModel.submitReport()
            assertEquals(ReviewHomeUiEvent.ReviewReported, awaitItem())
        }
    }

    @Test
    fun `submitReport 실패 시 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("욕설이 있어요")

        viewModel.uiEvent.test {
            viewModel.submitReport()
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `submitReport 시 사유가 공백뿐이면 다이얼로그가 닫히지 않는다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("   ")
        val before = viewModel.uiState.value

        viewModel.submitReport()

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `submitReport 시 신고 입력 중이 아니면 신고하지 않는다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))

        viewModel.submitReport()

        assertEquals(null, fakeReviewRepository.reportReviewCalledWith)
    }

    // endregion

    // region dismissDialog

    @Test
    fun `dismissDialog 시 다이얼로그가 닫힌다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = false))
        val before = viewModel.uiState.value

        viewModel.dismissDialog()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    // endregion

    // region openFilterSheet

    @Test
    fun `openFilterSheet 시 첫 그룹과 현재 선택으로 필터 시트가 열린다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterThreeCredits)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.openFilterSheet()

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupAcademicYear.type, draft = setOf(filterThreeCredits))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `openFilterSheet 시 OpenSheet 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterThreeCredits)
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.openFilterSheet()
            assertEquals(ReviewHomeUiEvent.OpenSheet, awaitItem())
        }
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 못 받았으면 시트를 열지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.openFilterSheet()

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 못 받았으면 다시 받는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()

        viewModel.openFilterSheet()

        assertEquals(2, fakeReviewRepository.getFilterGroupsCallCount)
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 다시 받다 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.openFilterSheet()
            assertEquals(ReviewHomeUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 다시 받아도 시트는 열지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)

        viewModel.uiEvent.test {
            viewModel.openFilterSheet()
            expectNoEvents()
        }
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 다시 받으면 선택 필터를 그룹 순서대로 둔다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterThreeCredits)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)

        viewModel.openFilterSheet()

        assertEquals(before.copy(selectedFilters = listOf(filterThreeCredits, filterTwoCredits)), viewModel.uiState.value)
    }

    // endregion

    // region selectFilterGroup

    @Test
    fun `selectFilterGroup 시 시트의 그룹이 바뀐다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.selectFilterGroup(filterGroupCredit.type)

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupCredit.type, draft = emptySet())),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `selectFilterGroup 시 시트가 열려 있지 않으면 바뀌지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.selectFilterGroup(filterGroupCredit.type)

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region toggleFilter

    @Test
    fun `toggleFilter 시 선택하지 않은 필터면 임시 선택에 더한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterThreeCredits)

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupAcademicYear.type, draft = setOf(filterFreshman, filterThreeCredits))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `toggleFilter 시 선택한 필터면 임시 선택에서 뺀다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman, filterThreeCredits)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterFreshman)

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupAcademicYear.type, draft = setOf(filterThreeCredits))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `toggleFilter 시 시트가 열려 있지 않으면 바뀌지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterThreeCredits)

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `toggleFilter 시 하나만 고를 수 있는 종류면 같은 종류의 다른 필터를 뺀다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups + filterGroupSemester)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman, filterFall2024)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterSpring2025)

        assertEquals(
            before.copy(
                sheetType = ReviewSheetType.Filter(
                    groups = reviewFilterGroups + filterGroupSemester,
                    selectedType = filterGroupAcademicYear.type,
                    draft = setOf(filterFreshman, filterSpring2025),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    // endregion

    // region applyFilter

    @Test
    fun `applyFilter 시 임시 선택을 선택 필터로 저장한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        viewModel.toggleFilter(filterTwoCredits)

        viewModel.applyFilter()

        assertEquals(setOf(filterFreshman, filterTwoCredits), fakeReviewRepository.setSelectedFiltersCalledWith)
    }

    @Test
    fun `applyFilter 시 CloseSheet 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()

        viewModel.uiEvent.test {
            viewModel.applyFilter()
            assertEquals(ReviewHomeUiEvent.CloseSheet, awaitItem())
        }
    }

    @Test
    fun `applyFilter 시 시트가 열려 있지 않으면 저장하지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()

        viewModel.applyFilter()

        assertEquals(null, fakeReviewRepository.setSelectedFiltersCalledWith)
    }

    @Test
    fun `applyFilter 시 시트가 열려 있지 않으면 CloseSheet 이벤트가 없다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.applyFilter()
            expectNoEvents()
        }
    }

    // endregion

    // region closeSheet

    @Test
    fun `closeSheet 시 CloseSheet 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()

        viewModel.uiEvent.test {
            viewModel.closeSheet()
            assertEquals(ReviewHomeUiEvent.CloseSheet, awaitItem())
        }
    }

    @Test
    fun `closeSheet 시 시트가 다 닫히기 전에는 시트 상태를 지우지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.closeSheet()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region onSheetDismissed

    @Test
    fun `onSheetDismissed 시 시트 상태를 지운다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.onSheetDismissed()

        assertEquals(before.copy(sheetType = ReviewSheetType.None), viewModel.uiState.value)
    }

    // endregion

    // region removeFilter

    @Test
    fun `removeFilter 시 그 필터를 뺀 선택을 저장한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman, filterThreeCredits)
        val viewModel = createViewModel()

        viewModel.removeFilter(filterFreshman)

        assertEquals(setOf(filterThreeCredits), fakeReviewRepository.setSelectedFiltersCalledWith)
    }

    // endregion
}
