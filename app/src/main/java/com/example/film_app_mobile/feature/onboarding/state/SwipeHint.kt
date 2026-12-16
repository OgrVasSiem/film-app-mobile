package com.example.film_app_mobile.feature.onboarding.state

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.film_app_mobile.R

internal enum class SwipeHint(
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
    @StringRes val text: Int,
    val rotation: Float,
) {
    Right(R.drawable.decision_heart, R.string.onboarding_step1_title, R.string.onboarding_step1_text, 0f),
    Left(R.drawable.decision_cross, R.string.onboarding_step2_title, R.string.onboarding_step2_text, 180f),
    Down(R.drawable.decision_eye, R.string.onboarding_step3_title, R.string.onboarding_step3_text, 90f),
    Up(R.drawable.material_schedule, R.string.onboarding_step4_title, R.string.onboarding_step4_text, 270f),
}
