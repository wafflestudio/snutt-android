package com.wafflestudio.snutt2.data.user

import android.webkit.CookieManager
import com.facebook.login.LoginManager
import com.google.android.gms.tasks.OnCompleteListener
import com.google.firebase.messaging.FirebaseMessaging
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.mapper.toDomain
import com.wafflestudio.snutt2.data.mapper.toDto
import com.wafflestudio.snutt2.data.mapper.toLocalEntity
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.PushPreferences
import com.wafflestudio.snutt2.domain.model.SocialProviders
import com.wafflestudio.snutt2.domain.model.ThemeMode
import com.wafflestudio.snutt2.domain.model.User
import com.wafflestudio.snutt2.lib.map
import com.wafflestudio.snutt2.network.api.google.PostAccessTokenByAuthCodeParams
import com.wafflestudio.snutt2.network.api.google.SNUTTRestApiForGoogle
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.openapi.FeedbackPostRequestDto
import com.wafflestudio.snutt2.network.dto.openapi.GetMaskedEmailRequest
import com.wafflestudio.snutt2.network.dto.openapi.LocalLoginRequest
import com.wafflestudio.snutt2.network.dto.openapi.LocalRegisterRequest
import com.wafflestudio.snutt2.network.dto.openapi.LogoutRequest
import com.wafflestudio.snutt2.network.dto.openapi.PasswordChangeRequest
import com.wafflestudio.snutt2.network.dto.openapi.PasswordResetRequest
import com.wafflestudio.snutt2.network.dto.openapi.SendEmailRequest
import com.wafflestudio.snutt2.network.dto.openapi.SocialLoginRequest
import com.wafflestudio.snutt2.network.dto.openapi.UserPatchRequest
import com.wafflestudio.snutt2.network.dto.openapi.VerificationCodeRequest
import com.wafflestudio.snutt2.network.error.toDomainError
import com.wafflestudio.snutt2.storage.SNUTTStorage
import com.wafflestudio.snutt2.storage.model.toDomainModel
import com.wafflestudio.snutt2.storage.model.toLocalEntity
import com.wafflestudio.snutt2.storage.model.toOptional
import com.wafflestudio.snutt2.storage.model.unwrap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import com.wafflestudio.snutt2.network.api.SNUTTRestApi as HandwrittenSNUTTRestApi

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
    private val handwrittenApi: HandwrittenSNUTTRestApi,
    private val apiGoogle: SNUTTRestApiForGoogle,
    private val storage: SNUTTStorage,
    externalScope: CoroutineScope,
) : UserRepository {

    override val user: StateFlow<User?> = storage.user.asStateFlow()
        .unwrap(externalScope)
        .map(externalScope) { it?.toDomainModel() }

    override val accessToken = storage.accessToken.asStateFlow()

    override val themeMode: StateFlow<ThemeMode> = storage.themeMode.asStateFlow()
        .map(externalScope) { it.toDomainModel() }

    override suspend fun postSignIn(id: String, password: String): Result<Unit> = try {
        val response = api.post_v1_auth_login____local(LocalLoginRequest(id = id, password = password))
        storage.prefKeyUserId.update(response.user_id.toOptional())
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postSignUp(id: String, password: String, email: String): Result<Unit> = try {
        val response = api.post_v1_auth_register____local(LocalRegisterRequest(id = id, password = password, email = email))
        storage.prefKeyUserId.update(response.user_id.toOptional())
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun fetchUserInfo(): Result<Unit> {
        try {
            val result = api.get_v1_users_me()
            storage.user.update(result.toLocalEntity().toOptional())
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun patchUserInfo(nickname: String): Result<Unit> = try {
        val response = api.patch_v1_users_me(UserPatchRequest(nickname = nickname))
        storage.user.update(response.toLocalEntity().toOptional())
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun deleteUserAccount(): Result<Unit> {
        try {
            api.delete_v1_user_account()
            performLogout()
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun putUserPassword(
        oldPassword: String,
        newPassword: String,
    ): Result<Unit> {
        try {
            val result = api.put_v1_user_password(
                PasswordChangeRequest(
                    old_password = oldPassword,
                    new_password = newPassword,
                ),
            )
            storage.accessToken.update(result.token)
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun postUserPassword(id: String, password: String): Result<Unit> {
        try {
            val result = api.post_v1_user_password(
                LocalLoginRequest(
                    id = id,
                    password = password,
                ),
            )
            storage.accessToken.update(result.token)
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun postFeedback(email: String, detail: String): Result<Unit> = try {
        api.post_v1_feedback(FeedbackPostRequestDto(email = email, message = detail))
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postForceLogout(): Result<Unit> {
        return try {
            val firebaseToken = getFirebaseToken()
            storage.prefKeyUserId.get().value
                ?: return Result.Success(Unit)
            api.post_v1_auth_logout(
                LogoutRequest(
                    registration_id = firebaseToken,
                ),
            )
            performLogout()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getAccessToken(): Result<String> = try {
        Result.Success(storage.accessToken.get())
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun performLogout(): Result<Unit> = try {
        LoginManager.getInstance().logOut()
        storage.clearLoginScope()
        CookieManager.getInstance().removeAllCookies(null)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun registerToken(): Result<Unit> = try {
        val token = getFirebaseToken()
        api.post_v1_user_device__id(token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> = try {
        storage.themeMode.update(mode.toLocalEntity())
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun findIdByEmail(email: String): Result<Unit> = try {
        api.post_v1_auth_id_find(SendEmailRequest(email = email))
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun checkEmailById(id: String): Result<String> = try {
        Result.Success(
            api.post_v1_auth_password_reset_email_check(GetMaskedEmailRequest(user_id = id)).email,
        )
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun sendPwResetCodeToEmail(email: String): Result<Unit> = try {
        api.post_v1_auth_password_reset_email_send(SendEmailRequest(email = email))
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun verifyPwResetCode(id: String, code: String): Result<Unit> = try {
        api.post_v1_auth_password_reset_verification_code(VerificationCodeRequest(user_id = id, code = code))
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun resetPassword(id: String, password: String, code: String): Result<Unit> = try {
        api.post_v1_auth_password_reset(PasswordResetRequest(user_id = id, password = password, code = code))
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun sendCodeToEmail(email: String): Result<Unit> = try {
        api.post_v1_user_email_verification(SendEmailRequest(email = email))
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun verifyEmailCode(code: String): Result<Unit> = try {
        api.post_v1_user_email_verification_code(VerificationCodeRequest(code = code))
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun getAccessTokenByAuthCode(authCode: String, clientId: String, clientSecret: String): Result<String> = try {
        val accessToken = apiGoogle._getAccessTokenByAuthCode(
            PostAccessTokenByAuthCodeParams(
                authCode = authCode,
                clientId = clientId,
                clientSecret = clientSecret,
            ),
        ).accessToken
        if (accessToken != null) {
            Result.Success(accessToken)
        } else {
            Result.Fail(Unknown("", ""))
        }
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun getPushPreferences(): Result<PushPreferences> {
        try {
            val result = handwrittenApi._getPushPreferences().toDomain()
            return Result.Success(result)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun postPushPreferences(pushPreferences: PushPreferences): Result<Unit> {
        try {
            handwrittenApi._postPushPreferences(pushPreferences.toDto())
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getSocialProviders(): Result<SocialProviders> = try {
        val response = api.get_v1_users_me_social____providers()
        Result.Success(
            SocialProviders(
                local = response.local,
                facebook = response.facebook,
                google = response.google,
                kakao = response.kakao,
                apple = response.apple,
            ),
        )
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postLoginFacebook(facebookToken: String): Result<Unit> = try {
        val response = api.post_v1_auth_login_facebook(SocialLoginRequest(facebookToken))
        storage.prefKeyUserId.update(response.user_id.toOptional())
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postLoginGoogle(googleAccessToken: String): Result<Unit> = try {
        val response = api.post_v1_auth_login_google(SocialLoginRequest(googleAccessToken))
        storage.prefKeyUserId.update(response.user_id.toOptional())
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postLoginKakao(kakaoAccessToken: String): Result<Unit> = try {
        val response = api.post_v1_auth_login_kakao(SocialLoginRequest(kakaoAccessToken))
        storage.prefKeyUserId.update(response.user_id.toOptional())
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postUserFacebook(facebookToken: String): Result<Unit> = try {
        val response = api.post_v1_user_facebook(SocialLoginRequest(facebookToken))
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postUserGoogle(googleAccessToken: String): Result<Unit> = try {
        val response = api.post_v1_user_google(SocialLoginRequest(googleAccessToken))
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun postUserKakao(kakaoAccessToken: String): Result<Unit> = try {
        val response = api.post_v1_user_kakao(SocialLoginRequest(kakaoAccessToken))
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun deleteUserFacebook(): Result<Unit> = try {
        val response = api.delete_v1_user_facebook()
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun deleteUserGoogle(): Result<Unit> = try {
        val response = api.delete_v1_user_google()
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    override suspend fun deleteUserKakao(): Result<Unit> = try {
        val response = api.delete_v1_user_kakao()
        storage.accessToken.update(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Fail(e.toDomainError())
    }

    private suspend fun getFirebaseToken(): String {
        return suspendCoroutine { cont ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener(
                OnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        cont.resumeWithException(
                            RuntimeException("cannot get firebase token", task.exception),
                        )
                        return@OnCompleteListener
                    }
                    val token = task.result
                    cont.resume(token!!)
                },
            )
        }
    }
}
