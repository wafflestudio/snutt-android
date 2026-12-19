// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ClassPlaceAndTimeLegacyDto(
    /** 허용 값: 0, 1, 2, 3, 4, 5, 6 */
    val day: Int,
    val place: String? = null,
    val startMinute: Int,
    val endMinute: Int,
    val start_time: String,
    val end_time: String,
    val len: Double,
    val start: Double,
)
