package com.wafflestudio.snutt2.data.review

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.domain.AuthError
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.LectureReview
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.domain.model.review.ReviewedCourse
import com.wafflestudio.snutt2.network.api.SNUTTRestApi
import com.wafflestudio.snutt2.network.error.toDomainError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReviewRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
) : ReviewRepository {
    private val previewCache = mutableMapOf<ReviewOrderBy, List<LectureReview>>()
    private val previewMutex = Mutex()

    override suspend fun getHomeReviewPreviews(): Result<Map<ReviewOrderBy, List<LectureReview>>> = previewMutex.withLock {
        val (recommended, latest) = coroutineScope {
            val recommended = async {
                previewCache[ReviewOrderBy.RECOMMENDED]?.let { Result.Success(it) }
                    ?: fetchHomeReviewPreview(ReviewOrderBy.RECOMMENDED)
            }
            val latest = async {
                previewCache[ReviewOrderBy.LATEST]?.let { Result.Success(it) }
                    ?: fetchHomeReviewPreview(ReviewOrderBy.LATEST)
            }
            recommended.await() to latest.await()
        }
        if (recommended is Result.Success) {
            previewCache[ReviewOrderBy.RECOMMENDED] = recommended.data
        }
        if (latest is Result.Success) {
            previewCache[ReviewOrderBy.LATEST] = latest.data
        }

        when {
            recommended is Result.Fail && recommended.error is AuthError -> recommended
            latest is Result.Fail && latest.error is AuthError -> latest
            recommended is Result.Fail -> recommended
            latest is Result.Fail -> latest
            else -> Result.Success(previewCache.toMap())
        }
    }

    private suspend fun fetchHomeReviewPreview(orderBy: ReviewOrderBy): Result<List<LectureReview>> = try {
        // ev/v1 메인 태그 ID는 최신 1, 추천 2다.
        val tagId = when (orderBy) {
            ReviewOrderBy.LATEST -> 1L
            ReviewOrderBy.RECOMMENDED -> 2L
        }
        Result.Success(api._getReviewsByTag(tagId).content.mapNotNull { it.toDomain() }.take(3))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override fun getCourseSearchResultStream(query: String, tagIds: List<Long>): Flow<PagingData<ReviewedCourse>> {
        val tags = tagIds.toList()
        return pagingStream<Int, ReviewedCourse> { page ->
            val response = api._searchCoursesForReview(query = query, page = page ?: 0, tags = tags)
            ReviewPage(
                content = response.content.mapNotNull { it.toDomain() },
                nextKey = if (response.last) null else response.page + 1,
            )
        }
    }

    override fun getReviewsByTagStream(tagId: Long): Flow<PagingData<LectureReview>> = pagingStream<String, LectureReview> { cursor ->
        val response = api._getReviewsByTag(tagId, cursor)
        ReviewPage(
            content = response.content.mapNotNull { it.toDomain() },
            nextKey = nextCursor(response.last, response.cursor),
        )
    }

    override fun getCourseReviewsStream(
        course: ReviewedCourse,
        orderBy: ReviewOrderBy,
        courseBook: CourseBook?,
    ): Flow<PagingData<LectureReview>> = pagingStream<String, LectureReview> { cursor ->
        val response = api._getCourseReviews(
            courseId = course.courseId,
            cursor = cursor,
            orderBy = when (orderBy) {
                ReviewOrderBy.LATEST -> "latest"
                ReviewOrderBy.RECOMMENDED -> "recommended"
            },
            year = courseBook?.year?.toInt(),
            semester = courseBook?.semester?.toInt(),
        )
        ReviewPage(
            content = response.content.mapNotNull { it.toDomain(course) },
            nextKey = nextCursor(response.last, response.cursor),
        )
    }

    override fun getMyReviewsStream(): Flow<PagingData<LectureReview>> = pagingStream<String, LectureReview> { cursor ->
        val response = api._getMyReviews(cursor)
        ReviewPage(
            content = response.content.mapNotNull { it.toDomain() },
            nextKey = nextCursor(response.last, response.cursor),
        )
    }

    private fun nextCursor(last: Boolean, cursor: String?): String? = if (last) {
        null
    } else {
        checkNotNull(cursor?.takeIf { it.isNotBlank() }) { "Review response is missing its next cursor" }
    }

    private fun <Key : Any, Value : Any> pagingStream(
        loadPage: suspend (Key?) -> ReviewPage<Key, Value>,
    ): Flow<PagingData<Value>> = Pager(
        // 강의평 API는 요청 크기 인자 없이 페이지당 최대 20개를 반환한다.
        config = PagingConfig(pageSize = 20, initialLoadSize = 20, enablePlaceholders = false),
        pagingSourceFactory = { ReviewPagingSource(loadPage) },
    ).flow
}
