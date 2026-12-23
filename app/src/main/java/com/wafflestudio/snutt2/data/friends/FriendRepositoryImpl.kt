package com.wafflestudio.snutt2.data.friends

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.mapper.toDomain
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.Friend
import com.wafflestudio.snutt2.domain.model.FriendState
import com.wafflestudio.snutt2.domain.model.Nickname
import com.wafflestudio.snutt2.domain.model.Table
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.openapi.FriendRequest
import com.wafflestudio.snutt2.network.dto.openapi.UpdateFriendDisplayNameRequest
import com.wafflestudio.snutt2.network.error.toDomainError
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FriendRepositoryImpl @Inject constructor(
    private val api: SNUTTRestApi,
) : FriendRepository {

    override suspend fun getFriends(state: FriendState): Result<List<Friend>> {
        try {
            val response = api.get_v1_friends(state.name)
            return Result.Success(response.content.map { it.toDomain() })
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun requestFriend(nickname: String): Result<Unit> {
        try {
            api.post_v1_friends(FriendRequest(nickname = nickname))
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun acceptFriend(friend: Friend): Result<Unit> {
        try {
            api.post_v1_friends__friendId_accept(friend.id)
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun acceptFriendByLink(requestToken: String): Result<Nickname> {
        try {
            val result = api.post_v1_friends_accept___link__requestToken(requestToken)
            return Result.Success(result.nickname.toDomain())
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun declineFriend(friend: Friend): Result<Unit> {
        try {
            api.post_v1_friends__friendId_decline(friend.id)
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun deleteFriend(friend: Friend): Result<Unit> {
        try {
            api.delete_v1_friends__friendId(friend.id)
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun patchFriendDisplayName(friend: Friend, displayName: String): Result<Unit> {
        try {
            api.patch_v1_friends__friendId_display___name(friend.id, UpdateFriendDisplayNameRequest(displayName = displayName))
            return Result.Success(Unit)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun generateFriendLink(): Result<String> {
        try {
            val response = api.get_v1_friends_generate___link()
            return Result.Success(response.requestToken)
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getFriendCourseBooks(friend: Friend): Result<List<CourseBook>> {
        try {
            val response = api.get_v1_friends__friendId_coursebooks(friend.id)
            return Result.Success(response.map { it.toDomain() })
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }

    override suspend fun getFriendPrimaryTable(friend: Friend, courseBook: CourseBook): Result<Table> {
        try {
            val timetableDto = api.get_v1_friends__friendId_primary___table(friend.id, semester = courseBook.semester.toInt(), year = courseBook.year.toInt())
            return Result.Success(timetableDto.toDomain())
        } catch (e: Exception) {
            return Result.Fail(e.toDomainError())
        }
    }
}
