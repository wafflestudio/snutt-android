package com.wafflestudio.snutt2.domain.model

import com.wafflestudio.snutt2.domain.model.review.CourseId

data class LectureReviewInfo(
    /** 강의평 강좌 ID. 강의평과 연결되지 않은 강의면 null. */
    val courseId: CourseId?,
    /** 강의평 강좌가 없거나 강의평이 0개면 null. */
    val rating: Double?,
    val reviewCount: Int,
) {
    val ratingDisplayText get() = if (rating == null) "--" else "%.1f".format(rating)
    val displayText get() = "$ratingDisplayText ($reviewCount)"
}
