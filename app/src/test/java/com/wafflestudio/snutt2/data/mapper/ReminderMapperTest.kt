package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.di.ApplicationModule
import com.wafflestudio.snutt2.domain.model.LectureReminderOffset
import com.wafflestudio.snutt2.domain.model.LectureWithReminderOption
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureReminderDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureReminderModifyRequestDto
import org.junit.Test
import kotlin.test.assertEquals

class ReminderMapperTest {

    private val moshi = ApplicationModule.provideMoshi()
    private val adapter = moshi.adapter(TimetableLectureReminderDto::class.java)

    private fun offsetOf(option: String): LectureReminderOffset = adapter.fromJson("""{"timetableLectureId":"l1","courseTitle":"t","option":"$option"}""")!!.toDomain().lectureReminderOffset

    @Test
    fun `option 을 도메인 offset 으로 바꾼다`() {
        assertEquals(
            LectureWithReminderOption("l1", "t", LectureReminderOffset.AT_START_TIME),
            adapter.fromJson("""{"timetableLectureId":"l1","courseTitle":"t","option":"ZERO_MINUTE"}""")!!.toDomain(),
        )
        assertEquals(LectureReminderOffset.NONE, offsetOf("NONE"))
        assertEquals(LectureReminderOffset.TEN_MINUTES_BEFORE, offsetOf("TEN_MINUTES_BEFORE"))
        assertEquals(LectureReminderOffset.TEN_MINUTES_AFTER, offsetOf("TEN_MINUTES_AFTER"))
    }

    @Test
    fun `모르는 option 은 NONE 이다`() {
        assertEquals(LectureReminderOffset.NONE, offsetOf("ONE_HOUR_BEFORE"))
    }

    @Test
    fun `요청 option 은 서버 값으로 보낸다`() {
        val requestAdapter = moshi.adapter(TimetableLectureReminderModifyRequestDto::class.java)
        assertEquals(
            listOf("NONE", "TEN_MINUTES_BEFORE", "ZERO_MINUTE", "TEN_MINUTES_AFTER").map { """{"option":"$it"}""" },
            listOf(
                LectureReminderOffset.NONE,
                LectureReminderOffset.TEN_MINUTES_BEFORE,
                LectureReminderOffset.AT_START_TIME,
                LectureReminderOffset.TEN_MINUTES_AFTER,
            ).map { requestAdapter.toJson(it.toModifyRequestDto()) },
        )
    }
}
