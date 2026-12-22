package com.wafflestudio.snutt2.feature.review

import app.cash.turbine.test
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewSemesterSection
import com.wafflestudio.snutt2.fake.FakeDisplayMessageResolver
import com.wafflestudio.snutt2.fake.FakeReviewRepository
import com.wafflestudio.snutt2.fake.FakeUserRepository
import com.wafflestudio.snutt2.fixture.TestFixtures.review
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewCourse
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewSemesterSection1
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewSemesterSection2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewMyViewModelTest {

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

    private fun createViewModel() = ReviewMyViewModel(
        reviewRepository = fakeReviewRepository,
        errorHandler = ReviewErrorHandler(fakeUserRepository, fakeDisplayMessageResolver),
    )

    // region init

    @Test
    fun `init 시 응답 전에는 Loading이다`() = runTest {
        val viewModel = createViewModel()

        assertEquals(ReviewMyUiState(contentState = ReviewMyUiState.ContentState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `init 시 강의평이 있으면 학기 섹션으로 Loaded가 된다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Success(listOf(reviewSemesterSection1, reviewSemesterSection2)))

        val viewModel = createViewModel()

        assertEquals(ReviewMyUiState(contentState = ReviewMyUiState.ContentState.Loaded(listOf(reviewSemesterSection1, reviewSemesterSection2))), viewModel.uiState.value)
    }

    @Test
    fun `init 시 강의평이 없으면 Empty가 된다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Success(emptyList()))

        val viewModel = createViewModel()

        assertEquals(ReviewMyUiState(contentState = ReviewMyUiState.ContentState.Empty), viewModel.uiState.value)
    }

    @Test
    fun `init 시 조회가 실패하면 Error가 된다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))

        val viewModel = createViewModel()

        assertEquals(ReviewMyUiState(contentState = ReviewMyUiState.ContentState.Error), viewModel.uiState.value)
    }

    // endregion

    // region source: myReviewSections

    @Test
    fun `섹션이 다시 오면 Loaded가 갱신된다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Success(listOf(reviewSemesterSection1, reviewSemesterSection2)))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        val updated = listOf(reviewSemesterSection1)

        fakeReviewRepository.myReviewSections.emit(Result.Success(updated))

        assertEquals(before.copy(contentState = ReviewMyUiState.ContentState.Loaded(updated)), viewModel.uiState.value)
    }

    @Test
    fun `조회가 실패하면 Error 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            fakeReviewRepository.myReviewSections.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewMyUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `마지막 강의평이 지워져 빈 섹션이 오면 Empty가 된다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Success(listOf(reviewSemesterSection1)))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        fakeReviewRepository.myReviewSections.emit(Result.Success(emptyList()))

        assertEquals(before.copy(contentState = ReviewMyUiState.ContentState.Empty), viewModel.uiState.value)
    }

    // endregion

    // region retry

    @Test
    fun `retry 시 새 응답이 오기 전까지 Loading이 된다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.myReviewSections = MutableSharedFlow(replay = 1)

        viewModel.retry()

        assertEquals(before.copy(contentState = ReviewMyUiState.ContentState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 다시 구독해 성공하면 Loaded가 된다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.myReviewSections = MutableSharedFlow<Result<List<ReviewSemesterSection>>>(replay = 1).also {
            it.emit(Result.Success(listOf(reviewSemesterSection1, reviewSemesterSection2)))
        }

        viewModel.retry()

        assertEquals(before.copy(contentState = ReviewMyUiState.ContentState.Loaded(listOf(reviewSemesterSection1, reviewSemesterSection2))), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 나의 강의평을 다시 조회한다`() = runTest {
        fakeReviewRepository.myReviewSections.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel()

        viewModel.retry()

        assertEquals(2, fakeReviewRepository.getMyReviewSectionsCallCount)
    }

    @Test
    fun `retry 후에는 이전 구독의 응답을 반영하지 않는다`() = runTest {
        val oldSections = fakeReviewRepository.myReviewSections.also { it.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))) }
        val viewModel = createViewModel()
        fakeReviewRepository.myReviewSections = MutableSharedFlow(replay = 1)
        viewModel.retry()
        val before = viewModel.uiState.value

        oldSections.emit(Result.Success(listOf(reviewSemesterSection1)))

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `retry 후에는 이전 구독의 실패로 이벤트가 발생하지 않는다`() = runTest {
        val oldSections = fakeReviewRepository.myReviewSections.also { it.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))) }
        val viewModel = createViewModel()
        fakeReviewRepository.myReviewSections = MutableSharedFlow(replay = 1)
        viewModel.retry()

        viewModel.uiEvent.test {
            oldSections.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "이전 구독 에러")))
            expectNoEvents()
        }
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
            assertEquals(ReviewMyUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `toggleLike 시 좋아요 취소가 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.unlikeReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.toggleLike(review(isLiked = true))
            assertEquals(ReviewMyUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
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
            assertEquals(ReviewMyUiEvent.NavigateEdit(CourseId(42), ReviewId(100)), awaitItem())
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
    fun `onDeleteClick 시 메뉴가 열려 있지 않으면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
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
            assertEquals(ReviewMyUiEvent.ReviewDeleted, awaitItem())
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
            assertEquals(ReviewMyUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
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

    // region dismissDialog

    @Test
    fun `dismissDialog 시 다이얼로그가 닫힌다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(reviewCourse(id = 42), review(id = 100, isMine = true))
        val before = viewModel.uiState.value

        viewModel.dismissDialog()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    // endregion
}
