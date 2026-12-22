package com.wafflestudio.snutt2.domain.model.review

import com.wafflestudio.snutt2.domain.model.CourseBook

/**
 * 강의평. 강좌 정보는 갖지 않으며, 강좌는 맥락(상세의 강좌, [TakenCourse.course], [ReviewWithCourse.course])에서 온다.
 */
data class Review(
    val id: ReviewId,
    val semester: CourseBook,
    val rating: Double,
    val metrics: ReviewMetrics,
    val content: String,
    val likeCount: Long,
    val isLiked: Boolean,
    val isMine: Boolean,
)

/** 강좌 정보가 함께 필요한 곳(홈 미리보기, 전체보기, 나의 강의평)에서 쓰는 강의평. */
data class ReviewWithCourse(
    val review: Review,
    val course: ReviewCourse,
)

/** 나의 강의평의 학기 섹션. */
data class ReviewSemesterSection(
    val semester: CourseBook,
    val reviews: List<ReviewWithCourse>,
)

/** 항목별 점수. 옛 강의평에는 없을 수 있다. */
data class ReviewMetrics(
    val gradeSatisfaction: Double?,
    val teachingSkill: Double?,
    val gains: Double?,
    val lifeBalance: Double?,
)

/** 좋아요/좋아요 취소 후의 상태. */
data class ReviewLike(
    val likeCount: Long,
    val isLiked: Boolean,
)

/** [likes] 에 이 강의평의 최신 좋아요 상태가 있으면 덮어쓴다. */
fun Review.withLike(likes: Map<ReviewId, ReviewLike>): Review = likes[id]?.let { copy(likeCount = it.likeCount, isLiked = it.isLiked) } ?: this

/** 강의평 작성·수정 입력. 다섯 점수는 모두 필수다. */
data class ReviewInput(
    val semesterLectureId: SemesterLectureId,
    val rating: Double,
    val gradeSatisfaction: Double,
    val teachingSkill: Double,
    val gains: Double,
    val lifeBalance: Double,
    val content: String,
)
