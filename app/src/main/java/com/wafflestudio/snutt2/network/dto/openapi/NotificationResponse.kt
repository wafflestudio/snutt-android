// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class NotificationResponse(
    val _id: String? = null,
    val user_id: String? = null,
    val title: String,
    val message: String,
    /** 허용 값: 0, 1, 2, 3, 4, 5, 6, 7 */
    val type: Int,
    val deeplink: String? = null,
    val created_at: String,
)
