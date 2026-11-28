// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PopupResponse(
    val id: String,
    val key: String,
    val imageUri: String,
    /** Use imageUri instead */
    @Deprecated("서버 스펙에서 deprecated")
    val image_url: String,
    val linkUrl: String? = null,
    val hiddenDays: Int? = null,
    /** Use hiddenDays instead */
    @Deprecated("서버 스펙에서 deprecated")
    val hidden_days: Int? = null,
)
