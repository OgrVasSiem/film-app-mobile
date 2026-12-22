package com.example.film_app_mobile.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.film_app_mobile.feature.phoneTransfer.PhoneTransferRoute
import com.example.film_app_mobile.feature.roomLobby.RoomLobbyRoute
import com.example.film_app_mobile.feature.roomResults.RoomResultsRoute
import com.example.film_app_mobile.feature.roomSetup.RoomSetupRoute
import com.example.film_app_mobile.feature.roomSwipe.RoomSwipeRoute

internal fun EntryProviderScope<NavKey>.roomEntries(room: RoomNavigation?) {
    entry<Page.RoomSetup> {
        if (room?.page == it) RoomSetupRoute(
            session = room.session,
            openPremium = room.openPremium,
            reward = room.dialogs::reward,
            back = room.back,
        )
    }
    entry<Page.RoomLobby> {
        if (room?.page == it) RoomLobbyRoute(
            session = room.session,
            openPremium = room.openPremium,
            reward = room.dialogs::reward,
            matches = room.dialogs::matches,
            close = room.dialogs::confirmClose,
            back = room.back,
        )
    }
    entry<Page.PhoneTransfer> {
        if (room?.page == it) PhoneTransferRoute(room.session)
    }
    entry<Page.RoomSwipe> {
        if (room?.page == it) RoomSwipeRoute(
            session = room.session,
            adsEnabled = room.adsEnabled,
            back = room.back,
            detail = room.dialogs::detail,
            matches = room.dialogs::matches,
            close = room.dialogs::confirmClose,
        )
    }
    entry<Page.RoomResults> {
        if (room?.page == it) RoomResultsRoute(
            session = room.session,
            back = room.back,
            detail = room.dialogs::detail,
            matches = room.dialogs::matches,
            close = room.dialogs::confirmClose,
            leaveRound = room.leaveRound,
        )
    }
}
