package com.wafflestudio.snutt2.domain.model.review

import com.wafflestudio.snutt2.domain.model.CourseBook

/** 강좌와 그 강좌의 학기별 강의 목록. 상세의 작성 버튼 노출과 작성 화면의 학기 선택에 쓴다. */
data class CourseSemesterLectures(
    val course: ReviewCourse,
    /** 최신 학기부터 */
    val semesterLectures: List<SemesterLecture>,
) {
    /** 강의평은 강좌×학기마다 하나씩 쓸 수 있으므로, 아직 쓰지 않은 학기가 남아 있어야 작성할 수 있다. */
    val canWriteReview: Boolean get() = semesterLectures.any { !it.hasMyReview }
}

data class SemesterLecture(
    val id: SemesterLectureId,
    val semester: CourseBook,
    val hasMyReview: Boolean,
)
