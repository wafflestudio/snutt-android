package com.wafflestudio.snutt2.data.lecturediary

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.mapper.toDomain
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.diary.DiaryAnsweredQuestion
import com.wafflestudio.snutt2.domain.model.diary.DiaryDailyClassType
import com.wafflestudio.snutt2.domain.model.diary.DiarySummary
import com.wafflestudio.snutt2.domain.model.diary.DiaryTargetLecture
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.openapi.DiaryQuestionnaireRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.DiarySubmissionRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.QuestionAnswer
import com.wafflestudio.snutt2.network.error.toDomainError
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiaryRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
) : DiaryRepository {
    override suspend fun getDailyClassTypes(): Result<List<DiaryDailyClassType>> = try {
        val result = api.get_v1_diary_dailyClassTypes()
        Result.Success(result.map { it.toDomain() })
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun getQuestionnaire(
        lectureId: String,
        dailyClassTypes: List<DiaryDailyClassType>,
    ): Result<DiaryQuestionnaireData> = try {
        val result = api.post_v1_diary_questionnaire(
            DiaryQuestionnaireRequestDto(
                lectureId = lectureId,
                dailyClassTypes = dailyClassTypes.map { it.name },
            ),
        )
        Result.Success(
            DiaryQuestionnaireData(
                courseTitle = result.courseTitle,
                questions = result.questions.map { it.toDomain() },
                nextLectureId = result.nextLecture?.lectureId,
                nextLectureTitle = result.nextLecture?.courseTitle,
            ),
        )
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun submitDiary(
        lectureId: String,
        dailyClassTypes: List<DiaryDailyClassType>,
        questionAnswers: List<DiaryAnsweredQuestion>,
        comment: String,
    ): Result<Unit> = try {
        api.post_v1_diary(
            DiarySubmissionRequestDto(
                lectureId = lectureId,
                dailyClassTypes = dailyClassTypes.map { it.name },
                questionAnswers = questionAnswers.map {
                    QuestionAnswer(
                        questionId = it.questionId,
                        answerIndex = it.answerIndex,
                    )
                },
                comment = comment,
            ),
        )
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun getMyDiarySubmissions(): Result<List<com.wafflestudio.snutt2.domain.model.diary.CourseBookDiarySubmissions>> = try {
        val result = api.get_v1_diary_my()
        Result.Success(
            result
                .map { it.toDomain() }
                .filter { it.submissions.isNotEmpty() },
        )
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun removeDiarySubmission(diary: DiarySummary): Result<Unit> = try {
        api.delete_v1_diary__id(diary.id)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun getDiaryTargetLecture(courseBook: CourseBook): Result<DiaryTargetLecture> = try {
        val result = api.get_v1_diary_target(
            year = courseBook.year.toInt(),
            semester = courseBook.semester.toInt(),
        )
        Result.Success(
            DiaryTargetLecture(
                lectureId = result.lectureId,
                courseTitle = result.courseTitle,
            ),
        )
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }
}
