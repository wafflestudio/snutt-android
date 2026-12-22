package com.wafflestudio.snutt2.network.error

import com.wafflestudio.snutt2.di.ApplicationModule
import com.wafflestudio.snutt2.lib.serializer.MoshiSerializer
import com.wafflestudio.snutt2.network.api.v2openapi.SNUTTV2Api
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import kotlin.test.assertFailsWith

/** 실패 응답의 본문 형식(v1 errcode, v2 problem details)에 따라 어떤 예외가 되는지. */
class ErrorParsingCallAdapterTest {

    private val moshi = ApplicationModule.provideMoshi()

    /** 항상 [code] 와 [body] 로 응답하는 서버를 보는 API. */
    private fun apiRespondingWith(code: Int, body: String): SNUTTV2Api {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        return Retrofit.Builder()
            .client(client)
            .baseUrl("https://example.com/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .addCallAdapterFactory(ErrorParsingCallAdapterFactory(MoshiSerializer(moshi)))
            .build()
            .create(SNUTTV2Api::class.java)
    }

    @Test
    fun `v2 problem details 본문은 상태 코드와 type 을 담은 ProblemHttpException 이 된다`() = runTest {
        val api = apiRespondingWith(
            code = 409,
            body = """{"detail":"이미 좋아요한 강의평입니다","status":409,"title":"좋아요 실패","type":"/problems/duplicate-evaluation-like"}""",
        )

        val exception = assertFailsWith<ProblemHttpException> { api.get_v2_evaluations_tags() }

        assertEquals(
            409 to ProblemDetailDto(type = "/problems/duplicate-evaluation-like", title = "좋아요 실패", detail = "이미 좋아요한 강의평입니다"),
            exception.status to exception.problem,
        )
    }

    @Test
    fun `problem details 의 type 에서 에러 이름을 읽는다`() {
        assertEquals("duplicate-evaluation-like", ProblemDetailDto(type = "/problems/duplicate-evaluation-like", title = null, detail = null).typeName)
    }

    @Test
    fun `분류되지 않은 problem details 는 에러 이름이 없다`() {
        assertEquals(null, ProblemDetailDto(type = "about:blank", title = null, detail = null).typeName)
    }

    @Test
    fun `v1 errcode 본문은 그대로 ErrorParsedHttpException 이 된다`() = runTest {
        val api = apiRespondingWith(
            code = 403,
            body = """{"errcode":8194,"message":"wrong token","displayMessage":"다시 로그인해 주세요"}""",
        )

        val exception = assertFailsWith<ErrorParsedHttpException> { api.get_v2_evaluations_tags() }

        assertEquals(8194, exception.body.code)
    }

    @Test
    fun `알 수 없는 형식의 본문은 HttpException 이 된다`() = runTest {
        val api = apiRespondingWith(code = 502, body = "<html>Bad Gateway</html>")

        val exception = assertFailsWith<HttpException> { api.get_v2_evaluations_tags() }

        assertEquals(502, exception.code())
    }
}
