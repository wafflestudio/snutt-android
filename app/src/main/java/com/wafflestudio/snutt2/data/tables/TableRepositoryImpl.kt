package com.wafflestudio.snutt2.data.tables

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.mapper.toDomain
import com.wafflestudio.snutt2.data.mapper.toLocalEntity
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.LectureReminderOffset
import com.wafflestudio.snutt2.domain.model.LectureWithReminderOption
import com.wafflestudio.snutt2.domain.model.Table
import com.wafflestudio.snutt2.domain.model.TableSummary
import com.wafflestudio.snutt2.domain.model.TimetableLectureReminders
import com.wafflestudio.snutt2.domain.model.toOffsetString
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.PutTimetableLectureReminderParams
import com.wafflestudio.snutt2.network.dto.openapi.TimetableAddRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableModifyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableModifyThemeRequestDto
import com.wafflestudio.snutt2.network.error.toDomainError
import com.wafflestudio.snutt2.storage.SNUTTStorage
import com.wafflestudio.snutt2.storage.model.toDomainModel
import com.wafflestudio.snutt2.storage.model.toOptional
import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton
import com.wafflestudio.snutt2.network.api.SNUTTRestApi as HandwrittenSNUTTRestApi

@OptIn(ExperimentalForInheritanceCoroutinesApi::class)
@Singleton
class TableRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
    private val handwrittenApi: HandwrittenSNUTTRestApi,
    private val snuttStorage: SNUTTStorage,
) : TableRepository {

    override val currentTable: StateFlow<Table?>
        get() = object : StateFlow<Table?> {
            private val source = snuttStorage.lastViewedTable.asStateFlow()

            override val value: Table?
                get() = source.value.value?.let { it.toDomain() }

            override val replayCache: List<Table?>
                get() = listOf(value)

            override suspend fun collect(collector: kotlinx.coroutines.flow.FlowCollector<Table?>): Nothing {
                source.collect { optionalDto ->
                    collector.emit(optionalDto.value?.let { it.toDomain() })
                }
            }
        }

    override val tableSummaryList: StateFlow<List<TableSummary>>
        get() = object : StateFlow<List<TableSummary>> {
            private val source = snuttStorage.tableMap.asStateFlow()

            override val value: List<TableSummary>
                get() = source.value.values.map { it.toDomainModel() }

            override val replayCache: List<List<TableSummary>>
                get() = listOf(value)

            override suspend fun collect(collector: kotlinx.coroutines.flow.FlowCollector<List<TableSummary>>): Nothing {
                source.collect { entityMap ->
                    collector.emit(entityMap.values.map { it.toDomainModel() })
                }
            }
        }

    override suspend fun updateCurrentTable() {
        val prevTable = snuttStorage.lastViewedTable.get().value
            ?: return
        val response = api.get_v1_tables__timetableId(prevTable.id)
        snuttStorage.lastViewedTable.update(response.toLocalEntity().toOptional())
    }

    override suspend fun fetchAndSelectDefaultTable(): Result<Unit> = try {
        val response = api.get_v1_tables_recent()
        snuttStorage.lastViewedTable.update(response.toLocalEntity().toOptional())
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun fetchTableList(): Result<Unit> {
        try {
            val response = api.get_v1_tables()
            snuttStorage.tableMap.update(response.associate { it._id to it.toLocalEntity() })
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun fetchAndSelectTable(id: String): Result<Unit> = try {
        val response = api.get_v1_tables__timetableId(id)
        snuttStorage.lastViewedTable.update(response.toLocalEntity().toOptional())
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun getTableById(id: String): Result<Table> {
        try {
            val dto = api.get_v1_tables__timetableId(id)
            return Result.Success(dto.toDomain())
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun createAndSelectTable(courseBook: CourseBook, title: String): Result<Unit> {
        try {
            val response = api.post_v1_tables(
                body = TimetableAddRequestDto(
                    year = courseBook.year.toInt(),
                    semester = courseBook.semester.toInt(),
                    title = title,
                ),
            )
            // FIXME: 데이터 레이어 갈아엎을 때 이 암묵적인 동작도 어떻게 좀 하기
            snuttStorage.tableMap.update(response.associate { it._id to it.toLocalEntity() })
            response
                .firstOrNull { it.year.toLong() == courseBook.year && it.semester.toLong() == courseBook.semester && it.title == title }
                ?.let {
                    fetchAndSelectTable(it._id)
                }

            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun updateTableName(table: TableSummary, newTitle: String): Result<Unit> {
        try {
            val response = api.put_v1_tables__timetableId(
                timetableId = table.id,
                body = TimetableModifyRequestDto(title = newTitle),
            )
            // FIXME: 데이터 레이어 갈아엎을 때 이 암묵적인 동작도 어떻게 좀 하기
            snuttStorage.tableMap.update(response.associate { it._id to it.toLocalEntity() })
            val prev = snuttStorage.lastViewedTable.get().value
            snuttStorage.lastViewedTable.update(
                if (prev?.id == table.id) {
                    prev.copy(title = newTitle).toOptional()
                } else {
                    prev.toOptional()
                },
            )

            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun setPrimaryTable(table: TableSummary): Result<Unit> {
        try {
            api.post_v1_tables__timetableId_primary(table.id)
            refreshTableListAndCurrentTable()
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun unsetPrimaryTable(table: TableSummary): Result<Unit> {
        try {
            api.delete_v1_tables__timetableId_primary(table.id)
            refreshTableListAndCurrentTable()
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    private suspend fun refreshTableListAndCurrentTable() {
        val tableListResponse = api.get_v1_tables()
        snuttStorage.tableMap.update(tableListResponse.associate { it._id to it.toLocalEntity() })

        val prevTable = snuttStorage.lastViewedTable.get().value ?: return
        val currentTableResponse = api.get_v1_tables__timetableId(prevTable.id)
        snuttStorage.lastViewedTable.update(currentTableResponse.toLocalEntity().toOptional())
    }

    override suspend fun deleteTable(table: TableSummary): Result<Unit> {
        try {
            val response = api.delete_v1_tables__timetableId(table.id)
            // FIXME: 데이터 레이어 수정
            snuttStorage.tableMap.update(response.associate { it._id to it.toLocalEntity() })

            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun copyTable(table: TableSummary): Result<Unit> {
        try {
            val response = api.post_v1_tables__timetableId_copy(table.id)
            snuttStorage.tableMap.update(response.associate { it._id to it.toLocalEntity() })
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun updateTableTheme(tableId: String, code: Int): Result<Unit> = try {
        val response = api.put_v1_tables__timetableId_theme(tableId, TimetableModifyThemeRequestDto(theme = code))
        val prev = snuttStorage.lastViewedTable.get().value
        snuttStorage.lastViewedTable.update(
            if (prev?.id == tableId) {
                response.toLocalEntity().toOptional()
            } else {
                prev.toOptional()
            },
        )
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun updateTableTheme(tableId: String, themeId: String): Result<Unit> = try {
        val response = api.put_v1_tables__timetableId_theme(tableId, TimetableModifyThemeRequestDto(themeId = themeId))
        val prev = snuttStorage.lastViewedTable.get().value
        snuttStorage.lastViewedTable.update(
            if (prev?.id == tableId) {
                response.toLocalEntity().toOptional()
            } else {
                prev.toOptional()
            },
        )
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun getTimetableReminders(timetableId: String): Result<TimetableLectureReminders> {
        try {
            val timetableReminders = handwrittenApi._getTimetableReminders(timetableId)
            val reminderTable = api.get_v1_tables__timetableId(timetableId)
            val lecturesWithReminderOption = timetableReminders.map { it.toDomain() }
            val result = reminderTable.lecture_list.map { lecture ->
                val lectureId = requireNotNull(lecture._id)
                val matchingOption = lecturesWithReminderOption.find { it.lectureId == lectureId }
                LectureWithReminderOption(
                    lectureId = lectureId,
                    lectureTitle = lecture.course_title,
                    lectureReminderOffset = matchingOption?.lectureReminderOffset
                        ?: LectureReminderOffset.NONE,
                )
            }
            return Result.Success(TimetableLectureReminders(timetableId, result))
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getTimetableLectureReminder(
        timetableId: String,
        lectureId: String,
    ): Result<LectureWithReminderOption> {
        try {
            val result = handwrittenApi._getTimetableLectureReminder(timetableId, lectureId)
            return Result.Success(result.toDomain())
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun updateTimetableLectureReminder(
        timetableId: String,
        lectureId: String,
        offset: LectureReminderOffset,
    ): Result<LectureWithReminderOption> {
        try {
            val result = handwrittenApi._putTimetableLectureReminder(timetableId, lectureId, PutTimetableLectureReminderParams(offset.toOffsetString())).toDomain()
            return Result.Success(result)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }
}
