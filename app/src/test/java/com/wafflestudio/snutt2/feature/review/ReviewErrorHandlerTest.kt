package com.wafflestudio.snutt2.feature.review

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewPagingException
import com.wafflestudio.snutt2.domain.EmailNotVerified
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.WrongUserToken
import com.wafflestudio.snutt2.fake.FakeDisplayMessageResolver
import com.wafflestudio.snutt2.fake.FakeUserRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException
import com.wafflestudio.snutt2.domain.Nothing as Cancelled

class ReviewErrorHandlerTest {

    private lateinit var fakeUserRepository: FakeUserRepository
    private lateinit var fakeDisplayMessageResolver: FakeDisplayMessageResolver
    private lateinit var errorHandler: ReviewErrorHandler

    @Before
    fun setup() {
        fakeUserRepository = FakeUserRepository()
        fakeDisplayMessageResolver = FakeDisplayMessageResolver()
        errorHandler = ReviewErrorHandler(fakeUserRepository, fakeDisplayMessageResolver)
    }

    // region resolve(DomainError)

    @Test
    fun `일반 에러는 메시지를 담은 ShowToast가 된다`() = runTest {
        assertEquals(
            ReviewErrorAction.ShowToast("서버 에러"),
            errorHandler.resolve(Unknown(displayTitle = "", displayMessage = "서버 에러")),
        )
    }

    @Test
    fun `취소된 요청은 할 일이 없다`() = runTest {
        assertNull(errorHandler.resolve(Cancelled(displayTitle = "", displayMessage = "취소")))
    }

    @Test
    fun `이메일 미인증이면 NavigateEmailVerification이 된다`() = runTest {
        assertEquals(
            ReviewErrorAction.NavigateEmailVerification,
            errorHandler.resolve(EmailNotVerified(displayTitle = "", displayMessage = "이메일 인증이 필요합니다")),
        )
    }

    @Test
    fun `인증 에러면 메시지를 담은 LoggedOut이 된다`() = runTest {
        fakeUserRepository.postForceLogoutResult = Result.Success(Unit)

        assertEquals(
            ReviewErrorAction.LoggedOut("인증 만료"),
            errorHandler.resolve(WrongUserToken(displayTitle = "", displayMessage = "인증 만료")),
        )
    }

    @Test
    fun `인증 에러면 강제 로그아웃한다`() = runTest {
        fakeUserRepository.postForceLogoutResult = Result.Success(Unit)

        errorHandler.resolve(WrongUserToken(displayTitle = "", displayMessage = "인증 만료"))

        assertEquals(true, fakeUserRepository.postForceLogoutCalled)
    }

    @Test
    fun `인증 에러가 두 번째로 오면 할 일이 없다`() = runTest {
        fakeUserRepository.postForceLogoutResult = Result.Success(Unit)
        errorHandler.resolve(WrongUserToken(displayTitle = "", displayMessage = "인증 만료"))

        assertNull(errorHandler.resolve(WrongUserToken(displayTitle = "", displayMessage = "인증 만료")))
    }

    @Test
    fun `인증 에러가 여러 번 와도 강제 로그아웃은 한 번만 한다`() = runTest {
        fakeUserRepository.postForceLogoutResult = Result.Success(Unit)

        errorHandler.resolve(WrongUserToken(displayTitle = "", displayMessage = "인증 만료"))
        errorHandler.resolve(WrongUserToken(displayTitle = "", displayMessage = "인증 만료"))

        assertEquals(1, fakeUserRepository.postForceLogoutCallCount)
    }

    // endregion

    // region resolve(Throwable)

    @Test
    fun `강의평 페이징 실패는 감싼 에러로 처리한다`() = runTest {
        assertEquals(
            ReviewErrorAction.ShowToast("서버 에러"),
            errorHandler.resolve(ReviewPagingException(Unknown(displayTitle = "", displayMessage = "서버 에러"))),
        )
    }

    @Test
    fun `이미 보고한 페이징 실패가 다시 오면 할 일이 없다`() = runTest {
        val error = ReviewPagingException(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        errorHandler.resolve(error)

        assertNull(errorHandler.resolve(error))
    }

    @Test
    fun `같은 에러라도 새로 실패한 것이면 다시 보고한다`() = runTest {
        errorHandler.resolve(ReviewPagingException(Unknown(displayTitle = "", displayMessage = "서버 에러")))

        assertEquals(
            ReviewErrorAction.ShowToast("서버 에러"),
            errorHandler.resolve(ReviewPagingException(Unknown(displayTitle = "", displayMessage = "서버 에러"))),
        )
    }

    @Test
    fun `강의평 페이징 실패가 아니면 할 일이 없다`() = runTest {
        assertNull(errorHandler.resolve(IOException("network")))
    }

    // endregion
}
