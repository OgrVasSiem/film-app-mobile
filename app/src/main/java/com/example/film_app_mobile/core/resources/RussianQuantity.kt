package com.example.film_app_mobile.core.resources

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.PluralsRes
import java.util.Locale

internal fun Context.russianQuantity(@PluralsRes resource: Int, count: Int): String {
    val configuration = Configuration(resources.configuration).apply {
        setLocale(Locale.forLanguageTag("ru"))
    }
    return createConfigurationContext(configuration).resources.getQuantityString(resource, count, count)
}
