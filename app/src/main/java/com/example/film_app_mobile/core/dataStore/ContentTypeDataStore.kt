package com.example.film_app_mobile.core.dataStore

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.film_app_mobile.core.models.ContentType
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import com.example.film_app_mobile.data.session.AccountSession

private val Context.contentPreferences by preferencesDataStore("content_preferences")

class ContentTypeDataStore @Inject constructor(
    @ApplicationContext context: Context,
    private val account: AccountSession,
) {
    private val store = context.contentPreferences

    private fun key(id: Long) = stringPreferencesKey("content_type_" + account.namespace + "_" + id)

    val selection = combine(account.owner, store.data) { id, prefs ->
        val saved = id?.let { prefs[key(it)] }
        ContentType.entries.firstOrNull { it.apiKey == saved } ?: ContentType.FILM
    }.distinctUntilChanged()

    internal suspend fun migrate(id: Long?) {
        store.edit { prefs ->
            val legacy = prefs.remove(stringPreferencesKey("content_type"))
            if (id != null && legacy != null && prefs[key(id)] == null) prefs[key(id)] = legacy
        }
    }

    suspend fun select(type: ContentType) {
        val id = account.owner.value ?: return
        store.edit { it[key(id)] = type.apiKey }
    }
}
