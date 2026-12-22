package com.wafflestudio.snutt2.data.review

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.mapper.courseSummaryOf
import com.wafflestudio.snutt2.data.mapper.decodeReviewFilter
import com.wafflestudio.snutt2.data.mapper.encode
import com.wafflestudio.snutt2.data.mapper.toCourseSemesterLectures
import com.wafflestudio.snutt2.data.mapper.toDomain
import com.wafflestudio.snutt2.data.mapper.toFilterGroups
import com.wafflestudio.snutt2.data.mapper.toRatedCourse
import com.wafflestudio.snutt2.data.mapper.toReview
import com.wafflestudio.snutt2.data.mapper.toReviewLike
import com.wafflestudio.snutt2.data.mapper.toReviewWithCourse
import com.wafflestudio.snutt2.data.mapper.toUpdateRequest
import com.wafflestudio.snutt2.data.mapper.toWriteRequest
import com.wafflestudio.snutt2.data.onSuccess
import com.wafflestudio.snutt2.domain.DuplicateReview
import com.wafflestudio.snutt2.domain.ReviewNotFound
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
import com.wafflestudio.snutt2.domain.model.review.withLike
import com.wafflestudio.snutt2.network.api.v2openapi.SNUTTV2Api
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationReportRequestBody
import com.wafflestudio.snutt2.network.error.ProblemHttpException
import com.wafflestudio.snutt2.network.error.ProblemType
import com.wafflestudio.snutt2.network.error.toDomainError
import com.wafflestudio.snutt2.network.error.typeName
import com.wafflestudio.snutt2.storage.SNUTTStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** snutt-v2 의 v2 API 로 구현한다. 서버 이름과 도메인 이름의 대응은 data.mapper.ReviewMappers 참고. */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ReviewRepositoryImpl @Inject constructor(
    private val api: SNUTTV2Api,
    private val storage: SNUTTStorage,
    externalScope: CoroutineScope,
) : ReviewRepository {

    /** "변경" 이 일어날 때마다 올린다. 구독 중인 Flow 는 재조회하고 PagingData 는 새 Pager 로 갈아끼운다. */
    private val version = MutableStateFlow(0)

    private val _reviewLikes = MutableStateFlow<Map<ReviewId, ReviewLike>>(emptyMap())
    override val reviewLikes: StateFlow<Map<ReviewId, ReviewLike>> = _reviewLikes.asStateFlow()

    /** 좋아요/취소 응답이 뒤섞여 오버레이가 요청 순서와 달라지지 않도록 한 번에 하나씩 보낸다. */
    private val likeMutex = Mutex()

    private val cacheMutex = Mutex()
    private var filterGroupsCache: List<ReviewFilterGroup>? = null

    /** 피드별 미리보기. 홈에서 피드를 오갈 때마다 다시 받지 않도록 "변경" 전까지 다시 쓴다. */
    private val feedPreviewCache = VersionedCache<ReviewFeed, List<ReviewWithCourse>>()

    override val selectedFilters: StateFlow<Set<ReviewFilter>> = storage.reviewSelectedFilters.asStateFlow()
        .map { it.toFilters() }
        .stateIn(externalScope, SharingStarted.Eagerly, storage.reviewSelectedFilters.get().toFilters())

    init {
        // 로그인 사용자가 바뀌면 세션 상태를 버린다. 선택 필터는 LOGIN 도메인 pref 라 clearLoginScope 가 지운다.
        externalScope.launch {
            storage.accessToken.asStateFlow().drop(1).collect {
                _reviewLikes.value = emptyMap()
                cacheMutex.withLock { filterGroupsCache = null }
                invalidate()
            }
        }
    }

    // 홈

    override fun getFeedPreview(feed: ReviewFeed): Flow<Result<List<ReviewWithCourse>>> = refetching { version ->
        feedPreviewCache.getOrFetch(feed, version) {
            api.get_v2_evaluations_tags__tag(tag = feed.toTag())
                .content
                .take(FEED_PREVIEW_SIZE)
                .map { it.toReviewWithCourse() }
        }
    }.withLikes { reviews, likes -> reviews.map { it.copy(review = it.review.withLike(likes)) } }

    override fun getTakenCourses(): Flow<Result<List<TakenCourse>>> = refetching {
        api.get_v2_users_me_lectures_latest().map { it.toDomain() }
    }.withLikes { courses, likes ->
        courses.map { course -> course.copy(recentReviews = course.recentReviews.map { it.withLike(likes) }) }
    }

    // 검색

    override suspend fun getFilterGroups(): Result<List<ReviewFilterGroup>> = cacheMutex.withLock {
        filterGroupsCache?.let { return@withLock Result.Success(it) }
        call { api.get_v2_tags_courses().toFilterGroups() }
            .onSuccess { groups ->
                filterGroupsCache = groups
                val known = groups.flatMap { it.filters }.toSet()
                storage.reviewSelectedFilters.update { selected -> selected.filter { it.decodeReviewFilter() in known } }
            }
    }

    override fun setSelectedFilters(filters: Set<ReviewFilter>) {
        storage.reviewSelectedFilters.update(filters.map { it.encode() })
    }

    override fun getCourseSearchResultStream(query: String, filters: Set<ReviewFilter>): Flow<PagingData<RatedCourse>> = pagingStream {
        // 서버가 학기를 하나만 받는다. 필터 선택에서 하나로 제한하지만, 여럿이 와도 요청이 깨지지 않게 하나만 쓴다.
        val semester = filters.filterIsInstance<ReviewFilter.Semester>().firstOrNull()?.semester
        CursorPagingSource(keyOf = { it.course.id }) { cursor ->
            val page = api.get_v2_courses(
                query = query.takeIf { it.isNotBlank() },
                classification = filters.valuesOf<ReviewFilter.Classification, String> { it.name },
                department = filters.valuesOf<ReviewFilter.Department, String> { it.name },
                academicYear = filters.valuesOf<ReviewFilter.AcademicYear, String> { it.name },
                credit = filters.valuesOf<ReviewFilter.Credit, Int> { it.credit },
                category = filters.valuesOf<ReviewFilter.Category, String> { it.name },
                categoryPre2025 = filters.valuesOf<ReviewFilter.CategoryPre2025, String> { it.name },
                year = semester?.year?.toInt(),
                semester = semester?.semester?.toInt(),
                cursor = cursor,
            )
            CursorPage(page.content.map { it.toRatedCourse() }, page.cursor.takeUnless { page.last })
        }
    }

    // 목록

    override fun getFeedReviewStream(feed: ReviewFeed): Flow<PagingData<ReviewWithCourse>> = pagingStream {
        CursorPagingSource(keyOf = { it.review.id }) { cursor ->
            val page = api.get_v2_evaluations_tags__tag(tag = feed.toTag(), cursor = cursor)
            CursorPage(page.content.map { it.toReviewWithCourse() }, page.cursor.takeUnless { page.last })
        }
    }

    /** 서버가 내 강의평을 첫 페이지 맨 위에 넣어 준다. */
    override fun getCourseReviewStream(courseId: CourseId, orderBy: ReviewOrderBy): Flow<PagingData<Review>> = pagingStream {
        CursorPagingSource(keyOf = { it.id }) { cursor ->
            val page = api.get_v2_courses__courseId_evaluations(
                courseId = courseId.value,
                cursor = cursor,
                sort = when (orderBy) {
                    ReviewOrderBy.RECOMMENDED -> SNUTTV2Api.Sort.RECOMMENDED
                    ReviewOrderBy.LATEST -> SNUTTV2Api.Sort.LATEST
                },
            )
            CursorPage(page.content.map { it.toReview() }, page.cursor.takeUnless { page.last })
        }
    }

    override fun getMyReviewSections(): Flow<Result<List<ReviewSemesterSection>>> = refetching {
        val reviews = mutableListOf<ReviewWithCourse>()
        var cursor: String? = null
        do {
            val page = api.get_v2_evaluations_me(cursor = cursor)
            reviews += page.content.map { it.toReviewWithCourse() }
            cursor = page.cursor.takeUnless { page.last }
        } while (cursor != null)
        reviews.groupBy { it.review.semester }
            .toSortedMap() // CourseBook 의 자연 순서가 최신 학기 우선이다.
            .map { (semester, items) -> ReviewSemesterSection(semester, items) }
    }.withLikes { sections, likes ->
        sections.map { section -> section.copy(reviews = section.reviews.map { it.copy(review = it.review.withLike(likes)) }) }
    }

    // 강좌

    override fun getCourseSummary(courseId: CourseId): Flow<Result<CourseSummary>> = refetching {
        coroutineScope {
            val detail = async { api.get_v2_courses__courseId(courseId = courseId.value) }
            val evaluation = async { api.get_v2_courses__courseId_evaluation___summary(courseId = courseId.value) }
            courseSummaryOf(detail.await(), evaluation.await())
        }
    }

    override fun getCourseSemesterLectures(courseId: CourseId): Flow<Result<CourseSemesterLectures>> = refetching {
        api.get_v2_courses__courseId(courseId = courseId.value).toCourseSemesterLectures()
    }

    // 강의평

    override suspend fun getReview(reviewId: ReviewId): Result<Review> = call {
        api.get_v2_evaluations__evaluationId(evaluationId = reviewId.value).toReview()
    }

    override suspend fun createReview(input: ReviewInput): Result<ReviewId> = call {
        val response = api.post_v2_lectures__lectureId_evaluations(
            lectureId = input.semesterLectureId.value,
            body = input.toWriteRequest(),
        )
        ReviewId(response.id)
    }.onSuccess { invalidate() }

    override suspend fun updateReview(reviewId: ReviewId, input: ReviewInput): Result<Unit> = call {
        api.patch_v2_evaluations__evaluationId(evaluationId = reviewId.value, body = input.toUpdateRequest())
        Unit
    }.onSuccess {
        // 내용을 고치면 서버가 좋아요를 초기화하므로 오버레이도 버린다.
        _reviewLikes.update { it - reviewId }
        invalidate()
    }

    override suspend fun deleteReview(reviewId: ReviewId): Result<Unit> = call {
        api.delete_v2_evaluations__evaluationId(evaluationId = reviewId.value)
    }.onSuccess {
        _reviewLikes.update { it - reviewId }
        invalidate()
    }

    // 좋아요·신고

    override suspend fun likeReview(reviewId: ReviewId): Result<Unit> = setLiked(reviewId, liked = true)

    override suspend fun unlikeReview(reviewId: ReviewId): Result<Unit> = setLiked(reviewId, liked = false)

    private suspend fun setLiked(reviewId: ReviewId, liked: Boolean): Result<Unit> = likeMutex.withLock {
        call {
            val review = try {
                if (liked) {
                    api.post_v2_evaluations__evaluationId_like(evaluationId = reviewId.value)
                } else {
                    api.delete_v2_evaluations__evaluationId_like(evaluationId = reviewId.value)
                }
            } catch (e: ProblemHttpException) {
                // 이미 그 상태라면(다른 기기에서 눌렀거나 화면이 낡았거나) 서버 상태로 맞추고 성공으로 본다.
                val already = if (liked) ProblemType.DUPLICATE_EVALUATION_LIKE else ProblemType.EVALUATION_NOT_LIKED
                if (e.problem.typeName != already) throw e
                api.get_v2_evaluations__evaluationId(evaluationId = reviewId.value)
            }
            _reviewLikes.update { it + (reviewId to review.toReviewLike()) }
        }
    }

    override suspend fun reportReview(reviewId: ReviewId, content: String): Result<Unit> = call {
        api.post_v2_evaluations__evaluationId_report(
            evaluationId = reviewId.value,
            body = EvaluationReportRequestBody(content = content),
        )
    }

    // 내부

    private fun invalidate() {
        version.update { it + 1 }
    }

    /**
     * 구독 시 조회하고, "변경" 마다 재조회한다. 한 번 성공한 뒤의 재조회 실패는 내보내지 않아 마지막 성공을 유지한다.
     */
    private fun <T> refetching(fetch: suspend (version: Int) -> T): Flow<Result<T>> = flow {
        var loaded = false
        version.transformLatest { version ->
            val result = runFetch { fetch(version) }
            if (result is Result.Success) loaded = true
            if (result is Result.Success || !loaded) emit(result)
        }.collect { emit(it) }
    }

    private fun <T> Flow<Result<T>>.withLikes(overlay: (T, Map<ReviewId, ReviewLike>) -> T): Flow<Result<T>> = combine(reviewLikes) { result, likes ->
        when (result) {
            is Result.Success -> Result.Success(overlay(result.data, likes))
            is Result.Fail -> result
        }
    }

    private fun <K : Any, T : Any> pagingStream(source: () -> PagingSource<K, T>): Flow<PagingData<T>> = version.flatMapLatest {
        Pager(
            config = PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false),
            pagingSourceFactory = source,
        ).flow
    }

    private suspend fun <T> runFetch(fetch: suspend () -> T): Result<T> = try {
        Result.Success(fetch())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    /** 일회성 요청. 강의평이 이미 있거나 없어서 실패했다면 화면이 낡은 것이므로 "변경" 으로 본다. */
    private suspend fun <T> call(block: suspend () -> T): Result<T> = runFetch(block).also { result ->
        if (result is Result.Fail && (result.error is DuplicateReview || result.error is ReviewNotFound)) invalidate()
    }

    companion object {
        private const val FEED_PREVIEW_SIZE = 3
        private const val PAGE_SIZE = 20
    }
}

/** 피드는 서버의 강의평 태그와 이름이 같다. */
private fun ReviewFeed.toTag(): SNUTTV2Api.Tag = when (this) {
    ReviewFeed.RECENT -> SNUTTV2Api.Tag.RECENT
    ReviewFeed.RECOMMENDED -> SNUTTV2Api.Tag.RECOMMENDED
}

private fun List<String>.toFilters(): Set<ReviewFilter> = mapNotNull { it.decodeReviewFilter() }.toSet()

/** [F] 종류 필터의 값들. 하나도 없으면 null(요청에서 뺀다). */
private inline fun <reified F : ReviewFilter, V> Set<ReviewFilter>.valuesOf(value: (F) -> V): List<V>? = filterIsInstance<F>().map(value).takeIf { it.isNotEmpty() }
