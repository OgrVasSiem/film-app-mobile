package com.example.film_app_mobile.feature.roomSetup.state

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.film_app_mobile.R

internal enum class RoomMode(@StringRes val label: Int, @DrawableRes val icon: Int) {
    SWIPES(R.string.joint_pair, R.drawable.room_pair),
    COMPANY(R.string.joint_company, R.drawable.room_group),
    LOCAL(R.string.joint_local, R.drawable.room_phone),
}

internal data class RoomDraft(
    val mode: RoomMode = RoomMode.SWIPES,
    val size: Int = 3,
    val name: String = "",
    val packId: Long? = null,
) {
    val capacity get() = if (mode == RoomMode.COMPANY) size else 2
    val guest get() = name.trim().takeIf { mode == RoomMode.LOCAL }
    val valid get() = when (mode) {
        RoomMode.LOCAL -> name.trim().length in 1..32
        RoomMode.COMPANY -> size in 3..8
        RoomMode.SWIPES -> true
    }
}
