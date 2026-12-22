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
import com.wafflestudio.snutt2.domain.model.review.ReviewMetrics
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.SemesterLecture
import com.wafflestudio.snutt2.domain.model.review.SemesterLectureId
import com.wafflestudio.snutt2.domain.model.review.TakenCourse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseDetailResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseEvaluationDetailsResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseEvaluationSummaryResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseLectureResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseTagListResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationUpdateRequestBody
import com.wafflestudio.snutt2.network.dto.v2openapi.TakenLectureResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.YearAndSemesterResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewMappersTest {

    private fun evaluation(
        id: Long = 100,
        year: Int = 2024,
        semester: Int = 2,
        likeCount: Long = 3,
        isLiked: Boolean = false,
        isMine: Boolean = false,
    ) = EvaluationResponse(
        id = id,
        courseId = 7,
        courseTitle = "컴퓨터개론",
        instructor = "김교수",
        content = "과제가 많지만 배우는 것이 많은 수업입니다.",
        gradeSatisfaction = 4.0,
        teachingSkill = null,
        gains = 5.0,
        lifeBalance = 2.0,
        rating = 4.5,
        likeCount = likeCount,
        isLiked = isLiked,
        fromSnuev = false,
        year = year,
        semester = semester,
        isMine = isMine,
    )

    private fun course(avgRating: Double? = 4.2, evalCount: Long = 12) = CourseResponse(
        id = 7,
        title = "컴퓨터개론",
        instructor = "김교수",
        courseNumber = "M1522.000600",
        evaluation = CourseEvaluationSummaryResponse(avgRating = avgRating, evalCount = evalCount),
    )

    private fun lecture(
        id: Long,
        year: Int,
        semester: Int,
        myEvaluationExists: Boolean = false,
        department: String? = "컴퓨터공학부",
        credit: Int = 3,
        category: String? = null,
    ) = CourseLectureResponse(
        id = id,
        lectureNumber = "001",
        courseTitle = "컴퓨터개론",
        credit = credit,
        academicYear = "1학년",
        classification = "전필",
        category = category,
        department = department,
        year = year,
        semester = semester,
        myEvaluationExists = myEvaluationExists,
    )

    @Test
    fun `강의평은 연도와 학기를 CourseBook 으로, 항목 점수를 metrics 로 옮긴다`() {
        assertEquals(
            Review(
                id = ReviewId(100),
                semester = CourseBook(semester = 2, year = 2024),
                rating = 4.5,
                metrics = ReviewMetrics(gradeSatisfaction = 4.0, teachingSkill = null, gains = 5.0, lifeBalance = 2.0),
                content = "과제가 많지만 배우는 것이 많은 수업입니다.",
                likeCount = 3,
                isLiked = true,
                isMine = true,
            ),
            evaluation(id = 100, year = 2024, semester = 2, likeCount = 3, isLiked = true, isMine = true).toReview(),
        )
    }

    @Test
    fun `강좌 정보가 필요한 강의평은 응답의 강좌 ID 와 이름을 함께 옮긴다`() {
        val response = evaluation(id = 100)

        assertEquals(
            ReviewWithCourse(review = response.toReview(), course = ReviewCourse(id = CourseId(7), title = "컴퓨터개론", instructor = "김교수")),
            response.toReviewWithCourse(),
        )
    }

    @Test
    fun `검색 결과의 강좌는 평균 평점과 강의평 수를 옮긴다`() {
        assertEquals(
            RatedCourse(
                course = ReviewCourse(id = CourseId(7), title = "컴퓨터개론", instructor = "김교수"),
                rating = CourseRating(averageRating = 4.2, reviewCount = 12),
            ),
            course(avgRating = 4.2, evalCount = 12).toRatedCourse(),
        )
    }

    @Test
    fun `강의평이 0개면 서버가 평균을 주어도 평균이 없다`() {
        assertEquals(CourseRating(averageRating = null, reviewCount = 0), course(avgRating = 0.0, evalCount = 0).toRatedCourse().rating)
    }

    @Test
    fun `학기별 강의는 같은 학기의 분반을 하나로 합치고 최신 학기부터 둔다`() {
        val response = CourseDetailResponse(
            course = course(),
            lectures = listOf(
                lecture(id = 30, year = 2024, semester = 1, myEvaluationExists = false),
                lecture(id = 10, year = 2025, semester = 1, myEvaluationExists = true),
                lecture(id = 11, year = 2025, semester = 1, myEvaluationExists = true),
                lecture(id = 20, year = 2024, semester = 2, myEvaluationExists = false),
            ),
        )

        assertEquals(
            CourseSemesterLectures(
                course = ReviewCourse(id = CourseId(7), title = "컴퓨터개론", instructor = "김교수"),
                semesterLectures = listOf(
                    SemesterLecture(id = SemesterLectureId(10), semester = CourseBook(semester = 1, year = 2025), hasMyReview = true),
                    SemesterLecture(id = SemesterLectureId(20), semester = CourseBook(semester = 2, year = 2024), hasMyReview = false),
                    SemesterLecture(id = SemesterLectureId(30), semester = CourseBook(semester = 1, year = 2024), hasMyReview = false),
                ),
            ),
            response.toCourseSemesterLectures(),
        )
    }

    @Test
    fun `강좌 요약의 학과·학점·분류는 가장 최근 학기 강의의 것이다`() {
        val detail = CourseDetailResponse(
            course = course(avgRating = 1.0, evalCount = 99),
            lectures = listOf(
                lecture(id = 30, year = 2024, semester = 1, department = "전기정보공학부", credit = 4, category = "옛 분류"),
                lecture(id = 10, year = 2025, semester = 1, department = "컴퓨터공학부", credit = 3, category = "새 분류"),
            ),
        )
        val evaluation = CourseEvaluationDetailsResponse(
            courseId = 7,
            evalCount = 12,
            avgGradeSatisfaction = 3.1,
            avgTeachingSkill = 3.2,
            avgGains = 3.3,
            avgLifeBalance = 3.4,
            avgRating = 4.2,
        )

        assertEquals(
            CourseSummary(
                course = ReviewCourse(id = CourseId(7), title = "컴퓨터개론", instructor = "김교수"),
                department = "컴퓨터공학부",
                credit = 3,
                category = "새 분류",
                rating = CourseRating(averageRating = 4.2, reviewCount = 12),
                averageMetrics = ReviewMetrics(gradeSatisfaction = 3.1, teachingSkill = 3.2, gains = 3.3, lifeBalance = 3.4),
            ),
            courseSummaryOf(detail, evaluation),
        )
    }

    @Test
    fun `최근 수강 강의는 id 를 강좌 ID 로, 수강 학기와 최근 강의평을 옮긴다`() {
        val response = TakenLectureResponse(
            id = 7,
            lectureId = 10,
            title = "컴퓨터개론",
            instructor = "김교수",
            courseNumber = "M1522.000600",
            department = "컴퓨터공학부",
            credit = 3,
            academicYear = "1학년",
            category = null,
            classification = "전필",
            takenYear = 2025,
            takenSemester = 1,
            avgRating = 4.2,
            evalCount = 12,
            myEvaluationExists = true,
            recentEvaluations = listOf(evaluation(id = 100)),
        )

        assertEquals(
            TakenCourse(
                course = ReviewCourse(id = CourseId(7), title = "컴퓨터개론", instructor = "김교수"),
                takenSemester = CourseBook(semester = 1, year = 2025),
                rating = CourseRating(averageRating = 4.2, reviewCount = 12),
                hasMyReview = true,
                recentReviews = listOf(evaluation(id = 100).toReview()),
            ),
            response.toDomain(),
        )
    }

    @Test
    fun `필터 그룹은 정해진 종류 순서로 만들고 고를 필터가 없는 종류는 뺀다`() {
        val response = CourseTagListResponse(
            classification = listOf("전필", "교양"),
            department = emptyList(),
            academicYear = listOf("1학년"),
            credit = listOf(1, 3),
            category = emptyList(),
            categoryPre2025 = emptyList(),
            semesters = listOf(YearAndSemesterResponse(year = 2025, semester = 1)),
            updatedAt = null,
        )

        assertEquals(
            listOf(
                ReviewFilterGroup(ReviewFilterType.CLASSIFICATION, listOf(ReviewFilter.Classification("전필"), ReviewFilter.Classification("교양"))),
                ReviewFilterGroup(ReviewFilterType.ACADEMIC_YEAR, listOf(ReviewFilter.AcademicYear("1학년"))),
                ReviewFilterGroup(ReviewFilterType.CREDIT, listOf(ReviewFilter.Credit(1), ReviewFilter.Credit(3))),
                ReviewFilterGroup(ReviewFilterType.SEMESTER, listOf(ReviewFilter.Semester(CourseBook(semester = 1, year = 2025)))),
            ),
            response.toFilterGroups(),
        )
    }

    @Test
    fun `수정 요청에는 학기 강의 ID 와 모든 점수, 내용을 담는다`() {
        val input = ReviewInput(
            semesterLectureId = SemesterLectureId(10),
            rating = 4.0,
            gradeSatisfaction = 3.0,
            teachingSkill = 5.0,
            gains = 2.0,
            lifeBalance = 1.0,
            content = "과제가 많지만 배우는 것이 많은 수업입니다.",
        )

        assertEquals(
            EvaluationUpdateRequestBody(
                lectureId = 10,
                content = "과제가 많지만 배우는 것이 많은 수업입니다.",
                gradeSatisfaction = 3.0,
                teachingSkill = 5.0,
                gains = 2.0,
                lifeBalance = 1.0,
                rating = 4.0,
            ),
            input.toUpdateRequest(),
        )
    }

    @Test
    fun `저장한 필터는 종류와 값이 그대로 되돌아온다`() {
        val filters = listOf(
            ReviewFilter.Classification("전필"),
            ReviewFilter.Department("컴퓨터공학부"),
            ReviewFilter.AcademicYear("1학년"),
            ReviewFilter.Credit(3),
            ReviewFilter.Category("학문의 세계: 문화와 예술"),
            ReviewFilter.CategoryPre2025("문화와 예술"),
            ReviewFilter.Semester(CourseBook(semester = 2, year = 2024)),
        )

        assertEquals(filters, filters.map { it.encode().decodeReviewFilter() })
    }

    @Test
    fun `읽을 수 없는 저장 값은 필터가 되지 않는다`() {
        assertEquals(
            listOf<ReviewFilter?>(null, null, null, null),
            listOf("NO_SUCH_TYPE:값", "CREDIT:세", "SEMESTER:2024", "값만").map { it.decodeReviewFilter() },
        )
    }
}
