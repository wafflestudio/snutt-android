// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserLegacyDto(
    val isAdmin: Boolean,
    val regDate: String,
    val notificationCheckedAt: String,
    val email: String? = null,
    val local_id: String? = null,
    val fb_name: String? = null,
)
