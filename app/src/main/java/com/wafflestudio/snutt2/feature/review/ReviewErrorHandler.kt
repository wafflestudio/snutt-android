package com.wafflestudio.snutt2.feature.review

import android.content.Context
import com.wafflestudio.snutt2.data.review.ReviewPagingException
import com.wafflestudio.snutt2.data.user.UserRepository
import com.wafflestudio.snutt2.domain.AuthError
import com.wafflestudio.snutt2.domain.DisplayMessageResolver
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.domain.EmailNotVerified
import com.wafflestudio.snutt2.ui.util.toast
import javax.inject.Inject
import com.wafflestudio.snutt2.domain.Nothing as Cancelled

/** 강의평 화면들이 에러를 받았을 때 화면이 할 일. */
sealed interface ReviewErrorAction {
    data class ShowToast(val message: String) : ReviewErrorAction

    /** 강제 로그아웃됐다. 안내 후 온보딩으로 간다. */
    data class LoggedOut(val message: String) : ReviewErrorAction

    /** 강의평은 이메일 인증을 마친 사용자만 쓸 수 있다. */
    data object NavigateEmailVerification : ReviewErrorAction
}

/**
 * 강의평 화면 공통 에러 처리. 인증 에러면 강제 로그아웃까지 수행한다.
 * ViewModel 마다 새 인스턴스를 주입받으며(스코프 없음), 한 화면 안의 중복 보고를 걸러낸다.
 */
class ReviewErrorHandler @Inject constructor(
    private val userRepository: UserRepository,
    private val displayMessageResolver: DisplayMessageResolver,
) {
    /** 여러 요청이 한꺼번에 인증 에러로 실패해도 강제 로그아웃은 한 번만 한다. */
    private var loggedOut = false

    /** 화면에 돌아오면 cachedIn 이 같은 LoadState.Error 를 다시 내보내므로, 이미 보고한 실패는 넘긴다. */
    private var lastPagingError: Throwable? = null

    /** 화면이 할 일이 없으면(요청 취소, 이미 처리함) null. */
    suspend fun resolve(error: DomainError): ReviewErrorAction? = when (error) {
        is Cancelled -> null
        is EmailNotVerified -> ReviewErrorAction.NavigateEmailVerification
        is AuthError -> if (loggedOut) {
            null
        } else {
            loggedOut = true
            userRepository.postForceLogout()
            ReviewErrorAction.LoggedOut(displayMessageResolver.getDisplayMessage(error))
        }
        else -> ReviewErrorAction.ShowToast(displayMessageResolver.getDisplayMessage(error))
    }

    /** Paging 의 LoadState.Error 로 온 실패. 강의평 PagingSource 의 실패가 아니거나 이미 보고했으면 무시한다. */
    suspend fun resolve(pagingError: Throwable): ReviewErrorAction? {
        if (pagingError === lastPagingError) return null
        lastPagingError = pagingError
        return (pagingError as? ReviewPagingException)?.let { resolve(it.error) }
    }
}

/** Route 에서 [ReviewErrorAction] 을 처리한다. */
fun Context.handleReviewErrorAction(
    action: ReviewErrorAction,
    onNavigateOnboard: () -> Unit,
    onNavigateEmailVerification: () -> Unit,
) {
    when (action) {
        is ReviewErrorAction.ShowToast -> if (action.message.isNotEmpty()) toast(action.message)
        is ReviewErrorAction.LoggedOut -> {
            if (action.message.isNotEmpty()) toast(action.message)
            onNavigateOnboard()
        }
        ReviewErrorAction.NavigateEmailVerification -> onNavigateEmailVerification()
    }
}
