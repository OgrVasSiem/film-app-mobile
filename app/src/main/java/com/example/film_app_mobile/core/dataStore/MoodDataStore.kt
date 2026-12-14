package com.example.film_app_mobile.core.dataStore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.Mood
import com.example.film_app_mobile.data.session.AccountSession
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

private val Context.moodPreferences by preferencesDataStore("mood_preferences")

class MoodDataStore @Inject constructor(
    @ApplicationContext context: Context,
    private val account: AccountSession,
    private val contentTypeStore: ContentTypeDataStore,
) {
    private val store = context.moodPreferences

    private fun key(id: Long, type: ContentType) =
        stringPreferencesKey("mood_${account.namespace}_${id}_${type.apiKey}")

    val selection = combine(account.owner, contentTypeStore.selection, store.data) { id, type, prefs ->
        val saved = id?.let { prefs[key(it, type)] }
        type to Mood.from(saved)
    }.distinctUntilChanged()

    suspend fun select(type: ContentType, mood: Mood) {
        val id = account.owner.value ?: return
        store.edit { it[key(id, type)] = mood.name }
    }
}
