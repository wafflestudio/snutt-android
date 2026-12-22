package com.wafflestudio.snutt2.fake

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.testing.asPagingSourceFactory
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.CourseSemesterLectures
import com.wafflestudio.snutt2.domain.model.review.CourseSummary
import com.wafflestudio.snutt2.domain.model.review.RatedCourse
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewFeed
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterGroup
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewInput
import com.wafflestudio.snutt2.domain.model.review.ReviewLike
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.domain.model.review.ReviewSemesterSection
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.TakenCourse
import com.wafflestudio.snutt2.fixture.TestFixtures
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * `Flow<Result<T>>` 조회는 `MutableSharedFlow(replay = 1)` 로 둔다.
 * 생성 전에 emit 해 두면 초기값이 되고, 생성 뒤에 emit 하면 재조회 결과가 된다.
 * 재구독(retry)을 검증할 때는 필드를 새 flow 로 바꾼다.
 */
class FakeReviewRepository : ReviewRepository {

    // --- StateFlow ---
    override val selectedFilters = MutableStateFlow<Set<ReviewFilter>>(emptySet())
    override val reviewLikes = MutableStateFlow<Map<ReviewId, ReviewLike>>(emptyMap())

    // --- Flow<Result<T>> ---
    var feedPreview: Map<ReviewFeed, MutableSharedFlow<Result<List<ReviewWithCourse>>>> =
        ReviewFeed.entries.associateWith { MutableSharedFlow(replay = 1) }
    var getFeedPreviewCalledWith: List<ReviewFeed> = emptyList()
        private set

    var takenCourses = MutableSharedFlow<Result<List<TakenCourse>>>(replay = 1)
    var getTakenCoursesCallCount = 0
        private set

    var myReviewSections = MutableSharedFlow<Result<List<ReviewSemesterSection>>>(replay = 1)
    var getMyReviewSectionsCallCount = 0
        private set

    var courseSummary = MutableSharedFlow<Result<CourseSummary>>(replay = 1)
    var getCourseSummaryCalledWith: List<CourseId> = emptyList()
        private set

    var courseSemesterLectures = MutableSharedFlow<Result<CourseSemesterLectures>>(replay = 1)
    var getCourseSemesterLecturesCalledWith: List<CourseId> = emptyList()
        private set

    // --- Flow<PagingData<T>> ---
    var courseSearchResults: List<RatedCourse> = emptyList()
    var getCourseSearchResultStreamCalledWith: List<Pair<String, Set<ReviewFilter>>> = emptyList()
        private set

    var feedReviews: List<ReviewWithCourse> = emptyList()
    var getFeedReviewStreamCalledWith: List<ReviewFeed> = emptyList()
        private set

    var courseReviews: List<Review> = emptyList()
    var getCourseReviewStreamCalledWith: List<Pair<CourseId, ReviewOrderBy>> = emptyList()
        private set

    // --- suspend ---
    var getFilterGroupsResult: Result<List<ReviewFilterGroup>> = Result.Success(emptyList())
    var getFilterGroupsCallCount = 0
        private set

    var setSelectedFiltersCalledWith: Set<ReviewFilter>? = null
        private set

    var getReviewResult: Result<Review> = Result.Success(TestFixtures.review())
    var getReviewCalledWith: ReviewId? = null
        private set

    var createReviewResult: Result<ReviewId> = Result.Success(ReviewId(0))

    /** 세팅하면 complete 될 때까지 [createReview] 가 응답하지 않는다. 제출 중 상태를 검증할 때 쓴다. */
    var createReviewGate: CompletableDeferred<Unit>? = null
    var createReviewCallCount = 0
        private set
    var createReviewCalledWith: ReviewInput? = null
        private set

    var updateReviewResult: Result<Unit> = Result.Success(Unit)

    /** 세팅하면 complete 될 때까지 [updateReview] 가 응답하지 않는다. */
    var updateReviewGate: CompletableDeferred<Unit>? = null
    var updateReviewCalledWith: Pair<ReviewId, ReviewInput>? = null
        private set

    var deleteReviewResult: Result<Unit> = Result.Success(Unit)
    var deleteReviewCalledWith: ReviewId? = null
        private set

    var likeReviewResult: Result<Unit> = Result.Success(Unit)
    var likeReviewCalledWith: ReviewId? = null
        private set

    var unlikeReviewResult: Result<Unit> = Result.Success(Unit)
    var unlikeReviewCalledWith: ReviewId? = null
        private set

    var reportReviewResult: Result<Unit> = Result.Success(Unit)
    var reportReviewCalledWith: Pair<ReviewId, String>? = null
        private set

    // --- 인터페이스 구현 ---
    override fun getFeedPreview(feed: ReviewFeed): Flow<Result<List<ReviewWithCourse>>> {
        getFeedPreviewCalledWith = getFeedPreviewCalledWith + feed
        return feedPreview.getValue(feed)
    }

    override fun getTakenCourses(): Flow<Result<List<TakenCourse>>> {
        getTakenCoursesCallCount++
        return takenCourses
    }

    override suspend fun getFilterGroups(): Result<List<ReviewFilterGroup>> {
        getFilterGroupsCallCount++
        return getFilterGroupsResult
    }

    override fun setSelectedFilters(filters: Set<ReviewFilter>) {
        setSelectedFiltersCalledWith = filters
    }

    override fun getCourseSearchResultStream(query: String, filters: Set<ReviewFilter>): Flow<PagingData<RatedCourse>> {
        getCourseSearchResultStreamCalledWith = getCourseSearchResultStreamCalledWith + (query to filters)
        return pagerOf(courseSearchResults)
    }

    override fun getFeedReviewStream(feed: ReviewFeed): Flow<PagingData<ReviewWithCourse>> {
        getFeedReviewStreamCalledWith = getFeedReviewStreamCalledWith + feed
        return pagerOf(feedReviews)
    }

    override fun getCourseReviewStream(courseId: CourseId, orderBy: ReviewOrderBy): Flow<PagingData<Review>> {
        getCourseReviewStreamCalledWith = getCourseReviewStreamCalledWith + (courseId to orderBy)
        return pagerOf(courseReviews)
    }

    override fun getMyReviewSections(): Flow<Result<List<ReviewSemesterSection>>> {
        getMyReviewSectionsCallCount++
        return myReviewSections
    }

    override fun getCourseSummary(courseId: CourseId): Flow<Result<CourseSummary>> {
        getCourseSummaryCalledWith = getCourseSummaryCalledWith + courseId
        return courseSummary
    }

    override fun getCourseSemesterLectures(courseId: CourseId): Flow<Result<CourseSemesterLectures>> {
        getCourseSemesterLecturesCalledWith = getCourseSemesterLecturesCalledWith + courseId
        return courseSemesterLectures
    }

    override suspend fun getReview(reviewId: ReviewId): Result<Review> {
        getReviewCalledWith = reviewId
        return getReviewResult
    }

    override suspend fun createReview(input: ReviewInput): Result<ReviewId> {
        createReviewCalledWith = input
        createReviewCallCount++
        createReviewGate?.await()
        return createReviewResult
    }

    override suspend fun updateReview(reviewId: ReviewId, input: ReviewInput): Result<Unit> {
        updateReviewCalledWith = reviewId to input
        updateReviewGate?.await()
        return updateReviewResult
    }

    override suspend fun deleteReview(reviewId: ReviewId): Result<Unit> {
        deleteReviewCalledWith = reviewId
        return deleteReviewResult
    }

    override suspend fun likeReview(reviewId: ReviewId): Result<Unit> {
        likeReviewCalledWith = reviewId
        return likeReviewResult
    }

    override suspend fun unlikeReview(reviewId: ReviewId): Result<Unit> {
        unlikeReviewCalledWith = reviewId
        return unlikeReviewResult
    }

    override suspend fun reportReview(reviewId: ReviewId, content: String): Result<Unit> {
        reportReviewCalledWith = reviewId to content
        return reportReviewResult
    }

    private fun <T : Any> pagerOf(items: List<T>): Flow<PagingData<T>> = Pager(PagingConfig(pageSize = 20), pagingSourceFactory = items.asPagingSourceFactory()).flow
}
