// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TimetableBriefDto(
    val _id: String,
    val year: Int,
    val semester: Int,
    val title: String,
    val isPrimary: Boolean,
    val updated_at: String,
    val total_credit: Long,
)
