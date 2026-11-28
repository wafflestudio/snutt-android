package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.LectureReminderOffset
import com.wafflestudio.snutt2.domain.model.LectureWithReminderOption
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureReminderDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureReminderModifyRequestDto

// NOTE: 모르는 option(UNKNOWN)은 NONE 으로 본다.
fun TimetableLectureReminderDto.toDomain(): LectureWithReminderOption = LectureWithReminderOption(
    lectureId = timetableLectureId,
    lectureTitle = courseTitle,
    lectureReminderOffset = when (option) {
        TimetableLectureReminderDto.Option.TEN_MINUTES_BEFORE -> LectureReminderOffset.TEN_MINUTES_BEFORE
        TimetableLectureReminderDto.Option.ZERO_MINUTE -> LectureReminderOffset.AT_START_TIME
        TimetableLectureReminderDto.Option.TEN_MINUTES_AFTER -> LectureReminderOffset.TEN_MINUTES_AFTER
        TimetableLectureReminderDto.Option.NONE,
        TimetableLectureReminderDto.Option.UNKNOWN,
        -> LectureReminderOffset.NONE
    },
)

fun LectureReminderOffset.toModifyRequestDto(): TimetableLectureReminderModifyRequestDto = TimetableLectureReminderModifyRequestDto(
    option = when (this) {
        LectureReminderOffset.NONE -> TimetableLectureReminderModifyRequestDto.Option.NONE
        LectureReminderOffset.TEN_MINUTES_BEFORE -> TimetableLectureReminderModifyRequestDto.Option.TEN_MINUTES_BEFORE
        LectureReminderOffset.AT_START_TIME -> TimetableLectureReminderModifyRequestDto.Option.ZERO_MINUTE
        LectureReminderOffset.TEN_MINUTES_AFTER -> TimetableLectureReminderModifyRequestDto.Option.TEN_MINUTES_AFTER
    },
)
