package com.wafflestudio.snutt2.network.error

import com.wafflestudio.snutt2.domain.DuplicateReview
import com.wafflestudio.snutt2.domain.EmailNotVerified
import com.wafflestudio.snutt2.domain.NoUserToken
import com.wafflestudio.snutt2.domain.ReviewNotFound
import com.wafflestudio.snutt2.domain.ServerFault
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.WrongUserToken
import com.wafflestudio.snutt2.network.v2.V2TokenRequestFailedException
import org.junit.Assert.assertEquals
import org.junit.Test

/** v2 API 에러(problem details)를 도메인 에러로 바꾸는 규칙. */
class ProblemErrorMappingTest {

    private fun problem(status: Int, type: String?, title: String? = "제목", detail: String? = "메시지") = ProblemHttpException(status, ProblemDetailDto(type = type, title = title, detail = detail))

    @Test
    fun `토큰이 없다는 에러는 NoUserToken 이 된다`() {
        assertEquals(NoUserToken("제목", "메시지"), problem(401, "/problems/missing-access-token").toDomainError())
    }

    @Test
    fun `토큰이 잘못됐다는 에러는 WrongUserToken 이 된다`() {
        assertEquals(WrongUserToken("제목", "메시지"), problem(401, "/problems/invalid-access-token").toDomainError())
    }

    @Test
    fun `토큰이 만료됐다는 에러는 WrongUserToken 이 된다`() {
        assertEquals(WrongUserToken("제목", "메시지"), problem(401, "/problems/expired-access-token").toDomainError())
    }

    @Test
    fun `이메일 미인증 에러는 EmailNotVerified 가 된다`() {
        assertEquals(EmailNotVerified("제목", "메시지"), problem(403, "/problems/email-not-verified").toDomainError())
    }

    @Test
    fun `강의평 중복 에러는 DuplicateReview 가 된다`() {
        assertEquals(DuplicateReview("제목", "메시지"), problem(409, "/problems/duplicate-evaluation").toDomainError())
    }

    @Test
    fun `없는 강의평 에러는 ReviewNotFound 가 된다`() {
        assertEquals(ReviewNotFound("제목", "메시지"), problem(404, "/problems/evaluation-not-found").toDomainError())
    }

    @Test
    fun `따로 다루지 않는 에러는 서버 메시지를 담은 Unknown 이 된다`() {
        assertEquals(
            Unknown("강의평 내용 부족", "강의평은 20자 이상 작성해 주세요"),
            problem(400, "/problems/evaluation-content-too-short", title = "강의평 내용 부족", detail = "강의평은 20자 이상 작성해 주세요").toDomainError(),
        )
    }

    @Test
    fun `플랫폼 키 오류는 인증 에러가 아니라 Unknown 이 된다`() {
        assertEquals(
            Unknown("로그인 실패", "API 키가 잘못되었습니다"),
            problem(403, "/problems/wrong-api-key", title = "로그인 실패", detail = "API 키가 잘못되었습니다").toDomainError(),
        )
    }

    @Test
    fun `서버가 분류하지 못한 5xx 에러는 ServerFault 가 된다`() {
        assertEquals(ServerFault("", "잠시 후 다시 시도해주세요"), problem(500, "about:blank", title = null, detail = "잠시 후 다시 시도해주세요").toDomainError())
    }

    @Test
    fun `제목과 메시지가 없으면 빈 문자열로 둔다`() {
        assertEquals(Unknown("", ""), problem(400, type = null, title = null, detail = null).toDomainError())
    }

    @Test
    fun `토큰 요청 실패는 네트워크 에러가 아니라 실제 실패로 바꾼다`() {
        val failure = V2TokenRequestFailedException(problem(403, "/problems/wrong-api-key", title = "로그인 실패", detail = "API 키가 잘못되었습니다"))

        assertEquals(Unknown("로그인 실패", "API 키가 잘못되었습니다"), failure.toDomainError())
    }
}
