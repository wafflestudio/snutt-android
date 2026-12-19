package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.di.ApplicationModule
import com.wafflestudio.snutt2.network.dto.openapi.TimetableBriefDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLegacyDto
import com.wafflestudio.snutt2.network.dto.openapi.UserDto
import com.wafflestudio.snutt2.storage.model.ClassTimeLocalEntity
import com.wafflestudio.snutt2.storage.model.ColorLocalEntity
import com.wafflestudio.snutt2.storage.model.LectureLocalEntity
import com.wafflestudio.snutt2.storage.model.LectureReviewLocalEntity
import com.wafflestudio.snutt2.storage.model.NicknameLocalEntity
import com.wafflestudio.snutt2.storage.model.SimpleTableLocalEntity
import com.wafflestudio.snutt2.storage.model.TableLocalEntity
import com.wafflestudio.snutt2.storage.model.UserLocalEntity
import org.junit.Test
import kotlin.test.assertEquals

/**
 * 서버 응답 JSON → DTO → LocalEntity 변환 결과를 고정한다.
 *
 * LocalEntity 는 SharedPreference 에 저장되므로, 응답 DTO 를 바꾸더라도 같은 응답에서 같은 LocalEntity 가 나와야 한다.
 * fixture JSON 은 서버 OpenAPI 스펙의 응답 형태를 따른다.
 */
class DtoToLocalEntityMapperTest {

    private val moshi = ApplicationModule.provideMoshi()

    @Test
    fun `timetable response maps to TableLocalEntity`() {
        val json = """
            {
              "_id": "t1",
              "user_id": "u1",
              "year": 2025,
              "semester": 1,
              "lecture_list": [
                {
                  "_id": "L1",
                  "academic_year": "3학년",
                  "category": "",
                  "class_time_json": [
                    {"day": 0, "place": "302-308", "startMinute": 570, "endMinute": 645, "start_time": "09:30", "end_time": "10:45", "len": 1.25, "start": 1.5},
                    {"day": 2, "place": "", "startMinute": 570, "endMinute": 645, "start_time": "09:30", "end_time": "10:45", "len": 1.25, "start": 1.5}
                  ],
                  "classification": "전필",
                  "credit": 3,
                  "department": "컴퓨터공학부",
                  "instructor": "홍길동",
                  "lecture_number": "001",
                  "quota": 80,
                  "freshman_quota": 5,
                  "remark": "비고",
                  "course_number": "M1522.000900",
                  "course_title": "운영체제",
                  "color": {"bg": "#1BD0C8", "fg": "#FFFFFF"},
                  "colorIndex": 0,
                  "lecture_id": "ORIG_L1",
                  "snuttEvLecture": {"evLectureId": 4321},
                  "categoryPre2025": "전공"
                },
                {
                  "_id": "L2",
                  "class_time_json": [
                    {"day": 4, "place": "집", "startMinute": 1200, "endMinute": 1260, "start_time": "20:00", "end_time": "21:00", "len": 1.0, "start": 12.0}
                  ],
                  "course_title": "운동",
                  "colorIndex": 3
                }
              ],
              "title": "내 시간표",
              "theme": 2,
              "themeId": "custom-theme",
              "isPrimary": true,
              "updated_at": "2025-03-01T10:00:00.000Z"
            }
        """.trimIndent()

        val expected = TableLocalEntity(
            id = "t1",
            year = 2025,
            semester = 1,
            title = "내 시간표",
            lectureList = listOf(
                LectureLocalEntity(
                    id = "L1",
                    lecture_id = "ORIG_L1",
                    classification = "전필",
                    department = "컴퓨터공학부",
                    academic_year = "3학년",
                    course_number = "M1522.000900",
                    lecture_number = "001",
                    course_title = "운영체제",
                    credit = 3,
                    class_time_json = listOf(
                        ClassTimeLocalEntity(day = 0, place = "302-308", id = null, startMinute = 570, endMinute = 645),
                        ClassTimeLocalEntity(day = 2, place = "", id = null, startMinute = 570, endMinute = 645),
                    ),
                    instructor = "홍길동",
                    quota = 80,
                    freshmanQuota = 5,
                    remark = "비고",
                    category = "",
                    categoryPre2025 = "전공",
                    colorIndex = 0,
                    color = ColorLocalEntity(fgRaw = "#FFFFFF", bgRaw = "#1BD0C8"),
                    registrationCount = 0,
                    wasFull = false,
                    review = LectureReviewLocalEntity(id = "4321", rating = null, reviewCount = null),
                ),
                LectureLocalEntity(
                    id = "L2",
                    lecture_id = null,
                    classification = null,
                    department = null,
                    academic_year = null,
                    course_number = null,
                    lecture_number = null,
                    course_title = "운동",
                    credit = 0,
                    class_time_json = listOf(
                        ClassTimeLocalEntity(day = 4, place = "집", id = null, startMinute = 1200, endMinute = 1260),
                    ),
                    instructor = "",
                    quota = 0,
                    freshmanQuota = null,
                    remark = "",
                    category = null,
                    categoryPre2025 = null,
                    colorIndex = 3,
                    color = ColorLocalEntity(fgRaw = null, bgRaw = null),
                    registrationCount = 0,
                    wasFull = false,
                    review = null,
                ),
            ),
            updatedAt = "2025-03-01T10:00:00.000Z",
            totalCredit = null,
            theme = 2,
            themeId = "custom-theme",
            isPrimary = true,
        )

        val dto = moshi.adapter(TimetableLegacyDto::class.java).fromJson(json)!!
        assertEquals(expected, dto.toLocalEntity())
    }

    @Test
    fun `timetable brief response maps to SimpleTableLocalEntity`() {
        val json = """
            {"_id": "t1", "year": 2025, "semester": 3, "title": "여름", "isPrimary": false, "updated_at": "2025-06-01T00:00:00.000Z", "total_credit": 12}
        """.trimIndent()

        val expected = SimpleTableLocalEntity(
            id = "t1",
            year = 2025,
            semester = 3,
            title = "여름",
            updatedAt = "2025-06-01T00:00:00.000Z",
            totalCredit = 12,
            isPrimary = false,
        )

        val dto = moshi.adapter(TimetableBriefDto::class.java).fromJson(json)!!
        assertEquals(expected, dto.toLocalEntity())
    }

    @Test
    fun `user response maps to UserLocalEntity`() {
        val json = """
            {
              "id": "u1",
              "isAdmin": false,
              "regDate": "2020-01-01T00:00:00.000Z",
              "notificationCheckedAt": "2025-01-01T00:00:00.000Z",
              "email": "snutt@example.com",
              "localId": "snutt",
              "nickname": {"nickname": "와플", "tag": "1234"}
            }
        """.trimIndent()

        val expected = UserLocalEntity(
            isAdmin = false,
            regDate = "2020-01-01T00:00:00.000Z",
            notificationCheckedAt = "2025-01-01T00:00:00.000Z",
            email = "snutt@example.com",
            localId = "snutt",
            fbName = null,
            nickname = NicknameLocalEntity(nickname = "와플", tag = "1234"),
        )

        val dto = moshi.adapter(UserDto::class.java).fromJson(json)!!
        assertEquals(expected, dto.toLocalEntity())
    }
}
