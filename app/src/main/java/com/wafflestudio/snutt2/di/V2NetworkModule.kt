package com.wafflestudio.snutt2.di

import android.content.Context
import com.squareup.moshi.Moshi
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.lib.serializer.Serializer
import com.wafflestudio.snutt2.network.ClientInfoInterceptor
import com.wafflestudio.snutt2.network.LanguageInterceptor
import com.wafflestudio.snutt2.network.api.v2openapi.SNUTTV2Api
import com.wafflestudio.snutt2.network.error.ErrorParsingCallAdapterFactory
import com.wafflestudio.snutt2.network.v2.PrefV2TokenStorage
import com.wafflestudio.snutt2.network.v2.V2AuthInterceptor
import com.wafflestudio.snutt2.network.v2.V2TokenRemote
import com.wafflestudio.snutt2.network.v2.V2TokenRemoteImpl
import com.wafflestudio.snutt2.network.v2.V2TokenStorage
import com.wafflestudio.snutt2.storage.SNUTTStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Named
import javax.inject.Singleton

/**
 * snutt-v2 의 v2 API(`/v2/` 아래 경로) 클라이언트.
 *
 * v1 과 달리 플랫폼 키(`x-client-key`)와 `Authorization: Bearer` 토큰을 쓴다.
 * 토큰은 [com.wafflestudio.snutt2.network.v2.V2TokenManager] 가 v1 토큰을 교환해 마련한다.
 */
@Module
@InstallIn(SingletonComponent::class)
object V2NetworkModule {

    /**
     * 토큰을 붙이지 않는 클라이언트. 토큰 교환·갱신에만 쓴다.
     * 토큰이 필요한 요청이 OkHttp 스레드를 잡은 채 이 호출을 기다리므로, 요청 대기열([okhttp3.Dispatcher])을 따로 가져야 한다.
     */
    @Provides
    @Singleton
    @Named("V2Auth")
    fun provideV2AuthApi(
        @ApplicationContext context: Context,
        snuttStorage: SNUTTStorage,
        languageInterceptor: LanguageInterceptor,
        clientInfoInterceptor: ClientInfoInterceptor,
        moshi: Moshi,
        serializer: Serializer,
    ): SNUTTV2Api = v2Api(
        context = context,
        client = v2ClientBuilder(context, snuttStorage, languageInterceptor, clientInfoInterceptor).build(),
        moshi = moshi,
        serializer = serializer,
    )

    @Provides
    @Singleton
    fun provideSNUTTV2Api(
        @ApplicationContext context: Context,
        snuttStorage: SNUTTStorage,
        v2AuthInterceptor: V2AuthInterceptor,
        languageInterceptor: LanguageInterceptor,
        clientInfoInterceptor: ClientInfoInterceptor,
        moshi: Moshi,
        serializer: Serializer,
    ): SNUTTV2Api = v2Api(
        context = context,
        // 토큰을 갱신해 다시 보낼 때 뒤의 interceptor 를 다시 거치도록 맨 앞에 둔다.
        client = v2ClientBuilder(context, snuttStorage, languageInterceptor, clientInfoInterceptor, first = v2AuthInterceptor).build(),
        moshi = moshi,
        serializer = serializer,
    )

    @Provides
    @Singleton
    fun provideV2TokenRemote(@Named("V2Auth") api: SNUTTV2Api): V2TokenRemote = V2TokenRemoteImpl(api)

    @Provides
    fun provideV2TokenStorage(storage: PrefV2TokenStorage): V2TokenStorage = storage

    /** 부를 때마다 새 Builder 를 만들어, 클라이언트끼리 요청 대기열을 공유하지 않게 한다. */
    private fun v2ClientBuilder(
        context: Context,
        snuttStorage: SNUTTStorage,
        languageInterceptor: LanguageInterceptor,
        clientInfoInterceptor: ClientInfoInterceptor,
        first: Interceptor? = null,
    ): OkHttpClient.Builder = OkHttpClient.Builder()
        .apply { first?.let(::addInterceptor) }
        .addInterceptor(languageInterceptor)
        .addInterceptor(clientInfoInterceptor)
        .addInterceptor { chain ->
            val newRequest = chain.request().newBuilder()
                .addHeader("x-client-key", context.getString(R.string.v2_client_key))
                .build()
            chain.proceed(newRequest)
        }
        .addDebugLogging(context, snuttStorage)

    private fun v2Api(
        context: Context,
        client: OkHttpClient,
        moshi: Moshi,
        serializer: Serializer,
    ): SNUTTV2Api = Retrofit.Builder()
        .client(client)
        .baseUrl(context.getString(R.string.api_server))
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .addCallAdapterFactory(ErrorParsingCallAdapterFactory(serializer))
        .build()
        .create(SNUTTV2Api::class.java)
}
