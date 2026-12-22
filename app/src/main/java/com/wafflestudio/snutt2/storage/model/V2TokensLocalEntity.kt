package com.wafflestudio.snutt2.storage.model

import com.squareup.moshi.JsonClass

/** v2 API 토큰과, 그것을 얻는 데 쓴 v1 토큰. v1 토큰이 바뀌면(다른 계정 로그인 등) 버린다. */
@JsonClass(generateAdapter = true)
data class V2TokensLocalEntity(
    val legacyToken: String,
    val accessToken: String,
    val refreshToken: String,
)
