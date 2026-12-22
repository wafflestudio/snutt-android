package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.SavedStateHandle
import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewPagingException
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.CourseSummary
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewLike
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.fake.FakeDisplayMessageResolver
import com.wafflestudio.snutt2.fake.FakeReviewRepository
import com.wafflestudio.snutt2.fake.FakeUserRepository
import com.wafflestudio.snutt2.fixture.TestFixtures.courseBook2024_2
import com.wafflestudio.snutt2.fixture.TestFixtures.courseBook2025_1
import com.wafflestudio.snutt2.fixture.TestFixtures.courseSemesterLectures
import com.wafflestudio.snutt2.fixture.TestFixtures.courseSummary
import com.wafflestudio.snutt2.fixture.TestFixtures.review
import com.wafflestudio.snutt2.fixture.TestFixtures.semesterLecture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewDetailViewModelTest {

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

    private fun createViewModel(courseId: Long = 7) = ReviewDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("courseId" to courseId)),
        reviewRepository = fakeReviewRepository,
        errorHandler = ReviewErrorHandler(fakeUserRepository, fakeDisplayMessageResolver),
    )

    // region init

    @Test
    fun `init 시 nav arg의 courseId로 강좌 요약을 조회한다`() = runTest {
        createViewModel(courseId = 42)

        assertEquals(listOf(CourseId(42)), fakeReviewRepository.getCourseSummaryCalledWith)
    }

    @Test
    fun `init 시 nav arg의 courseId로 학기 목록을 조회한다`() = runTest {
        createViewModel(courseId = 42)

        assertEquals(listOf(CourseId(42)), fakeReviewRepository.getCourseSemesterLecturesCalledWith)
    }

    @Test
    fun `init 시 요약만 오고 학기 목록이 아직 안 왔으면 Loading이다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary()))

        val viewModel = createViewModel()

        assertEquals(ReviewDetailUiState(contentState = ReviewDetailUiState.ContentState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `init 시 둘 다 성공하고 안 쓴 학기가 있으면 작성 가능한 Loaded가 된다`() = runTest {
        val summary = courseSummary(averageRating = 3.8)
        fakeReviewRepository.courseSummary.emit(Result.Success(summary))
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 1, semester = courseBook2025_1, hasMyReview = true),
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                    ),
                ),
            ),
        )

        val viewModel = createViewModel()

        assertEquals(
            ReviewDetailUiState(contentState = ReviewDetailUiState.ContentState.Loaded(summary = summary, canWriteReview = true)),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 둘 다 성공해도 모든 학기에 강의평을 썼으면 작성 불가인 Loaded가 된다`() = runTest {
        val summary = courseSummary(averageRating = 3.8)
        fakeReviewRepository.courseSummary.emit(Result.Success(summary))
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 1, semester = courseBook2025_1, hasMyReview = true),
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = true),
                    ),
                ),
            ),
        )

        val viewModel = createViewModel()

        assertEquals(
            ReviewDetailUiState(contentState = ReviewDetailUiState.ContentState.Loaded(summary = summary, canWriteReview = false)),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 요약 조회가 실패하면 Error가 된다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))

        val viewModel = createViewModel()

        assertEquals(ReviewDetailUiState(contentState = ReviewDetailUiState.ContentState.Error), viewModel.uiState.value)
    }

    @Test
    fun `init 시 학기 목록 조회가 실패하면 Error가 된다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary()))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))

        val viewModel = createViewModel()

        assertEquals(ReviewDetailUiState(contentState = ReviewDetailUiState.ContentState.Error), viewModel.uiState.value)
    }

    // endregion

    // region source: courseSummary, courseSemesterLectures

    @Test
    fun `내용이 보이는 중에 요약이 다시 오면 Loaded가 갱신된다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary(reviewCount = 12)))
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(hasMyReview = false)))),
        )
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary(reviewCount = 13)))

        assertEquals(
            before.copy(contentState = ReviewDetailUiState.ContentState.Loaded(summary = courseSummary(reviewCount = 13), canWriteReview = true)),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `내용이 보이는 중에 실패가 오면 내용을 유지한다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary()))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        fakeReviewRepository.courseSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `조회가 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            fakeReviewRepository.courseSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `내용이 보이는 중에 남은 학기에도 강의평을 쓰면 작성 불가로 바뀐다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary()))
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 1, hasMyReview = false)))),
        )
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 1, hasMyReview = true)))),
        )

        assertEquals(
            before.copy(contentState = ReviewDetailUiState.ContentState.Loaded(summary = courseSummary(), canWriteReview = false)),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `내용이 보이는 중에 실패가 와도 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary()))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            fakeReviewRepository.courseSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `학기 목록 조회가 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary()))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    // endregion

    // region retry

    @Test
    fun `retry 시 새 응답이 오기 전까지 Loading이 된다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.courseSummary = MutableSharedFlow(replay = 1)

        viewModel.retry()

        assertEquals(before.copy(contentState = ReviewDetailUiState.ContentState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 다시 구독해 성공하면 Loaded가 된다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(hasMyReview = false)))))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.courseSummary = MutableSharedFlow<Result<CourseSummary>>(replay = 1)
            .also { it.emit(Result.Success(courseSummary())) }

        viewModel.retry()

        assertEquals(
            before.copy(contentState = ReviewDetailUiState.ContentState.Loaded(summary = courseSummary(), canWriteReview = true)),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `retry 시 강좌 요약을 다시 조회한다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        val viewModel = createViewModel(courseId = 7)

        viewModel.retry()

        assertEquals(listOf(CourseId(7), CourseId(7)), fakeReviewRepository.getCourseSummaryCalledWith)
    }

    @Test
    fun `retry 시 학기 목록을 다시 조회한다`() = runTest {
        fakeReviewRepository.courseSummary.emit(Result.Success(courseSummary()))
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel(courseId = 7)

        viewModel.retry()

        assertEquals(listOf(CourseId(7), CourseId(7)), fakeReviewRepository.getCourseSemesterLecturesCalledWith)
    }

    @Test
    fun `retry 후에는 이전 구독의 응답을 반영하지 않는다`() = runTest {
        val oldSummary = fakeReviewRepository.courseSummary.also { it.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))) }
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        val viewModel = createViewModel()
        fakeReviewRepository.courseSummary = MutableSharedFlow(replay = 1)
        viewModel.retry()
        val before = viewModel.uiState.value

        oldSummary.emit(Result.Success(courseSummary(reviewCount = 99)))

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `retry 후에는 이전 구독의 실패로 이벤트가 발생하지 않는다`() = runTest {
        val oldSummary = fakeReviewRepository.courseSummary.also { it.emit(Result.Success(courseSummary())) }
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel()
        fakeReviewRepository.courseSummary = MutableSharedFlow(replay = 1)
        viewModel.retry()

        viewModel.uiEvent.test {
            oldSummary.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "이전 구독 에러")))
            expectNoEvents()
        }
    }

    // endregion

    // region setOrderBy

    @Test
    fun `setOrderBy 호출 시 orderBy가 바뀐다`() = runTest {
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.setOrderBy(ReviewOrderBy.LATEST)

        assertEquals(before.copy(orderBy = ReviewOrderBy.LATEST), viewModel.uiState.value)
    }

    @Test
    fun `setOrderBy 호출 시 바뀐 정렬로 강의평 목록을 다시 조회한다`() = runTest {
        fakeReviewRepository.courseReviews = listOf(review())
        val viewModel = createViewModel(courseId = 7)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.reviews.collect {} }

        viewModel.setOrderBy(ReviewOrderBy.LATEST)

        assertEquals(
            listOf(CourseId(7) to ReviewOrderBy.RECOMMENDED, CourseId(7) to ReviewOrderBy.LATEST),
            fakeReviewRepository.getCourseReviewStreamCalledWith,
        )
    }

    @Test
    fun `setOrderBy 시 같은 정렬이면 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.courseReviews = listOf(review())
        val viewModel = createViewModel(courseId = 7)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.reviews.collect {} }

        viewModel.setOrderBy(ReviewOrderBy.RECOMMENDED)

        assertEquals(listOf(CourseId(7) to ReviewOrderBy.RECOMMENDED), fakeReviewRepository.getCourseReviewStreamCalledWith)
    }

    @Test
    fun `setOrderBy 시 이미 본 정렬로 돌아오면 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.courseReviews = listOf(review())
        val viewModel = createViewModel(courseId = 7)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.reviews.collect {} }
        viewModel.setOrderBy(ReviewOrderBy.LATEST)

        viewModel.setOrderBy(ReviewOrderBy.RECOMMENDED)

        assertEquals(
            listOf(CourseId(7) to ReviewOrderBy.RECOMMENDED, CourseId(7) to ReviewOrderBy.LATEST),
            fakeReviewRepository.getCourseReviewStreamCalledWith,
        )
    }

    // endregion

    // region source: reviewLikes

    @Test
    fun `강의평 목록에는 reviewLikes의 좋아요 상태가 덮어쓰인다`() = runTest {
        fakeReviewRepository.courseReviews = listOf(
            review(id = 1, likeCount = 3, isLiked = false),
            review(id = 2, likeCount = 5, isLiked = false),
        )
        fakeReviewRepository.reviewLikes.value = mapOf(ReviewId(1) to ReviewLike(likeCount = 4, isLiked = true))
        val viewModel = createViewModel()

        assertEquals(
            listOf(
                review(id = 1, likeCount = 4, isLiked = true),
                review(id = 2, likeCount = 5, isLiked = false),
            ),
            viewModel.reviews.asSnapshot(),
        )
    }

    @Test
    fun `목록을 받은 뒤 reviewLikes가 바뀌면 목록에 반영된다`() = runTest {
        fakeReviewRepository.courseReviews = listOf(
            review(id = 1, likeCount = 3, isLiked = false),
            review(id = 2, likeCount = 5, isLiked = false),
        )
        fakeReviewRepository.reviewLikes.value = emptyMap()
        val viewModel = createViewModel()

        val snapshot = viewModel.reviews.asSnapshot {
            fakeReviewRepository.reviewLikes.value = mapOf(ReviewId(1) to ReviewLike(likeCount = 4, isLiked = true))
        }

        assertEquals(
            listOf(
                review(id = 1, likeCount = 4, isLiked = true),
                review(id = 2, likeCount = 5, isLiked = false),
            ),
            snapshot,
        )
    }

    @Test
    fun `reviewLikes가 바뀌어도 강의평 목록을 다시 조회하지 않는다`() = runTest {
        fakeReviewRepository.courseReviews = listOf(review(id = 1, likeCount = 3, isLiked = false))
        fakeReviewRepository.reviewLikes.value = emptyMap()
        val viewModel = createViewModel(courseId = 7)

        viewModel.reviews.asSnapshot {
            fakeReviewRepository.reviewLikes.value = mapOf(ReviewId(1) to ReviewLike(likeCount = 4, isLiked = true))
        }

        assertEquals(listOf(CourseId(7) to ReviewOrderBy.RECOMMENDED), fakeReviewRepository.getCourseReviewStreamCalledWith)
    }

    // endregion

    // region onLoadError

    @Test
    fun `onLoadError 시 강의평 페이징 실패면 Error 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.onLoadError(ReviewPagingException(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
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
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `toggleLike 시 좋아요 취소가 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.unlikeReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.toggleLike(review(isLiked = true))
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    // endregion

    // region openMenu

    @Test
    fun `openMenu 시 이 강좌의 강의평으로 메뉴가 열린다`() = runTest {
        val viewModel = createViewModel(courseId = 7)
        val before = viewModel.uiState.value

        viewModel.openMenu(review(id = 100, isMine = true))

        assertEquals(
            before.copy(dialogState = ReviewDialogState.Menu(ReviewMenuTarget(CourseId(7), review(id = 100, isMine = true)))),
            viewModel.uiState.value,
        )
    }

    // endregion

    // region onEditClick

    @Test
    fun `onEditClick 시 메뉴가 닫힌다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))
        val before = viewModel.uiState.value

        viewModel.onEditClick()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    @Test
    fun `onEditClick 시 메뉴의 강의평으로 NavigateEdit 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))

        viewModel.uiEvent.test {
            viewModel.onEditClick()
            assertEquals(ReviewDetailUiEvent.NavigateEdit(ReviewId(100)), awaitItem())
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
        viewModel.openMenu(review(id = 100, isMine = true))
        viewModel.onDeleteClick()
        val before = viewModel.uiState.value

        viewModel.onEditClick()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region onDeleteClick

    @Test
    fun `onDeleteClick 시 메뉴가 삭제 확인으로 바뀐다`() = runTest {
        val viewModel = createViewModel(courseId = 7)
        viewModel.openMenu(review(id = 100, isMine = true))
        val before = viewModel.uiState.value

        viewModel.onDeleteClick()

        assertEquals(
            before.copy(dialogState = ReviewDialogState.ConfirmDelete(ReviewMenuTarget(CourseId(7), review(id = 100, isMine = true)))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `onDeleteClick 시 메뉴가 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = false))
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
        viewModel.openMenu(review(id = 100, isMine = true))
        viewModel.onDeleteClick()
        val before = viewModel.uiState.value

        viewModel.confirmDelete()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    @Test
    fun `confirmDelete 시 확인한 강의평을 삭제한다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))
        viewModel.onDeleteClick()

        viewModel.confirmDelete()

        assertEquals(ReviewId(100), fakeReviewRepository.deleteReviewCalledWith)
    }

    @Test
    fun `confirmDelete 시 삭제 확인 중이 아니면 삭제하지 않는다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))

        viewModel.confirmDelete()

        assertEquals(null, fakeReviewRepository.deleteReviewCalledWith)
    }

    @Test
    fun `confirmDelete 성공 시 ReviewDeleted 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))
        viewModel.onDeleteClick()

        viewModel.uiEvent.test {
            viewModel.confirmDelete()
            assertEquals(ReviewDetailUiEvent.ReviewDeleted, awaitItem())
        }
    }

    @Test
    fun `confirmDelete 실패 시 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))
        viewModel.onDeleteClick()

        viewModel.uiEvent.test {
            viewModel.confirmDelete()
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `confirmDelete 시 삭제 확인 중이 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        fakeReviewRepository.deleteReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))
        val before = viewModel.uiState.value

        viewModel.confirmDelete()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region onReportClick

    @Test
    fun `onReportClick 시 메뉴가 빈 신고 입력으로 바뀐다`() = runTest {
        val viewModel = createViewModel(courseId = 7)
        viewModel.openMenu(review(id = 100, isMine = false))
        val before = viewModel.uiState.value

        viewModel.onReportClick()

        assertEquals(
            before.copy(dialogState = ReviewDialogState.Report(ReviewMenuTarget(CourseId(7), review(id = 100, isMine = false)), content = "")),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `onReportClick 시 메뉴가 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = true))
        viewModel.onDeleteClick()
        val before = viewModel.uiState.value

        viewModel.onReportClick()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region setReportContent

    @Test
    fun `setReportContent 시 신고 사유가 바뀐다`() = runTest {
        val viewModel = createViewModel(courseId = 7)
        viewModel.openMenu(review(id = 100, isMine = false))
        viewModel.onReportClick()
        val before = viewModel.uiState.value

        viewModel.setReportContent("욕설이 있어요")

        assertEquals(
            before.copy(dialogState = ReviewDialogState.Report(ReviewMenuTarget(CourseId(7), review(id = 100, isMine = false)), content = "욕설이 있어요")),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `setReportContent 시 신고 입력 중이 아니면 다이얼로그가 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = false))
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
        viewModel.openMenu(review(id = 100, isMine = false))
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
        viewModel.openMenu(review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("  욕설이 있어요\n")

        viewModel.submitReport()

        assertEquals(ReviewId(100) to "욕설이 있어요", fakeReviewRepository.reportReviewCalledWith)
    }

    @Test
    fun `submitReport 시 사유가 공백뿐이면 신고하지 않는다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("   ")

        viewModel.submitReport()

        assertEquals(null, fakeReviewRepository.reportReviewCalledWith)
    }

    @Test
    fun `submitReport 성공 시 ReviewReported 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("욕설이 있어요")

        viewModel.uiEvent.test {
            viewModel.submitReport()
            assertEquals(ReviewDetailUiEvent.ReviewReported, awaitItem())
        }
    }

    @Test
    fun `submitReport 실패 시 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = false))
        viewModel.onReportClick()
        viewModel.setReportContent("욕설이 있어요")

        viewModel.uiEvent.test {
            viewModel.submitReport()
            assertEquals(ReviewDetailUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `submitReport 시 사유가 공백뿐이면 다이얼로그가 닫히지 않는다`() = runTest {
        fakeReviewRepository.reportReviewResult = Result.Success(Unit)
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = false))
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
        viewModel.openMenu(review(id = 100, isMine = false))

        viewModel.submitReport()

        assertEquals(null, fakeReviewRepository.reportReviewCalledWith)
    }

    // endregion

    // region dismissDialog

    @Test
    fun `dismissDialog 시 다이얼로그가 닫힌다`() = runTest {
        val viewModel = createViewModel()
        viewModel.openMenu(review(id = 100, isMine = false))
        val before = viewModel.uiState.value

        viewModel.dismissDialog()

        assertEquals(before.copy(dialogState = ReviewDialogState.None), viewModel.uiState.value)
    }

    // endregion
}
