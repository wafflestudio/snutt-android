package com.wafflestudio.snutt2.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings.Secure
import com.wafflestudio.snutt2.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/** 서버가 클라이언트를 구분하는 데 쓰는 헤더(OS, 앱 버전, 기기)를 붙인다. v1·v2 API 가 같은 헤더를 쓴다. */
@Singleton
class ClientInfoInterceptor @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : Interceptor {

    @SuppressLint("HardwareIds")
    override fun intercept(chain: Interceptor.Chain): Response {
        val newRequest = chain.request().newBuilder()
            .addHeader("x-os-type", "android")
            .addHeader("x-os-version", Build.VERSION.SDK_INT.toString())
            .addHeader("x-app-version", BuildConfig.VERSION_NAME)
            .addHeader("x-app-type", if (BuildConfig.DEBUG) "debug" else "release")
            .addHeader("x-device-id", Secure.getString(context.contentResolver, Secure.ANDROID_ID))
            .addHeader("x-device-model", listOf(Build.MANUFACTURER.uppercase(), Build.MODEL).joinToString(" "))
            .build()
        return chain.proceed(newRequest)
    }
}
