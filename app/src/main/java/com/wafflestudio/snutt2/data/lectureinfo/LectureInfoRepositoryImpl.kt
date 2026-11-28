package com.wafflestudio.snutt2.data.lectureinfo

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.mapper.toDomain
import com.wafflestudio.snutt2.domain.model.Building
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.Lecture
import com.wafflestudio.snutt2.domain.model.LectureReviewInfo
import com.wafflestudio.snutt2.domain.model.LectureSyllabusInfo
import com.wafflestudio.snutt2.domain.model.SyllabusLecture
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.error.toDomainError
import javax.inject.Inject
import javax.inject.Singleton
import com.wafflestudio.snutt2.network.api.SNUTTRestApi as HandwrittenSNUTTRestApi

@Singleton
class LectureInfoRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
    private val handwrittenApi: HandwrittenSNUTTRestApi,
) : LectureInfoRepository {

    override suspend fun getSyllabusUrl(
        courseBook: CourseBook,
        lecture: LectureSyllabusInfo,
    ): Result<String> {
        try {
            val url = api.get_v1_course____books_official(courseBook.year.toInt(), courseBook.semester.toInt(), lecture.courseNumber, lecture.lectureNumber).url
            return Result.Success(url)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getReviewInfo(lecture: SyllabusLecture): Result<LectureReviewInfo?> {
        try {
            val dto = api.get_v1_ev_lectures__lectureId_summary(lecture.originalLectureId)
            return Result.Success(dto.toDomain())
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getBuildings(lecture: Lecture): Result<List<Building>> {
        val joined = lecture.lectureSessions.map { it.place }.distinct().joinToString(",")
        if (joined.isBlank()) return Result.Success(emptyList())
        try {
            val response = handwrittenApi._getBuildings(joined)
            return Result.Success(response.content.map { it.toDomain() })
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }
}
