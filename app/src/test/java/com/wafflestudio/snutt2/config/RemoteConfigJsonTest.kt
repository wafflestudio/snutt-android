package com.wafflestudio.snutt2.config

import com.squareup.moshi.Types
import com.wafflestudio.snutt2.di.ApplicationModule
import org.junit.Test
import kotlin.test.assertEquals

/**
 * 생성 함수가 반환하는 `/v1/configs` 응답(`Map<String, Any?>`) 이 [RemoteConfigJson] 으로 읽히는지 검증한다.
 */
class RemoteConfigJsonTest {

    private val moshi = ApplicationModule.provideMoshi()
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
    )
    private val configAdapter = moshi.adapter(RemoteConfigJson::class.java)

    private fun parse(json: String): RemoteConfigJson? = configAdapter.fromJsonValue(mapAdapter.fromJson(json))

    @Test
    fun `config 응답 Map 을 키별 구조로 읽는다`() {
        val json = """
            {
              "vacancyNotificationBanner": {"visible": true},
              "vacancySugangSnuUrl": {"url": "https://sugang.snu.ac.kr"},
              "settingsBadge": {"new": ["테마"]},
              "disableMapFeature": true,
              "notice": {"visible": true, "title": "공지", "content": "내용"},
              "unusedKey": {"count": 3}
            }
        """.trimIndent()

        assertEquals(
            RemoteConfigJson(
                vacancyBannerConfig = RemoteConfigJson.VacancyBannerConfig(visible = true),
                vacancyUrlConfig = RemoteConfigJson.VacancyUrlConfig(url = "https://sugang.snu.ac.kr"),
                settingsBadgeConfig = RemoteConfigJson.SettingsBadgeConfig(new = listOf("테마")),
                disableMapFeature = true,
                noticeConfig = RemoteConfigJson.NoticeConfig(visible = true, title = "공지", content = "내용"),
            ),
            parse(json),
        )
    }

    @Test
    fun `없는 키는 기본값이다`() {
        assertEquals(RemoteConfigJson(), parse("{}"))
    }
}
