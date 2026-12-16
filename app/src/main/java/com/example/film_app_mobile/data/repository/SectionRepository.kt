package com.example.film_app_mobile.data.repository

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.SectionApi
import com.example.film_app_mobile.core.network.dto.DecisionDto
import com.example.film_app_mobile.core.network.dto.FilmPageDto
import com.example.film_app_mobile.core.network.dto.FilmDto
import com.example.film_app_mobile.core.network.dto.RatingBody
import com.example.film_app_mobile.data.session.AccountSession
import javax.inject.Inject
import retrofit2.HttpException

class SectionRepository
@Inject
constructor(private val account: AccountSession, stack: NetworkStack) {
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

    suspend fun catalog(type: ContentType) = account.operation { api.catalog(type.apiKey, auth) }

    suspend fun preview(type: ContentType, key: String) =
        account.operation {
            val path = if (key == "FOR_YOU") "recommendations/deck" else "decks/$key"
            api.page(root(type) + path, auth, if (key == "FOR_YOU") 3 else 1, null, null)
                .items
                .map { it.posterUrl }
        }

    suspend fun pick(type: ContentType, mood: String? = null) =
        account.operation { api.pick(root(type) + "recommendations/film", auth, mood) }

    suspend fun overview(type: ContentType) =
        account.operation {
            val result = api.overview(root(type) + "library/overview", auth)
            val saved = jointMatches.read(owner.value, type)
            result.copy(jointMatches = (result.jointMatches.orEmpty() + saved).distinctBy { it.id })
        }

    suspend fun card(type: ContentType, id: Long) =
        account.operation { api.card(root(type) + "cards/$id", auth) }

    suspend fun page(
        type: ContentType,
        path: String,
        status: String?,
        cursor: String?,
        previous: List<FilmDto> = emptyList(),
        genre: String? = null,
        sort: String? = null,
        shuffle: Boolean = false,
    ) =
        account.operation {
            val url = root(type) + path
            val result = try {
                api.page(url, auth, 10, cursor, status, genre, sort)
            } catch (error: HttpException) {
                if (cursor == null || error.code() !in listOf(400, 409)) throw error
                val first = api.page(url, auth, 10, null, status, genre, sort)
                return@operation if (shuffle) first.shuffleNewCards(previous) else first
            }
            if (shuffle && cursor == null) return@operation result.shuffleNewCards(previous)
            val incoming = if (shuffle) result.items.shuffled() else result.items
            val items = if (cursor == null) incoming else previous + incoming
            result.copy(items = items.distinctBy { it.id })
        }

    private fun FilmPageDto.shuffleNewCards(previous: List<FilmDto>): FilmPageDto {
        val incoming = items.associateBy { it.id }.toMutableMap()
        val retained = previous.mapNotNull { incoming.remove(it.id) }
        return copy(items = retained + incoming.values.shuffled())
    }

    suspend fun rate(type: ContentType, id: Long, value: Int?) =
        account.operation {
            val url = root(type) + "ratings/$id"
            if (value == null) api.reset(url, auth) else api.rate(url, auth, RatingBody(value))
            // Другие экраны (главная, библиотека) подтягивают свежий агрегат по этому сигналу.
            catalogChanged()
        }

    suspend fun decide(type: ContentType, id: Long, status: String?) =
        account.operation {
            val url = root(type) + "library/$id"
            if (status == null) api.reset(url, auth) else api.decide(url, auth, DecisionDto(status))
            catalogChanged()
        }
}
