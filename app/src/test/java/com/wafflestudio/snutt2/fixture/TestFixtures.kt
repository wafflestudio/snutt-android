package com.wafflestudio.snutt2.fixture

import com.wafflestudio.snutt2.domain.model.Building
import com.wafflestudio.snutt2.domain.model.Campus
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.CustomTheme
import com.wafflestudio.snutt2.domain.model.GeoCoordinate
import com.wafflestudio.snutt2.domain.model.LectureColor
import com.wafflestudio.snutt2.domain.model.LectureReviewInfo
import com.wafflestudio.snutt2.domain.model.SearchedLecture
import com.wafflestudio.snutt2.domain.model.SyllabusLecture
import com.wafflestudio.snutt2.domain.model.Table
import com.wafflestudio.snutt2.domain.model.TableSummary
import com.wafflestudio.snutt2.domain.model.ThemeColor
import com.wafflestudio.snutt2.domain.model.ThemeReference
import com.wafflestudio.snutt2.domain.model.diary.DiaryDailyClassType
import com.wafflestudio.snutt2.domain.model.diary.DiaryQuestion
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
import com.wafflestudio.snutt2.domain.model.review.ReviewMetrics
import com.wafflestudio.snutt2.domain.model.review.ReviewSemesterSection
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.SemesterLecture
import com.wafflestudio.snutt2.domain.model.review.SemesterLectureId
import com.wafflestudio.snutt2.domain.model.review.TakenCourse
import com.wafflestudio.snutt2.feature.review.ReviewWriteRatings
import com.wafflestudio.snutt2.lib.Selectable

object TestFixtures {

    // --- CourseBook ---

    val courseBook2025_1 = CourseBook(semester = 1, year = 2025)
    val courseBook2024_2 = CourseBook(semester = 2, year = 2024)
    val courseBook2024_1 = CourseBook(semester = 1, year = 2024)

    // --- TableSummary ---

    fun tableSummary(
        id: String = "table-1",
        courseBook: CourseBook = courseBook2025_1,
        title: String = "��의 시간표",
        totalCredit: Long = 18,
        isPrimary: Boolean = false,
    ) = TableSummary(
        id = id,
        courseBook = courseBook,
        title = title,
        totalCredit = totalCredit,
        isPrimary = isPrimary,
    )

    // --- Table ---

    fun table(
        summary: TableSummary = tableSummary(),
        themeRef: ThemeReference = ThemeReference.BuiltIn(0),
    ) = Table(
        summary = summary,
        lectures = emptyList(),
        themeRef = themeRef,
    )

    // --- SearchedLecture ---

    fun searchedLecture(
        id: String = "lec-1",
        courseTitle: String = "컴퓨터개론",
        registrationCount: Long = 10,
        wasFull: Boolean = false,
    ) = SearchedLecture(
        id = id,
        courseTitle = courseTitle,
        lectureSessions = emptyList(),
        instructor = "",
        credit = 3,
        remark = "",
        classification = "",
        department = "",
        academicYear = "",
        courseNumber = "",
        lectureNumber = "",
        category = "",
        categoryPre2025 = "",
        quota = 30,
        freshmanQuota = 0,
        registrationCount = registrationCount,
        wasFull = wasFull,
        reviewInfo = LectureReviewInfo(courseId = null, rating = null, reviewCount = 0),
    )

    val lecture1 = searchedLecture(id = "lec-1", courseTitle = "컴퓨터개론")
    val lecture2 = searchedLecture(id = "lec-2", courseTitle = "자료구조")

    // --- SyllabusLecture ---

    fun syllabusLecture(
        id: String = "syllabus-1",
        courseTitle: String = "컴퓨터개론",
        originalLectureId: String = "lec-1",
        color: LectureColor = LectureColor.BuiltIn(0),
    ) = SyllabusLecture(
        id = id,
        courseTitle = courseTitle,
        lectureSessions = emptyList(),
        instructor = "",
        credit = 3,
        remark = "",
        color = color,
        classification = "",
        department = "",
        academicYear = "",
        courseNumber = "",
        lectureNumber = "",
        category = "",
        categoryPre2025 = "",
        quota = 30,
        freshmanQuota = 0,
        originalLectureId = originalLectureId,
    )

    // --- Building ---

    fun building(
        buildingNumber: String = "301",
        buildingNameKor: String = "제1공학관",
        campus: Campus = Campus.GWANAK,
    ) = Building(
        campus = campus,
        buildingNumber = buildingNumber,
        buildingNameKor = buildingNameKor,
        buildingNameEng = "Engineering Building 1",
        coordinate = GeoCoordinate(latitude = 37.4563, longitude = 126.9520),
    )

    // --- CustomTheme ---

    fun customTheme(
        id: String = "theme-1",
        name: String = "내 테마",
        isFromMarket: Boolean = false,
        colors: List<ThemeColor> = listOf(ThemeColor(0xFFFFFFFF.toInt(), 0xFF000000.toInt())),
    ) = CustomTheme(
        id = id,
        name = name,
        isFromMarket = isFromMarket,
        colors = colors,
    )

    // --- ThemeColor ---

    fun themeColor(fg: Int = 0xFFFFFFFF.toInt(), bg: Int = 0xFF000000.toInt()) = ThemeColor(fg, bg)

    // --- Diary ---

    fun diaryDailyClassType(
        id: String = "class-type-1",
        name: String = "수업",
    ) = DiaryDailyClassType(id = id, name = name)

    val diaryClassTypeLecture = diaryDailyClassType(id = "class-type-lecture", name = "수업")
    val diaryClassTypeExam = diaryDailyClassType(id = "class-type-exam", name = "시험")
    val diaryClassTypePresentation = diaryDailyClassType(id = "class-type-presentation", name = "발표")

    fun diaryQuestion(
        id: String = "question-1",
        question: String = "수업은 어땠나요?",
        answers: List<String> = listOf("좋았어요", "보통이에요", "별로예요"),
    ) = DiaryQuestion(
        id = id,
        question = question,
        selectableAnswers = answers.map { Selectable(it, false) },
    )

    // --- Review ---

    fun reviewCourse(
        id: Long = 7,
        title: String = "컴퓨터개론",
        instructor: String = "김교수",
    ) = ReviewCourse(id = CourseId(id), title = title, instructor = instructor)

    fun reviewMetrics(
        gradeSatisfaction: Double? = 4.0,
        teachingSkill: Double? = 3.0,
        gains: Double? = 5.0,
        lifeBalance: Double? = 2.0,
    ) = ReviewMetrics(
        gradeSatisfaction = gradeSatisfaction,
        teachingSkill = teachingSkill,
        gains = gains,
        lifeBalance = lifeBalance,
    )

    fun review(
        id: Long = 100,
        semester: CourseBook = courseBook2024_2,
        rating: Double = 4.5,
        metrics: ReviewMetrics = reviewMetrics(),
        content: String = "과제가 많지만 배우는 것이 많은 수업입니다.",
        likeCount: Long = 3,
        isLiked: Boolean = false,
        isMine: Boolean = false,
    ) = Review(
        id = ReviewId(id),
        semester = semester,
        rating = rating,
        metrics = metrics,
        content = content,
        likeCount = likeCount,
        isLiked = isLiked,
        isMine = isMine,
    )

    fun reviewWithCourse(
        review: Review = review(),
        course: ReviewCourse = reviewCourse(),
    ) = ReviewWithCourse(review = review, course = course)

    fun reviewSemesterSection(
        semester: CourseBook = courseBook2024_2,
        reviews: List<ReviewWithCourse> = listOf(reviewWithCourse()),
    ) = ReviewSemesterSection(semester = semester, reviews = reviews)

    fun courseSummary(
        course: ReviewCourse = reviewCourse(),
        averageRating: Double? = 4.2,
        reviewCount: Long = 12,
    ) = CourseSummary(
        course = course,
        department = "컴퓨터공학부",
        credit = 3,
        category = "전필",
        rating = CourseRating(averageRating = averageRating, reviewCount = reviewCount),
        averageMetrics = reviewMetrics(),
    )

    fun ratedCourse(
        course: ReviewCourse = reviewCourse(),
        averageRating: Double? = 4.2,
        reviewCount: Long = 12,
    ) = RatedCourse(course = course, rating = CourseRating(averageRating = averageRating, reviewCount = reviewCount))

    fun semesterLecture(
        id: Long = 1000,
        semester: CourseBook = courseBook2024_2,
        hasMyReview: Boolean = false,
    ) = SemesterLecture(id = SemesterLectureId(id), semester = semester, hasMyReview = hasMyReview)

    fun courseSemesterLectures(
        course: ReviewCourse = reviewCourse(),
        semesterLectures: List<SemesterLecture> = listOf(semesterLecture()),
    ) = CourseSemesterLectures(course = course, semesterLectures = semesterLectures)

    fun takenCourse(
        course: ReviewCourse = reviewCourse(),
        takenSemester: CourseBook = courseBook2024_2,
        hasMyReview: Boolean = false,
        recentReviews: List<Review> = listOf(review()),
    ) = TakenCourse(
        course = course,
        takenSemester = takenSemester,
        rating = CourseRating(averageRating = 4.2, reviewCount = 12),
        hasMyReview = hasMyReview,
        recentReviews = recentReviews,
    )

    val reviewWithCourse1 = reviewWithCourse(review = review(id = 1), course = reviewCourse(id = 7))
    val reviewWithCourse2 = reviewWithCourse(review = review(id = 2), course = reviewCourse(id = 8, title = "자료구조"))

    val takenCourse1 = takenCourse(course = reviewCourse(id = 9, title = "운영체제"), hasMyReview = false)

    val reviewSemesterSection1 = reviewSemesterSection(
        semester = courseBook2025_1,
        reviews = listOf(reviewWithCourse(review = review(id = 1, semester = courseBook2025_1, isMine = true))),
    )
    val reviewSemesterSection2 = reviewSemesterSection(
        semester = courseBook2024_2,
        reviews = listOf(reviewWithCourse(review = review(id = 2, semester = courseBook2024_2, isMine = true))),
    )

    // 검색 필터: 그룹 순서는 학년 → 학점, 그룹 안 순서는 filters 순서
    val filterFreshman = ReviewFilter.AcademicYear("1학년")
    val filterSophomore = ReviewFilter.AcademicYear("2학년")
    val filterThreeCredits = ReviewFilter.Credit(3)
    val filterTwoCredits = ReviewFilter.Credit(2)
    val filterGroupAcademicYear = ReviewFilterGroup(ReviewFilterType.ACADEMIC_YEAR, listOf(filterFreshman, filterSophomore))
    val filterGroupCredit = ReviewFilterGroup(ReviewFilterType.CREDIT, listOf(filterThreeCredits, filterTwoCredits))
    val reviewFilterGroups = listOf(filterGroupAcademicYear, filterGroupCredit)

    // 학기는 하나만 고를 수 있는 종류다.
    val filterSpring2025 = ReviewFilter.Semester(courseBook2025_1)
    val filterFall2024 = ReviewFilter.Semester(courseBook2024_2)
    val filterGroupSemester = ReviewFilterGroup(ReviewFilterType.SEMESTER, listOf(filterSpring2025, filterFall2024))

    // --- 강의평 작성 ---

    /** 다섯 점수를 모두 매긴 상태 */
    val completeReviewRatings = ReviewWriteRatings(overall = 4f, grade = 3f, teaching = 5f, usefulness = 2f, ease = 1f)

    /** 최소 길이(20자)를 넘는 내용 */
    const val VALID_REVIEW_CONTENT = "과제가 많지만 배우는 것이 많은 수업입니다."
}
