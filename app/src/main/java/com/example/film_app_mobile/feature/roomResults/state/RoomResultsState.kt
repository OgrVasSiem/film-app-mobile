package com.example.film_app_mobile.feature.roomResults.state

import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.JointDecision
import com.example.film_app_mobile.core.models.JointRoom
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal data class PlayerScore(
    val login: String,
    val yes: Int,
    val no: Int,
)

internal data class RoomResultsState(
    val room: JointRoom,
    val type: ContentType,
    val scores: List<PlayerScore>,
    val busy: Boolean,
    val offline: Boolean,
    val error: Int?,
    val finished: Boolean,
    val count: Int,
    val answers: Map<Long, JointDecision>,
    val partnerDone: Int,
    val canStart: Boolean,
)

internal fun RoomSnapshot.resultsState(): RoomResultsState? {
    val active = room ?: return null
    val finished = active.status == "COMPLETED"
    if (!finished && current != null) return null
    val answers = active.decisions.associateBy { it.filmId }
    return RoomResultsState(
        room = active,
        type = type,
        scores = if (finished) active.scores(login, answers.values) else emptyList(),
        busy = busy,
        offline = offline,
        error = localError,
        finished = finished,
        count = active.stats?.matches ?: active.matches.size,
        answers = answers,
        partnerDone = answers.values.count { it.answers.isNotEmpty() || it.partnerDecision != null },
        canStart = finished && active.creator,
    )
}

private fun JointRoom.scores(login: String, answers: Collection<JointDecision>): List<PlayerScore> {
    val totals = stats
    if (totals != null && players.isNotEmpty() && totals.yesByPlayer.size == players.size) {
        return players.mapIndexed { index, player ->
            val yes = totals.yesByPlayer[index]
            PlayerScore(player.login, yes, total - yes)
        }
    }
    return listOf(
        PlayerScore(
            login,
            totals?.myYes ?: answers.count { it.decision == "WILL_WATCH" },
            totals?.myNo ?: answers.count { it.decision == "WONT_WATCH" },
        ),
        PlayerScore(
            partner?.login.orEmpty(),
            totals?.partnerYes ?: answers.count { it.partnerDecision == "WILL_WATCH" },
            totals?.partnerNo ?: answers.count { it.partnerDecision == "WONT_WATCH" },
        ),
    )
}
