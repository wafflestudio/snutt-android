package com.wafflestudio.snutt2.di

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.provider.Settings.Secure
import com.squareup.moshi.Moshi
import com.wafflestudio.snutt2.BuildConfig
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.DisplayMessageResolver
import com.wafflestudio.snutt2.lib.android.DisplayMessageResolverImpl
import com.wafflestudio.snutt2.lib.android.createNewNetworkLog
import com.wafflestudio.snutt2.lib.serializer.Serializer
import com.wafflestudio.snutt2.network.AuthInterceptor
import com.wafflestudio.snutt2.network.LanguageInterceptor
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.error.ErrorParsingCallAdapterFactory
import com.wafflestudio.snutt2.storage.SNUTTStorage
import com.wafflestudio.snutt2.storage.addNetworkLog
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import javax.inject.Named
import javax.inject.Singleton
import com.wafflestudio.snutt2.network.api.SNUTTRestApi as HandwrittenSNUTTRestApi

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @SuppressLint("HardwareIds")
    @Named("Default")
    @Provides
    @Singleton
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
        snuttStorage: SNUTTStorage,
        authInterceptor: AuthInterceptor,
        languageInterceptor: LanguageInterceptor,
    ): OkHttpClient {
        val cache = Cache(File(context.cacheDir, "http"), SIZE_OF_CACHE)
        return OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor(authInterceptor)
            .addInterceptor(languageInterceptor)
            .addInterceptor { chain ->
                val newRequest = chain.request().newBuilder()
                    .addHeader(
                        "x-access-apikey",
                        context.getString(R.string.api_key),
                    )
                    .build()
                chain.proceed(newRequest)
            }
            .addInterceptor { chain ->
                val newRequest = chain.request().newBuilder()
                    .addHeader(
                        "x-os-type",
                        "android",
                    )
                    .addHeader(
                        "x-os-version",
                        Build.VERSION.SDK_INT.toString(),
                    )
                    .addHeader(
                        "x-app-version",
                        BuildConfig.VERSION_NAME,
                    )
                    .addHeader(
                        "x-app-type",
                        if (BuildConfig.DEBUG) "debug" else "release",
                    )
                    .addHeader(
                        "x-device-id",
                        Secure.getString(context.contentResolver, Secure.ANDROID_ID),
                    )
                    .addHeader(
                        "x-device-model",
                        listOf(Build.MANUFACTURER.uppercase(), Build.MODEL).joinToString(" "),
                    )
                    .build()
                chain.proceed(newRequest)
            }
            .addInterceptor { chain ->
                val response = chain.proceed(chain.request())
                if (BuildConfig.DEBUG) {
                    snuttStorage.addNetworkLog(
                        chain.createNewNetworkLog(
                            context,
                            response,
                        ),
                    )
                }
                response
            }
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BODY
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
                },
            )
            .build()
    }

    @Provides
    @Named("Default")
    fun provideRetrofit(
        @ApplicationContext context: Context,
        @Named("Default") okHttpClient: OkHttpClient,
        moshi: Moshi,
        serializer: Serializer,
    ): Retrofit = Retrofit.Builder()
        .client(okHttpClient)
        .baseUrl(context.getString(R.string.api_server))
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .addCallAdapterFactory(ErrorParsingCallAdapterFactory(serializer))
        .build()

    @Provides
    @Singleton
    fun provideHandwrittenSNUTTRestApi(@Named("Default") retrofit: Retrofit): HandwrittenSNUTTRestApi = retrofit.create(HandwrittenSNUTTRestApi::class.java)

    @Provides
    @Singleton
    fun provideSNUTTRestApi(@Named("Default") retrofit: Retrofit): SNUTTRestApi = retrofit.create(SNUTTRestApi::class.java)

    private const val SIZE_OF_CACHE = (10 * 1024 * 1024).toLong() // 10 MB

    @Provides
    @Named("Default")
    @Singleton
    fun provideConnectivityManager(
        @ApplicationContext context: Context,
    ): ConnectivityManager = (context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager)

    @Provides
    @Singleton
    fun provideDisplayMessageResolver(
        @ApplicationContext context: Context,
    ): DisplayMessageResolver = DisplayMessageResolverImpl(context)
}
