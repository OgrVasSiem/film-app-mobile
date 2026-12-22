package com.example.film_app_mobile.data.repository

import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.models.Catalog
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.Film
import com.example.film_app_mobile.core.models.FilmPage
import com.example.film_app_mobile.core.models.PackMode
import com.example.film_app_mobile.core.models.PackPageKey
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.SectionApi
import com.example.film_app_mobile.core.network.dto.DeckRewardDto
import com.example.film_app_mobile.core.network.dto.DecisionDto
import com.example.film_app_mobile.core.network.dto.RatingBody
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.mapper.ui
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.data.session.CatalogKey
import com.example.film_app_mobile.data.session.Snapshot
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import retrofit2.HttpException

class SectionRepository @Inject constructor(
    private val account: AccountSession,
    stack: NetworkStack
) {
    private val api = stack.retrofit.create(SectionApi::class.java)
    val changes
        get() = account.catalogChanges

    internal fun deckPath(deck: DeckSource): String =
        when (deck) {
            DeckSource.Personal -> "recommendations/deck"
            is DeckSource.Editorial -> "packs/${deck.packId}/films/page"
            is DeckSource.Periodic -> "decks/${deck.period.name}"
        }

    private fun root(type: ContentType) = "${type.apiKey}/"

    @OptIn(ExperimentalCoroutinesApi::class)
    fun catalogs(type: ContentType) = account.owner.flatMapLatest { owner ->
        if (owner == null) flowOf(null) else account.catalogs.observe(CatalogKey(owner, type))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun pendingLikes(type: ContentType) = account.owner.flatMapLatest { owner ->
        if (owner == null) flowOf(emptySet()) else account.catalogs.pending(CatalogKey(owner, type))
    }

    suspend fun catalog(type: ContentType) = account.operation {
        refreshCatalog(CatalogKey(cachedOwner, type))
    }

    private suspend fun refreshCatalog(key: CatalogKey): Catalog {
        val previous = account.catalogs[key]
        val response = api.catalog(key.type.apiKey, account.auth, previous?.etag)
        if (response.code() == 304 && previous != null) {
            response.errorBody()?.close()
            return previous.catalog
        }
        if (!response.isSuccessful) throw HttpException(response)
        val catalog = response.body()?.ui() ?: throw RequestFailure(R.string.server_error)
        account.catalogs[key] = Snapshot(catalog, response.headers()["ETag"])
        return catalog
    }

    suspend fun setLiked(type: ContentType, id: Long, liked: Boolean) {
        val key = CatalogKey(account.cachedOwner, type)
        account.catalogs.withPending(key, id) {
            account.operation {
                val pack = catalogs[key]?.catalog?.packs?.find { it.id == id }
                    ?: throw RequestFailure(R.string.content_unavailable)
                if (pack.locked) throw RequestFailure(R.string.premium_required)
                if (!pack.canLike) throw RequestFailure(R.string.content_unavailable)
                if (pack.likedByMe != liked) {
                    val count = pack.likesCount + if (liked) 1 else -1
                    catalogs.replace(key, pack.copy(likedByMe = liked, likesCount = count.coerceAtLeast(0)))
                    try {
                        if (liked) api.like(type.apiKey, id, auth) else api.unlike(type.apiKey, id, auth)
                    } catch (error: Exception) {
                        catalogs.replace(key, pack)
                        throw error
                    }
                }
                // A failed read after a successful write must only retry the read.
                refreshCatalog(key)
            }
        }
    }

    fun packKey(type: ContentType, id: Long, mode: PackMode) =
        PackPageKey(account.cachedOwner, type, id, mode)

    suspend fun composition(key: PackPageKey, cursor: String?) = account.operation {
        require(key.owner == cachedOwner && key.mode == PackMode.COMPOSITION)
        api.page(
            url = root(key.type) + deckPath(DeckSource.Editorial(key.packId)),
            auth = auth,
            limit = 30,
            cursor = cursor,
            status = null,
            includeDecided = true,
        ).ui()
    }

    suspend fun preview(type: ContentType, key: String) =
        account.operation {
            val path = if (key == "FOR_YOU") "recommendations/deck" else "decks/$key"
            api.page(root(type) + path, auth, if (key == "FOR_YOU") 3 else 1, null, null)
                .items
                .map { it.posterUrl }
        }

    suspend fun pick(type: ContentType, mood: String? = null) =
        account.operation { api.pick(root(type) + "recommendations/film", auth, mood).ui() }

    suspend fun overview(type: ContentType) =
        account.operation {
            val result = api.overview(root(type) + "library/overview", auth)
            // An empty server history is authoritative. Room results survive clearing the library.
            if (result.jointMatches != null) result.ui()
            else result.copy(jointMatches = jointMatches.read(owner.value, type)).ui()
        }

    suspend fun clearJointMatches(type: ContentType) = account.operation {
        val accountId = owner.value ?: throw RequestFailure(R.string.invalid_credentials)
        val response = api.clearJointMatches(type.apiKey, auth)
        if (!response.isSuccessful) throw HttpException(response)
        if (response.code() != 204) throw RequestFailure(R.string.server_error)

        withContext(NonCancellable) {
            jointMatches.clear(accountId, type)
            catalogChanged()
        }
    }

    suspend fun card(type: ContentType, id: Long) =
        account.operation { api.card(root(type) + "cards/$id", auth).ui() }

    suspend fun page(
        type: ContentType,
        path: String,
        status: String?,
        cursor: String?,
        previous: List<Film> = emptyList(),
        genre: String? = null,
        sort: String? = null,
        shuffle: Boolean = false,
        open: Boolean = false,
        limit: Int = 10,
    ) =
        account.operation {
            val url = root(type) + path
            val result = try {
                api.page(
                    url = url,
                    auth = auth,
                    limit = limit,
                    cursor = cursor,
                    status = status,
                    genre = genre,
                    sort = sort,
                    open = open.takeIf { it },
                ).ui()
            } catch (error: HttpException) {
                if (cursor == null || error.code() !in listOf(400, 409)) throw error
                val first = api.page(url, auth, limit, null, status, genre, sort).ui()
                    .copy(restarted = true)
                return@operation if (shuffle) first.shuffleNewCards(previous) else first
            }
            if (shuffle && cursor == null) return@operation result.shuffleNewCards(previous)
            val incoming = if (shuffle) result.items.shuffled() else result.items
            val items = if (cursor == null) incoming else previous + incoming
            result.copy(items = items.distinctBy { it.id })
        }

    private fun FilmPage.shuffleNewCards(previous: List<Film>): FilmPage {
        val incoming = items.associateBy { it.id }.toMutableMap()
        val retained = previous.mapNotNull { incoming.remove(it.id) }
        return copy(items = retained + incoming.values.shuffled())
    }

    suspend fun rate(
        type: ContentType,
        id: Long,
        value: Int?
    ) {
        account.operation {
            val url = root(type) + "ratings/$id"
            if (value == null) api.reset(url, auth) else api.rate(url, auth, RatingBody(value))
            catalogChanged()
        }
    }

    // Разблокировка следующей free-колоды «Для вас» после rewarded-рекламы.
    suspend fun deckReward(type: ContentType, eventId: String) {
        account.operation {
            val response = api.deckReward(type.apiKey, auth, DeckRewardDto(eventId))
            if (!response.isSuccessful) throw HttpException(response)
            if (response.code() != 204) throw RequestFailure(R.string.server_error)
            catalogChanged()
        }
    }

    suspend fun decide(
        type: ContentType,
        id: Long,
        status: String?
    ) {
        account.operation {
            val url = root(type) + "library/$id"

            if (status == null) {
                api.reset(
                    url = url,
                    auth = auth
                )
            } else {
                api.decide(
                    url = url,
                    auth = auth,
                    decision = DecisionDto(
                        status = status
                    )
                )
            }

            catalogChanged()
        }
    }
}
