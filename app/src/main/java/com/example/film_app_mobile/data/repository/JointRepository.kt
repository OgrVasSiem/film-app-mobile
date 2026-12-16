package com.example.film_app_mobile.data.repository

import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.JointApi
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.session.AccountSession
import dagger.hilt.android.scopes.ActivityRetainedScoped
import java.io.IOException
import javax.inject.Inject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

@ActivityRetainedScoped
internal class JointRepository @Inject constructor(
    private val account: AccountSession,
    private val stack: NetworkStack,
) {
    private val api = stack.retrofit.create(JointApi::class.java)
    val profile = account.profileChanges

    private var lastExitAd: Triple<Long?, Long, Int>? = null

    fun claimExitAd(room: JointRoomDto): Boolean {
        val key = Triple(account.owner.value, room.roomId, room.round)
        if (lastExitAd == key) return false
        lastExitAd = key
        return true
    }

    // Both quota errors and the invitation rate limit use HTTP 429.
    private suspend fun <T> call(block: suspend (String) -> T): T = account.operation {
        try {
            block(auth)
        } catch (e: HttpException) {
            if (e.code() != 429) throw e
            val code = runCatching {
                stack.json.parseToJsonElement(e.response()?.errorBody()?.string().orEmpty())
                    .jsonObject["code"]?.jsonPrimitive?.content
            }.getOrNull()
            throw RequestFailure(R.string.rate_limited_generic, e, code = code ?: "RATE_LIMITED")
        }
    }

    suspend fun catalog(type: ContentType) = call { api.catalog(it, type.apiKey) }

    suspend fun create(type: ContentType, pack: Long?) =
        call { api.create(it, CreateRoomBody(type.apiKey, pack)) }

    suspend fun join(code: String) = call { api.join(it, JoinRoomBody(code)) }

    suspend fun vote(room: JointRoomDto, filmId: Long, decision: String) =
        call {
            val result = api.vote(it, room.roomId, filmId, JointVoteBody(decision, room.round))
            if (result.match == true) {
                account.jointMatches.save(account.owner.value, room.contentType, room.cards.filter { it.id == filmId })
            }
            result
        }

    suspend fun next(room: JointRoomDto) =
        call { api.next(it, room.roomId, JointRoundBody(room.round)) }

    suspend fun close(id: Long) = call { api.close(it, id) }

    suspend fun reward(eventId: String) =
        call { api.reward(it, JointRewardBody("EXTRA_SESSION", eventId)) }

    suspend fun matches(id: Long) = call { auth ->
        val cards = mutableListOf<FilmDto>()
        var offset = 0
        while (true) {
            val page = api.matches(auth, id, offset)
            cards.addAll(page.cards)
            val next = page.nextOffset ?: break
            if (next <= offset) throw IOException("Invalid match offset")
            offset = next
        }
        cards.groupBy { it.contentType }.forEach { (type, films) ->
            account.jointMatches.save(account.owner.value, type, films)
        }
        cards.distinctBy { it.id }
    }

    // A round contains at most 40 cards. Keep one complete snapshot per active owner and room.
    private var owner: Long? = null
    private var snapshot: JointRoomDto? = null
    private var tag: String? = null

    suspend fun state(id: Long, force: Boolean = false): JointRoomDto = call { auth ->
        val cached = snapshot?.takeIf { !force && it.roomId == id && owner == account.owner.value }
        val response = api.state(auth, id, if (cached != null) tag else null)
        if (response.code() == 304 && cached != null) return@call cached
        if (!response.isSuccessful) throw HttpException(response)
        val room = response.body() ?: throw IOException("Missing room state")
        if (room.matches.isNotEmpty() && (cached == null || cached.matches != room.matches)) {
            account.jointMatches.save(
                account.owner.value,
                room.contentType,
                room.cards.filter { it.id in room.matches },
            )
        }
        owner = account.owner.value
        snapshot = room
        tag = response.headers()["ETag"]
        room
    }
}
