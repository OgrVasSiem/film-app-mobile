package com.example.film_app_mobile.feature.deck.state

enum class DeckReward {
    VIDEO, UNAVAILABLE, SKIPPED, SAVING, REFILLING;

    val canWatch: Boolean
        get() = this == UNAVAILABLE || this == SKIPPED
}
