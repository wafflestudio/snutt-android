package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.CourseRating
import com.wafflestudio.snutt2.domain.model.review.CourseSemesterLectures
import com.wafflestudio.snutt2.domain.model.review.CourseSummary
import com.wafflestudio.snutt2.domain.model.review.RatedCourse
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterGroup
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterType
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewInput
import com.wafflestudio.snutt2.domain.model.review.ReviewLike
import com.wafflestudio.snutt2.domain.model.review.ReviewMetrics
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.SemesterLecture
import com.wafflestudio.snutt2.domain.model.review.SemesterLectureId
import com.wafflestudio.snutt2.domain.model.review.TakenCourse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseDetailResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseEvaluationDetailsResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseTagListResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationUpdateRequestBody
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationWriteRequestBody
import com.wafflestudio.snutt2.network.dto.v2openapi.TakenLectureResponse

// 서버 v2 의 이름과 도메인 이름의 대응: Course = 강좌([CourseId]), Lecture = 학기 강의([SemesterLectureId]), Evaluation = 강의평([ReviewId]).

fun EvaluationResponse.toReview(): Review = Review(
    id = ReviewId(id),
    semester = courseBookOf(year, semester),
    rating = rating,
    metrics = ReviewMetrics(
        gradeSatisfaction = gradeSatisfaction,
        teachingSkill = teachingSkill,
        gains = gains,
        lifeBalance = lifeBalance,
    ),
    content = content,
    likeCount = likeCount,
    isLiked = isLiked,
    isMine = isMine,
)

fun EvaluationResponse.toReviewWithCourse(): ReviewWithCourse = ReviewWithCourse(
    review = toReview(),
    course = ReviewCourse(id = CourseId(courseId), title = courseTitle, instructor = instructor),
)

fun EvaluationResponse.toReviewLike(): ReviewLike = ReviewLike(likeCount = likeCount, isLiked = isLiked)

fun CourseResponse.toReviewCourse(): ReviewCourse = ReviewCourse(id = CourseId(id), title = title, instructor = instructor)

fun CourseResponse.toRatedCourse(): RatedCourse = RatedCourse(
    course = toReviewCourse(),
    rating = courseRatingOf(evaluation.avgRating, evaluation.evalCount),
)

/**
 * 서버는 강좌의 강의를 모두 준다. 같은 학기에 분반이 여럿이면 강의도 여럿이다.
 * 강의평은 강좌×학기마다 하나라 어느 분반으로 쓰든 같으므로, 학기마다 하나만 남긴다.
 */
fun CourseDetailResponse.toCourseSemesterLectures(): CourseSemesterLectures = CourseSemesterLectures(
    course = course.toReviewCourse(),
    semesterLectures = lectures
        .map { SemesterLecture(id = SemesterLectureId(it.id), semester = courseBookOf(it.year, it.semester), hasMyReview = it.myEvaluationExists) }
        .distinctBy { it.semester }
        .sortedBy { it.semester }, // CourseBook 의 자연 순서가 최신 학기 우선이다.
)

/** 학과·학점·분류는 강의마다 다를 수 있어, 가장 최근 학기의 강의 것을 쓴다. */
fun courseSummaryOf(detail: CourseDetailResponse, evaluation: CourseEvaluationDetailsResponse): CourseSummary {
    val latestLecture = detail.lectures.minByOrNull { courseBookOf(it.year, it.semester) }
    return CourseSummary(
        course = detail.course.toReviewCourse(),
        department = latestLecture?.department,
        credit = latestLecture?.credit,
        category = latestLecture?.category,
        rating = courseRatingOf(evaluation.avgRating, evaluation.evalCount),
        averageMetrics = ReviewMetrics(
            gradeSatisfaction = evaluation.avgGradeSatisfaction,
            teachingSkill = evaluation.avgTeachingSkill,
            gains = evaluation.avgGains,
            lifeBalance = evaluation.avgLifeBalance,
        ),
    )
}

/** 서버의 `id` 가 강좌 ID 다(`lectureId` 는 수강한 학기 강의의 ID). */
fun TakenLectureResponse.toDomain(): TakenCourse = TakenCourse(
    course = ReviewCourse(id = CourseId(id), title = title, instructor = instructor),
    takenSemester = courseBookOf(takenYear, takenSemester),
    rating = courseRatingOf(avgRating, evalCount),
    hasMyReview = myEvaluationExists,
    recentReviews = recentEvaluations.map { it.toReview() },
)

/** 종류는 [ReviewFilterType] 순서, 종류 안에서는 서버가 준 순서다. 고를 필터가 없는 종류는 뺀다. */
fun CourseTagListResponse.toFilterGroups(): List<ReviewFilterGroup> = ReviewFilterType.entries.map { type ->
    ReviewFilterGroup(
        type = type,
        filters = when (type) {
            ReviewFilterType.CLASSIFICATION -> classification.map { ReviewFilter.Classification(it) }
            ReviewFilterType.DEPARTMENT -> department.map { ReviewFilter.Department(it) }
            ReviewFilterType.ACADEMIC_YEAR -> academicYear.map { ReviewFilter.AcademicYear(it) }
            ReviewFilterType.CREDIT -> credit.map { ReviewFilter.Credit(it) }
            ReviewFilterType.CATEGORY -> category.map { ReviewFilter.Category(it) }
            ReviewFilterType.CATEGORY_PRE2025 -> categoryPre2025.map { ReviewFilter.CategoryPre2025(it) }
            ReviewFilterType.SEMESTER -> semesters.map { ReviewFilter.Semester(courseBookOf(it.year, it.semester)) }
        },
    )
}.filter { it.filters.isNotEmpty() }

fun ReviewInput.toWriteRequest(): EvaluationWriteRequestBody = EvaluationWriteRequestBody(
    content = content,
    gradeSatisfaction = gradeSatisfaction,
    teachingSkill = teachingSkill,
    gains = gains,
    lifeBalance = lifeBalance,
    rating = rating,
)

/** 학기를 바꿔 수정할 수 있으므로 학기 강의 ID 도 보낸다. */
fun ReviewInput.toUpdateRequest(): EvaluationUpdateRequestBody = EvaluationUpdateRequestBody(
    lectureId = semesterLectureId.value,
    content = content,
    gradeSatisfaction = gradeSatisfaction,
    teachingSkill = teachingSkill,
    gains = gains,
    lifeBalance = lifeBalance,
    rating = rating,
)

/** 저장용 문자열. `종류:값` 이고 학기는 `SEMESTER:연도:학기` 다. [decodeReviewFilter] 로 되돌린다. */
fun ReviewFilter.encode(): String = when (this) {
    is ReviewFilter.Classification -> "$type:$name"
    is ReviewFilter.Department -> "$type:$name"
    is ReviewFilter.AcademicYear -> "$type:$name"
    is ReviewFilter.Credit -> "$type:$credit"
    is ReviewFilter.Category -> "$type:$name"
    is ReviewFilter.CategoryPre2025 -> "$type:$name"
    is ReviewFilter.Semester -> "$type:${semester.year}:${semester.semester}"
}

/** 읽을 수 없는 값이면 null. */
fun String.decodeReviewFilter(): ReviewFilter? {
    val type = ReviewFilterType.entries.find { it.name == substringBefore(':') } ?: return null
    val value = substringAfter(':', missingDelimiterValue = "")
    return when (type) {
        ReviewFilterType.CLASSIFICATION -> ReviewFilter.Classification(value)
        ReviewFilterType.DEPARTMENT -> ReviewFilter.Department(value)
        ReviewFilterType.ACADEMIC_YEAR -> ReviewFilter.AcademicYear(value)
        ReviewFilterType.CREDIT -> ReviewFilter.Credit(value.toIntOrNull() ?: return null)
        ReviewFilterType.CATEGORY -> ReviewFilter.Category(value)
        ReviewFilterType.CATEGORY_PRE2025 -> ReviewFilter.CategoryPre2025(value)
        ReviewFilterType.SEMESTER -> {
            val year = value.substringBefore(':').toLongOrNull() ?: return null
            val semester = value.substringAfter(':', missingDelimiterValue = "").toLongOrNull() ?: return null
            ReviewFilter.Semester(CourseBook(semester = semester, year = year))
        }
    }
}

private fun courseBookOf(year: Int, semester: Int): CourseBook = CourseBook(semester = semester.toLong(), year = year.toLong())

/** 강의평이 없으면 평균도 없다. */
private fun courseRatingOf(averageRating: Double?, reviewCount: Long): CourseRating = CourseRating(averageRating = averageRating.takeIf { reviewCount > 0 }, reviewCount = reviewCount)
