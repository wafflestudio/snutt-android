package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.domain.model.Building
import com.wafflestudio.snutt2.domain.model.Campus
import com.wafflestudio.snutt2.domain.model.CustomLecture
import com.wafflestudio.snutt2.domain.model.GeoCoordinate
import com.wafflestudio.snutt2.domain.model.Lecture
import com.wafflestudio.snutt2.domain.model.LectureColor
import com.wafflestudio.snutt2.domain.model.LectureReviewInfo
import com.wafflestudio.snutt2.domain.model.LectureSession
import com.wafflestudio.snutt2.domain.model.LectureSyllabusInfo
import com.wafflestudio.snutt2.domain.model.LocalLecture
import com.wafflestudio.snutt2.domain.model.SearchedLecture
import com.wafflestudio.snutt2.domain.model.SyllabusLecture
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.network.dto.openapi.BookmarkLectureDto
import com.wafflestudio.snutt2.network.dto.openapi.ClassPlaceAndTimeDto
import com.wafflestudio.snutt2.network.dto.openapi.ClassPlaceAndTimeLegacyDto
import com.wafflestudio.snutt2.network.dto.openapi.ClassPlaceAndTimeLegacyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.ColorSet
import com.wafflestudio.snutt2.network.dto.openapi.CustomTimetableLectureAddLegacyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.LectureBuilding
import com.wafflestudio.snutt2.network.dto.openapi.LectureDto
import com.wafflestudio.snutt2.network.dto.openapi.SnuttEvLectureSummaryDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureLegacyDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureModifyLegacyRequestDto
import com.wafflestudio.snutt2.storage.model.ClassTimeLocalEntity
import com.wafflestudio.snutt2.storage.model.ColorLocalEntity
import com.wafflestudio.snutt2.storage.model.LectureLocalEntity
import com.wafflestudio.snutt2.storage.model.LectureReviewLocalEntity
import java.time.DayOfWeek
import java.time.LocalTime

// region 검색·빈자리 강의 LectureDto / 관심강좌 BookmarkLectureDto → SearchedLecture

fun LectureDto.toSearchedLecture(): SearchedLecture = SearchedLecture(
    id = requireNotNull(_id),
    courseTitle = course_title,
    lectureSessions = class_time_json.map { it.toLectureSession() },
    instructor = instructor ?: "",
    credit = credit,
    remark = remark ?: "",
    classification = classification ?: "",
    department = department ?: "",
    academicYear = academic_year ?: "",
    courseNumber = course_number,
    lectureNumber = lecture_number,
    category = category ?: "",
    categoryPre2025 = categoryPre2025 ?: "",
    quota = quota?.toLong() ?: 0,
    freshmanQuota = freshmanQuota?.toLong() ?: 0, // TODO
    registrationCount = registrationCount.toLong(),
    wasFull = wasFull,
    reviewInfo = snuttEvLecture.toLectureReviewInfo(),
)

// NOTE: 응답에 없는 registrationCount, wasFull, categoryPre2025 는 기본값을 넣는다.
fun BookmarkLectureDto.toSearchedLecture(): SearchedLecture = SearchedLecture(
    id = requireNotNull(_id),
    courseTitle = course_title,
    lectureSessions = class_time_json.map { it.toLectureSession() },
    instructor = instructor ?: "",
    credit = credit,
    remark = remark ?: "",
    classification = classification ?: "",
    department = department ?: "",
    academicYear = academic_year ?: "",
    courseNumber = course_number,
    lectureNumber = lecture_number,
    category = category ?: "",
    categoryPre2025 = "",
    quota = quota?.toLong() ?: 0,
    freshmanQuota = freshmanQuota?.toLong() ?: 0, // TODO
    registrationCount = 0,
    wasFull = false,
    reviewInfo = snuttEvLecture.toLectureReviewInfo(),
)

fun SnuttEvLectureSummaryDto.toDomain(): LectureReviewInfo = LectureReviewInfo(
    courseId = CourseId(evLectureId),
    rating = avgRating.takeIf { evaluationCount > 0 },
    reviewCount = evaluationCount.toInt(),
)

private fun SnuttEvLectureSummaryDto?.toLectureReviewInfo(): LectureReviewInfo = this?.toDomain()
    ?: LectureReviewInfo(courseId = null, rating = null, reviewCount = 0)

// endregion

// region 시간표 강의 TimetableLectureLegacyDto → LocalLecture / LocalEntity

fun TimetableLectureLegacyDto.toLocalLecture(): LocalLecture = toLocalEntity().toLocalLecture()

fun LectureLocalEntity.toLocalLecture(): LocalLecture = if (lecture_id != null) {
    SyllabusLecture(
        id = id,
        courseTitle = course_title,
        lectureSessions = class_time_json.map { it.toLectureSession() },
        instructor = instructor,
        credit = credit,
        remark = remark,
        classification = classification ?: "",
        department = department ?: "",
        academicYear = academic_year ?: "",
        courseNumber = course_number ?: "",
        lectureNumber = lecture_number ?: "",
        category = category ?: "",
        categoryPre2025 = categoryPre2025 ?: "",
        quota = quota,
        freshmanQuota = freshmanQuota ?: 0, // TODO
        originalLectureId = lecture_id,
        color = colorToLectureColor(colorIndex.toInt(), color.fgRaw, color.bgRaw),
    )
} else {
    CustomLecture(
        id = id,
        courseTitle = course_title,
        lectureSessions = class_time_json.map { it.toLectureSession() },
        instructor = instructor,
        credit = credit,
        remark = remark,
        color = colorToLectureColor(colorIndex.toInt(), color.fgRaw, color.bgRaw),
    )
}

// NOTE: 응답에 없는 registrationCount, wasFull, 강의평 avgRating, evaluationCount 는 기본값을 넣는다.
fun TimetableLectureLegacyDto.toLocalEntity(): LectureLocalEntity = LectureLocalEntity(
    id = requireNotNull(_id),
    lecture_id = lecture_id,
    classification = classification,
    department = department,
    academic_year = academic_year,
    course_number = course_number,
    lecture_number = lecture_number,
    course_title = course_title,
    credit = credit ?: 0,
    class_time_json = class_time_json.map { it.toLocalEntity() },
    instructor = instructor ?: "",
    quota = quota?.toLong() ?: 0,
    freshmanQuota = freshman_quota?.toLong(),
    remark = remark ?: "",
    category = category,
    categoryPre2025 = categoryPre2025,
    colorIndex = colorIndex.toLong(),
    color = color?.toLocalEntity() ?: ColorLocalEntity(),
    registrationCount = 0,
    wasFull = false,
    review = snuttEvLecture?.let {
        LectureReviewLocalEntity(id = it.evLectureId.toString(), rating = null, reviewCount = null)
    },
)

// NOTE: 응답에 없는 _id 는 null 이다.
fun ClassPlaceAndTimeLegacyDto.toLocalEntity(): ClassTimeLocalEntity = ClassTimeLocalEntity(
    day = day,
    place = place ?: "",
    id = null,
    startMinute = startMinute,
    endMinute = endMinute,
)

fun ColorSet.toLocalEntity(): ColorLocalEntity = ColorLocalEntity(
    fgRaw = fg,
    bgRaw = bg,
)

// endregion

// region Lecture → 시간표 강의 요청 DTO

fun Lecture.toModifyLegacyRequest(isForced: Boolean): TimetableLectureModifyLegacyRequestDto {
    val syllabus = this as? LectureSyllabusInfo
    return TimetableLectureModifyLegacyRequestDto(
        course_title = courseTitle,
        academic_year = syllabus?.academicYear,
        category = syllabus?.category,
        classification = syllabus?.classification,
        instructor = instructor,
        credit = credit,
        class_time_json = lectureSessions.map { it.toClassPlaceAndTimeLegacyRequestDto() },
        remark = remark,
        color = toColorSet(),
        colorIndex = toColorIndex(),
        is_forced = isForced,
        categoryPre2025 = syllabus?.categoryPre2025,
    )
}

fun CustomLecture.toAddLegacyRequest(isForced: Boolean): CustomTimetableLectureAddLegacyRequestDto = CustomTimetableLectureAddLegacyRequestDto(
    course_title = courseTitle,
    instructor = instructor,
    credit = credit,
    class_time_json = lectureSessions.map { it.toClassPlaceAndTimeLegacyRequestDto() },
    remark = remark,
    color = toColorSet(),
    colorIndex = toColorIndex(),
    is_forced = isForced,
)

// endregion

// region TimetableLectureDto → Lecture

fun TimetableLectureDto.toLocalLecture(): LocalLecture = if (lectureId != null) {
    SyllabusLecture(
        id = id ?: "",
        courseTitle = courseTitle,
        lectureSessions = classPlaceAndTimes.map { it.toLectureSession(id ?: "") },
        instructor = instructor ?: "",
        credit = credit ?: 0,
        remark = remark ?: "",
        classification = classification ?: "",
        department = department ?: "",
        academicYear = academicYear ?: "",
        courseNumber = courseNumber ?: "",
        lectureNumber = lectureNumber ?: "",
        category = category ?: "",
        categoryPre2025 = categoryPre2025 ?: "",
        quota = quota?.toLong() ?: 0,
        freshmanQuota = freshmanQuota?.toLong() ?: 0,
        originalLectureId = lectureId,
        color = colorSetToLectureColor(colorIndex, color),
    )
} else {
    CustomLecture(
        id = id ?: "",
        courseTitle = courseTitle,
        lectureSessions = classPlaceAndTimes.map { it.toLectureSession(id ?: "") },
        instructor = instructor ?: "",
        credit = credit ?: 0,
        remark = remark ?: "",
        color = colorSetToLectureColor(colorIndex, color),
    )
}

// endregion

// region LectureBuilding → Building

// NOTE: Building 은 지도에 표시할 수 있는 강의동이다. 좌표(locationInDMS)가 없거나 캠퍼스를 모르는 강의동은 제외한다.
fun List<LectureBuilding>.toDomain(): List<Building> = mapNotNull { it.toDomainOrNull() }

private fun LectureBuilding.toDomainOrNull(): Building? {
    val location = locationInDMS ?: return null
    val campus = campus.toDomainOrNull() ?: return null
    return Building(
        campus = campus,
        buildingNumber = buildingNumber,
        buildingNameKor = buildingNameKor,
        buildingNameEng = buildingNameEng,
        coordinate = GeoCoordinate(
            latitude = location.latitude,
            longitude = location.longitude,
        ),
    )
}

private fun LectureBuilding.Campus.toDomainOrNull(): Campus? = when (this) {
    LectureBuilding.Campus.GWANAK -> Campus.GWANAK
    LectureBuilding.Campus.YEONGEON -> Campus.YEONGEON
    LectureBuilding.Campus.PYEONGCHANG -> Campus.PYEONGCHANG
    LectureBuilding.Campus.UNKNOWN -> null
}

// endregion

// region 내부 헬퍼

// NOTE: 응답에 없는 _id 는 null 이다.
private fun ClassPlaceAndTimeLegacyDto.toLectureSession(): LectureSession = LectureSession(
    id = null,
    // NOTE: DayOfWeek 는 1이 월요일이고, 우리 서버는 0이 월요일이다
    day = DayOfWeek.of(day + 1),
    startTime = LocalTime.ofSecondOfDay(startMinute * 60L),
    endTime = LocalTime.ofSecondOfDay(endMinute * 60L),
    place = place ?: "",
)

private fun ClassTimeLocalEntity.toLectureSession(): LectureSession = LectureSession(
    id = id,
    // NOTE: DayOfWeek 는 1이 월요일이고, 우리 서버는 0이 월요일이다
    day = DayOfWeek.of(day + 1),
    startTime = LocalTime.ofSecondOfDay(startMinute * 60L),
    endTime = LocalTime.ofSecondOfDay(endMinute * 60L),
    place = place,
)

private fun ClassPlaceAndTimeDto.toLectureSession(lectureId: String): LectureSession = LectureSession(
    id = lectureId,
    // NOTE: DayOfWeek 는 1이 월요일이고, 우리 서버는 0이 월요일이다
    day = DayOfWeek.of(day + 1),
    startTime = LocalTime.ofSecondOfDay(startMinute * 60L),
    endTime = LocalTime.ofSecondOfDay(endMinute * 60L),
    place = place ?: "",
)

private fun LectureSession.toClassPlaceAndTimeLegacyRequestDto(): ClassPlaceAndTimeLegacyRequestDto = ClassPlaceAndTimeLegacyRequestDto(
    // NOTE: DayOfWeek 는 1이 월요일이고, 우리 서버는 0이 월요일이다
    day = day.value - 1,
    place = place,
    startMinute = startTime.hour * 60 + startTime.minute,
    endMinute = endTime.hour * 60 + endTime.minute,
)

private fun colorToLectureColor(colorIndex: Int, fgRaw: String?, bgRaw: String?): LectureColor = if (colorIndex == 0) {
    LectureColor.Custom(
        foreground = fgRaw?.let { parseHexColor(it) } ?: 0xFFFFFFFF.toInt(),
        background = bgRaw?.let { parseHexColor(it) } ?: 0xFFFFFFFF.toInt(),
    )
} else {
    LectureColor.BuiltIn(colorIndex = colorIndex - 1)
}

private fun colorSetToLectureColor(colorIndex: Int, color: ColorSet?): LectureColor = if (colorIndex == 0) {
    LectureColor.Custom(
        foreground = color?.fg?.let { parseHexColor(it) } ?: 0xFFFFFFFF.toInt(),
        background = color?.bg?.let { parseHexColor(it) } ?: 0xFFFFFFFF.toInt(),
    )
} else {
    LectureColor.BuiltIn(colorIndex = colorIndex - 1)
}

// NOTE: 검색 강의는 색이 없어 colorIndex 0, 빈 color 를 보낸다.
private fun Lecture.toColorIndex(): Int = when (this) {
    is LocalLecture -> ((color as? LectureColor.BuiltIn)?.colorIndex ?: -1) + 1
    is SearchedLecture -> 0
}

// NOTE: 기본 색은 빈 color 를 보낸다.
private fun Lecture.toColorSet(): ColorSet = when (val color = (this as? LocalLecture)?.color) {
    is LectureColor.Custom -> ColorSet(
        fg = "#%06X".format(0xFFFFFF and color.foreground),
        bg = "#%06X".format(0xFFFFFF and color.background),
    )
    is LectureColor.BuiltIn, null -> ColorSet()
}

// endregion
