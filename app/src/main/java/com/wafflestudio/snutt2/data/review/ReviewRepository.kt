package com.wafflestudio.snutt2.data.review

import androidx.paging.PagingData
import com.wafflestudio.snutt2.data.Result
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 강의평 데이터.
 *
 * 갱신 규칙
 * - `Flow<Result<T>>` 조회는 cold flow 다. 구독을 시작하면 조회하고, 아래 "변경" 때 다시 조회해 내보낸다.
 *   다시 조회하다 실패하면 직전 성공 값을 유지하고 [Result.Fail] 을 내보내지 않는다.
 * - `Flow<PagingData<T>>` 조회도 "변경" 때 무효화되어 처음부터 다시 불러온다.
 * - "변경": 강의평 작성·수정·삭제의 성공, 그리고 어떤 요청이든 [com.wafflestudio.snutt2.domain.DuplicateReview]·
 *   [com.wafflestudio.snutt2.domain.ReviewNotFound] 로 실패한 경우(캐시가 서버와 어긋났다는 뜻이므로).
 * - 앱이 포그라운드로 돌아올 때의 홈 재조회는 ViewModel 이 구독을 다시 시작하는 것으로 한다.
 *
 * 좋아요
 * - 좋아요 상태는 [reviewLikes] 가 진실이다.
 * - [Review] 를 담는 `Flow<Result<T>>` 조회([getFeedPreview], [getTakenCourses], [getMyReviewSections])는
 *   [reviewLikes] 가 바뀌면 재조회 없이 반영해 다시 내보낸다.
 * - `PagingData` 는 [reviewLikes] 를 직접 반영할 수 없으므로(같은 PagingData 를 두 번 수집할 수 없다),
 *   ViewModel 에서 `cachedIn` 한 뒤 [reviewLikes] 와 combine 해 `withLike` 로 덮어쓴다.
 * - 강의평 수정·삭제가 성공하면 그 강의평을 [reviewLikes] 에서 지운다. 서버는 내용이 바뀐 강의평의 좋아요를 초기화한다.
 * - 로그아웃하면 [reviewLikes] 를 비운다.
 *
 * 실패는 [Result.Fail] 로 돌려준다. 이메일 미인증이면 [getTakenCourses]·[getFilterGroups] 를 뺀 모든 요청이
 * [com.wafflestudio.snutt2.domain.EmailNotVerified] 로 실패하며, 화면은 이메일 인증 화면으로 이동시킨다.
 */
interface ReviewRepository {

    // 홈

    /** [feed] 의 최신 강의평 3개. 한 번 받은 피드는 "변경" 전까지 다시 조회하지 않고 받아 둔 것을 내보낸다. */
    fun getFeedPreview(feed: ReviewFeed): Flow<Result<List<ReviewWithCourse>>>

    /** 최근 학기(가장 최근 학기 제외)에 수강한 강의. 같은 강좌를 두 학기에 들었으면 항목도 두 개다. */
    fun getTakenCourses(): Flow<Result<List<TakenCourse>>>

    // 검색

    /** 검색 필터 그룹. 세션 동안 캐시한다. 고를 필터가 없는 그룹은 뺀다. */
    suspend fun getFilterGroups(): Result<List<ReviewFilterGroup>>

    /**
     * 선택한 검색 필터. 앱을 다시 켜도 유지되고, 로그아웃하면 지워진다.
     * [getFilterGroups] 가 성공하면 필터 그룹에 없는 필터는 지운다(더는 고를 수 없는 필터로 검색 결과가 비지 않도록).
     */
    val selectedFilters: StateFlow<Set<ReviewFilter>>

    fun setSelectedFilters(filters: Set<ReviewFilter>)

    fun getCourseSearchResultStream(query: String, filters: Set<ReviewFilter>): Flow<PagingData<RatedCourse>>

    // 목록

    /** [feed] 의 전체 강의평. */
    fun getFeedReviewStream(feed: ReviewFeed): Flow<PagingData<ReviewWithCourse>>

    /** 강좌의 강의평. 내 강의평은 첫 페이지 맨 위에 온다. */
    fun getCourseReviewStream(courseId: CourseId, orderBy: ReviewOrderBy): Flow<PagingData<Review>>

    /** 나의 강의평을 학기별로 묶은 것. 최신 학기부터. 서버는 커서 페이징이지만 모든 페이지를 불러와 묶는다. */
    fun getMyReviewSections(): Flow<Result<List<ReviewSemesterSection>>>

    // 강좌

    fun getCourseSummary(courseId: CourseId): Flow<Result<CourseSummary>>

    /** 강좌의 학기별 강의와 학기별 내 강의평 존재 여부. 작성 버튼 노출과 작성 화면의 학기 선택에 쓴다. */
    fun getCourseSemesterLectures(courseId: CourseId): Flow<Result<CourseSemesterLectures>>

    // 강의평

    /** 수정 화면의 초기값. */
    suspend fun getReview(reviewId: ReviewId): Result<Review>

    /** 작성한 강의평의 ID 를 돌려준다. 상세에서 방금 쓴 강의평을 강조할 때 쓴다. */
    suspend fun createReview(input: ReviewInput): Result<ReviewId>

    suspend fun updateReview(reviewId: ReviewId, input: ReviewInput): Result<Unit>

    suspend fun deleteReview(reviewId: ReviewId): Result<Unit>

    // 좋아요·신고

    /** 이번 세션에서 좋아요를 누르거나 취소한 강의평의 최신 상태. 목록 값보다 우선한다. */
    val reviewLikes: StateFlow<Map<ReviewId, ReviewLike>>

    /** 서버가 이미 좋아요 상태라고 하면(다른 기기 등) 서버 값으로 [reviewLikes] 를 맞추고 성공으로 돌려준다. [unlikeReview] 도 같다. */
    suspend fun likeReview(reviewId: ReviewId): Result<Unit>

    suspend fun unlikeReview(reviewId: ReviewId): Result<Unit>

    /** [content] 는 신고 사유. 비어 있으면 안 된다. */
    suspend fun reportReview(reviewId: ReviewId, content: String): Result<Unit>
}
