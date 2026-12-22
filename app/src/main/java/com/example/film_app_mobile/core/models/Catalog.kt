package com.example.film_app_mobile.core.models

data class Catalog(
    val packs: List<Pack>,
    val recommendations: RecommendationSummary? = null,
    val sections: List<CatalogSection> = emptyList(),
    val contentType: String? = null,
)


data class FilmPage(
    val items: List<Film>,
    val nextCursor: String?,
    val state: String? = null,
    val onboarding: Boolean = false,
    val rewardAvailable: Boolean? = null,
    val restarted: Boolean = false,
)

data class RecommendationSummary(
    val deckState: String,
    val availableCount: Long,
    val onboarding: Boolean = false,
    val rewardAvailable: Boolean = false,
)


data class FilmPick(
    val film: Film?,
    val source: String,
    val completedToday: Boolean = false,
    val nextRefreshAt: String? = null,
    val mood: String? = null,
    val becauseFilm: String? = null,
)


data class Overview(
    val sections: Map<String, Section>,
    val jointMatches: List<Film> = emptyList(),
    val jointGroups: List<JointGroup> = emptyList(),
)


data class Section(val totalCount: Long, val items: List<Film>)


data class CatalogSection(
    val key: String,
    val state: String,
    val availableCount: Long,
    val nextRefreshAt: String? = null,
    val periodStart: String? = null,
    val title: String? = null,
    val coverUrl: String? = null,
)
