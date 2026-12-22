package com.wafflestudio.snutt2.ui.preview

import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.CourseRating
import com.wafflestudio.snutt2.domain.model.review.CourseSemesterLectures
import com.wafflestudio.snutt2.domain.model.review.CourseSummary
import com.wafflestudio.snutt2.domain.model.review.RatedCourse
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewMetrics
import com.wafflestudio.snutt2.domain.model.review.ReviewSemesterSection
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.SemesterLecture
import com.wafflestudio.snutt2.domain.model.review.SemesterLectureId
import com.wafflestudio.snutt2.domain.model.review.TakenCourse

object ReviewPreviewData {
    private val autumn2025 = CourseBook(semester = 3, year = 2025)
    private val spring2025 = CourseBook(semester = 1, year = 2025)

    val metrics = ReviewMetrics(gradeSatisfaction = 2.0, gains = 5.0, teachingSkill = 4.5, lifeBalance = 3.5)

    val course = ReviewCourse(id = CourseId(1), title = "인공지능 신뢰성", instructor = "박상철")
    private val course2 = ReviewCourse(id = CourseId(2), title = "인공지능과 생활", instructor = "교수님")
    private val course3 = ReviewCourse(id = CourseId(3), title = "인공지능", instructor = "교수명")

    val courseSummary = CourseSummary(
        course = course,
        department = "협동과정 인공지능전공",
        credit = 3,
        category = "전선",
        rating = CourseRating(averageRating = 3.0, reviewCount = 3),
        averageMetrics = ReviewMetrics(gradeSatisfaction = 2.0, gains = 4.5, teachingSkill = 3.5, lifeBalance = 5.0),
    )

    val courseSemesterLectures = CourseSemesterLectures(
        course = course,
        semesterLectures = listOf(
            SemesterLecture(id = SemesterLectureId(11), semester = autumn2025, hasMyReview = false),
            SemesterLecture(id = SemesterLectureId(12), semester = spring2025, hasMyReview = true),
        ),
    )

    val reviews = listOf(
        Review(
            id = ReviewId(1),
            semester = autumn2025,
            rating = 3.0,
            metrics = metrics,
            content = "강의평 내용을 입력하세요. 강의평 내용을 입력하세요. 강의평 내용을 입력하세요. 강의평 내용을 입력하세요.",
            likeCount = 12,
            isLiked = false,
            isMine = false,
        ),
        Review(
            id = ReviewId(2),
            semester = autumn2025,
            rating = 3.5,
            metrics = metrics,
            content = "강의평 내용을 입력하세요. 강의평 내용을 입력하세요. 강의평 내용을 입력하세요.",
            likeCount = 12,
            isLiked = false,
            isMine = false,
        ),
    )

    val reviewsWithCourse = listOf(
        ReviewWithCourse(review = reviews[0], course = course),
        ReviewWithCourse(review = reviews[1], course = course2),
    )

    val searchResults = listOf(
        RatedCourse(course = course, rating = CourseRating(averageRating = 3.0, reviewCount = 3)),
        RatedCourse(course = course2, rating = CourseRating(averageRating = 3.5, reviewCount = 1)),
        RatedCourse(course = course3, rating = CourseRating(averageRating = 4.6, reviewCount = 3)),
    )

    val takenCourses = listOf(
        TakenCourse(
            course = course,
            takenSemester = autumn2025,
            rating = CourseRating(averageRating = 3.0, reviewCount = 2),
            hasMyReview = false,
            recentReviews = reviews,
        ),
        TakenCourse(
            course = course3.copy(title = "죽음의 과학적 이해"),
            takenSemester = autumn2025,
            rating = CourseRating(averageRating = null, reviewCount = 0),
            hasMyReview = false,
            recentReviews = emptyList(),
        ),
    )

    val mySections = listOf(
        ReviewSemesterSection(semester = autumn2025, reviews = listOf(reviewsWithCourse[0])),
        ReviewSemesterSection(
            semester = spring2025,
            reviews = listOf(reviewsWithCourse[1].copy(review = reviews[1].copy(semester = spring2025, isMine = true))),
        ),
    )

    val filters = listOf(
        ReviewFilter.Department("디자인과"),
        ReviewFilter.AcademicYear("1학년"),
        ReviewFilter.Credit(3),
        ReviewFilter.Credit(2),
    )
}
