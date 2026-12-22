package com.example.film_app_mobile.core.models

internal sealed interface RewardVideoResult {
    data object Unavailable : RewardVideoResult
    data object Skipped : RewardVideoResult
    data class Earned(val eventId: String) : RewardVideoResult
}
