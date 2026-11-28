package com.wafflestudio.snutt2.feature.debug

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.openapi.LocalRegisterRequest
import com.wafflestudio.snutt2.network.error.toDomainError
import com.wafflestudio.snutt2.storage.SNUTTStorage
import javax.inject.Inject

class TestRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
    private val storage: SNUTTStorage,
) : TestRepository {
    override suspend fun registerLocal(id: String, password: String, email: String): Result<Unit> {
        try {
            api.post_v1_auth_register____local(LocalRegisterRequest(id = id, password = password, email = email))
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getNotificationCount(): Result<Int> {
        try {
            val result = api.get_v1_notification_count()
            return Result.Success(result.count.toInt())
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun clearToken(): Result<Unit> {
        storage.accessToken.clear()
        return Result.Success(Unit)
    }
}
