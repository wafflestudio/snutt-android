package com.wafflestudio.snutt2.data.currenttablelecture

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.mapper.toAddLegacyRequest
import com.wafflestudio.snutt2.data.mapper.toLocalEntity
import com.wafflestudio.snutt2.data.mapper.toLocalLecture
import com.wafflestudio.snutt2.data.mapper.toModifyLegacyRequest
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.CustomLecture
import com.wafflestudio.snutt2.domain.model.Lecture
import com.wafflestudio.snutt2.domain.model.LocalLecture
import com.wafflestudio.snutt2.domain.model.SearchedLecture
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.openapi.ForcedReq
import com.wafflestudio.snutt2.network.error.toDomainError
import com.wafflestudio.snutt2.storage.SNUTTStorage
import com.wafflestudio.snutt2.storage.model.toOptional
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CurrentTableLectureRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
    private val storage: SNUTTStorage,
) : CurrentTableLectureRepository {

    override suspend fun addLecture(lecture: SearchedLecture, isForced: Boolean): Result<Unit> {
        val prevTable = storage.lastViewedTable.get().value
            ?: return Result.Success(Unit)
        try {
            val response = api.post_v1_tables__timetableId_lecture__lectureId(prevTable.id, lecture.id, body = ForcedReq(is_forced = isForced))
            storage.lastViewedTable.update(response.toLocalEntity().toOptional())
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun removeLecture(lecture: LocalLecture): Result<Unit> {
        val prevTable = storage.lastViewedTable.get().value
            ?: return Result.Success(Unit)
        try {
            val response = api.delete_v1_tables__timetableId_lecture__timetableLectureId(prevTable.id, lecture.id)
            storage.lastViewedTable.update(response.toLocalEntity().toOptional())
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun removeLecture(lecture: SearchedLecture): Result<Unit> {
        val table = storage.lastViewedTable.get().value
            ?: return Result.Success(Unit)
        val lectureId = table.lectureList
            .find { it.lecture_id == lecture.id }
            ?.id ?: return Result.Success(Unit)

        return try {
            val response = api.delete_v1_tables__timetableId_lecture__timetableLectureId(table.id, lectureId)
            storage.lastViewedTable.update(response.toLocalEntity().toOptional())
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Fail(e.toDomainError())
        }
    }

    override suspend fun updateLecture(lecture: Lecture, isForced: Boolean): Result<Unit> {
        val prevTable = storage.lastViewedTable.get().value
            ?: return Result.Success(Unit)
        try {
            val response = api.put_v1_tables__timetableId_lecture__timetableLectureId(
                prevTable.id,
                lecture.id,
                body = lecture.toModifyLegacyRequest(isForced),
            )
            storage.lastViewedTable.update(response.toLocalEntity().toOptional())
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun resetLecture(lecture: LocalLecture): Result<LocalLecture> {
        val prevTable = storage.lastViewedTable.get().value
            ?: return Result.Fail(Unknown("", ""))
        try {
            val response = api.put_v1_tables__timetableId_lecture__timetableLectureId_reset(prevTable.id, lecture.id, body = ForcedReq(is_forced = false))
            storage.lastViewedTable.update(response.toLocalEntity().toOptional())
            val resetLecture = response.lecture_list.find { it._id == lecture.id }!!.toLocalLecture()
            return Result.Success(resetLecture)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun createCustomLecture(lecture: CustomLecture, isForced: Boolean): Result<Unit> {
        val prevTable = storage.lastViewedTable.get().value
            ?: return Result.Fail(Unknown("", ""))
        return try {
            val response = api.post_v1_tables__timetableId_lecture(prevTable.id, body = lecture.toAddLegacyRequest(isForced))
            storage.lastViewedTable.update(response.toLocalEntity().toOptional())
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Fail(e.toDomainError())
        }
    }
}
