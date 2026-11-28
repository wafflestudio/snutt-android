// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.api.openapi

import com.wafflestudio.snutt2.network.dto.openapi.AdminUserSearchResponse
import com.wafflestudio.snutt2.network.dto.openapi.AuthProvidersCheckDto
import com.wafflestudio.snutt2.network.dto.openapi.BookmarkLectureModifyRequest
import com.wafflestudio.snutt2.network.dto.openapi.BookmarkResponse
import com.wafflestudio.snutt2.network.dto.openapi.ConfigResponse
import com.wafflestudio.snutt2.network.dto.openapi.CoursebookDto
import com.wafflestudio.snutt2.network.dto.openapi.CoursebookOfficialResponse
import com.wafflestudio.snutt2.network.dto.openapi.CoursebookResponse
import com.wafflestudio.snutt2.network.dto.openapi.CustomTimetableLectureAddLegacyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.DiaryAddQuestionRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.DiaryDailyClassType
import com.wafflestudio.snutt2.network.dto.openapi.DiaryDailyClassTypeDto
import com.wafflestudio.snutt2.network.dto.openapi.DiaryQuestion
import com.wafflestudio.snutt2.network.dto.openapi.DiaryQuestionnaireDto
import com.wafflestudio.snutt2.network.dto.openapi.DiaryQuestionnaireRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.DiarySubmissionRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.DiarySubmissionsOfYearSemesterDto
import com.wafflestudio.snutt2.network.dto.openapi.DiaryTargetLectureDto
import com.wafflestudio.snutt2.network.dto.openapi.EmailResponse
import com.wafflestudio.snutt2.network.dto.openapi.EmailVerificationResultDto
import com.wafflestudio.snutt2.network.dto.openapi.ExistenceResponse
import com.wafflestudio.snutt2.network.dto.openapi.FacebookLoginRequest
import com.wafflestudio.snutt2.network.dto.openapi.FeedbackPostRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.FileUploadUriDto
import com.wafflestudio.snutt2.network.dto.openapi.ForcedReq
import com.wafflestudio.snutt2.network.dto.openapi.FriendRequest
import com.wafflestudio.snutt2.network.dto.openapi.FriendRequestLinkResponse
import com.wafflestudio.snutt2.network.dto.openapi.FriendResponse
import com.wafflestudio.snutt2.network.dto.openapi.GetMaskedEmailRequest
import com.wafflestudio.snutt2.network.dto.openapi.GetSemesterStatusResponse
import com.wafflestudio.snutt2.network.dto.openapi.InsertNotificationRequest
import com.wafflestudio.snutt2.network.dto.openapi.LectureDto
import com.wafflestudio.snutt2.network.dto.openapi.ListResponseFriendResponse
import com.wafflestudio.snutt2.network.dto.openapi.ListResponseLectureBuilding
import com.wafflestudio.snutt2.network.dto.openapi.ListResponsePopupResponse
import com.wafflestudio.snutt2.network.dto.openapi.ListResponseTimetableThemeDto
import com.wafflestudio.snutt2.network.dto.openapi.LocalLoginRequest
import com.wafflestudio.snutt2.network.dto.openapi.LocalRegisterRequest
import com.wafflestudio.snutt2.network.dto.openapi.LoginResponse
import com.wafflestudio.snutt2.network.dto.openapi.LogoutRequest
import com.wafflestudio.snutt2.network.dto.openapi.NotificationCountResponse
import com.wafflestudio.snutt2.network.dto.openapi.NotificationResponse
import com.wafflestudio.snutt2.network.dto.openapi.OkResponse
import com.wafflestudio.snutt2.network.dto.openapi.PasswordChangeRequest
import com.wafflestudio.snutt2.network.dto.openapi.PasswordResetRequest
import com.wafflestudio.snutt2.network.dto.openapi.PatchConfigRequest
import com.wafflestudio.snutt2.network.dto.openapi.PopupResponse
import com.wafflestudio.snutt2.network.dto.openapi.PostConfigRequest
import com.wafflestudio.snutt2.network.dto.openapi.PostPopupRequest
import com.wafflestudio.snutt2.network.dto.openapi.PushPreferenceDto
import com.wafflestudio.snutt2.network.dto.openapi.RegistrationDate
import com.wafflestudio.snutt2.network.dto.openapi.SearchQueryLegacy
import com.wafflestudio.snutt2.network.dto.openapi.SemesterRegistrationPeriod
import com.wafflestudio.snutt2.network.dto.openapi.SendEmailRequest
import com.wafflestudio.snutt2.network.dto.openapi.SnuttEvLectureSummaryDto
import com.wafflestudio.snutt2.network.dto.openapi.SocialLoginRequest
import com.wafflestudio.snutt2.network.dto.openapi.TagListResponse
import com.wafflestudio.snutt2.network.dto.openapi.TagListUpdateTimeResponse
import com.wafflestudio.snutt2.network.dto.openapi.TimetableAddRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableBriefDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureModifyLegacyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureReminderDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLectureReminderModifyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableLegacyDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableModifyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableModifyThemeRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableThemeAddRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableThemeDownloadRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableThemeDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableThemeModifyRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TimetableThemePublishRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.TokenResponse
import com.wafflestudio.snutt2.network.dto.openapi.UpdateFriendDisplayNameRequest
import com.wafflestudio.snutt2.network.dto.openapi.UserDto
import com.wafflestudio.snutt2.network.dto.openapi.UserLegacyDto
import com.wafflestudio.snutt2.network.dto.openapi.UserPatchRequest
import com.wafflestudio.snutt2.network.dto.openapi.VacancyNotificationLecturesResponse
import com.wafflestudio.snutt2.network.dto.openapi.VerificationCodeRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface SNUTTRestApi {
    @GET("/v1/admin/configs/{name}")
    suspend fun get_v1_admin_configs__name(
        @Path("name") name: String,
    ): List<ConfigResponse>

    @POST("/v1/admin/configs/{name}")
    suspend fun post_v1_admin_configs__name(
        @Path("name") name: String,
        @Body body: PostConfigRequest,
    ): ConfigResponse

    @PATCH("/v1/admin/configs/{name}/{id}")
    suspend fun patch_v1_admin_configs__name__id(
        @Path("name") name: String,
        @Path("id") id: String,
        @Body body: PatchConfigRequest,
    ): ConfigResponse

    @DELETE("/v1/admin/configs/{name}/{id}")
    suspend fun delete_v1_admin_configs__name__id(
        @Path("name") name: String,
        @Path("id") id: String,
    )

    @GET("/v1/admin/diary/dailyClassTypes")
    suspend fun get_v1_admin_diary_dailyClassTypes(): List<DiaryDailyClassType>

    @POST("/v1/admin/diary/dailyClassTypes")
    suspend fun post_v1_admin_diary_dailyClassTypes(
        @Query("name") name: String,
    ): OkResponse

    @DELETE("/v1/admin/diary/dailyClassTypes")
    suspend fun delete_v1_admin_diary_dailyClassTypes(
        @Query("name") name: String,
    ): OkResponse

    @POST("/v1/admin/diary/notifier/trigger")
    suspend fun post_v1_admin_diary_notifier_trigger(): OkResponse

    @GET("/v1/admin/diary/questions")
    suspend fun get_v1_admin_diary_questions(): List<DiaryQuestion>

    @POST("/v1/admin/diary/questions")
    suspend fun post_v1_admin_diary_questions(
        @Body body: DiaryAddQuestionRequestDto,
    ): OkResponse

    @DELETE("/v1/admin/diary/questions/{id}")
    suspend fun delete_v1_admin_diary_questions__id(
        @Path("id") id: String,
    ): OkResponse

    @POST("/v1/admin/images/{source}/upload-uris")
    suspend fun post_v1_admin_images__source_upload___uris(
        @Path("source") source: String,
        @Query("count") count: Int? = null,
    ): List<FileUploadUriDto>

    @POST("/v1/admin/insert_noti")
    suspend fun post_v1_admin_insert____noti(
        @Body body: InsertNotificationRequest,
    ): OkResponse

    @POST("/v1/admin/popups")
    suspend fun post_v1_admin_popups(
        @Body body: PostPopupRequest,
    ): PopupResponse

    @DELETE("/v1/admin/popups/{id}")
    suspend fun delete_v1_admin_popups__id(
        @Path("id") id: String,
    )

    @GET("/v1/admin/registrationPeriods")
    suspend fun get_v1_admin_registrationPeriods(): List<SemesterRegistrationPeriod>

    @GET("/v1/admin/registrationPeriods/{year}/{semester}")
    suspend fun get_v1_admin_registrationPeriods__year__semester(
        @Path("year") year: Int,
        @Path("semester") semester: Int,
    ): SemesterRegistrationPeriod

    @PATCH("/v1/admin/registrationPeriods/{year}/{semester}")
    suspend fun patch_v1_admin_registrationPeriods__year__semester(
        @Path("year") year: Int,
        @Path("semester") semester: Int,
        @Body body: List<RegistrationDate>,
    ): OkResponse

    @DELETE("/v1/admin/registrationPeriods/{year}/{semester}")
    suspend fun delete_v1_admin_registrationPeriods__year__semester(
        @Path("year") year: Int,
        @Path("semester") semester: Int,
    ): OkResponse

    @GET("/v1/admin/users/search")
    suspend fun get_v1_admin_users_search(
        @Query("email") email: String,
    ): List<AdminUserSearchResponse>

    @POST("/v1/auth/id/find")
    suspend fun post_v1_auth_id_find(
        @Body body: SendEmailRequest,
    ): OkResponse

    @POST("/v1/auth/login/apple")
    suspend fun post_v1_auth_login_apple(
        @Body body: SocialLoginRequest,
    ): LoginResponse

    @POST("/v1/auth/login/facebook")
    suspend fun post_v1_auth_login_facebook(
        @Body body: SocialLoginRequest,
    ): LoginResponse

    @POST("/v1/auth/login/google")
    suspend fun post_v1_auth_login_google(
        @Body body: SocialLoginRequest,
    ): LoginResponse

    @POST("/v1/auth/login/kakao")
    suspend fun post_v1_auth_login_kakao(
        @Body body: SocialLoginRequest,
    ): LoginResponse

    @POST("/v1/auth/login_apple")
    suspend fun post_v1_auth_login____apple(
        @Body body: SocialLoginRequest,
    ): LoginResponse

    @POST("/v1/auth/login_fb")
    suspend fun post_v1_auth_login____fb(
        @Body body: FacebookLoginRequest,
    ): LoginResponse

    @POST("/v1/auth/login_local")
    suspend fun post_v1_auth_login____local(
        @Body body: LocalLoginRequest,
    ): LoginResponse

    @POST("/v1/auth/logout")
    suspend fun post_v1_auth_logout(
        @Body body: LogoutRequest,
    ): OkResponse

    @POST("/v1/auth/password/reset")
    suspend fun post_v1_auth_password_reset(
        @Body body: PasswordResetRequest,
    ): OkResponse

    @POST("/v1/auth/password/reset/email/check")
    suspend fun post_v1_auth_password_reset_email_check(
        @Body body: GetMaskedEmailRequest,
    ): EmailResponse

    @POST("/v1/auth/password/reset/email/send")
    suspend fun post_v1_auth_password_reset_email_send(
        @Body body: SendEmailRequest,
    ): OkResponse

    @POST("/v1/auth/password/reset/verification/code")
    suspend fun post_v1_auth_password_reset_verification_code(
        @Body body: VerificationCodeRequest,
    ): OkResponse

    @POST("/v1/auth/register_local")
    suspend fun post_v1_auth_register____local(
        @Body body: LocalRegisterRequest,
    ): LoginResponse

    @GET("/v1/bookmarks")
    suspend fun get_v1_bookmarks(
        @Query("year") year: Int,
        @Query("semester") semester: Int,
    ): BookmarkResponse

    @POST("/v1/bookmarks/lecture")
    suspend fun post_v1_bookmarks_lecture(
        @Body body: BookmarkLectureModifyRequest,
    )

    @HTTP(method = "DELETE", path = "/v1/bookmarks/lecture", hasBody = true)
    suspend fun delete_v1_bookmarks_lecture(
        @Body body: BookmarkLectureModifyRequest,
    )

    @GET("/v1/bookmarks/lectures/{lectureId}/state")
    suspend fun get_v1_bookmarks_lectures__lectureId_state(
        @Path("lectureId") lectureId: String,
    ): ExistenceResponse

    @GET("/v1/buildings")
    suspend fun get_v1_buildings(
        @Query("places") places: String,
    ): ListResponseLectureBuilding

    @GET("/v1/configs")
    suspend fun get_v1_configs(): Map<String, Any?>

    @GET("/v1/course_books")
    suspend fun get_v1_course____books(): List<CoursebookResponse>

    @GET("/v1/course_books/official")
    suspend fun get_v1_course____books_official(
        @Query("year") year: Int,
        @Query("semester") semester: Int,
        @Query("course_number") course_number: String,
        @Query("lecture_number") lecture_number: String,
    ): CoursebookOfficialResponse

    @GET("/v1/course_books/recent")
    suspend fun get_v1_course____books_recent(): CoursebookResponse

    @POST("/v1/diary")
    suspend fun post_v1_diary(
        @Body body: DiarySubmissionRequestDto,
    ): OkResponse

    @GET("/v1/diary/dailyClassTypes")
    suspend fun get_v1_diary_dailyClassTypes(): List<DiaryDailyClassTypeDto>

    @GET("/v1/diary/my")
    suspend fun get_v1_diary_my(): List<DiarySubmissionsOfYearSemesterDto>

    @POST("/v1/diary/questionnaire")
    suspend fun post_v1_diary_questionnaire(
        @Body body: DiaryQuestionnaireRequestDto,
    ): DiaryQuestionnaireDto

    @GET("/v1/diary/target")
    suspend fun get_v1_diary_target(
        @Query("year") year: Int,
        @Query("semester") semester: Int,
    ): DiaryTargetLectureDto

    @DELETE("/v1/diary/{id}")
    suspend fun delete_v1_diary__id(
        @Path("id") id: String,
    ): OkResponse

    @GET("/v1/ev/lectures/{lectureId}/summary")
    suspend fun get_v1_ev_lectures__lectureId_summary(
        @Path("lectureId") lectureId: String,
    ): SnuttEvLectureSummaryDto

    @POST("/v1/feedback")
    suspend fun post_v1_feedback(
        @Body body: FeedbackPostRequestDto,
    ): OkResponse

    @GET("/v1/friends")
    suspend fun get_v1_friends(
        @Query("state") state: String,
    ): ListResponseFriendResponse

    @POST("/v1/friends")
    suspend fun post_v1_friends(
        @Body body: FriendRequest,
    )

    @POST("/v1/friends/accept-link/{requestToken}")
    suspend fun post_v1_friends_accept___link__requestToken(
        @Path("requestToken") requestToken: String,
    ): FriendResponse

    @GET("/v1/friends/generate-link")
    suspend fun get_v1_friends_generate___link(): FriendRequestLinkResponse

    @DELETE("/v1/friends/{friendId}")
    suspend fun delete_v1_friends__friendId(
        @Path("friendId") friendId: String,
    )

    @POST("/v1/friends/{friendId}/accept")
    suspend fun post_v1_friends__friendId_accept(
        @Path("friendId") friendId: String,
    )

    @GET("/v1/friends/{friendId}/coursebooks")
    suspend fun get_v1_friends__friendId_coursebooks(
        @Path("friendId") friendId: String,
    ): List<CoursebookDto>

    @POST("/v1/friends/{friendId}/decline")
    suspend fun post_v1_friends__friendId_decline(
        @Path("friendId") friendId: String,
    )

    @PATCH("/v1/friends/{friendId}/display-name")
    suspend fun patch_v1_friends__friendId_display___name(
        @Path("friendId") friendId: String,
        @Body body: UpdateFriendDisplayNameRequest,
    )

    @GET("/v1/friends/{friendId}/primary-table")
    suspend fun get_v1_friends__friendId_primary___table(
        @Path("friendId") friendId: String,
        @Query("semester") semester: Int,
        @Query("year") year: Int,
    ): TimetableDto

    @GET("/v1/friends/{friendId}/registered-course-books")
    suspend fun get_v1_friends__friendId_registered___course___books(
        @Path("friendId") friendId: String,
    ): List<CoursebookDto>

    @GET("/v1/notification")
    suspend fun get_v1_notification(
        @Query("offset") offset: Long? = null,
        @Query("limit") limit: Int? = null,
        @Query("explicit") explicit: Int? = null,
    ): List<NotificationResponse>

    @GET("/v1/notification/count")
    suspend fun get_v1_notification_count(): NotificationCountResponse

    @GET("/v1/popups")
    suspend fun get_v1_popups(): ListResponsePopupResponse

    @GET("/v1/push/preferences")
    suspend fun get_v1_push_preferences(): PushPreferenceDto

    @POST("/v1/push/preferences")
    suspend fun post_v1_push_preferences(
        @Body body: PushPreferenceDto,
    )

    @POST("/v1/search_query")
    suspend fun post_v1_search____query(
        @Body body: SearchQueryLegacy,
    ): List<LectureDto>

    @GET("/v1/semesters/status")
    suspend fun get_v1_semesters_status(): GetSemesterStatusResponse

    @GET("/v1/tables")
    suspend fun get_v1_tables(): List<TimetableBriefDto>

    @POST("/v1/tables")
    suspend fun post_v1_tables(
        @Query("source") source: String? = null,
        @Body body: TimetableAddRequestDto,
    ): List<TimetableBriefDto>

    @GET("/v1/tables/recent")
    suspend fun get_v1_tables_recent(): TimetableLegacyDto

    @GET("/v1/tables/{timetableId}")
    suspend fun get_v1_tables__timetableId(
        @Path("timetableId") timetableId: String,
    ): TimetableLegacyDto

    @PUT("/v1/tables/{timetableId}")
    suspend fun put_v1_tables__timetableId(
        @Path("timetableId") timetableId: String,
        @Body body: TimetableModifyRequestDto,
    ): List<TimetableBriefDto>

    @DELETE("/v1/tables/{timetableId}")
    suspend fun delete_v1_tables__timetableId(
        @Path("timetableId") timetableId: String,
    ): List<TimetableBriefDto>

    @POST("/v1/tables/{timetableId}/copy")
    suspend fun post_v1_tables__timetableId_copy(
        @Path("timetableId") timetableId: String,
    ): List<TimetableBriefDto>

    @POST("/v1/tables/{timetableId}/lecture")
    suspend fun post_v1_tables__timetableId_lecture(
        @Path("timetableId") timetableId: String,
        @Query("isForced") isForced: Boolean? = null,
        @Body body: CustomTimetableLectureAddLegacyRequestDto,
    ): TimetableLegacyDto

    @GET("/v1/tables/{timetableId}/lecture/reminders")
    suspend fun get_v1_tables__timetableId_lecture_reminders(
        @Path("timetableId") timetableId: String,
    ): List<TimetableLectureReminderDto>

    @POST("/v1/tables/{timetableId}/lecture/{lectureId}")
    suspend fun post_v1_tables__timetableId_lecture__lectureId(
        @Path("timetableId") timetableId: String,
        @Path("lectureId") lectureId: String,
        @Query("isForced") isForced: Boolean? = null,
        @Body body: ForcedReq,
    ): TimetableLegacyDto

    @PUT("/v1/tables/{timetableId}/lecture/{timetableLectureId}")
    suspend fun put_v1_tables__timetableId_lecture__timetableLectureId(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
        @Query("isForced") isForced: Boolean? = null,
        @Body body: TimetableLectureModifyLegacyRequestDto,
    ): TimetableLegacyDto

    @DELETE("/v1/tables/{timetableId}/lecture/{timetableLectureId}")
    suspend fun delete_v1_tables__timetableId_lecture__timetableLectureId(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
    ): TimetableLegacyDto

    @GET("/v1/tables/{timetableId}/lecture/{timetableLectureId}/reminder")
    suspend fun get_v1_tables__timetableId_lecture__timetableLectureId_reminder(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
    ): TimetableLectureReminderDto

    @PUT("/v1/tables/{timetableId}/lecture/{timetableLectureId}/reminder")
    suspend fun put_v1_tables__timetableId_lecture__timetableLectureId_reminder(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
        @Body body: TimetableLectureReminderModifyRequestDto,
    ): TimetableLectureReminderDto

    @PUT("/v1/tables/{timetableId}/lecture/{timetableLectureId}/reset")
    suspend fun put_v1_tables__timetableId_lecture__timetableLectureId_reset(
        @Path("timetableId") timetableId: String,
        @Path("timetableLectureId") timetableLectureId: String,
        @Query("isForced") isForced: Boolean? = null,
        @Body body: ForcedReq,
    ): TimetableLegacyDto

    @POST("/v1/tables/{timetableId}/primary")
    suspend fun post_v1_tables__timetableId_primary(
        @Path("timetableId") timetableId: String,
    )

    @DELETE("/v1/tables/{timetableId}/primary")
    suspend fun delete_v1_tables__timetableId_primary(
        @Path("timetableId") timetableId: String,
    )

    @PUT("/v1/tables/{timetableId}/theme")
    suspend fun put_v1_tables__timetableId_theme(
        @Path("timetableId") timetableId: String,
        @Body body: TimetableModifyThemeRequestDto,
    ): TimetableLegacyDto

    @GET("/v1/tables/{year}/{semester}")
    suspend fun get_v1_tables__year__semester(
        @Path("year") year: Int,
        @Path("semester") semester: Int,
    ): List<TimetableLegacyDto>

    @GET("/v1/tags/{year}/{semester}")
    suspend fun get_v1_tags__year__semester(
        @Path("year") year: Int,
        @Path("semester") semester: Int,
    ): TagListResponse

    @GET("/v1/tags/{year}/{semester}/update_time")
    suspend fun get_v1_tags__year__semester_update____time(
        @Path("year") year: Int,
        @Path("semester") semester: Int,
    ): TagListUpdateTimeResponse

    @GET("/v1/themes")
    suspend fun get_v1_themes(): List<TimetableThemeDto>

    @POST("/v1/themes")
    suspend fun post_v1_themes(
        @Body body: TimetableThemeAddRequestDto,
    ): TimetableThemeDto

    @POST("/v1/themes/basic/{basicThemeTypeValue}/default")
    suspend fun post_v1_themes_basic__basicThemeTypeValue_default(
        @Path("basicThemeTypeValue") basicThemeTypeValue: Int,
    ): TimetableThemeDto

    @DELETE("/v1/themes/basic/{basicThemeTypeValue}/default")
    suspend fun delete_v1_themes_basic__basicThemeTypeValue_default(
        @Path("basicThemeTypeValue") basicThemeTypeValue: Int,
    ): TimetableThemeDto

    @GET("/v1/themes/best")
    suspend fun get_v1_themes_best(
        @Query("page") page: Int,
    ): ListResponseTimetableThemeDto

    @GET("/v1/themes/friends")
    suspend fun get_v1_themes_friends(
        @Query("page") page: Int,
    ): ListResponseTimetableThemeDto

    @POST("/v1/themes/search")
    suspend fun post_v1_themes_search(
        @Query("query") query: String,
    ): ListResponseTimetableThemeDto

    @GET("/v1/themes/{themeId}")
    suspend fun get_v1_themes__themeId(
        @Path("themeId") themeId: String,
    ): TimetableThemeDto

    @PATCH("/v1/themes/{themeId}")
    suspend fun patch_v1_themes__themeId(
        @Path("themeId") themeId: String,
        @Body body: TimetableThemeModifyRequestDto,
    ): TimetableThemeDto

    @DELETE("/v1/themes/{themeId}")
    suspend fun delete_v1_themes__themeId(
        @Path("themeId") themeId: String,
    )

    @POST("/v1/themes/{themeId}/copy")
    suspend fun post_v1_themes__themeId_copy(
        @Path("themeId") themeId: String,
    ): TimetableThemeDto

    @POST("/v1/themes/{themeId}/default")
    suspend fun post_v1_themes__themeId_default(
        @Path("themeId") themeId: String,
    ): TimetableThemeDto

    @DELETE("/v1/themes/{themeId}/default")
    suspend fun delete_v1_themes__themeId_default(
        @Path("themeId") themeId: String,
    ): TimetableThemeDto

    @POST("/v1/themes/{themeId}/download")
    suspend fun post_v1_themes__themeId_download(
        @Path("themeId") themeId: String,
        @Body body: TimetableThemeDownloadRequestDto,
    ): TimetableThemeDto

    @POST("/v1/themes/{themeId}/publish")
    suspend fun post_v1_themes__themeId_publish(
        @Path("themeId") themeId: String,
        @Body body: TimetableThemePublishRequestDto,
    ): OkResponse

    @DELETE("/v1/themes/{themeId}/publish")
    suspend fun delete_v1_themes__themeId_publish(
        @Path("themeId") themeId: String,
    )

    @DELETE("/v1/user/account")
    suspend fun delete_v1_user_account(): OkResponse

    @POST("/v1/user/apple")
    suspend fun post_v1_user_apple(
        @Body body: SocialLoginRequest,
    ): TokenResponse

    @DELETE("/v1/user/apple")
    suspend fun delete_v1_user_apple(): TokenResponse

    @POST("/v1/user/device/{id}")
    suspend fun post_v1_user_device__id(
        @Path("id") id: String,
    ): OkResponse

    @DELETE("/v1/user/device/{id}")
    suspend fun delete_v1_user_device__id(
        @Path("id") id: String,
    ): OkResponse

    @GET("/v1/user/email/verification")
    suspend fun get_v1_user_email_verification(): EmailVerificationResultDto

    @POST("/v1/user/email/verification")
    suspend fun post_v1_user_email_verification(
        @Body body: SendEmailRequest,
    ): OkResponse

    @DELETE("/v1/user/email/verification")
    suspend fun delete_v1_user_email_verification(): EmailVerificationResultDto

    @POST("/v1/user/email/verification/code")
    suspend fun post_v1_user_email_verification_code(
        @Body body: VerificationCodeRequest,
    ): EmailVerificationResultDto

    @POST("/v1/user/facebook")
    suspend fun post_v1_user_facebook(
        @Body body: SocialLoginRequest,
    ): TokenResponse

    @DELETE("/v1/user/facebook")
    suspend fun delete_v1_user_facebook(): TokenResponse

    @POST("/v1/user/google")
    suspend fun post_v1_user_google(
        @Body body: SocialLoginRequest,
    ): TokenResponse

    @DELETE("/v1/user/google")
    suspend fun delete_v1_user_google(): TokenResponse

    @GET("/v1/user/info")
    suspend fun get_v1_user_info(): UserLegacyDto

    @POST("/v1/user/kakao")
    suspend fun post_v1_user_kakao(
        @Body body: SocialLoginRequest,
    ): TokenResponse

    @DELETE("/v1/user/kakao")
    suspend fun delete_v1_user_kakao(): TokenResponse

    @POST("/v1/user/password")
    suspend fun post_v1_user_password(
        @Body body: LocalLoginRequest,
    ): TokenResponse

    @PUT("/v1/user/password")
    suspend fun put_v1_user_password(
        @Body body: PasswordChangeRequest,
    ): TokenResponse

    @GET("/v1/users/me")
    suspend fun get_v1_users_me(): UserDto

    @PATCH("/v1/users/me")
    suspend fun patch_v1_users_me(
        @Body body: UserPatchRequest,
    ): UserDto

    @GET("/v1/users/me/auth-providers")
    suspend fun get_v1_users_me_auth___providers(): AuthProvidersCheckDto

    @GET("/v1/users/me/social_providers")
    suspend fun get_v1_users_me_social____providers(): AuthProvidersCheckDto

    @GET("/v1/vacancy-notifications/lectures")
    suspend fun get_v1_vacancy___notifications_lectures(): VacancyNotificationLecturesResponse

    @POST("/v1/vacancy-notifications/lectures/{lectureId}")
    suspend fun post_v1_vacancy___notifications_lectures__lectureId(
        @Path("lectureId") lectureId: String,
    )

    @DELETE("/v1/vacancy-notifications/lectures/{lectureId}")
    suspend fun delete_v1_vacancy___notifications_lectures__lectureId(
        @Path("lectureId") lectureId: String,
    )

    @GET("/v1/vacancy-notifications/lectures/{lectureId}/state")
    suspend fun get_v1_vacancy___notifications_lectures__lectureId_state(
        @Path("lectureId") lectureId: String,
    ): ExistenceResponse
}
