@file:OptIn(kotlinx.serialization.InternalSerializationApi::class)

package com.example.film_app_mobile.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class CatalogDto(
    val packs: List<PackDto>,
    val recommendations: RecommendationSummary? = null,
    val sections: List<CatalogSection> = emptyList(),
    val contentType: String? = null,
)

@Serializable
data class FilmPageDto(
    val items: List<FilmDto>,
    val nextCursor: String? = null,
    val state: String? = null,
    val onboarding: Boolean = false,
    val rewardAvailable: Boolean? = null,
)

@Serializable data class RecommendationSummary(
    val deckState: String,
    val availableCount: Long,
    val onboarding: Boolean = false,
    val rewardAvailable: Boolean = false,
)

@Serializable data class DeckRewardDto(val eventId: String)

@Serializable
data class FilmPick(
    val film: FilmDto?,
    val source: String,
    val completedToday: Boolean = false,
    val nextRefreshAt: String? = null,
    val mood: String? = null,
    val becauseFilm: String? = null,
)

@Serializable
data class Overview(
    val sections: Map<String, Section>,
    val jointMatches: List<FilmDto>? = null,
    val jointGroups: List<JointGroupDto>? = null,
)

@Serializable
data class JointGroupDto(
    val key: String,
    val kind: String,
    val names: List<String> = emptyList(),
    val filmIds: List<Long> = emptyList(),
    val avatarUrls: List<String?> = emptyList(),
)

@Serializable data class Section(val totalCount: Long, val items: List<FilmDto>)

@Serializable
data class CatalogSection(
    val key: String,
    val state: String,
    val availableCount: Long,
    val nextRefreshAt: String? = null,
    val periodStart: String? = null,
    val title: String? = null,
    val coverUrl: String? = null,
)
