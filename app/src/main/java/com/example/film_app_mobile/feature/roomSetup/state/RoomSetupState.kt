package com.example.film_app_mobile.feature.roomSetup.state

import com.example.film_app_mobile.components.room.state.RoundOfferState
import com.example.film_app_mobile.components.room.state.roundOffer
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.JointCatalog
import com.example.film_app_mobile.core.models.JointPack
import com.example.film_app_mobile.presentation.room.state.RoomSnapshot

internal data class RoomSetupState(
    val type: ContentType,
    val catalog: JointCatalog?,
    val draft: RoomDraft,
    val selected: Long?,
    val genres: List<GenreOption>,
    val editorial: List<JointPack>,
    val hasRounds: Boolean,
    val canCreate: Boolean,
    val busy: Boolean,
    val error: Int?,
    val notice: Int?,
    val offer: RoundOfferState,
)

internal data class GenreOption(val pack: JointPack, val genre: RoomGenre)

internal fun RoomSnapshot.setupState(draft: RoomDraft): RoomSetupState {
    val genres = mutableListOf<GenreOption>()
    val editorial = mutableListOf<JointPack>()
    catalog?.packs?.forEach { pack ->
        val genre = pack.genre()
        if (genre == null) editorial.add(pack) else genres.add(GenreOption(pack, genre))
    }
    return RoomSetupState(
        type = type,
        catalog = catalog,
        draft = draft,
        selected = draft.packId?.takeIf { id -> catalog?.packs?.any { it.id == id } == true },
        genres = genres.sortedBy { it.genre },
        editorial = editorial,
        hasRounds = hasRounds,
        canCreate = room == null && hasRounds && !catalog?.packs.isNullOrEmpty() && draft.valid,
        busy = busy,
        error = localError,
        notice = notice,
        offer = roundOffer(),
    )
}
