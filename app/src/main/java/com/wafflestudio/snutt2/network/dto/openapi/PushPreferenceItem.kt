// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PushPreferenceItem(
    val type: PushPreferenceItem.Type,
    val isEnabled: Boolean,
) {
    enum class Type {
        NORMAL,
        LECTURE_UPDATE,
        VACANCY_NOTIFICATION,
        DIARY,
    }
}
