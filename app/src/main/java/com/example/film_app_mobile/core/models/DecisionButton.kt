package com.example.film_app_mobile.core.models

import androidx.compose.ui.graphics.Color

data class DecisionButton(
    val key: String,
    val icon: Int,
    val label: Int,
    val tint: Color,
    val onTint: Color,
)