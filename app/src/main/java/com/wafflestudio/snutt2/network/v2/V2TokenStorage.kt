package com.wafflestudio.snutt2.network.v2

import com.wafflestudio.snutt2.storage.SNUTTStorage
import com.wafflestudio.snutt2.storage.model.V2TokensLocalEntity
import com.wafflestudio.snutt2.storage.model.toOptional
import javax.inject.Inject

data class V2Tokens(
    /** 이 토큰을 얻는 데 쓴 v1 토큰 */
    val legacyToken: String,
    val accessToken: String,
    val refreshToken: String,
)

/** v2 토큰을 보관하는 곳. */
interface V2TokenStorage {
    /** 지금 로그인한 계정의 v1 토큰. 로그아웃 상태면 빈 문자열. */
    val legacyToken: String

    var tokens: V2Tokens?
}

class PrefV2TokenStorage @Inject constructor(
    private val storage: SNUTTStorage,
) : V2TokenStorage {

    override val legacyToken: String get() = storage.accessToken.get()

    override var tokens: V2Tokens?
        get() = storage.v2Tokens.get().value?.let { V2Tokens(it.legacyToken, it.accessToken, it.refreshToken) }
        set(value) {
            storage.v2Tokens.update(value?.let { V2TokensLocalEntity(it.legacyToken, it.accessToken, it.refreshToken) }.toOptional())
        }
}
