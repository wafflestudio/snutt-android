package com.wafflestudio.snutt2.domain.model

import java.time.LocalDateTime
import java.time.LocalTime

sealed interface TodayLectureSession {
    val lecture: LocalLecture
    val session: LectureSession

    val nextChangeAt: LocalTime

    data class Ongoing(
        override val lecture: LocalLecture,
        override val session: LectureSession,
    ) : TodayLectureSession {
        override val nextChangeAt: LocalTime get() = session.endTime
    }

    data class Upcoming(
        override val lecture: LocalLecture,
        override val session: LectureSession,
    ) : TodayLectureSession {
        override val nextChangeAt: LocalTime get() = session.startTime
    }
}

fun List<LocalLecture>.findCurrentOrNextSessionToday(now: LocalDateTime): TodayLectureSession? {
    val time = now.toLocalTime()
    val todaySessions = flatMap { lecture -> lecture.lectureSessions.map { lecture to it } }
        .filter { (_, session) -> session.day == now.dayOfWeek }

    todaySessions
        .filter { (_, session) -> session.startTime <= time && time < session.endTime }
        .minByOrNull { (_, session) -> session.endTime }
        ?.let { (lecture, session) -> return TodayLectureSession.Ongoing(lecture, session) }

    return todaySessions
        .filter { (_, session) -> session.startTime > time }
        .minByOrNull { (_, session) -> session.startTime }
        ?.let { (lecture, session) -> TodayLectureSession.Upcoming(lecture, session) }
}
