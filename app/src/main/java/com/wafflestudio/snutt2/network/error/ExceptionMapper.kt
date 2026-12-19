package com.wafflestudio.snutt2.network.error

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.wafflestudio.snutt2.domain.DisabledFeature
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.domain.DuplicateId
import com.wafflestudio.snutt2.domain.DuplicateReview
import com.wafflestudio.snutt2.domain.EOF
import com.wafflestudio.snutt2.domain.EmailNotVerified
import com.wafflestudio.snutt2.domain.InvalidId
import com.wafflestudio.snutt2.domain.InvalidPassword
import com.wafflestudio.snutt2.domain.LectureOverlap
import com.wafflestudio.snutt2.domain.NetworkDisconnect
import com.wafflestudio.snutt2.domain.NoAdminPrivilege
import com.wafflestudio.snutt2.domain.NoUserToken
import com.wafflestudio.snutt2.domain.Nothing
import com.wafflestudio.snutt2.domain.PastSemester
import com.wafflestudio.snutt2.domain.ReviewNotFound
import com.wafflestudio.snutt2.domain.ServerFault
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.UsedEmail
import com.wafflestudio.snutt2.domain.WrongApiKey
import com.wafflestudio.snutt2.domain.WrongPassword
import com.wafflestudio.snutt2.domain.WrongUserToken
import kotlinx.coroutines.CancellationException
import okio.IOException
import timber.log.Timber
import java.io.EOFException

fun Exception.toDomainError(): DomainError {
    Timber.e(this)

    return when (this) {
        is EOFException -> EOF("", "")
        is IOException -> NetworkDisconnect("", "")
        is CancellationException -> Nothing("", "")
        is ErrorParsedHttpException -> {
            val displayTitle = this.body.displayTitle ?: ""
            val displayMessage = this.body.displayMessage ?: ""
            return when (this.body.code) {
                ErrorCode.SERVER_FAULT -> ServerFault(displayTitle, displayMessage)
                ErrorCode.NO_ADMIN_PRIVILEGE -> NoAdminPrivilege(displayTitle, displayMessage)
                ErrorCode.WRONG_API_KEY -> WrongApiKey(displayTitle, displayMessage)
                ErrorCode.NO_USER_TOKEN -> NoUserToken(displayTitle, displayMessage)
                ErrorCode.WRONG_USER_TOKEN -> WrongUserToken(displayTitle, displayMessage)

                ErrorCode.INVALID_ID -> InvalidId(displayTitle, displayMessage)
                ErrorCode.INVALID_PASSWORD -> InvalidPassword(displayTitle, displayMessage)
                ErrorCode.DUPLICATE_ID -> DuplicateId(displayTitle, displayMessage)
                ErrorCode.USED_EMAIL -> UsedEmail(displayTitle, displayMessage)
                ErrorCode.WRONG_PASSWORD -> WrongPassword(displayTitle, displayMessage)
                ErrorCode.PAST_SEMESTER -> PastSemester(displayTitle, displayMessage)
                ErrorCode.DISABLED_FEATURE -> DisabledFeature(displayTitle, displayMessage)
                ErrorCode.LECTURE_TIME_OVERLAP -> LectureOverlap(displayTitle, displayMessage)
                ErrorCode.EMAIL_NOT_VERIFIED -> EmailNotVerified(displayTitle, displayMessage)
                ErrorCode.DUPLICATE_EVALUATION -> DuplicateReview(displayTitle, displayMessage)
                ErrorCode.EVALUATION_NOT_FOUND -> ReviewNotFound(displayTitle, displayMessage)
                else -> Unknown(displayTitle, displayMessage)
            }
        }

        else -> {
            FirebaseCrashlytics.getInstance().recordException(this)
            Unknown("", "")
        }
    }
}
