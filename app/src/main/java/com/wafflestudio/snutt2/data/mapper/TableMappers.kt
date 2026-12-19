package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.BuiltInTheme
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.CustomTheme
import com.wafflestudio.snutt2.domain.model.Table
import com.wafflestudio.snutt2.domain.model.TableSummary
import com.wafflestudio.snutt2.domain.model.TableTheme
import com.wafflestudio.snutt2.domain.model.ThemeColor
import com.wafflestudio.snutt2.domain.model.ThemeReference
import com.wafflestudio.snutt2.network.dto.openapi.ColorSet
import com.wafflestudio.snutt2.network.dto.openapi.TimetableBriefDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLegacyDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableThemeDto
import com.wafflestudio.snutt2.storage.model.SimpleTableLocalEntity
import com.wafflestudio.snutt2.storage.model.TableLocalEntity

// region TimetableLegacyDto / TimetableDto / TimetableBriefDto → Table / LocalEntity

fun TimetableLegacyDto.toDomain(): Table = toLocalEntity().toDomain()

fun TimetableDto.toDomain(): Table {
    val themeRef = themeId?.let { ThemeReference.Custom(it) }
        ?: ThemeReference.BuiltIn(theme)
    return Table(
        summary = TableSummary(
            id = id ?: "",
            courseBook = CourseBook(semester.toLong(), year.toLong()),
            title = title,
            totalCredit = 0, // TimetableDto에는 totalCredit 정보가 없음
            isPrimary = isPrimary,
        ),
        lectures = lectures.map { it.toLocalLecture() },
        themeRef = themeRef,
    )
}

fun TimetableBriefDto.toLocalEntity(): SimpleTableLocalEntity = SimpleTableLocalEntity(
    id = _id,
    year = year.toLong(),
    semester = semester.toLong(),
    title = title,
    updatedAt = updated_at,
    totalCredit = total_credit,
    isPrimary = isPrimary,
)

// NOTE: 응답에 total_credit 이 없다.
fun TimetableLegacyDto.toLocalEntity(): TableLocalEntity = TableLocalEntity(
    id = requireNotNull(_id),
    year = year.toLong(),
    semester = semester.toLong(),
    title = title,
    lectureList = lecture_list.map { it.toLocalEntity() },
    updatedAt = updated_at,
    totalCredit = null,
    theme = theme,
    themeId = themeId,
    isPrimary = isPrimary,
)

fun TableLocalEntity.toDomain(): Table {
    val themeRef = themeId?.let { ThemeReference.Custom(it) }
        ?: ThemeReference.BuiltIn(theme)
    return Table(
        summary = TableSummary(
            id = id,
            courseBook = CourseBook(semester, year),
            title = title,
            totalCredit = totalCredit ?: 0,
            isPrimary = isPrimary,
        ),
        lectures = lectureList.map { it.toLocalLecture() },
        themeRef = themeRef,
    )
}

// endregion

// region TimetableThemeDto / ColorSet ↔ TableTheme / ThemeColor

// NOTE: 모르는 status(UNKNOWN)는 마켓에서 받은 테마가 아닌 것으로 본다.
fun TimetableThemeDto.toTableTheme(): TableTheme = if (isCustom) {
    CustomTheme(
        id = id!!,
        name = name,
        colors = colors?.map { it.toThemeColor() } ?: emptyList(),
        isFromMarket = status == TimetableThemeDto.Status.DOWNLOADED,
    )
} else {
    BuiltInTheme.fromCode(theme)
}

fun ColorSet.toThemeColor(): ThemeColor = ThemeColor(
    foreground = fg?.let { parseHexColor(it) } ?: 0xFFFFFFFF.toInt(),
    background = bg?.let { parseHexColor(it) } ?: 0xFFFFFFFF.toInt(),
)

fun ThemeColor.toColorSet(): ColorSet = ColorSet(
    fg = "#%06X".format(0xFFFFFF and foreground),
    bg = "#%06X".format(0xFFFFFF and background),
)

// endregion
