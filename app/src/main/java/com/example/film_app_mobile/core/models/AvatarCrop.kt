package com.example.film_app_mobile.core.models

import android.graphics.Rect
import kotlin.math.roundToInt

internal data class AvatarCrop(
    val zoom: Float = 1f,
    val centerX: Float = .5f,
    val centerY: Float = .5f,
) {
    fun frame(width: Int, height: Int): Rect {
        val side = (minOf(width, height) / zoom).roundToInt().coerceAtLeast(1)
        val left = (centerX * width - side / 2f).roundToInt().coerceIn(0, width - side)
        val top = (centerY * height - side / 2f).roundToInt().coerceIn(0, height - side)
        return Rect(left, top, left + side, top + side)
    }

    fun adjust(width: Int, height: Int, scale: Float, dx: Float, dy: Float): AvatarCrop {
        val next = (zoom * scale).coerceIn(1f, 5f)
        val side = minOf(width, height) / next
        fun move(center: Float, delta: Float, size: Int): Float {
            val edge = side / (2f * size)
            return (center - delta * side / size).coerceIn(edge, 1f - edge)
        }
        return AvatarCrop(next, move(centerX, dx, width), move(centerY, dy, height))
    }
}
