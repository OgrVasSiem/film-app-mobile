package com.example.film_app_mobile.feature.roomSetup.state

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.film_app_mobile.R
import com.example.film_app_mobile.core.designsystem.theme.AppColors
import com.example.film_app_mobile.core.models.JointPack

internal enum class RoomGenre(
    @DrawableRes val icon: Int,
    val background: (AppColors) -> Color,
    val foreground: (AppColors) -> Color,
    @StringRes val summary: Int? = null,
) {
    COMEDY(R.drawable.room_comedy, AppColors::comedy, AppColors::onComedy, R.string.joint_genre_comedy),
    HORROR(R.drawable.room_horror, AppColors::horror, AppColors::onHorror, R.string.joint_genre_horror),
    ROMANCE(R.drawable.room_romance, AppColors::romance, AppColors::onRomance, R.string.joint_genre_romance),
    ACTION(R.drawable.room_action, AppColors::action, AppColors::onAction, R.string.joint_genre_action),
    SCIFI(R.drawable.room_scifi, AppColors::scifi, AppColors::onScifi, R.string.joint_genre_scifi),
    DETECTIVE(R.drawable.room_detective, AppColors::detective, AppColors::onDetective, R.string.joint_genre_detective),
    DRAMA(R.drawable.room_drama, AppColors::drama, AppColors::onDrama, R.string.joint_genre_drama),
    ADVENTURE(R.drawable.room_adventure, AppColors::adventure, AppColors::onAdventure, R.string.joint_genre_adventure),
    BIOGRAPHY(R.drawable.ic_profile, AppColors::drama, AppColors::onDrama),
    CRIME(R.drawable.profile_security, AppColors::detective, AppColors::onDetective),
    ANIMATION(R.drawable.material_wb_sunny, AppColors::comedy, AppColors::onComedy),
    FAMILY(R.drawable.room_group, AppColors::romance, AppColors::onRomance),
    THRILLER(R.drawable.decision_eye, AppColors::horror, AppColors::onHorror),
    FANTASY(R.drawable.material_auto_awesome, AppColors::scifi, AppColors::onScifi),
    OTHER(R.drawable.room_ticket, AppColors::surface, AppColors::accent),
}

// The joint catalog has no genre key. Only exact genre names get genre artwork.
internal fun JointPack.genre(): RoomGenre? = when (title.trim().lowercase()) {
    "комедия", "комедии" -> RoomGenre.COMEDY
    "ужасы", "хоррор", "хорроры" -> RoomGenre.HORROR
    "романтика", "мелодрама", "мелодрамы" -> RoomGenre.ROMANCE
    "боевик", "боевики", "экшен" -> RoomGenre.ACTION
    "фантастика", "научная фантастика" -> RoomGenre.SCIFI
    "детектив", "детективы" -> RoomGenre.DETECTIVE
    "драма", "драмы" -> RoomGenre.DRAMA
    "приключения", "приключение" -> RoomGenre.ADVENTURE
    "аниме", "мультфильм", "мультфильмы", "анимация" -> RoomGenre.ANIMATION
    "семейный", "семейные", "детский" -> RoomGenre.FAMILY
    "биография", "биографии" -> RoomGenre.BIOGRAPHY
    "фэнтези" -> RoomGenre.FANTASY
    "криминал" -> RoomGenre.CRIME
    "триллер", "триллеры" -> RoomGenre.THRILLER
    "история", "военный", "спорт", "документальный", "вестерн", "мюзикл", "музыка", "короткометражка" -> RoomGenre.OTHER
    else -> if (jointOnly) RoomGenre.OTHER else null
}
