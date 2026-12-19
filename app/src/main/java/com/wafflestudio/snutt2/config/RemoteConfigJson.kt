package com.wafflestudio.snutt2.config

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * `GET /v1/configs` 응답을 클라이언트가 정한 구조로 읽는 파싱 모델.
 *
 * 서버는 config 값의 구조를 모르고 그대로 전달하므로 스펙에 타입이 없다(생성 함수는 `Map<String, Any?>` 를 반환한다).
 * 키별 구조와 기본값은 클라이언트가 정하며, [RemoteConfigImpl] 밖으로 노출하지 않는다.
 */
@JsonClass(generateAdapter = true)
data class RemoteConfigJson(
    @param:Json(name = "vacancyNotificationBanner") val vacancyBannerConfig: VacancyBannerConfig = VacancyBannerConfig(
        false,
    ),
    @param:Json(name = "vacancySugangSnuUrl") val vacancyUrlConfig: VacancyUrlConfig = VacancyUrlConfig(),
    @param:Json(name = "settingsBadge") val settingsBadgeConfig: SettingsBadgeConfig = SettingsBadgeConfig(),
    @param:Json(name = "disableMapFeature") val disableMapFeature: Boolean? = null,
    @param:Json(name = "notice") val noticeConfig: NoticeConfig? = null,
) {
    @JsonClass(generateAdapter = true)
    data class SettingsBadgeConfig(
        @param:Json(name = "new") val new: List<String> = emptyList(),
    )

    @JsonClass(generateAdapter = true)
    data class VacancyBannerConfig(
        @param:Json(name = "visible") val visible: Boolean = false,
    )

    @JsonClass(generateAdapter = true)
    data class VacancyUrlConfig(
        @param:Json(name = "url") val url: String? = null,
    )

    @JsonClass(generateAdapter = true)
    data class NoticeConfig(
        @param:Json(name = "visible") val visible: Boolean = false,
        @param:Json(name = "title") val title: String? = null,
        @param:Json(name = "content") val content: String? = null,
    )
}
