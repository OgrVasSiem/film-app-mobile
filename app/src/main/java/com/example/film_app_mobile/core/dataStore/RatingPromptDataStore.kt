package com.example.film_app_mobile.core.dataStore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.ratingPreferences by preferencesDataStore("rating_preferences")

class RatingPromptDataStore @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.ratingPreferences
    private val launches = intPreferencesKey("app_launches")
    private val done = booleanPreferencesKey("rating_done")

    val promptVisible: Flow<Boolean> =
        store.data
            .map { prefs -> (prefs[launches] ?: 0) in 2..3 && prefs[done] != true }
            .distinctUntilChanged()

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
