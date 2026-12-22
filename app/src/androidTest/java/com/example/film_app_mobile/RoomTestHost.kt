package com.example.film_app_mobile

import com.example.film_app_mobile.navigation.Dialogs
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.film_app_mobile.components.room.JointHistoryViewModel
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.navigation.Page
import com.example.film_app_mobile.navigation.RoomNavigationViewModel
import com.example.film_app_mobile.navigation.rememberRoomNavigation
import com.example.film_app_mobile.navigation.roomEntries

@Composable
internal fun RoomTestHost(
    type: ContentType,
    openPremium: () -> Unit,
    back: () -> Unit,
    showAds: Boolean,
    vm: RoomNavigationViewModel,
    history: JointHistoryViewModel = hiltViewModel(),
) {
    val room = rememberRoomNavigation(
        start = Page.RoomSetup(type),
        showAds = showAds,
        openPremium = openPremium,
        back = back,
        navigation = vm,
        history = history,
    )
    NavDisplay(
        backStack = listOf<NavKey>(Page.Home, room.page),
        onBack = room.back,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Page.Home> {}
            roomEntries(room)
        },
    )
    room.Dialogs()
}
