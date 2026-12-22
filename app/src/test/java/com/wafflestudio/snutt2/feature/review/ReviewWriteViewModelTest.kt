package com.wafflestudio.snutt2.feature.review

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.CourseSemesterLectures
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewInput
import com.wafflestudio.snutt2.domain.model.review.SemesterLectureId
import com.wafflestudio.snutt2.fake.FakeDisplayMessageResolver
import com.wafflestudio.snutt2.fake.FakeReviewRepository
import com.wafflestudio.snutt2.fake.FakeUserRepository
import com.wafflestudio.snutt2.fixture.TestFixtures.VALID_REVIEW_CONTENT
import com.wafflestudio.snutt2.fixture.TestFixtures.completeReviewRatings
import com.wafflestudio.snutt2.fixture.TestFixtures.courseBook2024_1
import com.wafflestudio.snutt2.fixture.TestFixtures.courseBook2024_2
import com.wafflestudio.snutt2.fixture.TestFixtures.courseBook2025_1
import com.wafflestudio.snutt2.fixture.TestFixtures.courseSemesterLectures
import com.wafflestudio.snutt2.fixture.TestFixtures.review
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewCourse
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewMetrics
import com.wafflestudio.snutt2.fixture.TestFixtures.semesterLecture
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** toRoute 가 Bundle 을 쓰므로 Robolectric 이 필요하다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class ReviewWriteViewModelTest {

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

    private fun createViewModel(
        courseId: Long = 7,
        reviewId: Long? = null,
        year: Long? = null,
        semester: Long? = null,
    ) = ReviewWriteViewModel(
        savedStateHandle = SavedStateHandle(
            buildMap {
                put("courseId", courseId)
                reviewId?.let { put("reviewId", it) }
                year?.let { put("year", it) }
                semester?.let { put("semester", it) }
            },
        ),
        reviewRepository = fakeReviewRepository,
        errorHandler = ReviewErrorHandler(fakeUserRepository, fakeDisplayMessageResolver),
    )

    // region init

    @Test
    fun `init 시 nav arg의 courseId로 학기 목록을 조회한다`() = runTest {
        createViewModel(courseId = 42)

        assertEquals(listOf(CourseId(42)), fakeReviewRepository.getCourseSemesterLecturesCalledWith)
    }

    @Test
    fun `수정으로 들어오면 응답 전에도 isEditing인 Loading이다`() = runTest {
        val viewModel = createViewModel(reviewId = 33)

        assertEquals(ReviewWriteUiState(isEditing = true, contentState = ReviewWriteUiState.ContentState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `init 시 작성이면 강의평을 쓰지 않은 학기만 고를 수 있고 최신 학기가 선택된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    course = reviewCourse(title = "자료구조"),
                    semesterLectures = listOf(
                        semesterLecture(id = 1, semester = courseBook2025_1, hasMyReview = true),
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
                    ),
                ),
            ),
        )

        val viewModel = createViewModel()

        assertEquals(
            ReviewWriteUiState(
                isEditing = false,
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(title = "자료구조"),
                    selectableLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
                    ),
                ),
                selectedLecture = semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 nav arg의 학기를 고를 수 있으면 그 학기가 선택된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
                    ),
                ),
            ),
        )

        val viewModel = createViewModel(year = 2024, semester = 1)

        assertEquals(
            ReviewWriteUiState(
                isEditing = false,
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
                    ),
                ),
                selectedLecture = semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 nav arg의 학기에 이미 강의평을 썼으면 고를 수 있는 최신 학기가 선택된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                    ),
                ),
            ),
        )

        val viewModel = createViewModel(year = 2024, semester = 1)

        assertEquals(
            ReviewWriteUiState(
                isEditing = false,
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)),
                ),
                selectedLecture = semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 수정이면 수정할 강의평의 학기도 고를 수 있고 그 학기와 기존 내용이 채워진다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 1, semester = courseBook2025_1, hasMyReview = true),
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                    ),
                ),
            ),
        )
        fakeReviewRepository.getReviewResult = Result.Success(
            review(
                id = 33,
                semester = courseBook2024_1,
                rating = 4.0,
                metrics = reviewMetrics(gradeSatisfaction = 3.0, teachingSkill = 5.0, gains = 2.0, lifeBalance = 1.0),
                content = "기존에 썼던 강의평 내용입니다.",
                isMine = true,
            ),
        )

        val viewModel = createViewModel(reviewId = 33)

        assertEquals(
            ReviewWriteUiState(
                isEditing = true,
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                    ),
                ),
                selectedLecture = semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                ratings = ReviewWriteRatings(overall = 4f, grade = 3f, teaching = 5f, usefulness = 2f, ease = 1f),
                text = "기존에 썼던 강의평 내용입니다.",
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 수정할 강의평에 항목별 점수가 없으면 그 점수는 0이다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true)))),
        )
        fakeReviewRepository.getReviewResult = Result.Success(
            review(
                id = 33,
                semester = courseBook2024_1,
                rating = 4.0,
                metrics = reviewMetrics(gradeSatisfaction = null, teachingSkill = null, gains = null, lifeBalance = null),
                content = "옛날에 쓴 강의평이라 항목 점수가 없어요.",
                isMine = true,
            ),
        )

        val viewModel = createViewModel(reviewId = 33)

        assertEquals(
            ReviewWriteUiState(
                isEditing = true,
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true)),
                ),
                selectedLecture = semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                ratings = ReviewWriteRatings(overall = 4f, grade = 0f, teaching = 0f, usefulness = 0f, ease = 0f),
                text = "옛날에 쓴 강의평이라 항목 점수가 없어요.",
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 수정이면 nav arg의 reviewId로 강의평을 조회한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        fakeReviewRepository.getReviewResult = Result.Success(review(id = 33, isMine = true))

        createViewModel(reviewId = 33)

        assertEquals(ReviewId(33), fakeReviewRepository.getReviewCalledWith)
    }

    @Test
    fun `init 시 학기 목록 조회가 실패하면 Error가 된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))

        val viewModel = createViewModel()

        assertEquals(ReviewWriteUiState(contentState = ReviewWriteUiState.ContentState.Error), viewModel.uiState.value)
    }

    @Test
    fun `학기 목록 조회가 실패하면 Error 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewWriteUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `init 시 수정할 강의평 조회가 실패하면 Error가 된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
        fakeReviewRepository.getReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))

        val viewModel = createViewModel(reviewId = 33)

        assertEquals(ReviewWriteUiState(isEditing = true, contentState = ReviewWriteUiState.ContentState.Error), viewModel.uiState.value)
    }

    @Test
    fun `수정할 강의평 조회가 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel(reviewId = 33)

        viewModel.uiEvent.test {
            fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))
            assertEquals(ReviewWriteUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `init 시 작성이면 강의평을 조회하지 않는다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Success(courseSemesterLectures()))

        createViewModel(reviewId = null)

        assertEquals(null, fakeReviewRepository.getReviewCalledWith)
    }

    @Test
    fun `init 시 모든 학기에 강의평을 썼으면 고를 수 있는 학기가 없다`() = runTest {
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
            ReviewWriteUiState(
                isEditing = false,
                contentState = ReviewWriteUiState.ContentState.Loaded(course = reviewCourse(), selectableLectures = emptyList()),
                selectedLecture = null,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 수정이면 nav arg의 학기보다 수정할 강의평의 학기가 선택된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                    ),
                ),
            ),
        )
        fakeReviewRepository.getReviewResult = Result.Success(
            review(
                id = 33,
                semester = courseBook2024_1,
                rating = 4.0,
                metrics = reviewMetrics(gradeSatisfaction = 3.0, teachingSkill = 5.0, gains = 2.0, lifeBalance = 1.0),
                content = "기존에 썼던 강의평 내용입니다.",
                isMine = true,
            ),
        )

        val viewModel = createViewModel(reviewId = 33, year = 2024, semester = 2)

        assertEquals(
            ReviewWriteUiState(
                isEditing = true,
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                    ),
                ),
                selectedLecture = semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                ratings = ReviewWriteRatings(overall = 4f, grade = 3f, teaching = 5f, usefulness = 2f, ease = 1f),
                text = "기존에 썼던 강의평 내용입니다.",
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `init 시 nav arg에 연도만 있고 학기가 없으면 무시하고 최신 학기가 선택된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
                    ),
                ),
            ),
        )

        val viewModel = createViewModel(year = 2024, semester = null)

        assertEquals(
            ReviewWriteUiState(
                isEditing = false,
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
                    ),
                ),
                selectedLecture = semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
            ),
            viewModel.uiState.value,
        )
    }

    // endregion

    // region retry

    @Test
    fun `retry 시 새 응답이 오기 전까지 Loading이 된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.courseSemesterLectures = MutableSharedFlow(replay = 1)

        viewModel.retry()

        assertEquals(before.copy(contentState = ReviewWriteUiState.ContentState.Loading), viewModel.uiState.value)
    }

    @Test
    fun `retry 시 다시 조회해 성공하면 Loaded가 된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.courseSemesterLectures = MutableSharedFlow<Result<CourseSemesterLectures>>(replay = 1).also {
            it.emit(Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))))
        }

        viewModel.retry()

        assertEquals(
            before.copy(
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)),
                ),
                selectedLecture = semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `retry 시 학기 목록을 다시 조회한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel(courseId = 7)

        viewModel.retry()

        assertEquals(listOf(CourseId(7), CourseId(7)), fakeReviewRepository.getCourseSemesterLecturesCalledWith)
    }

    @Test
    fun `retry 시 입력해 둔 점수와 내용은 유지된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러")))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)
        val before = viewModel.uiState.value
        fakeReviewRepository.courseSemesterLectures = MutableSharedFlow<Result<CourseSemesterLectures>>(replay = 1).also {
            it.emit(Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))))
        }

        viewModel.retry()

        assertEquals(
            before.copy(
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)),
                ),
                selectedLecture = semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `retry 시 수정이면 수정할 강의평도 다시 조회해 채운다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true)))),
        )
        fakeReviewRepository.getReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel(reviewId = 33)
        val before = viewModel.uiState.value
        fakeReviewRepository.getReviewResult = Result.Success(
            review(
                id = 33,
                semester = courseBook2024_1,
                rating = 4.0,
                metrics = reviewMetrics(gradeSatisfaction = 3.0, teachingSkill = 5.0, gains = 2.0, lifeBalance = 1.0),
                content = "기존에 썼던 강의평 내용입니다.",
                isMine = true,
            ),
        )

        viewModel.retry()

        assertEquals(
            before.copy(
                contentState = ReviewWriteUiState.ContentState.Loaded(
                    course = reviewCourse(),
                    selectableLectures = listOf(semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true)),
                ),
                selectedLecture = semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true),
                ratings = ReviewWriteRatings(overall = 4f, grade = 3f, teaching = 5f, usefulness = 2f, ease = 1f),
                text = "기존에 썼던 강의평 내용입니다.",
            ),
            viewModel.uiState.value,
        )
    }

    // endregion

    // region selectSemester

    @Test
    fun `selectSemester 시 고를 수 있는 학기면 그 학기가 선택된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(
                courseSemesterLectures(
                    semesterLectures = listOf(
                        semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false),
                        semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false),
                    ),
                ),
            ),
        )
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.selectSemester(courseBook2024_1)

        assertEquals(before.copy(selectedLecture = semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = false)), viewModel.uiState.value)
    }

    @Test
    fun `selectSemester 시 이미 강의평을 쓴 학기면 선택이 바뀌지 않는다`() = runTest {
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
        val before = viewModel.uiState.value

        viewModel.selectSemester(courseBook2025_1)

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `selectSemester 시 학기 목록을 아직 못 받았으면 바뀌지 않는다`() = runTest {
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.selectSemester(courseBook2024_2)

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region setRatings

    @Test
    fun `setRatings 시 점수가 바뀐다`() = runTest {
        val viewModel = createViewModel()
        viewModel.setRatings { it.copy(overall = 4f, grade = 2f) }
        val before = viewModel.uiState.value

        viewModel.setRatings { it.copy(teaching = 5f) }

        assertEquals(before.copy(ratings = ReviewWriteRatings(overall = 4f, grade = 2f, teaching = 5f)), viewModel.uiState.value)
    }

    // endregion

    // region setText

    @Test
    fun `setText 시 내용이 바뀐다`() = runTest {
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.setText(VALID_REVIEW_CONTENT)

        assertEquals(before.copy(text = VALID_REVIEW_CONTENT), viewModel.uiState.value)
    }

    // endregion

    // region submit

    @Test
    fun `submit 시 작성이면 선택한 학기와 점수, 앞뒤 공백을 뗀 내용으로 작성한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText("  $VALID_REVIEW_CONTENT\n")

        viewModel.submit()

        assertEquals(
            ReviewInput(
                semesterLectureId = SemesterLectureId(2),
                rating = 4.0,
                gradeSatisfaction = 3.0,
                teachingSkill = 5.0,
                gains = 2.0,
                lifeBalance = 1.0,
                content = VALID_REVIEW_CONTENT,
            ),
            fakeReviewRepository.createReviewCalledWith,
        )
    }

    @Test
    fun `submit 시 수정이면 수정할 강의평을 고친다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 3, semester = courseBook2024_1, hasMyReview = true)))),
        )
        fakeReviewRepository.getReviewResult = Result.Success(
            review(
                id = 33,
                semester = courseBook2024_1,
                rating = 4.0,
                metrics = reviewMetrics(gradeSatisfaction = 3.0, teachingSkill = 5.0, gains = 2.0, lifeBalance = 1.0),
                content = "기존에 썼던 강의평 내용입니다.",
                isMine = true,
            ),
        )
        fakeReviewRepository.updateReviewResult = Result.Success(Unit)
        val viewModel = createViewModel(reviewId = 33)
        viewModel.setText(VALID_REVIEW_CONTENT)

        viewModel.submit()

        assertEquals(
            ReviewId(33) to ReviewInput(
                semesterLectureId = SemesterLectureId(3),
                rating = 4.0,
                gradeSatisfaction = 3.0,
                teachingSkill = 5.0,
                gains = 2.0,
                lifeBalance = 1.0,
                content = VALID_REVIEW_CONTENT,
            ),
            fakeReviewRepository.updateReviewCalledWith,
        )
    }

    @Test
    fun `submit 시 공백을 뗀 내용이 20자 미만이면 작성하지 않는다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        // 공백까지 세면 20자가 넘지만 뗀 내용은 19자
        viewModel.setText("   " + "가".repeat(19) + "   ")

        viewModel.submit()

        assertEquals(null, fakeReviewRepository.createReviewCalledWith)
    }

    @Test
    fun `submit 시 점수를 하나라도 매기지 않았으면 작성하지 않는다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings.copy(ease = 0f) }
        viewModel.setText(VALID_REVIEW_CONTENT)

        viewModel.submit()

        assertEquals(null, fakeReviewRepository.createReviewCalledWith)
    }

    @Test
    fun `submit 성공 시 Submitted 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)

        viewModel.uiEvent.test {
            viewModel.submit()
            assertEquals(ReviewWriteUiEvent.Submitted, awaitItem())
        }
    }

    @Test
    fun `submit 실패 시 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)

        viewModel.uiEvent.test {
            viewModel.submit()
            assertEquals(ReviewWriteUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `submit 시 공백을 뗀 내용이 정확히 20자면 작성한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(" " + "가".repeat(20) + " ")

        viewModel.submit()

        assertEquals(
            ReviewInput(
                semesterLectureId = SemesterLectureId(2),
                rating = 4.0,
                gradeSatisfaction = 3.0,
                teachingSkill = 5.0,
                gains = 2.0,
                lifeBalance = 1.0,
                content = "가".repeat(20),
            ),
            fakeReviewRepository.createReviewCalledWith,
        )
    }

    @Test
    fun `submit 시 학기 목록을 아직 못 받았으면 작성하지 않는다`() = runTest {
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)

        viewModel.submit()

        assertEquals(null, fakeReviewRepository.createReviewCalledWith)
    }

    @Test
    fun `submit 응답 전에는 isSubmitting이 된다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewGate = CompletableDeferred()
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)
        val before = viewModel.uiState.value

        viewModel.submit()

        assertEquals(before.copy(isSubmitting = true), viewModel.uiState.value)
    }

    @Test
    fun `submit 성공하면 isSubmitting이 풀린다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        val gate = CompletableDeferred<Unit>()
        fakeReviewRepository.createReviewGate = gate
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)
        val before = viewModel.uiState.value
        viewModel.submit()

        gate.complete(Unit)

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `submit 실패하면 isSubmitting이 풀린다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        val gate = CompletableDeferred<Unit>()
        fakeReviewRepository.createReviewGate = gate
        fakeReviewRepository.createReviewResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)
        val before = viewModel.uiState.value
        viewModel.submit()

        gate.complete(Unit)

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `submit 응답 전에 다시 submit해도 한 번만 작성한다`() = runTest {
        fakeReviewRepository.courseSemesterLectures.emit(
            Result.Success(courseSemesterLectures(semesterLectures = listOf(semesterLecture(id = 2, semester = courseBook2024_2, hasMyReview = false)))),
        )
        fakeReviewRepository.createReviewGate = CompletableDeferred()
        fakeReviewRepository.createReviewResult = Result.Success(ReviewId(500))
        val viewModel = createViewModel()
        viewModel.setRatings { completeReviewRatings }
        viewModel.setText(VALID_REVIEW_CONTENT)
        viewModel.submit()

        viewModel.submit()

        assertEquals(1, fakeReviewRepository.createReviewCallCount)
    }

    // endregion
}
