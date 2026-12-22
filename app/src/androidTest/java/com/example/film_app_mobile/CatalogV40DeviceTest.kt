package com.example.film_app_mobile

import androidx.lifecycle.viewModelScope
import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.models.DeckSource
import com.example.film_app_mobile.core.models.PackMode
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.ProfileApi
import com.example.film_app_mobile.core.network.dto.ProfileDto
import com.example.film_app_mobile.core.network.dto.SessionDto
import com.example.film_app_mobile.data.error.RequestFailure
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.AccountSession
import com.example.film_app_mobile.feature.author.AuthorViewModel
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class CatalogV40DeviceTest {
    private val server = MockWebServer()
    private lateinit var session: AccountSession
    private lateinit var repo: SectionRepository
    private val user = ProfileDto(88, "fixture", false, true, false, 0)
    private val type = ContentType.SERIES
    private val pack = """"title":"Pack","description":"","locked":false,"premium":false,"totalCount":22"""
    private val first = """{"id":14,$pack,"availableCount":0,"isCompleted":true}"""
    private val second = """{"id":8,$pack,"availableCount":21}"""
    private val original = """{"packs":[$first,$second]}"""

    @Before
    fun setUp() {
        server.start()
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val stack = NetworkStack(NetworkConfig(server.url("/api/").toString(), true))
        session = AccountSession(app, stack.retrofit.create(ProfileApi::class.java), UUID.randomUUID().toString())
        runBlocking { session.start(SessionDto("fixture", user)) }
        repo = SectionRepository(session, stack)
    }

    @After
    fun tearDown() {
        runBlocking { session.endSession() }
        server.close()
    }

    private fun reply(body: String, etag: String = "v40") {
        server.enqueue(MockResponse.Builder().addHeader("ETag", "\"$etag\"").body(body).build())
    }

    private fun status(code: Int) {
        server.enqueue(MockResponse.Builder().code(code).build())
    }

    private fun film(id: Int) =
        """{"id":$id,"title":"Movie $id","description":"","posterUrl":null,"year":2000,"director":null,"actors":[],"durationMinutes":90,"genres":[]}"""

    private fun genre(id: Int, count: Int, locked: Boolean = false): String {
        val preview = (1..count).joinToString {
            """{"id":$it,"year":2001,"title":"Item $it","posterUrl":"/api/poster/$it"}"""
        }
        return """{"id":$id,"title":"Genre","description":"","locked":$locked,"premium":$locked,
            "availableCount":$count,"totalCount":$count,"isAuthor":false,"preview":[$preview]}"""
    }

    @Test
    fun previewsNeedOnlyOneRequestAndDetailsUseActiveType() = runBlocking {
        for (content in ContentType.entries) {
            reply("""{"packs":[$first,${genre(1, 2)},${genre(2, 10)},${genre(3, 5, true)},${genre(4, 0)}]}""")
            val packs = repo.catalog(content).packs
            val request = server.takeRequest()
            assertEquals("/api/${content.apiKey}/catalog", request.url.encodedPath)
            assertNull(request.headers["If-None-Match"])
            assertEquals(listOf(0, 2, 10, 0, 0), packs.map { it.preview.size })
            assertTrue(packs.first().finished)
            assertTrue(packs.last().finished)
            assertFalse(packs[3].finished)
            assertFalse(packs[1].canLike)
            reply(film(2))
            assertEquals(2L, repo.card(content, 2).id)
            assertEquals("/api/${content.apiKey}/cards/2", server.takeRequest().url.encodedPath)
        }
        assertEquals(4, server.requestCount)
    }

    @Test
    fun etagAndOrderAreServerOwnedAndClearedBetweenUsers() = runBlocking {
        reply(original)
        val initial = repo.catalog(type)
        assertEquals(listOf(14L, 8L), initial.packs.map { it.id })
        server.takeRequest()
        status(304)
        assertSame(initial, repo.catalog(type))
        assertEquals("\"v40\"", server.takeRequest().headers["If-None-Match"])
        val liked = """{"id":8,$pack,"availableCount":21,"likedByMe":true,"likesCount":1}"""
        status(204)
        reply("""{"packs":[$liked,$first]}""", "v41")
        repo.setLiked(type, 8, true)
        val put = server.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/api/series/packs/8/like", put.url.encodedPath)
        assertEquals(0L, put.bodySize)
        assertEquals("\"v40\"", server.takeRequest().headers["If-None-Match"])
        val updated = repo.catalogs(type).first()!!.packs
        assertEquals(listOf(8L, 14L), updated.map { it.id })
        assertTrue(updated.first().likedByMe)
        status(204)
        reply(original)
        repo.setLiked(type, 8, false)
        assertEquals("DELETE", server.takeRequest().method)
        assertEquals("\"v41\"", server.takeRequest().headers["If-None-Match"])
        val old = repo.packKey(type, 8, PackMode.COMPOSITION)
        session.endSession()
        session.start(SessionDto("second", user.copy(id = 22)))
        assertNull(repo.catalogs(type).first())
        assertTrue(runCatching { repo.composition(old, null) }.isFailure)
        reply(original)
        assertFalse(repo.catalog(type).packs.any { it.likedByMe })
        assertNull(server.takeRequest().headers["If-None-Match"])
    }

    @Test
    fun pendingLikeIsExclusiveAndRejectedLikesRollBack() = runBlocking {
        reply(original)
        val before = repo.catalog(type)
        server.takeRequest()
        server.enqueue(MockResponse.Builder().code(403).body("""{"code":"PREMIUM_REQUIRED"}""")
            .bodyDelay(250, java.util.concurrent.TimeUnit.MILLISECONDS).build())
        val attempt = async { runCatching { repo.setLiked(type, 8, true) }.exceptionOrNull() }
        withTimeout(3000) { repo.pendingLikes(type).first { 8L in it } }
        assertTrue(repo.catalogs(type).first()!!.packs.last().likedByMe)
        repo.setLiked(type, 8, true)
        assertEquals("PREMIUM_REQUIRED", (attempt.await() as RequestFailure).code)
        assertEquals(2, server.requestCount)
        assertEquals(before, repo.catalogs(type).first())
        assertTrue(repo.pendingLikes(type).first().isEmpty())
        for (code in listOf(404, 503, 401)) {
            status(code)
            assertTrue(runCatching { repo.setLiked(type, 8, true) }.isFailure)
            if (code != 401) assertEquals(before, repo.catalogs(type).first())
        }
        assertFalse(session.signedIn)
        assertNull(repo.catalogs(type).first())
    }

    @Test
    fun completedGridDeduplicatesPagesAndRetriesOpaqueCursorSeparatelyFromSwipes() = runBlocking {
        val vm = AuthorViewModel(repo)
        val cursor = "all|14:3:+a?&/=канал"
        try {
            reply(original)
            reply("""{"items":[${film(1)},${film(2)}],"nextCursor":"$cursor"}""")
            withContext(Dispatchers.Main) { vm.open(type, 14) }
            withTimeout(5000) { vm.viewState.first { it.loaded && !it.paging.busy } }
            server.takeRequest()
            val full = server.takeRequest().url
            assertEquals("/api/series/packs/14/films/page", full.encodedPath)
            assertEquals("true", full.queryParameter("includeDecided"))
            assertEquals("30", full.queryParameter("limit"))
            assertNull(full.queryParameter("cursor"))
            status(503)
            withContext(Dispatchers.Main) { vm.more() }
            withTimeout(5000) { vm.viewState.first { it.paging.error != null } }
            assertEquals(cursor, server.takeRequest().url.queryParameter("cursor"))
            reply("""{"items":[${film(3)}],"nextCursor":null}""")
            repo.page(type, repo.deckPath(DeckSource.Editorial(14)), null, null)
            val swipe = server.takeRequest().url
            assertNull(swipe.queryParameter("includeDecided"))
            assertNull(swipe.queryParameter("cursor"))
            assertEquals("10", swipe.queryParameter("limit"))
            reply("""{"items":[${film(2)},${film(3)}],"nextCursor":null}""")
            withContext(Dispatchers.Main) { vm.paging.retry() }
            val result = withTimeout(5000) { vm.viewState.first { it.loaded && it.cursor == null } }
            assertEquals(cursor, server.takeRequest().url.queryParameter("cursor"))
            assertEquals(listOf(1L, 2L, 3L), result.items.map { it.id })
            assertTrue(result.pack!!.finished)
            withContext(Dispatchers.Main) { vm.more() }
            assertEquals(5, server.requestCount)
        } finally {
            vm.viewModelScope.cancel()
        }
    }
}
