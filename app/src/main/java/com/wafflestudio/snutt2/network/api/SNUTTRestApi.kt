package com.wafflestudio.snutt2.network.api

import com.wafflestudio.snutt2.network.dto.BuildingsResponse
import com.wafflestudio.snutt2.network.dto.DeleteLectureResults
import com.wafflestudio.snutt2.network.dto.DeleteTableResults
import com.wafflestudio.snutt2.network.dto.DiaryQuestionnaireDto
import com.wafflestudio.snutt2.network.dto.DiaryQuestionnaireRequestDto
import com.wafflestudio.snutt2.network.dto.DiarySubmissionRequestDto
import com.wafflestudio.snutt2.network.dto.DiaryTargetLectureDto
import com.wafflestudio.snutt2.network.dto.GetBookmarkListResults
import com.wafflestudio.snutt2.network.dto.GetCoursebookResults
import com.wafflestudio.snutt2.network.dto.GetCoursebooksOfficialResults
import com.wafflestudio.snutt2.network.dto.GetDailyClassTypesResults
import com.wafflestudio.snutt2.network.dto.GetLectureReviewSummaryResult
import com.wafflestudio.snutt2.network.dto.GetMyDiarySubmissionsResults
import com.wafflestudio.snutt2.network.dto.GetNotificationCountResults
import com.wafflestudio.snutt2.network.dto.GetNotificationResults
import com.wafflestudio.snutt2.network.dto.GetPopupResults
import com.wafflestudio.snutt2.network.dto.GetRecentTableResults
import com.wafflestudio.snutt2.network.dto.GetRemoteConfigResponse
import com.wafflestudio.snutt2.network.dto.GetSemesterStatusResult
import com.wafflestudio.snutt2.network.dto.GetTableByIdResults
import com.wafflestudio.snutt2.network.dto.GetTableListResults
import com.wafflestudio.snutt2.network.dto.GetTagListResults
import com.wafflestudio.snutt2.network.dto.GetThemesResults
import com.wafflestudio.snutt2.network.dto.GetTimetableRemindersResults
import com.wafflestudio.snutt2.network.dto.GetVacancyLecturesResults
import com.wafflestudio.snutt2.network.dto.OkResponseDto
import com.wafflestudio.snutt2.network.dto.PatchThemeParams
import com.wafflestudio.snutt2.network.dto.PatchThemeResults
import com.wafflestudio.snutt2.network.dto.PostBookmarkParams
import com.wafflestudio.snutt2.network.dto.PostCopyTableResults
import com.wafflestudio.snutt2.network.dto.PostCopyThemeResults
import com.wafflestudio.snutt2.network.dto.PostCustomLectureParams
import com.wafflestudio.snutt2.network.dto.PostCustomLectureResults
import com.wafflestudio.snutt2.network.dto.PostLectureParams
import com.wafflestudio.snutt2.network.dto.PostSearchQueryParams
import com.wafflestudio.snutt2.network.dto.PostSearchQueryResults
import com.wafflestudio.snutt2.network.dto.PostTableParams
import com.wafflestudio.snutt2.network.dto.PostTableResults
import com.wafflestudio.snutt2.network.dto.PostThemeParams
import com.wafflestudio.snutt2.network.dto.PostThemeResults
import com.wafflestudio.snutt2.network.dto.PushPreferenceDto
import com.wafflestudio.snutt2.network.dto.PutLectureParams
import com.wafflestudio.snutt2.network.dto.PutLectureResults
import com.wafflestudio.snutt2.network.dto.PutTableParams
import com.wafflestudio.snutt2.network.dto.PutTableResults
import com.wafflestudio.snutt2.network.dto.PutTableThemeParams
import com.wafflestudio.snutt2.network.dto.PutTableThemeResult
import com.wafflestudio.snutt2.network.dto.PutTimetableLectureReminderParams
import com.wafflestudio.snutt2.network.dto.ResetLectureResults
import com.wafflestudio.snutt2.network.dto.TimetableLectureReminderDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Created by makesource on 2016. 1. 16..
 */
interface SNUTTRestApi {
    // API Basics and Auth
    @GET("/v1/notification")
    suspend fun _getNotification(
        @Query(value = "limit") limit: Int,
        @Query(value = "offset") offset: Int,
        @Query(value = "explicit") explicit: Int,
    ): GetNotificationResults

    @GET("/v1/notification/count")
    suspend fun _getNotificationCount(): GetNotificationCountResults

    @GET("/v1/tags/{year}/{semester}")
    suspend fun _getTagList(
        @Path("year") year: Int,
        @Path("semester") semester: Int,
    ): GetTagListResults

    @POST("/v1/search_query")
    suspend fun _postSearchQuery(
        @Body body: PostSearchQueryParams,
    ): PostSearchQueryResults

    @GET("/v1/course_books")
    suspend fun _getCoursebook(): GetCoursebookResults

    // API Timetable
    @GET("/v1/tables")
    suspend fun _getTableList(): GetTableListResults

    @POST("/v1/tables")
    suspend fun _postTable(
        @Body body: PostTableParams,
    ): PostTableResults

    @GET("/v1/tables/{id}")
    suspend fun _getTableById(
        @Path("id") id: String,
    ): GetTableByIdResults

    @GET("/v1/tables/recent")
    suspend fun _getRecentTable(): GetRecentTableResults

    @DELETE("/v1/tables/{id}")
    suspend fun _deleteTable(
        @Path("id") id: String,
    ): DeleteTableResults

    @PUT("/v1/tables/{id}")
    suspend fun _putTable(
        @Path("id") id: String,
        @Body body: PutTableParams,
    ): PutTableResults

    @PUT("/v1/tables/{id}/theme")
    suspend fun _putTableTheme(
        @Path("id") id: String,
        @Body body: PutTableThemeParams,
    ): PutTableThemeResult

    @POST("/v1/tables/{id}/copy")
    suspend fun _copyTable(
        @Path("id") id: String,
    ): PostCopyTableResults

    @POST("/v1/tables/{id}/lecture")
    suspend fun _postCustomLecture(
        @Path("id") id: String,
        @Body body: PostCustomLectureParams,
    ): PostCustomLectureResults

    @POST("/v1/tables/{id}/lecture/{lecture_id}")
    suspend fun _postAddLecture(
        @Path("id") id: String,
        @Path("lecture_id") lecture_id: String,
        @Body is_forced: PostLectureParams,
    ): PostCustomLectureResults

    @DELETE("/v1/tables/{id}/lecture/{lecture_id}")
    suspend fun _deleteLecture(
        @Path("id") id: String,
        @Path("lecture_id") lecture_id: String,
    ): DeleteLectureResults

    @PUT("/v1/tables/{id}/lecture/{lecture_id}")
    suspend fun _putLecture(
        @Path("id") id: String,
        @Path("lecture_id") lecture_id: String,
        @Body body: PutLectureParams,
    ): PutLectureResults

    @PUT("/v1/tables/{id}/lecture/{lecture_id}/reset")
    suspend fun _resetLecture(
        @Path("id") id: String,
        @Path("lecture_id") lecture_id: String,
    ): ResetLectureResults

    @GET("/v1/tables/{timetableId}/lecture/reminders")
    suspend fun _getTimetableReminders(
        @Path("timetableId") timetableId: String,
    ): GetTimetableRemindersResults

    @GET("/v1/tables/{timetableId}/lecture/{timetableLectureId}/reminder")
    suspend fun _getTimetableLectureReminder(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
    ): TimetableLectureReminderDto

    @PUT("/v1/tables/{timetableId}/lecture/{timetableLectureId}/reminder")
    suspend fun _putTimetableLectureReminder(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
        @Body body: PutTimetableLectureReminderParams,
    ): TimetableLectureReminderDto

    @DELETE("/v1/tables/{timetableId}/lecture/{timetableLectureId}/reminder")
    suspend fun _deleteTimetableLectureReminder(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
    )

    @GET("/v1/course_books/official")
    suspend fun _getCoursebooksOfficial(
        @Query(value = "year") year: Long,
        @Query(value = "semester") semester: Long,
        @Query(value = "course_number") courseNumber: String,
        @Query(value = "lecture_number") lectureNumber: String,
    ): GetCoursebooksOfficialResults

    @GET("/v1/popups")
    suspend fun _getPopup(): GetPopupResults

    @GET("/v1/bookmarks")
    suspend fun _getBookmarkList(
        @Query(value = "year") year: Long,
        @Query(value = "semester") semester: Long,
    ): GetBookmarkListResults

    @POST("/v1/bookmarks/lecture")
    suspend fun _addBookmark(
        @Body body: PostBookmarkParams,
    )

    @HTTP(method = "DELETE", path = "/v1/bookmarks/lecture", hasBody = true)
    suspend fun _deleteBookmark(
        @Body body: PostBookmarkParams,
    )

    @GET("/v1/vacancy-notifications/lectures")
    suspend fun _getVacancyLectures(): GetVacancyLecturesResults

    @POST("/v1/vacancy-notifications/lectures/{lectureId}")
    suspend fun _postVacancyLecture(
        @Path("lectureId") lectureId: String,
    )

    @DELETE("/v1/vacancy-notifications/lectures/{lectureId}")
    suspend fun _deleteVacancyLecture(
        @Path("lectureId") lectureId: String,
    )

    @GET("/v1/configs")
    suspend fun _getRemoteConfig(): GetRemoteConfigResponse

    @POST("/v1/tables/{id}/primary")
    suspend fun _postPrimaryTable(
        @Path("id") tableId: String,
    )

    @DELETE("/v1/tables/{id}/primary")
    suspend fun _deletePrimaryTable(
        @Path("id") tableId: String,
    )

    @GET("/v1/themes")
    suspend fun _getThemes(): GetThemesResults

    @POST("/v1/themes")
    suspend fun _postTheme(
        @Body body: PostThemeParams,
    ): PostThemeResults

    @DELETE("/v1/themes/{themeId}")
    suspend fun _deleteTheme(
        @Path("themeId") themeId: String,
    )

    @PATCH("/v1/themes/{themeId}")
    suspend fun _patchTheme(
        @Path("themeId") themeId: String,
        @Body patchThemeParams: PatchThemeParams,
    ): PatchThemeResults

    @POST("/v1/themes/{themeId}/copy")
    suspend fun _postCopyTheme(
        @Path("themeId") themeId: String,
    ): PostCopyThemeResults

    @GET("/v1/buildings")
    suspend fun _getBuildings(
        @Query("places") places: String,
    ): BuildingsResponse

    @GET("/v1/ev/lectures/{lectureId}/summary")
    suspend fun _getLectureReviewSummary(
        @Path("lectureId") lectureId: String,
    ): GetLectureReviewSummaryResult

    @GET("/v1/push/preferences")
    suspend fun _getPushPreferences(): PushPreferenceDto

    @POST("/v1/push/preferences")
    suspend fun _postPushPreferences(
        @Body pushPreferences: PushPreferenceDto,
    )

    @GET("/v1/semesters/status")
    suspend fun _getSemesterStatus(): GetSemesterStatusResult

    @POST("/v1/diary")
    suspend fun _submitDiary(
        @Body body: DiarySubmissionRequestDto,
    ): OkResponseDto

    @GET("/v1/diary/dailyClassTypes")
    suspend fun _getDailyClassTypes(): GetDailyClassTypesResults

    @GET("/v1/diary/my")
    suspend fun _getMyDiarySubmissions(): GetMyDiarySubmissionsResults

    @GET("/v1/diary/target")
    suspend fun _getDiaryTargetLecture(
        @Query("year") year: Int,
        @Query("semester") semester: Int,
    ): DiaryTargetLectureDto

    @POST("/v1/diary/questionnaire")
    suspend fun _getQuestionnaireFromActivities(
        @Body body: DiaryQuestionnaireRequestDto,
    ): DiaryQuestionnaireDto

    @DELETE("/v1/diary/{id}")
    suspend fun _removeDiarySubmission(
        @Path("id") id: String,
    ): OkResponseDto
}
