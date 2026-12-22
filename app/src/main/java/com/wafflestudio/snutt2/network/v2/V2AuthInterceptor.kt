package com.wafflestudio.snutt2.network.v2

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import javax.inject.Inject
import javax.inject.Singleton

/**
 * v2 API 요청에 access token 을 붙인다. 서버가 토큰을 거부(401)하면 토큰을 새로 마련해 한 번만 다시 보낸다.
 * 토큰을 마련할 수 없으면 토큰 없이 보내고, 서버의 인증 에러 응답을 그대로 돌려준다.
 */
@Singleton
class V2AuthInterceptor @Inject constructor(
    private val tokenManager: V2TokenManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = tokenManager.accessToken() ?: return chain.proceed(request)
        val response = chain.proceed(request.withBearer(token))
        if (response.code != HTTP_UNAUTHORIZED) return response
        val renewed = tokenManager.renew(token) ?: return response
        response.close()
        return chain.proceed(request.withBearer(renewed))
    }

    private fun Request.withBearer(token: String): Request = newBuilder().header(HEADER_NAME, "Bearer $token").build()

    companion object {
        const val HEADER_NAME = "Authorization"
    }
}
