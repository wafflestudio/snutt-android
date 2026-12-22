package com.wafflestudio.snutt2.di

import android.content.Context
import com.squareup.moshi.Moshi
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.network.dto.openapi.addGeneratedEnumAdapters
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.TimeSource
import com.wafflestudio.snutt2.network.dto.v2openapi.addGeneratedEnumAdapters as addGeneratedV2EnumAdapters

@Module
@InstallIn(SingletonComponent::class)
object ApplicationModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder().addGeneratedEnumAdapters().addGeneratedV2EnumAdapters().build()

    @Provides
    @Singleton
    fun provideCoroutineScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Named("AppScheme")
    fun provideAppScheme(@ApplicationContext context: Context): String = context.getString(R.string.scheme)

    @Provides
    fun provideTimeSource(): TimeSource = TimeSource.Monotonic
}
