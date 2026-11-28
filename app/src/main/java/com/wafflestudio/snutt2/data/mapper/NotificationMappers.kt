package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.Notification
import com.wafflestudio.snutt2.domain.model.NotificationType
import com.wafflestudio.snutt2.lib.getLocalDateTimeFromString
import com.wafflestudio.snutt2.network.dto.openapi.NotificationResponse

fun NotificationResponse.toDomain(): Notification = Notification(
    title = title,
    message = message,
    createdAt = getLocalDateTimeFromString(created_at),
    type = when (type) {
        0 -> NotificationType.Warning
        1 -> NotificationType.Calendar
        2 -> NotificationType.RefreshTime
        3 -> NotificationType.Trash
        4 -> NotificationType.Vacancy
        5 -> NotificationType.Friend
        else -> NotificationType.Megaphone
    },
    deeplink = deeplink,
)
