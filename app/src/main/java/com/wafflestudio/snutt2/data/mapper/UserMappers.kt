package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.Nickname
import com.wafflestudio.snutt2.domain.model.PushPreferenceType
import com.wafflestudio.snutt2.domain.model.PushPreferences
import com.wafflestudio.snutt2.domain.model.User
import com.wafflestudio.snutt2.domain.model.getString
import com.wafflestudio.snutt2.network.dto.PushPreferenceDto
import com.wafflestudio.snutt2.network.dto.PushPreferenceItemDto
import com.wafflestudio.snutt2.network.dto.openapi.NicknameDto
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

fun PushPreferenceDto.toDomain(): PushPreferences {
    val map = pushPreferences.associateBy { it.type }
    return PushPreferences(
        lectureUpdate = map["LECTURE_UPDATE"]?.isEnabled ?: true,
        vacancyNotification = map["VACANCY_NOTIFICATION"]?.isEnabled ?: true,
        lectureDiary = map["DIARY"]?.isEnabled ?: true,
    )
}

fun PushPreferences.toDto(): PushPreferenceDto = PushPreferenceDto(
    pushPreferences = listOf(
        PushPreferenceItemDto(
            type = PushPreferenceType.LECTURE_UPDATE.getString(),
            isEnabled = lectureUpdate,
        ),
        PushPreferenceItemDto(
            type = PushPreferenceType.VACANCY_NOTIFICATION.getString(),
            isEnabled = vacancyNotification,
        ),
        PushPreferenceItemDto(
            type = PushPreferenceType.DIARY.getString(),
            isEnabled = lectureDiary,
        ),
    ),
)
