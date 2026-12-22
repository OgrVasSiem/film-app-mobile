package com.example.film_app_mobile

import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.models.AvatarCrop
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.PackMode
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.AuthApi
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.data.image.AvatarLoader
import com.example.film_app_mobile.data.image.encodeAvatar
import com.example.film_app_mobile.data.repository.AuthRepository
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.data.repository.ProfileRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.AccountSession
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class CatalogV40DevTest {
    @Test
    fun liveCatalogAvatarAndPartner() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("catalogDev") == "true")
        check(BuildConfig.DEBUG && BuildConfig.API_BASE_URL == "http://127.0.0.1:8081/api/")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val auth = stack.retrofit.create(AuthApi::class.java)
        val api = stack.retrofit.create(ProfileApi::class.java)
        val users = mutableListOf<AccountSession>()
        suspend fun create(): AccountSession {
            val session = AccountSession(context, api, UUID.randomUUID().toString())
            session.start(auth.start())
            users.add(session)
            return session
        }
        fun fetch(user: AccountSession, path: String): Int {
            val images = AvatarLoader(context, stack, user)
            val request = Request.Builder().url(requireNotNull(images.resolve(path))).build()
            return images.client.newCall(request).execute().use { response ->
                if (response.isSuccessful) assertTrue(response.body.bytes().isNotEmpty())
                response.code
            }
        }

        try {
            val owner = create()
            val other = create()
            val sections = SectionRepository(owner, stack)
            val partnerSections = SectionRepository(other, stack)
            val profile = ProfileRepository(owner, api)
            for (type in ContentType.entries) {
                val packs = sections.catalog(type).packs
                if (packs.isEmpty() && type == ContentType.SERIES) {
                    assertTrue(sections.catalogs(type).first()!!.packs.isEmpty())
                    continue
                }
                val authors = packs.filter { it.isAuthor && !it.locked && it.availableCount > 0 }
                val pack = authors.maxBy { it.availableCount }
                assertNotNull(pack.totalCount)
                sections.setLiked(type, pack.id, true)
                sections.setLiked(type, pack.id, true)
                val sorted = sections.catalogs(type).first()!!.packs.filter { it.isAuthor }
                assertTrue(sorted.zipWithNext().all { (a, b) -> a.likesCount >= b.likesCount })
                val liked = sorted.first { it.id == pack.id }
                assertTrue(liked.likedByMe)
                assertEquals(pack.likesCount + 1, liked.likesCount)
                assertFalse(partnerSections.catalog(type).packs.single { it.id == pack.id }.likedByMe)
                sections.setLiked(type, pack.id, false)
                assertEquals(pack.likesCount, sections.catalog(type).packs.single { it.id == pack.id }.likesCount)

                val key = sections.packKey(type, pack.id, PackMode.COMPOSITION)
                val path = sections.deckPath(DeckSource.Editorial(pack.id))
                val movie = sections.page(type, path, null, null).items.first()
                sections.decide(type, movie.id, "WATCHED")
                assertFalse(sections.page(type, path, null, null).items.any { it.id == movie.id })
                val ids = mutableSetOf<Long>()
                var cursor: String? = null
                do {
                    val page = sections.composition(key, cursor)
                    page.items.forEach { assertTrue(ids.add(it.id)) }
                    cursor = page.nextCursor
                } while (cursor != null)
                assertEquals(pack.totalCount, ids.size.toLong())
                assertTrue(movie.id in ids)
                assertEquals(pack.availableCount - 1, sections.catalog(type).packs.single { it.id == pack.id }.availableCount)
                packs.firstOrNull { !it.isAuthor && it.preview.isNotEmpty() }?.preview?.first()?.let {
                    assertEquals(it.id, sections.card(type, it.id).id)
                }
            }
            val choices = profile.avatars()
            assertEquals(6, choices.size)
            assertEquals(200, fetch(owner, choices[2].avatarUrl))
            assertEquals(choices[2].avatarId, profile.selectAvatar(choices[2].avatarId).avatarId)
            val login = "qa_" + UUID.randomUUID().toString().take(16)
            val password = "Qa2" + UUID.randomUUID().toString().take(12)
            profile.protect(login, password)
            val image = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
            image.eraseColor(android.graphics.Color.BLUE)
            val custom = requireNotNull(profile.uploadAvatar(encodeAvatar(image, AvatarCrop())).avatarUrl)
            assertEquals(200, fetch(owner, custom))
            assertEquals(404, fetch(other, custom))
            val sessions = AuthRepository(owner, auth)
            sessions.logout()
            assertNull(sections.catalogs(ContentType.FILM).first())
            sessions.signIn(login, password)
            assertEquals(custom, profile.changes.first()?.avatarUrl)
            val host = JointRepository(owner, stack)
            val guest = JointRepository(other, stack)
            val type = ContentType.FILM
            val room = host.create(type, host.catalog(type).packs.first { !it.premium }.id, 2)
            guest.join(room.code)
            val joined = guest.state(room.roomId)
            assertEquals(custom, joined.players.first { !it.me }.avatarUrl)
            assertEquals(custom, joined.partner?.avatarUrl)
            assertEquals(200, fetch(other, custom))
            host.close(room.roomId)
            assertEquals(404, fetch(other, custom))
            assertEquals(choices.first().avatarUrl, profile.selectAvatar(choices.first().avatarId).avatarUrl)
        } finally {
            users.forEach { session ->
                if (session.signedIn) ProfileRepository(session, api).delete()
            }
        }
    }
}
