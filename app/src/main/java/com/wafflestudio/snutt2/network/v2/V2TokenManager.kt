package com.wafflestudio.snutt2.network.v2

import javax.inject.Inject
import javax.inject.Singleton

/**
 * v2 API 의 access token 을 마련한다.
 *
 * 앱의 로그인은 아직 v1 이라 v1 토큰만 받는다. v2 토큰은 그 v1 토큰을 서버에서 교환해 얻고,
 * 만료되면 refresh token 으로 갱신한다. refresh token 도 거부되면 v1 토큰으로 다시 교환한다.
 * v1 토큰까지 거부되면 로그인이 풀린 것이므로 토큰 없이 둔다(요청은 인증 에러로 끝난다).
 *
 * 여러 요청이 동시에 와도 교환·갱신은 한 번만 하도록 모든 메서드를 직렬화한다.
 */
@Singleton
class V2TokenManager @Inject constructor(
    private val storage: V2TokenStorage,
    private val remote: V2TokenRemote,
) {
    /**
     * 요청에 붙일 access token. 없으면 v1 토큰으로 교환해 온다.
     * 로그아웃 상태이거나 서버가 v1 토큰을 거부하면 null.
     *
     * @throws java.io.IOException 교환 요청이 거부가 아닌 이유로 실패함
     */
    @Synchronized
    fun accessToken(): String? {
        val legacyToken = storage.legacyToken
        if (legacyToken.isEmpty()) return null
        storage.tokens?.takeIf { it.legacyToken == legacyToken }?.let { return it.accessToken }
        return exchange(legacyToken)
    }

    /**
     * 서버가 [rejectedAccessToken] 을 거부(만료 등)했을 때 새 access token 을 마련한다.
     * 다른 요청이 이미 갱신해 두었으면 그것을 돌려준다. 새로 얻을 수 없으면 null.
     *
     * @throws java.io.IOException 갱신 요청이 거부가 아닌 이유로 실패함
     */
    @Synchronized
    fun renew(rejectedAccessToken: String): String? {
        val legacyToken = storage.legacyToken
        if (legacyToken.isEmpty()) return null
        val current = storage.tokens?.takeIf { it.legacyToken == legacyToken }
        if (current != null && current.accessToken != rejectedAccessToken) return current.accessToken
        if (current != null) {
            try {
                return save(legacyToken, remote.refresh(current.refreshToken))
            } catch (_: V2TokenRejectedException) {
                // refresh token 도 만료됐다. v1 토큰으로 다시 교환한다.
            }
        }
        return exchange(legacyToken)
    }

    private fun exchange(legacyToken: String): String? = try {
        save(legacyToken, remote.exchange(legacyToken))
    } catch (_: V2TokenRejectedException) {
        storage.tokens = null
        null
    }

    private fun save(legacyToken: String, issued: V2IssuedTokens): String {
        storage.tokens = V2Tokens(legacyToken = legacyToken, accessToken = issued.accessToken, refreshToken = issued.refreshToken)
        return issued.accessToken
    }
}
