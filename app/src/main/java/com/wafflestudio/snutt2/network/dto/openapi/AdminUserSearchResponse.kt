// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AdminUserSearchResponse(
    val id: String,
    val email: String? = null,
    val isEmailVerified: Boolean? = null,
    val nickname: String,
    val localId: String? = null,
    val isAdmin: Boolean,
    val active: Boolean,
    val regDate: String,
    val lastLoginTimestamp: Long,
    val authProviders: List<AdminUserSearchResponse.AuthProviders>,
    val socialAccounts: SocialAccounts,
) {
    enum class AuthProviders {
        LOCAL,
        FACEBOOK,
        APPLE,
        GOOGLE,
        KAKAO,

        /** 스펙에 없는 값. [addGeneratedEnumAdapters] 로 등록한 adapter 가 모르는 값을 이 상수로 읽는다. */
        UNKNOWN,
    }
}
