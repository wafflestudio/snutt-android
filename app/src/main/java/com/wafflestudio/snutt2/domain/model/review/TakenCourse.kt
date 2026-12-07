package com.wafflestudio.snutt2.domain.model.review

import com.wafflestudio.snutt2.domain.model.CourseBook

/** 강의평 홈의 최근 수강 강의 한 항목. 같은 강좌를 두 학기에 들었으면 항목도 두 개다. */
data class TakenCourse(
    val course: ReviewCourse,
    val takenSemester: CourseBook,
    val rating: CourseRating,
    /** 이 수강 학기에 강의평을 썼는지. true 면 작성 버튼을 숨긴다. */
    val hasMyReview: Boolean,
    val recentReviews: List<Review>,
)
