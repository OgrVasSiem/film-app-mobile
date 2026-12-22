package com.example.film_app_mobile.feature.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.example.film_app_mobile.R

internal fun openStoreRating(context: Context): Boolean {
    val url = "https://www.rustore.ru/catalog/app/com.kinozavr.app".toUri()
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url))
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.rating_unavailable, Toast.LENGTH_SHORT).show()
        false
    }
}
