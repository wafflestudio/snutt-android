package com.wafflestudio.snutt2.data.review

import androidx.paging.PagingData
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.LectureReview
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.domain.model.review.ReviewedCourse
import kotlinx.coroutines.flow.Flow

interface ReviewRepository {
    suspend fun getHomeReviewPreviews(): Result<Map<ReviewOrderBy, List<LectureReview>>>

    fun getCourseSearchResultStream(query: String, tagIds: List<Long>): Flow<PagingData<ReviewedCourse>>

    fun getReviewsByTagStream(tagId: Long): Flow<PagingData<LectureReview>>

    // 서버는 이 목록에서 본인 강의평을 제외한다. 본인 강의평은 별도 조회한다.
    fun getCourseReviewsStream(
        course: ReviewedCourse,
        orderBy: ReviewOrderBy,
        courseBook: CourseBook? = null,
    ): Flow<PagingData<LectureReview>>

    fun getMyReviewsStream(): Flow<PagingData<LectureReview>>
}
