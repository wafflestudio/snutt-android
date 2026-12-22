package com.wafflestudio.snutt2.network.v2

import com.wafflestudio.snutt2.fake.FakeV2TokenRemote
import com.wafflestudio.snutt2.fake.FakeV2TokenStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.io.IOException

class V2TokenManagerTest {

    private lateinit var fakeStorage: FakeV2TokenStorage
    private lateinit var fakeRemote: FakeV2TokenRemote
    private lateinit var tokenManager: V2TokenManager

    @Before
    fun setup() {
        fakeStorage = FakeV2TokenStorage()
        fakeRemote = FakeV2TokenRemote()
        tokenManager = V2TokenManager(fakeStorage, fakeRemote)
    }

    // region accessToken

    @Test
    fun `accessToken 은 로그아웃 상태면 null 이다`() {
        fakeStorage.legacyToken = ""
        fakeStorage.tokens = null

        assertNull(tokenManager.accessToken())
    }

    @Test
    fun `accessToken 은 로그아웃 상태면 교환을 요청하지 않는다`() {
        fakeStorage.legacyToken = ""
        fakeStorage.tokens = null
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-1", refreshToken = "refresh-1")

        tokenManager.accessToken()

        assertEquals(emptyList<String>(), fakeRemote.exchangeCalledWith)
    }

    @Test
    fun `accessToken 은 지금 v1 토큰으로 얻어 둔 토큰이 있으면 그것을 돌려준다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")

        assertEquals("access-1", tokenManager.accessToken())
    }

    @Test
    fun `accessToken 은 얻어 둔 토큰이 있으면 교환을 요청하지 않는다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        tokenManager.accessToken()

        assertEquals(emptyList<String>(), fakeRemote.exchangeCalledWith)
    }

    @Test
    fun `accessToken 은 얻어 둔 토큰이 없으면 v1 토큰으로 교환한다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = null
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-1", refreshToken = "refresh-1")

        tokenManager.accessToken()

        assertEquals(listOf("legacy-1"), fakeRemote.exchangeCalledWith)
    }

    @Test
    fun `accessToken 은 교환해 얻은 access token 을 돌려준다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = null
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-1", refreshToken = "refresh-1")

        assertEquals("access-1", tokenManager.accessToken())
    }

    @Test
    fun `accessToken 은 교환해 얻은 토큰을 어느 v1 토큰의 것인지와 함께 저장한다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = null
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-1", refreshToken = "refresh-1")

        tokenManager.accessToken()

        assertEquals(V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1"), fakeStorage.tokens)
    }

    @Test
    fun `accessToken 은 얻어 둔 토큰이 다른 v1 토큰의 것이면 지금 v1 토큰으로 다시 교환한다`() {
        fakeStorage.legacyToken = "legacy-2"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        tokenManager.accessToken()

        assertEquals(V2Tokens(legacyToken = "legacy-2", accessToken = "access-2", refreshToken = "refresh-2"), fakeStorage.tokens)
    }

    @Test
    fun `accessToken 은 서버가 v1 토큰을 거부하면 null 이다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = null
        fakeRemote.exchangeResult = null
        fakeRemote.exchangeError = V2TokenRejectedException()

        assertNull(tokenManager.accessToken())
    }

    @Test
    fun `accessToken 은 서버가 v1 토큰을 거부하면 얻어 둔 토큰을 지운다`() {
        fakeStorage.legacyToken = "legacy-2"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.exchangeResult = null
        fakeRemote.exchangeError = V2TokenRejectedException()

        tokenManager.accessToken()

        assertNull(fakeStorage.tokens)
    }

    @Test
    fun `accessToken 은 교환이 거부가 아닌 이유로 실패하면 그 실패를 던진다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = null
        fakeRemote.exchangeResult = null
        fakeRemote.exchangeError = IOException("timeout")

        assertThrows(IOException::class.java) { tokenManager.accessToken() }
    }

    // endregion

    // region renew

    @Test
    fun `renew 는 로그아웃 상태면 null 이다`() {
        fakeStorage.legacyToken = ""
        fakeStorage.tokens = null

        assertNull(tokenManager.renew(rejectedAccessToken = "access-1"))
    }

    @Test
    fun `renew 는 다른 요청이 이미 갱신했으면 그 토큰을 돌려준다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-2", refreshToken = "refresh-2")

        assertEquals("access-2", tokenManager.renew(rejectedAccessToken = "access-1"))
    }

    @Test
    fun `renew 는 다른 요청이 이미 갱신했으면 갱신을 요청하지 않는다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-2", refreshToken = "refresh-2")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-3", refreshToken = "refresh-3")

        tokenManager.renew(rejectedAccessToken = "access-1")

        assertEquals(emptyList<String>(), fakeRemote.refreshCalledWith)
    }

    @Test
    fun `renew 는 거부된 토큰이 지금 토큰이면 refresh token 으로 갱신한다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        tokenManager.renew(rejectedAccessToken = "access-1")

        assertEquals(listOf("refresh-1"), fakeRemote.refreshCalledWith)
    }

    @Test
    fun `renew 는 갱신한 access token 을 돌려준다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        assertEquals("access-2", tokenManager.renew(rejectedAccessToken = "access-1"))
    }

    @Test
    fun `renew 는 갱신한 토큰을 저장한다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        tokenManager.renew(rejectedAccessToken = "access-1")

        assertEquals(V2Tokens(legacyToken = "legacy-1", accessToken = "access-2", refreshToken = "refresh-2"), fakeStorage.tokens)
    }

    @Test
    fun `renew 는 refresh token 이 거부되면 v1 토큰으로 다시 교환한다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = null
        fakeRemote.refreshError = V2TokenRejectedException()
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        tokenManager.renew(rejectedAccessToken = "access-1")

        assertEquals(V2Tokens(legacyToken = "legacy-1", accessToken = "access-2", refreshToken = "refresh-2"), fakeStorage.tokens)
    }

    @Test
    fun `renew 는 얻어 둔 토큰이 없으면 갱신 없이 v1 토큰으로 교환한다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = null
        fakeRemote.refreshResult = V2IssuedTokens(accessToken = "access-9", refreshToken = "refresh-9")
        fakeRemote.exchangeResult = V2IssuedTokens(accessToken = "access-2", refreshToken = "refresh-2")

        assertEquals("access-2", tokenManager.renew(rejectedAccessToken = "access-1"))
    }

    @Test
    fun `renew 는 refresh token 과 v1 토큰이 모두 거부되면 null 이다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = null
        fakeRemote.refreshError = V2TokenRejectedException()
        fakeRemote.exchangeResult = null
        fakeRemote.exchangeError = V2TokenRejectedException()

        assertNull(tokenManager.renew(rejectedAccessToken = "access-1"))
    }

    @Test
    fun `renew 는 refresh token 과 v1 토큰이 모두 거부되면 얻어 둔 토큰을 지운다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = null
        fakeRemote.refreshError = V2TokenRejectedException()
        fakeRemote.exchangeResult = null
        fakeRemote.exchangeError = V2TokenRejectedException()

        tokenManager.renew(rejectedAccessToken = "access-1")

        assertNull(fakeStorage.tokens)
    }

    @Test
    fun `renew 는 갱신이 거부가 아닌 이유로 실패하면 얻어 둔 토큰을 그대로 둔다`() {
        fakeStorage.legacyToken = "legacy-1"
        fakeStorage.tokens = V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1")
        fakeRemote.refreshResult = null
        fakeRemote.refreshError = IOException("timeout")

        runCatching { tokenManager.renew(rejectedAccessToken = "access-1") }

        assertEquals(V2Tokens(legacyToken = "legacy-1", accessToken = "access-1", refreshToken = "refresh-1"), fakeStorage.tokens)
    }

    // endregion
}
