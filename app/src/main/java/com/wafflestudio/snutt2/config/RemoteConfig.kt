package com.wafflestudio.snutt2.config

import com.squareup.moshi.Moshi
import com.wafflestudio.snutt2.domain.model.ImportantNotice
import com.wafflestudio.snutt2.lib.android.NetworkConnectivityManager
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface RemoteConfig {
    val vacancyNotificationBannerEnabled: Flow<Boolean>
    val sugangSNUUrl: Flow<String>
    val settingPageNewBadgeTitles: Flow<List<String>>
    val disableMapFeature: Flow<Boolean>
    val noticeConfig: Flow<ImportantNotice>
}

@Singleton
class RemoteConfigImpl @Inject constructor(
    api: SNUTTRestApi,
    moshi: Moshi,
    networkConnectivityManager: NetworkConnectivityManager,
) : RemoteConfig {
    private val config = MutableStateFlow(RemoteConfigJson())
    private val configAdapter = moshi.adapter(RemoteConfigJson::class.java)

    init {
        CoroutineScope(Dispatchers.Main).launch {
            networkConnectivityManager.networkConnectivity
                .filter { it }
                .map {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            requireNotNull(configAdapter.fromJsonValue(api.get_v1_configs()))
                        }.onSuccess {
                            config.emit(it)
                        }.onFailure {
                            // NOTE: 서버 장애나 네트워크 오프라인 등의 이유로 config를 받아오지 못한 경우 지도를 숨긴다.
                            // https://wafflestudio.slack.com/archives/C0PAVPS5T/p1706504661308259?thread_ts=1706451688.745159&cid=C0PAVPS5T
                            config.emit(RemoteConfigJson(disableMapFeature = true))
                        }
                    }
                }
                .collect()
        }
    }

    override val vacancyNotificationBannerEnabled: Flow<Boolean>
        get() = config.map { it.vacancyBannerConfig.visible }
    override val sugangSNUUrl: Flow<String>
        get() = config.map { it.vacancyUrlConfig.url }.filterNotNull()
    override val settingPageNewBadgeTitles: Flow<List<String>>
        get() = config.map { it.settingsBadgeConfig.new }
    override val disableMapFeature: Flow<Boolean>
        // NOTE: 평상시에는 필드가 null로 내려오고, 이는 로직상 false 취급이다. 지도를 급히 비활성화해야 할 경우 true가 내려온다.
        // https://wafflestudio.slack.com/archives/C0PAVPS5T/p1706542084934709?thread_ts=1706451688.745159&cid=C0PAVPS5T
        get() = config.map { it.disableMapFeature ?: false }
    override val noticeConfig: Flow<ImportantNotice>
        get() = config.map { it.noticeConfig.toDomain() }

    private fun RemoteConfigJson.NoticeConfig?.toDomain(): ImportantNotice = ImportantNotice(
        visible = this?.visible ?: false,
        title = this?.title,
        content = this?.content,
    )
}
