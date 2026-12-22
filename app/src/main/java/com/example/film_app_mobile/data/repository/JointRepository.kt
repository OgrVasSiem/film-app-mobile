package com.example.film_app_mobile.data.repository

import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.JointApi
import com.example.film_app_mobile.core.network.dto.*
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.session.AccountSession
import dagger.hilt.android.scopes.ActivityRetainedScoped
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

@ActivityRetainedScoped
internal class JointRepository @Inject constructor(
    private val account: AccountSession,
    private val stack: NetworkStack,
) {
    private val api = stack.retrofit.create(JointApi::class.java)
    private val sections = stack.retrofit.create(com.example.film_app_mobile.core.network.api.SectionApi::class.java)
    val profile = account.profileChanges.map { it?.ui() }
    val currentProfile get() = account.profileChanges.value?.ui()

    private val shownMatches = mutableSetOf<List<Long?>>()

    fun claimMatch(room: JointRoom, film: Long) =
        shownMatches.add(listOf(account.owner.value, room.roomId, room.round.toLong(), film))

    suspend fun refreshHistory(type: ContentType) {
        try {
            call { auth ->
                val overview = sections.overview("${type.apiKey}/library/overview", auth)
                account.jointMatches.save(account.owner.value, type.apiKey, overview.jointMatches.orEmpty())
            }
        } catch (_: RequestFailure) {
            // A saved vote remains final. Library fetches the overview again when opened.
        } finally {
            account.catalogChanged()
        }
    }

    private var lastExitAd: Triple<Long?, Long, Int>? = null

    fun claimExitAd(room: JointRoom): Boolean {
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

    suspend fun catalog(type: ContentType) = call { api.catalog(it, type.apiKey).ui() }

    suspend fun create(type: ContentType, pack: Long?, capacity: Int? = null, name: String? = null) =
        call { api.create(it, CreateRoomBody(type.apiKey, pack, capacity, name)).ui() }

    suspend fun join(code: String) = call { api.join(it, JoinRoomBody(code)).ui() }

    suspend fun vote(room: JointRoom, filmId: Long, decision: String) =
        call {
            api.vote(
                it, room.roomId, filmId,
                JointVoteBody(decision, room.round, room.activeSeat.takeIf { room.local }),
            ).ui()
        }

    suspend fun next(room: JointRoom) =
        call { api.next(it, room.roomId, JointRoundBody(room.round)).ui() }

    suspend fun close(id: Long) = call {
        api.close(it, id)
        if (snapshot?.roomId == id) {
            snapshot = null
            tag = null
            owner = null
        }
    }

    suspend fun reward(eventId: String) =
        call { api.reward(it, JointRewardBody("EXTRA_SESSION", eventId)).sessionsRemaining }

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
        cards.distinctBy { it.id }.map { it.ui() }
    }

    // A round contains at most 40 cards. Keep one complete snapshot per active owner and room.
    private var owner: Long? = null
    private var snapshot: JointRoomDto? = null
    private var tag: String? = null

    suspend fun state(id: Long, force: Boolean = false): JointRoom = call { auth ->
        val cached = snapshot?.takeIf { it.roomId == id && owner == account.owner.value }
        val response = api.state(auth, id, if (!force && cached != null) tag else null)
        if (response.code() == 304 && !force && cached != null) return@call cached.ui()
        if (!response.isSuccessful) throw HttpException(response)
        val room = response.body() ?: throw IOException("Missing room state")
        if (room.roomId != id) throw IOException("Unexpected room")
        if (cached != null && (room.version < cached.version || room.round < cached.round)) {
            return@call cached.ui()
        }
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
        room.ui()
    }
}
