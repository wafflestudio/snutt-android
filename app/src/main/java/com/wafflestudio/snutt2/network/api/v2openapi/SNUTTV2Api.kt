// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateV2OpenApi

package com.wafflestudio.snutt2.network.api.v2openapi

import com.wafflestudio.snutt2.network.dto.v2openapi.CourseDetailResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseEvaluationDetailsResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CourseTagListResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CursorPageCourseResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.CursorPageEvaluationResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationReportRequestBody
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationTagResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationUpdateRequestBody
import com.wafflestudio.snutt2.network.dto.v2openapi.EvaluationWriteRequestBody
import com.wafflestudio.snutt2.network.dto.v2openapi.LegacyTokenExchangeRequest
import com.wafflestudio.snutt2.network.dto.v2openapi.RefreshRequest
import com.wafflestudio.snutt2.network.dto.v2openapi.TakenLectureResponse
import com.wafflestudio.snutt2.network.dto.v2openapi.TokenResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SNUTTV2Api {
    @POST("/v2/auth/refresh")
    suspend fun post_v2_auth_refresh(
        @Body body: RefreshRequest,
    ): TokenResponse

    @POST("/v2/auth/token/exchange")
    suspend fun post_v2_auth_token_exchange(
        @Body body: LegacyTokenExchangeRequest,
    ): TokenResponse

    @GET("/v2/courses")
    suspend fun get_v2_courses(
        @Query("query") query: String? = null,
        @Query("classification") classification: List<String>? = null,
        @Query("department") department: List<String>? = null,
        @Query("academicYear") academicYear: List<String>? = null,
        @Query("credit") credit: List<Int>? = null,
        @Query("category") category: List<String>? = null,
        @Query("categoryPre2025") categoryPre2025: List<String>? = null,
        @Query("year") year: Int? = null,
        @Query("semester") semester: Int? = null,
        @Query("cursor") cursor: String? = null,
    ): CursorPageCourseResponse

    @GET("/v2/courses/{courseId}")
    suspend fun get_v2_courses__courseId(
        @Path("courseId") courseId: Long,
    ): CourseDetailResponse

    @GET("/v2/courses/{courseId}/evaluation-summary")
    suspend fun get_v2_courses__courseId_evaluation___summary(
        @Path("courseId") courseId: Long,
    ): CourseEvaluationDetailsResponse

    @GET("/v2/courses/{courseId}/evaluations")
    suspend fun get_v2_courses__courseId_evaluations(
        @Path("courseId") courseId: Long,
        @Query("cursor") cursor: String? = null,
        @Query("sort") sort: Sort? = null,
        @Query("year") year: Int? = null,
        @Query("semester") semester: Int? = null,
    ): CursorPageEvaluationResponse

    @GET("/v2/courses/{courseId}/evaluations/me")
    suspend fun get_v2_courses__courseId_evaluations_me(
        @Path("courseId") courseId: Long,
    ): List<EvaluationResponse>

    @GET("/v2/evaluations/me")
    suspend fun get_v2_evaluations_me(
        @Query("cursor") cursor: String? = null,
    ): CursorPageEvaluationResponse

    @GET("/v2/evaluations/tags")
    suspend fun get_v2_evaluations_tags(): List<EvaluationTagResponse>

    @GET("/v2/evaluations/tags/{tag}")
    suspend fun get_v2_evaluations_tags__tag(
        @Path("tag") tag: Tag,
        @Query("cursor") cursor: String? = null,
    ): CursorPageEvaluationResponse

    @GET("/v2/evaluations/{evaluationId}")
    suspend fun get_v2_evaluations__evaluationId(
        @Path("evaluationId") evaluationId: Long,
    ): EvaluationResponse

    @PATCH("/v2/evaluations/{evaluationId}")
    suspend fun patch_v2_evaluations__evaluationId(
        @Path("evaluationId") evaluationId: Long,
        @Body body: EvaluationUpdateRequestBody,
    ): EvaluationResponse

    @DELETE("/v2/evaluations/{evaluationId}")
    suspend fun delete_v2_evaluations__evaluationId(
        @Path("evaluationId") evaluationId: Long,
    )

    @POST("/v2/evaluations/{evaluationId}/like")
    suspend fun post_v2_evaluations__evaluationId_like(
        @Path("evaluationId") evaluationId: Long,
    ): EvaluationResponse

    @DELETE("/v2/evaluations/{evaluationId}/like")
    suspend fun delete_v2_evaluations__evaluationId_like(
        @Path("evaluationId") evaluationId: Long,
    ): EvaluationResponse

    @POST("/v2/evaluations/{evaluationId}/report")
    suspend fun post_v2_evaluations__evaluationId_report(
        @Path("evaluationId") evaluationId: Long,
        @Body body: EvaluationReportRequestBody,
    )

    @POST("/v2/lectures/{lectureId}/evaluations")
    suspend fun post_v2_lectures__lectureId_evaluations(
        @Path("lectureId") lectureId: Long,
        @Body body: EvaluationWriteRequestBody,
    ): EvaluationResponse

    @GET("/v2/tags/courses")
    suspend fun get_v2_tags_courses(): CourseTagListResponse

    @GET("/v2/users/me/lectures/latest")
    suspend fun get_v2_users_me_lectures_latest(
        @Query("excludeEvaluated") excludeEvaluated: Boolean? = null,
    ): List<TakenLectureResponse>

    enum class Sort(private val value: String) {
        LATEST("LATEST"),
        RECOMMENDED("RECOMMENDED"),
        ;

        /** Retrofit 은 parameter 값을 toString() 으로 보낸다. */
        override fun toString(): String = value
    }

    enum class Tag(private val value: String) {
        RECENT("RECENT"),
        LIBERAL_EDUCATION("LIBERAL_EDUCATION"),
        RECOMMENDED("RECOMMENDED"),
        WELL_TAUGHT("WELL_TAUGHT"),
        SWEET("SWEET"),
        HARD_BUT_WORTH("HARD_BUT_WORTH"),
        ;

        /** Retrofit 은 parameter 값을 toString() 으로 보낸다. */
        override fun toString(): String = value
    }
}
