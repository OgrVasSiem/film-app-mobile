package com.example.film_app_mobile.core.models

import kotlinx.serialization.Serializable

@Serializable
data class Pack(
    val id: Long,
    val title: String,
    val description: String,
    val premium: Boolean,
    val locked: Boolean,
    val coverUrl: String? = null,
    val isCompleted: Boolean = false,
    val availableCount: Long = 0,
    val isAuthor: Boolean = true,
    val likesCount: Long = 0,
    val likedByMe: Boolean = false,
    val totalCount: Long? = null,
    val preview: List<PackPreview> = emptyList(),
) {
    val finished: Boolean
        get() = isCompleted || (!locked && availableCount == 0L)

    val canLike: Boolean
        get() = isAuthor && !locked && totalCount != null
}

@Serializable
data class PackPreview(
    val id: Long,
    val title: String,
    val year: Int,
    val posterUrl: String,
)
