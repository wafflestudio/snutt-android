package com.wafflestudio.snutt2.network.error

import com.squareup.moshi.JsonClass

/** v2 API 의 에러 응답(RFC 9457 problem details). 서버 `SnuttExceptionHandler` 참고. */
@JsonClass(generateAdapter = true)
data class ProblemDetailDto(
    /** `/problems/{에러 이름}`. 서버가 분류하지 못한 에러면 `about:blank` 이거나 없다. */
    val type: String?,
    /** 사용자에게 보여 줄 제목 */
    val title: String?,
    /** 사용자에게 보여 줄 메시지 */
    val detail: String?,
)

class ProblemHttpException(
    val status: Int,
    val problem: ProblemDetailDto,
) : Exception(problem.detail)

/** [ProblemDetailDto.type] 의 `/problems/` 뒤에 오는 이름. 서버 `ErrorType` 의 이름을 소문자와 `-` 로 바꾼 것이다. */
object ProblemType {
    const val MISSING_ACCESS_TOKEN = "missing-access-token"
    const val INVALID_ACCESS_TOKEN = "invalid-access-token"
    const val EXPIRED_ACCESS_TOKEN = "expired-access-token"
    const val EMAIL_NOT_VERIFIED = "email-not-verified"

    const val EVALUATION_NOT_FOUND = "evaluation-not-found"
    const val DUPLICATE_EVALUATION = "duplicate-evaluation"
    const val DUPLICATE_EVALUATION_LIKE = "duplicate-evaluation-like"
    const val EVALUATION_NOT_LIKED = "evaluation-not-liked"
}

val ProblemDetailDto.typeName: String? get() = type?.substringAfter("/problems/", missingDelimiterValue = "")?.takeIf { it.isNotEmpty() }
