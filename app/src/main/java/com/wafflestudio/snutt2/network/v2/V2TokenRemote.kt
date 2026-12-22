package com.wafflestudio.snutt2.network.v2

import com.wafflestudio.snutt2.network.api.v2openapi.SNUTTV2Api
import com.wafflestudio.snutt2.network.dto.v2openapi.LegacyTokenExchangeRequest
import com.wafflestudio.snutt2.network.dto.v2openapi.RefreshRequest
import com.wafflestudio.snutt2.network.dto.v2openapi.TokenResponse
import com.wafflestudio.snutt2.network.error.ProblemHttpException
import kotlinx.coroutines.runBlocking
import retrofit2.HttpException
import java.io.IOException
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED

data class V2IssuedTokens(
    val accessToken: String,
    val refreshToken: String,
)

/** 서버가 내민 토큰(v1 토큰 또는 refresh token)을 거부했다. 그 토큰으로는 더 시도해도 소용없다. */
class V2TokenRejectedException : Exception()

/**
 * 토큰 요청이 거부가 아닌 다른 이유(플랫폼 키 오류, 서버 장애 등)로 실패했다. [failure] 가 실제 실패다.
 * OkHttp interceptor 는 IOException 만 던질 수 있어서 감싼다.
 */
class V2TokenRequestFailedException(val failure: Exception) : IOException(failure)

/** v2 토큰을 발급받는 서버 호출. OkHttp 스레드에서 부르므로 블로킹이다. */
interface V2TokenRemote {
    /**
     * @throws V2TokenRejectedException 서버가 [legacyToken] 을 거부함
     * @throws IOException 그 밖의 실패
     */
    fun exchange(legacyToken: String): V2IssuedTokens

    /**
     * @throws V2TokenRejectedException 서버가 [refreshToken] 을 거부함
     * @throws IOException 그 밖의 실패
     */
    fun refresh(refreshToken: String): V2IssuedTokens
}

/** [api] 는 토큰을 붙이지 않는 클라이언트로 만든 것이어야 한다(토큰을 얻으려고 토큰을 요구하면 안 된다). */
class V2TokenRemoteImpl(
    private val api: SNUTTV2Api,
) : V2TokenRemote {

    override fun exchange(legacyToken: String): V2IssuedTokens = request { api.post_v2_auth_token_exchange(LegacyTokenExchangeRequest(legacyToken)) }

    override fun refresh(refreshToken: String): V2IssuedTokens = request { api.post_v2_auth_refresh(RefreshRequest(refreshToken)) }

    private fun request(call: suspend () -> TokenResponse): V2IssuedTokens = runBlocking {
        try {
            call().let { V2IssuedTokens(accessToken = it.accessToken, refreshToken = it.refreshToken) }
        } catch (e: ProblemHttpException) {
            throw if (e.status == HTTP_UNAUTHORIZED) V2TokenRejectedException() else V2TokenRequestFailedException(e)
        } catch (e: HttpException) {
            throw if (e.code() == HTTP_UNAUTHORIZED) V2TokenRejectedException() else V2TokenRequestFailedException(e)
        }
    }
}
