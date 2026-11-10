package com.wafflestudio.snutt2.data.review

import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.LectureReview
import com.wafflestudio.snutt2.domain.model.review.ReviewMetrics
import com.wafflestudio.snutt2.domain.model.review.ReviewedCourse
import com.wafflestudio.snutt2.network.dto.review.CourseSearchItemDto
import com.wafflestudio.snutt2.network.dto.review.ReviewWithCourseBriefDto
import com.wafflestudio.snutt2.network.dto.review.ReviewWithCourseIdDto

internal fun CourseSearchItemDto.toDomain(): ReviewedCourse? = id?.let {
    ReviewedCourse(
        courseId = it,
        title = title,
        instructor = instructor,
        department = department,
        category = category,
        credit = credit,
        averageRating = reviewSummary.avgRating,
        reviewCount = reviewSummary.reviewCount,
        averageMetrics = null,
    )
}

internal fun ReviewWithCourseBriefDto.toDomain(): LectureReview? {
    val reviewId = id ?: return null
    val course = course ?: return null
    val courseId = course.id ?: return null
    return LectureReview(
        id = reviewId,
        courseId = courseId,
        courseTitle = course.title,
        instructor = course.instructor,
        courseBook = CourseBook(semester.toLong(), year.toLong()),
        rating = rating,
        metrics = ReviewMetrics(gradeSatisfaction, teachingSkill, gains, lifeBalance),
        content = content,
        likeCount = likeCount,
        isLiked = isLiked,
        isModifiable = isModifiable,
        isReportable = isReportable,
    )
}

internal fun ReviewWithCourseIdDto.toDomain(course: ReviewedCourse): LectureReview? = id?.let {
    LectureReview(
        id = it,
        courseId = courseId,
        courseTitle = course.title,
        instructor = course.instructor,
        courseBook = CourseBook(semester.toLong(), year.toLong()),
        rating = rating,
        metrics = ReviewMetrics(gradeSatisfaction, teachingSkill, gains, lifeBalance),
        content = content,
        likeCount = likeCount,
        isLiked = isLiked,
        isModifiable = isModifiable,
        isReportable = isReportable,
    )
}
