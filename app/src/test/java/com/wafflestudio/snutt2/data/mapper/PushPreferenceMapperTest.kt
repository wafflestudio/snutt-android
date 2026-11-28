package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.di.ApplicationModule
import com.wafflestudio.snutt2.domain.model.PushPreferences
import com.wafflestudio.snutt2.network.dto.openapi.PushPreferenceDto
import org.junit.Test
import kotlin.test.assertEquals

class PushPreferenceMapperTest {

    private val adapter = ApplicationModule.provideMoshi().adapter(PushPreferenceDto::class.java)

    @Test
    fun `모르는 type 항목은 무시하고 나머지를 읽는다`() {
        val json = """
            {"pushPreferences":[
              {"type":"NORMAL","isEnabled":false},
              {"type":"LECTURE_UPDATE","isEnabled":false},
              {"type":"SOMETHING_NEW","isEnabled":false},
              {"type":"DIARY","isEnabled":false}
            ]}
        """.trimIndent()

        assertEquals(
            PushPreferences(lectureUpdate = false, vacancyNotification = true, lectureDiary = false),
            adapter.fromJson(json)!!.toDomain(),
        )
    }

    @Test
    fun `요청은 세 type 을 보낸다`() {
        val json = adapter.toJson(PushPreferences(lectureUpdate = true, vacancyNotification = false, lectureDiary = true).toDto())

        assertEquals(
            """{"pushPreferences":[{"type":"LECTURE_UPDATE","isEnabled":true},{"type":"VACANCY_NOTIFICATION","isEnabled":false},{"type":"DIARY","isEnabled":true}]}""",
            json,
        )
    }
}
