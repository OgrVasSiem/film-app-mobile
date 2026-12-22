package com.example.film_app_mobile.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class JointCatalogDto(
    val contentType: String,
    val packs: List<JointPackDto> = emptyList(),
    val room: JointRoomDto? = null,
    val sessionsRemaining: Int? = null,
    val dailyFreeRounds: Int? = null,
    val unlimited: Boolean = false,
    val adsEnabled: Boolean = false,
)

@Serializable
data class JointPackDto(
    val id: Long,
    val title: String,
    val description: String? = null,
    val coverUrl: String? = null,
    val premium: Boolean = false,
    val jointOnly: Boolean = false,
)

@Serializable
data class JointRoomDto(
    val roomId: Long,
    val code: String? = null,
    val inviteUrl: String? = null,
    val mode: String = "SWIPES",
    val capacity: Int = 2,
    val activeSeat: Int? = null,
    val players: List<JointPartnerDto> = emptyList(),
    val creator: Boolean,
    val contentType: String,
    val packId: Long? = null,
    val round: Int,
    val status: String,
    val version: Long,
    val partner: JointPartnerDto? = null,
    val cards: List<FilmDto> = emptyList(),
    val total: Int = 0,
    val nextOffset: Int? = null,
    val decisions: List<JointDecisionDto> = emptyList(),
    val matches: List<Long> = emptyList(),
    val stats: JointStatsDto? = null,
    val showInterstitialOnExit: Boolean = false,
)

@Serializable
data class JointPartnerDto(
    val login: String,
    val online: Boolean,
    val lastSeen: String? = null,
    val me: Boolean = false,
    val avatarUrl: String? = null,
)

@Serializable
data class JointDecisionDto(
    val filmId: Long,
    val decision: String? = null,
    val partnerDecision: String? = null,
    val answers: List<String> = emptyList(),
    val match: Boolean? = null,
)

@Serializable
data class JointStatsDto(
    val yesByPlayer: List<Int> = emptyList(),
    val myYes: Int = 0,
    val myNo: Int = 0,
    val partnerYes: Int = 0,
    val partnerNo: Int = 0,
    val matches: Int,
)

@Serializable
data class JointMatchesDto(val cards: List<FilmDto>, val nextOffset: Int? = null)

@Serializable
data class CreateRoomBody(
    val contentType: String,
    val packId: Long? = null,
    val capacity: Int? = null,
    val localName: String? = null,
)

@Serializable
data class JoinRoomBody(val code: String)

@Serializable
data class JointVoteBody(val decision: String, val round: Int, val seat: Int? = null)

@Serializable
data class JointRoundBody(val round: Int)

@Serializable
data class JointRewardBody(val type: String, val eventId: String)

@Serializable
data class JointRewardDto(val sessionsRemaining: Int)
