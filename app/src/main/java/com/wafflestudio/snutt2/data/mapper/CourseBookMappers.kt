package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.network.dto.CourseBookDto
import com.wafflestudio.snutt2.network.dto.openapi.CoursebookDto

fun CourseBookDto.toDomain(): CourseBook = CourseBook(
    semester = semester,
    year = year,
)

fun CoursebookDto.toDomain(): CourseBook = CourseBook(
    semester = semester.toLong(),
    year = year.toLong(),
)
