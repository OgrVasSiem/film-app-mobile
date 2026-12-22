package com.example.film_app_mobile.core.models

data class JointCatalog(
    val contentType: String,
    val packs: List<JointPack> = emptyList(),
    val room: JointRoom? = null,
    val sessionsRemaining: Int? = null,
    val dailyFreeRounds: Int? = null,
    val unlimited: Boolean = false,
    val adsEnabled: Boolean = false,
)

data class JointPack(
    val id: Long,
    val title: String,
    val description: String? = null,
    val coverUrl: String? = null,
    val premium: Boolean = false,
    val jointOnly: Boolean = false,
)

data class JointRoom(
    val roomId: Long,
    val code: String = "",
    val inviteUrl: String = "",
    val mode: String = "SWIPES",
    val capacity: Int = 2,
    val activeSeat: Int? = null,
    val players: List<JointPartner> = emptyList(),
    val creator: Boolean,
    val contentType: String,
    val packId: Long? = null,
    val round: Int,
    val status: String,
    val version: Long,
    val partner: JointPartner? = null,
    val cards: List<Film> = emptyList(),
    val total: Int = 0,
    val nextOffset: Int? = null,
    val decisions: List<JointDecision> = emptyList(),
    val matches: List<Long> = emptyList(),
    val stats: JointStats? = null,
    val showInterstitialOnExit: Boolean = false,
) {
    val local get() = mode == "LOCAL"
    val companions: List<JointPartner>
        get() = if (local) emptyList() else players.filterNot { it.me }.ifEmpty { listOfNotNull(partner) }

    val connected get() = when {
        local -> activeSeat in 1..2
        players.isEmpty() -> partner?.online == true
        else -> players.size == capacity && players.all { it.me || it.online }
    }
    val remaining by lazy {
        val done = decisions.filter { it.decision != null }.mapTo(hashSetOf()) { it.filmId }
        cards.filterNot { it.id in done }
    }
}

data class JointPartner(
    val login: String,
    val online: Boolean,
    val lastSeen: String? = null,
    val me: Boolean = false,
    val avatarUrl: String? = null,
)

data class JointDecision(
    val filmId: Long,
    val decision: String? = null,
    val partnerDecision: String? = null,
    val answers: List<String> = emptyList(),
    val match: Boolean? = null,
)

data class JointStats(
    val yesByPlayer: List<Int> = emptyList(),
    val myYes: Int = 0,
    val myNo: Int = 0,
    val partnerYes: Int = 0,
    val partnerNo: Int = 0,
    val matches: Int,
)

data class JointGroup(
    val key: String,
    val kind: String,
    val names: List<String>,
    val filmIds: List<Long>,
    val avatarUrls: List<String?> = emptyList(),
)

fun List<Film>.forGroup(groups: List<JointGroup>, key: String?): List<Film> {
    val group = groups.firstOrNull { it.key == key } ?: return this
    val index = associateBy { it.id }
    return group.filmIds.mapNotNull(index::get)
}
