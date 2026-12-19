package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.Nickname
import com.wafflestudio.snutt2.domain.model.PushPreferences
import com.wafflestudio.snutt2.domain.model.User
import com.wafflestudio.snutt2.network.dto.openapi.NicknameDto
import com.wafflestudio.snutt2.network.dto.openapi.PushPreferenceDto
import com.wafflestudio.snutt2.network.dto.openapi.PushPreferenceItem
import com.wafflestudio.snutt2.network.dto.openapi.UserDto
import com.wafflestudio.snutt2.storage.model.NicknameLocalEntity
import com.wafflestudio.snutt2.storage.model.UserLocalEntity

fun UserDto.toDomain(): User = User(
    email = email,
    localId = localId,
    nickname = Nickname(nickname = nickname.nickname, tag = nickname.tag),
)

fun NicknameDto.toDomain(): Nickname = Nickname(nickname, tag)

fun UserDto.toLocalEntity(): UserLocalEntity = UserLocalEntity(
    isAdmin = isAdmin,
    regDate = regDate,
    notificationCheckedAt = notificationCheckedAt,
    email = email,
    localId = localId,
    fbName = fbName,
    nickname = nickname.toLocalEntity(),
)

fun NicknameDto.toLocalEntity(): NicknameLocalEntity = NicknameLocalEntity(
    nickname = nickname,
    tag = tag,
)

// NOTE: LECTURE_UPDATE·VACANCY_NOTIFICATION·DIARY 외의 항목(NORMAL, 모르는 값 UNKNOWN)은 무시한다.
fun PushPreferenceDto.toDomain(): PushPreferences {
    val map = pushPreferences.associateBy { it.type }
    return PushPreferences(
        lectureUpdate = map[PushPreferenceItem.Type.LECTURE_UPDATE]?.isEnabled ?: true,
        vacancyNotification = map[PushPreferenceItem.Type.VACANCY_NOTIFICATION]?.isEnabled ?: true,
        lectureDiary = map[PushPreferenceItem.Type.DIARY]?.isEnabled ?: true,
    )
}

fun PushPreferences.toDto(): PushPreferenceDto = PushPreferenceDto(
    pushPreferences = listOf(
        PushPreferenceItem(
            type = PushPreferenceItem.Type.LECTURE_UPDATE,
            isEnabled = lectureUpdate,
        ),
        PushPreferenceItem(
            type = PushPreferenceItem.Type.VACANCY_NOTIFICATION,
            isEnabled = vacancyNotification,
        ),
        PushPreferenceItem(
            type = PushPreferenceItem.Type.DIARY,
            isEnabled = lectureDiary,
        ),
    ),
)
