// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CustomTimetableLectureAddLegacyRequestDto(
    val course_title: String,
    val instructor: String? = null,
    val credit: Long? = null,
    val class_time_json: List<ClassPlaceAndTimeLegacyRequestDto>,
    val remark: String? = null,
    val color: ColorSet? = null,
    val colorIndex: Int? = null,
    val is_forced: Boolean,
)
