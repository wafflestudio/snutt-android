package com.wafflestudio.snutt2.fake

import com.wafflestudio.snutt2.network.v2.V2TokenStorage
import com.wafflestudio.snutt2.network.v2.V2Tokens

class FakeV2TokenStorage : V2TokenStorage {
    override var legacyToken: String = ""
    override var tokens: V2Tokens? = null
}
