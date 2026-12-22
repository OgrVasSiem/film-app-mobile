package com.example.film_app_mobile.data.mapper

import com.example.film_app_mobile.core.models.*
import com.example.film_app_mobile.core.network.dto.*

internal fun JointCatalogDto.ui() = JointCatalog(
    contentType = contentType,
    packs = packs.map { JointPack(it.id, it.title, it.description, it.coverUrl, it.premium, it.jointOnly) },
    room = room?.ui(),
    sessionsRemaining = sessionsRemaining,
    dailyFreeRounds = dailyFreeRounds,
    unlimited = unlimited,
    adsEnabled = adsEnabled,
)

private fun JointPartnerDto.ui() = JointPartner(login, online, lastSeen, me, avatarUrl)

internal fun JointDecisionDto.ui() = JointDecision(filmId, decision, partnerDecision, answers, match)

internal fun JointRoomDto.ui() = JointRoom(
    roomId = roomId,
    code = code.orEmpty(),
    inviteUrl = inviteUrl.orEmpty(),
    mode = mode,
    capacity = capacity,
    activeSeat = activeSeat,
    players = players.map { it.ui() },
    creator = creator,
    contentType = contentType,
    packId = packId,
    round = round,
    status = status,
    version = version,
    partner = partner?.ui(),
    cards = cards.map { it.ui() },
    total = total,
    nextOffset = nextOffset,
    decisions = decisions.map { it.ui() },
    matches = matches,
    stats = stats?.let {
        JointStats(it.yesByPlayer, it.myYes, it.myNo, it.partnerYes, it.partnerNo, it.matches)
    },
    showInterstitialOnExit = showInterstitialOnExit,
)

internal fun com.example.film_app_mobile.core.network.dto.Overview.groups(): List<JointGroup> {
    val history = jointGroups ?: return emptyList()
    val assigned = history.flatMapTo(hashSetOf()) { it.filmIds }
    val old = jointMatches.orEmpty().map { it.id }.filterNot { it in assigned }
    return buildList {
        history.forEach {
            add(JointGroup(it.key, it.kind, it.names, it.filmIds.distinct(), it.avatarUrls))
        }
        if (old.isNotEmpty()) {
            val keys = history.mapTo(hashSetOf()) { it.key }
            val localKey = generateSequence("legacy") { "$it-" }.first { it !in keys }
            add(JointGroup(localKey, "LEGACY", emptyList(), old.distinct()))
        }
    }
}
