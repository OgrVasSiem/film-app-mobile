package com.example.film_app_mobile.core.dataStore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

private val Context.ratingPreferences by preferencesDataStore("rating_preferences")

class RatingPromptDataStore @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.ratingPreferences
    private val launches = intPreferencesKey("app_launches")
    private val done = booleanPreferencesKey("rating_done")
    private val lastPrompt = intPreferencesKey("last_rating_launch")

    suspend fun claimPrompt(): Boolean {
        var claimed = false
        store.edit { prefs ->
            val launch = prefs[launches] ?: 0
            if (shouldAskForRating(launch, prefs[lastPrompt], prefs[done] == true)) {
                prefs[lastPrompt] = launch
                claimed = true
            }
        }
        return claimed
    }

    suspend fun registerLaunch() {
        store.edit { prefs ->
            if (prefs[done] == true) return@edit
            prefs[launches] = (prefs[launches] ?: 0) + 1
        }
    }

    suspend fun markDone() {
        store.edit { it[done] = true }
    }
}

internal fun shouldAskForRating(launch: Int, lastPrompt: Int?, done: Boolean): Boolean =
    launch in 2..3 && !done && lastPrompt != launch
