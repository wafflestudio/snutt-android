package com.wafflestudio.snutt2.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

class TodayLectureSessionTest {

    private val mondayAt10 = LocalDateTime.of(2026, 11, 16, 10, 0)

    private fun lecture(
        id: String,
        day: DayOfWeek,
        start: LocalTime,
        end: LocalTime = start.plusHours(1),
    ) = CustomLecture.Empty.copy(
        id = id,
        lectureSessions = listOf(LectureSession.Default.copy(day = day, startTime = start, endTime = end)),
    )

    @Test
    fun `returns Ongoing with end time as next change when a lecture is in progress`() {
        val lectures = listOf(
            lecture("ongoing", DayOfWeek.MONDAY, LocalTime.of(9, 30), LocalTime.of(10, 45)),
            lecture("next", DayOfWeek.MONDAY, LocalTime.of(11, 0)),
        )

        val result = lectures.findCurrentOrNextSessionToday(mondayAt10)

        assertTrue(result is TodayLectureSession.Ongoing)
        assertEquals("ongoing", result?.lecture?.id)
        assertEquals(LocalTime.of(10, 45), result?.nextChangeAt)
    }

    @Test
    fun `treats lecture starting now as Ongoing`() {
        val lectures = listOf(lecture("now", DayOfWeek.MONDAY, LocalTime.of(10, 0)))

        assertTrue(lectures.findCurrentOrNextSessionToday(mondayAt10) is TodayLectureSession.Ongoing)
    }

    @Test
    fun `excludes lecture ending now and returns next lecture`() {
        val lectures = listOf(
            lecture("ended", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0)),
            lecture("next", DayOfWeek.MONDAY, LocalTime.of(13, 0)),
        )

        val result = lectures.findCurrentOrNextSessionToday(mondayAt10)

        assertTrue(result is TodayLectureSession.Upcoming)
        assertEquals("next", result?.lecture?.id)
    }

    @Test
    fun `returns earliest Upcoming with start time as next change when no lecture is in progress`() {
        val lectures = listOf(
            lecture("late", DayOfWeek.MONDAY, LocalTime.of(15, 0)),
            lecture("early", DayOfWeek.MONDAY, LocalTime.of(11, 0)),
        )

        val result = lectures.findCurrentOrNextSessionToday(mondayAt10)

        assertTrue(result is TodayLectureSession.Upcoming)
        assertEquals("early", result?.lecture?.id)
        assertEquals(LocalTime.of(11, 0), result?.nextChangeAt)
    }

    @Test
    fun `returns lecture ending first when ongoing lectures overlap`() {
        val lectures = listOf(
            lecture("long", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0)),
            lecture("short", DayOfWeek.MONDAY, LocalTime.of(9, 30), LocalTime.of(10, 30)),
        )

        assertEquals("short", lectures.findCurrentOrNextSessionToday(mondayAt10)?.lecture?.id)
    }

    @Test
    fun `returns null when no lectures remain today`() {
        val lectures = listOf(
            lecture("ended", DayOfWeek.MONDAY, LocalTime.of(8, 0)),
            lecture("tue", DayOfWeek.TUESDAY, LocalTime.of(11, 0)),
        )

        assertNull(lectures.findCurrentOrNextSessionToday(mondayAt10))
    }
}
