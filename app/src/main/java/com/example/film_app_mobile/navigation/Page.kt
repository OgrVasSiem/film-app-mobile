package com.example.film_app_mobile.navigation

import androidx.navigation3.runtime.NavKey
import com.example.film_app_mobile.core.models.*
import kotlinx.serialization.Serializable

@Serializable
sealed interface Page : NavKey {
    @Serializable data object Auth : Page

    @Serializable data object Home : Page

    @Serializable data object Review : Page

    @Serializable data class Author(val type: ContentType, val id: Long) : Page

    @Serializable data object Avatar : Page

    @Serializable data class Premium(val dailyCompleted: Boolean = false) : Page

    @Serializable data object Profile : Page

    @Serializable data object Settings : Page

    @Serializable data object Library : Page

    @Serializable data class Folder(val folder: LibraryFolder, val filter: JointFilter? = null) : Page

    sealed interface Room : Page

    @Serializable data class RoomSetup(val type: ContentType) : Room

    @Serializable data object RoomLobby : Room

    @Serializable data object PhoneTransfer : Room

    @Serializable data object RoomSwipe : Room

    @Serializable data object RoomResults : Room

    @Serializable data class Deck(val deck: DeckSource, val startReward: Boolean = false) : Page
}
