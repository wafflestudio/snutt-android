package com.wafflestudio.snutt2.network.v2

import com.wafflestudio.snutt2.fake.FakeV2TokenRemote
import com.wafflestudio.snutt2.fake.FakeV2TokenStorage
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class V2AuthInterceptorTest {

    private lateinit var fakeStorage: FakeV2TokenStorage
    private lateinit var fakeRemote: FakeV2TokenRemote

    /** 서버가 받은 요청의 Authorization 헤더. 헤더가 없으면 null. */
    private lateinit var receivedAuthorizations: MutableList<String?>

    @Before
    fun setup() {
        fakeStorage = FakeV2TokenStorage()
        fakeRemote = FakeV2TokenRemote()
        receivedAuthorizations = mutableListOf()
    }

    /** [responseCodes] 를 순서대로 응답하는 서버에 요청을 보내고 최종 응답 코드를 돌려준다. */
    private fun execute(vararg responseCodes: Int): Int {
        val codes = responseCodes.iterator()
        val server = Interceptor { chain ->
            receivedAuthorizations += chain.request().header(V2AuthInterceptor.HEADER_NAME)
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(codes.next())
                .message("")
                .body("".toResponseBody())
                .build()
        }
        return OkHttpClient.Builder()
            .addInterceptor(V2AuthInterceptor(V2TokenManager(fakeStorage, fakeRemote)))
            .addInterceptor(server)
            .build()
            .newCall(Request.Builder().url("https://example.com/v2/evaluations/me").build())
            .execute()
            .use { it.code }
    }

    @Test
    fun `토큰이 있으면 Bearer 로 붙여 보낸다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")

        execute(200)

        assertEquals(listOf<String?>("Bearer access-1"), receivedAuthorizations)
    }

    @Test
    fun `로그아웃 상태면 토큰 없이 보낸다`() {
        fakeStorage.legacyToken = ""
        fakeStorage.tokens = null

        execute(401)

        assertEquals(listOf<String?>(null), receivedAuthorizations)
    }

    @Test
    fun `서버가 토큰을 거부하면 갱신한 토큰으로 다시 보낸다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        execute(401, 200)

        assertEquals(listOf<String?>("Bearer access-1", "Bearer access-2"), receivedAuthorizations)
    }

    @Test
    fun `갱신한 토큰으로 다시 보낸 응답을 돌려준다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        assertEquals(200, execute(401, 200))
    }

    @Test
    fun `토큰을 갱신할 수 없으면 다시 보내지 않고 거부 응답을 돌려준다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = null
        fakeRemote.refreshError = V2TokenRejectedException()
        fakeRemote.exchangeResult = null
        fakeRemote.exchangeError = V2TokenRejectedException()

        assertEquals(401, execute(401))
    }

    @Test
    fun `갱신한 토큰도 거부되면 더 보내지 않는다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        execute(401, 401)

        assertEquals(listOf<String?>("Bearer access-1", "Bearer access-2"), receivedAuthorizations)
    }

    @Test
    fun `인증 거부가 아닌 실패는 다시 보내지 않는다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        execute(403)

        assertEquals(listOf<String?>("Bearer access-1"), receivedAuthorizations)
    }
}
