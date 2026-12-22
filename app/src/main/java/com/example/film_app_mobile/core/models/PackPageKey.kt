package com.example.film_app_mobile.core.models

enum class PackMode { COMPOSITION, SWIPE }

data class PackPageKey(
    val owner: Long,
    val type: ContentType,
    val packId: Long,
    val mode: PackMode,
)
