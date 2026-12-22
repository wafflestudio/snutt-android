package com.wafflestudio.snutt2.domain.model.review

/** 강좌 ID. 여러 학기의 강의를 묶는 서버 `Course.id`. 서버 v1compat 응답·경로에서는 주로 "lecture" 라는 이름으로 불린다. */
@JvmInline
value class CourseId(val value: Long)

/** 학기 강의 ID. 특정 학기에 개설된 서버 `Lecture.id`. 서버 v1compat 에서는 "semester lecture" 라고 불린다. */
@JvmInline
value class SemesterLectureId(val value: Long)

/** 강의평 ID. 서버 `Evaluation.id`. */
@JvmInline
value class ReviewId(val value: Long)
