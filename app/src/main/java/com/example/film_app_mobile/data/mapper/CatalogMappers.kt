package com.example.film_app_mobile.data.mapper

import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.network.dto.CatalogDto
import com.example.film_app_mobile.core.network.dto.FilmPageDto
import com.example.film_app_mobile.core.network.dto.FilmPick as PickResponse
import com.example.film_app_mobile.core.network.dto.Overview as OverviewResponse

internal fun CatalogDto.ui() = Catalog(
    packs = packs.map { pack ->
        Pack(
            id = pack.id,
            title = pack.title,
            description = pack.description,
            premium = pack.premium,
            locked = pack.locked,
            coverUrl = pack.coverUrl,
            isCompleted = pack.isCompleted,
            availableCount = pack.availableCount,
            isAuthor = pack.isAuthor,
            likesCount = pack.likesCount,
            likedByMe = pack.likedByMe,
            totalCount = pack.totalCount,
            preview = if (pack.locked || pack.isAuthor) emptyList() else {
                pack.preview.distinctBy { it.id }.take(10).map {
                    PackPreview(it.id, it.title, it.year, it.posterUrl)
                }
            },
        )
    },
    recommendations = recommendations?.let {
        RecommendationSummary(it.deckState, it.availableCount, it.onboarding, it.rewardAvailable)
    },
    sections = sections.map {
        CatalogSection(it.key, it.state, it.availableCount, it.nextRefreshAt, it.periodStart, it.title, it.coverUrl)
    },
    contentType = contentType,
)

internal fun PickResponse.ui() = FilmPick(film?.ui(), source, completedToday, nextRefreshAt, mood, becauseFilm)

internal fun FilmPageDto.ui() = FilmPage(
    items = items.map { it.ui() },
    nextCursor = nextCursor,
    state = state,
    onboarding = onboarding,
    rewardAvailable = rewardAvailable,
)

internal fun OverviewResponse.ui() = Overview(
    sections = sections.mapValues { (_, section) -> Section(section.totalCount, section.items.map { it.ui() }) },
    jointMatches = jointMatches.orEmpty().map { it.ui() },
    jointGroups = groups(),
)
