package com.wafflestudio.snutt2.network.dto.openapi

import com.wafflestudio.snutt2.di.ApplicationModule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * 운영 Moshi([ApplicationModule.provideMoshi]) 가 생성 enum 의 모르는 값을 `UNKNOWN` 으로 읽는지 검증한다.
 * 서버가 enum 값을 추가해도 이미 설치된 앱이 그 응답 전체를 파싱하지 못하면 안 된다.
 */
class GeneratedEnumAdaptersTest {

    private val moshi = ApplicationModule.provideMoshi()

    @Test
    fun `모르는 enum 값은 UNKNOWN 으로 읽고 나머지 응답은 그대로 파싱한다`() {
        val json = """
            {"pushPreferences":[
              {"type":"LECTURE_UPDATE","isEnabled":false},
              {"type":"SOMETHING_NEW","isEnabled":true}
            ]}
        """.trimIndent()

        val dto = moshi.adapter(PushPreferenceDto::class.java).fromJson(json)

        assertEquals(
            PushPreferenceDto(
                listOf(
                    PushPreferenceItem(PushPreferenceItem.Type.LECTURE_UPDATE, false),
                    PushPreferenceItem(PushPreferenceItem.Type.UNKNOWN, true),
                ),
            ),
            dto,
        )
    }

    @Test
    fun `응답 최상위 DTO 의 모르는 enum 값도 UNKNOWN 으로 읽는다`() {
        val json = """{"timetableLectureId":"l1","courseTitle":"t","option":"ONE_HOUR_BEFORE"}"""

        val dto = moshi.adapter(TimetableLectureReminderDto::class.java).fromJson(json)

        assertEquals(TimetableLectureReminderDto("l1", "t", TimetableLectureReminderDto.Option.UNKNOWN), dto)
    }

    @Test
    fun `알려진 값의 직렬화와 null 은 그대로다`() {
        val adapter = moshi.adapter(TimetableLectureReminderModifyRequestDto.Option::class.java)

        assertEquals("\"ZERO_MINUTE\"", adapter.toJson(TimetableLectureReminderModifyRequestDto.Option.ZERO_MINUTE))
        assertEquals(TimetableLectureReminderModifyRequestDto.Option.ZERO_MINUTE, adapter.fromJson("\"ZERO_MINUTE\""))
        assertNull(adapter.fromJson("null"))
    }
}
