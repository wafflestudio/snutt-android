// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TimetableThemeDto(
    val id: String? = null,
    val userId: String,
    /** 허용 값: 0, 1, 2, 3, 4, 5 */
    val theme: Int,
    val name: String,
    val colors: List<ColorSet>? = null,
    val isDefault: Boolean,
    val isCustom: Boolean,
    val origin: ThemeOrigin? = null,
    val status: TimetableThemeDto.Status,
    val publishInfo: ThemeMarketInfoDto? = null,
) {
    enum class Status {
        BASIC,
        DOWNLOADED,
        PUBLISHED,
        PRIVATE,

        /** 스펙에 없는 값. [addGeneratedEnumAdapters] 로 등록한 adapter 가 모르는 값을 이 상수로 읽는다. */
        UNKNOWN,
    }
}
