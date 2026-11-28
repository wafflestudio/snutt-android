package com.wafflestudio.snutt2.data.tables

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.LectureReminderOffset
import com.wafflestudio.snutt2.domain.model.LectureWithReminderOption
import com.wafflestudio.snutt2.domain.model.Table
import com.wafflestudio.snutt2.domain.model.TableSummary
import com.wafflestudio.snutt2.domain.model.TimetableLectureReminders
import kotlinx.coroutines.flow.StateFlow

interface TableRepository {

    val currentTable: StateFlow<Table?>

    val currentSemesterPrimaryTable: StateFlow<Table?>

    val tableSummaryList: StateFlow<List<TableSummary>>

    suspend fun updateCurrentTable()

    suspend fun fetchAndSelectDefaultTable(): Result<Unit>

    suspend fun fetchTableList(): Result<Unit>

    suspend fun fetchAndSelectTable(id: String): Result<Unit>

    suspend fun getTableById(id: String): Result<Table>

    suspend fun createAndSelectTable(courseBook: CourseBook, title: String): Result<Unit>

    suspend fun updateTableName(table: TableSummary, newTitle: String): Result<Unit>

    suspend fun setPrimaryTable(table: TableSummary): Result<Unit>

    suspend fun unsetPrimaryTable(table: TableSummary): Result<Unit>

    suspend fun deleteTable(table: TableSummary): Result<Unit>

    suspend fun copyTable(table: TableSummary): Result<Unit>

    suspend fun updateTableTheme(tableId: String, code: Int): Result<Unit>

    suspend fun updateTableTheme(tableId: String, themeId: String): Result<Unit>

    suspend fun getTimetableReminders(timetableId: String): Result<TimetableLectureReminders>

    suspend fun getTimetableLectureReminder(
        timetableId: String,
        lectureId: String,
    ): Result<LectureWithReminderOption>

    suspend fun updateTimetableLectureReminder(
        timetableId: String,
        lectureId: String,
        offset: LectureReminderOffset,
    ): Result<LectureWithReminderOption>
}
