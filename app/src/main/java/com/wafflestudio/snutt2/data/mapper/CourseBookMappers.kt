package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.network.dto.openapi.CoursebookDto
import com.wafflestudio.snutt2.network.dto.openapi.CoursebookResponse
import com.wafflestudio.snutt2.network.dto.openapi.YearAndSemester

fun CoursebookDto.toDomain(): CourseBook = CourseBook(
    semester = semester.toLong(),
    year = year.toLong(),
)

fun CoursebookResponse.toDomain(): CourseBook = CourseBook(
    semester = semester.toLong(),
    year = year.toLong(),
)

fun YearAndSemester.toDomain(): CourseBook = CourseBook(
    semester = semester.toLong(),
    year = year.toLong(),
)
