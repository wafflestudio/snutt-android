// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.Moshi
import com.squareup.moshi.adapters.EnumJsonAdapter

/** 생성 enum 마다 스펙에 없는 값을 `UNKNOWN` 으로 읽는 adapter 를 등록한다. */
fun Moshi.Builder.addGeneratedEnumAdapters(): Moshi.Builder = this
    .addUnknownFallback(AdminUserSearchResponse.AuthProviders::class.java, AdminUserSearchResponse.AuthProviders.UNKNOWN)
    .addUnknownFallback(LectureBuilding.Campus::class.java, LectureBuilding.Campus.UNKNOWN)
    .addUnknownFallback(PushPreferenceItem.Type::class.java, PushPreferenceItem.Type.UNKNOWN)
    .addUnknownFallback(RegistrationDate.Phase::class.java, RegistrationDate.Phase.UNKNOWN)
    .addUnknownFallback(TimetableLectureReminderDto.Option::class.java, TimetableLectureReminderDto.Option.UNKNOWN)
    .addUnknownFallback(TimetableLectureReminderModifyRequestDto.Option::class.java, TimetableLectureReminderModifyRequestDto.Option.UNKNOWN)
    .addUnknownFallback(TimetableThemeDto.Status::class.java, TimetableThemeDto.Status.UNKNOWN)

private fun <T : Enum<T>> Moshi.Builder.addUnknownFallback(type: Class<T>, unknown: T): Moshi.Builder = add(type, EnumJsonAdapter.create(type).withUnknownFallback(unknown).nullSafe())
