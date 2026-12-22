package com.wafflestudio.snutt2.domain.model.review

/** 강좌 최소 정보. */
data class ReviewCourse(
    val id: CourseId,
    val title: String,
    val instructor: String,
)

/** 평균 평점과 강의평 수. 강의평이 0개면 [averageRating] 은 null 이다. */
data class CourseRating(
    val averageRating: Double?,
    val reviewCount: Long,
)

/** 강의평 검색 결과 한 줄. */
data class RatedCourse(
    val course: ReviewCourse,
    val rating: CourseRating,
)

/** 강의평 상세 헤더에 쓰는 강좌 요약. */
data class CourseSummary(
    val course: ReviewCourse,
    val department: String?,
    val credit: Int?,
    val category: String?,
    val rating: CourseRating,
    val averageMetrics: ReviewMetrics,
)
