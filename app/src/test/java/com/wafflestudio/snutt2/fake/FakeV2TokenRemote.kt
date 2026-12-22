package com.wafflestudio.snutt2.fake

import com.wafflestudio.snutt2.network.v2.V2IssuedTokens
import com.wafflestudio.snutt2.network.v2.V2TokenRejectedException
import com.wafflestudio.snutt2.network.v2.V2TokenRemote

class FakeV2TokenRemote : V2TokenRemote {

    /** null 이면 [exchangeError] 를 던진다. */
    var exchangeResult: V2IssuedTokens? = null
    var exchangeError: Exception = V2TokenRejectedException()
    var exchangeCalledWith: List<String> = emptyList()
        private set

    /** null 이면 [refreshError] 를 던진다. */
    var refreshResult: V2IssuedTokens? = null
    var refreshError: Exception = V2TokenRejectedException()
    var refreshCalledWith: List<String> = emptyList()
        private set

    override fun exchange(legacyToken: String): V2IssuedTokens {
        exchangeCalledWith = exchangeCalledWith + legacyToken
        return exchangeResult ?: throw exchangeError
    }

    override fun refresh(refreshToken: String): V2IssuedTokens {
        refreshCalledWith = refreshCalledWith + refreshToken
        return refreshResult ?: throw refreshError
    }
}
