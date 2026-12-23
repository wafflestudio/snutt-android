package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.diary.CourseBookDiarySubmissions
import com.wafflestudio.snutt2.domain.model.diary.DiaryDailyClassType
import com.wafflestudio.snutt2.domain.model.diary.DiaryQuestion
import com.wafflestudio.snutt2.domain.model.diary.DiaryQuestionAnswer
import com.wafflestudio.snutt2.domain.model.diary.DiarySummary
import com.wafflestudio.snutt2.lib.Selectable
import com.wafflestudio.snutt2.lib.getLocalDateTimeFromString
import com.wafflestudio.snutt2.network.dto.openapi.DiaryDailyClassTypeDto
import com.wafflestudio.snutt2.network.dto.openapi.DiaryQuestionDto
import com.wafflestudio.snutt2.network.dto.openapi.DiaryShortQuestionReply
import com.wafflestudio.snutt2.network.dto.openapi.DiarySubmissionSummaryDto
import com.wafflestudio.snutt2.network.dto.openapi.DiarySubmissionsOfYearSemesterDto

fun DiaryQuestionDto.toDomain(): DiaryQuestion = DiaryQuestion(
    id = id,
    question = question,
    selectableAnswers = answers.map { Selectable(it, false) },
)

fun DiaryDailyClassTypeDto.toDomain(): DiaryDailyClassType = DiaryDailyClassType(
    id = id,
    name = name,
)

fun DiaryShortQuestionReply.toDomain(): DiaryQuestionAnswer = DiaryQuestionAnswer(
    question = question,
    answer = answer,
)

fun DiarySubmissionSummaryDto.toDomain(): DiarySummary = DiarySummary(
    id = id,
    lectureId = lectureId,
    courseName = courseTitle,
    date = getLocalDateTimeFromString(date),
    questionAnswers = shortQuestionReplies.map { it.toDomain() },
    comment = comment.ifBlank { null },
)

fun DiarySubmissionsOfYearSemesterDto.toDomain(): CourseBookDiarySubmissions = CourseBookDiarySubmissions(
    courseBook = CourseBook(
        year = year.toLong(),
        semester = semester.toLong(),
    ),
    submissions = submissions.map { it.toDomain() },
)
