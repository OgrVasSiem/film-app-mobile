package com.example.film_app_mobile

import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.dataStore.ContentTypeDataStore
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.*
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.data.repository.*
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.home.HomeViewModel
import com.example.film_app_mobile.feature.library.LibraryViewModel
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*

class CatalogOwnerTest {
    @Test
    fun separateSelectionsOnDev() = runBlocking {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("liveAccount") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val api = stack.retrofit.create(ProfileApi::class.java)
        val namespace = UUID.randomUUID().toString()
        val account = AccountSession(context, api, namespace)
        val store = ContentTypeDataStore(context, account)
        val auth = AuthRepository(account, stack.retrofit.create(AuthApi::class.java))
        val profiles = ProfileRepository(account, api)
        val repo = SectionRepository(account, stack)
        val home =
            HomeViewModel(
                repo,
                profiles,
                store,
                com.example.film_app_mobile.core.dataStore.MoodDataStore(context, account, store),
                com.example.film_app_mobile.core.dataStore.RatingPromptDataStore(context),
            )
        val library = LibraryViewModel(repo, store)
        suspend fun checkType(type: ContentType) {
            Assert.assertEquals(type, store.selection.first())
            withTimeout(5000) {
                home.viewState.first { it.contentType == type }
                library.viewState.first { it.contentType == type }
            }
        }
        try {
            for (type in ContentType.entries) {
                auth.begin()
                checkType(ContentType.FILM)
                store.select(type)
                checkType(type)
                val restored = AccountSession(context, api, namespace)
                restored.restore()
                Assert.assertEquals(type, ContentTypeDataStore(context, restored).selection.first())
                profiles.delete()
                auth.begin()
                checkType(ContentType.FILM)
                profiles.delete()
            }
            auth.begin()
            val login = "qa-" + namespace.take(10)
            val password = "Test1-" + namespace.take(12)
            profiles.protect(login, password)
            store.select(ContentType.SERIES)
            auth.logout()
            auth.begin()
            checkType(ContentType.FILM)
            profiles.delete()
            auth.signIn(login, password)
            checkType(ContentType.SERIES)
        } finally {
            if (account.signedIn) profiles.delete()
        }
    }
}
