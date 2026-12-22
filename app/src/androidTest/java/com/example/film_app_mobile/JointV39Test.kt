package com.example.film_app_mobile

import androidx.test.platform.app.InstrumentationRegistry
import com.example.film_app_mobile.core.models.ContentType
import com.example.film_app_mobile.core.network.NetworkConfig
import com.example.film_app_mobile.core.network.NetworkStack
import com.example.film_app_mobile.core.network.api.*
import com.example.film_app_mobile.data.repository.JointRepository
import com.example.film_app_mobile.data.repository.SectionRepository
import com.example.film_app_mobile.data.session.AccountSession
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class JointV39Test {
    @Test
    fun localCompanyPairAndHistory() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("jointDev") == "true")
        check(BuildConfig.DEBUG && BuildConfig.API_BASE_URL == "http://127.0.0.1:8081/api/")
        val stack = NetworkStack(NetworkConfig(BuildConfig.API_BASE_URL, true))
        val auth = stack.retrofit.create(AuthApi::class.java)
        val profiles = stack.retrofit.create(ProfileApi::class.java)
        val users = mutableListOf<AccountSession>()
        val yes = "WILL_WATCH"
        val no = "WONT_WATCH"
        val type = ContentType.FILM
        try {
            val people = List(3) {
                val account = AccountSession(
                    InstrumentationRegistry.getInstrumentation().targetContext,
                    profiles, UUID.randomUUID().toString(),
                )
                account.start(auth.start())
                users.add(account)
                JointRepository(account, stack)
            }
            val (a, b, c) = people
            val library = SectionRepository(users.first(), stack)
            val before = library.overview(type)
            val streak = profiles.profile(users.first().auth).streakDays
            val catalog = a.catalog(type)
            assertEquals(1, catalog.dailyFreeRounds)
            val pack = catalog.packs.first { !it.premium }.id
            val local = a.create(type, pack, 2, "Саша")
            assertTrue(local.local && local.code.isEmpty() && local.inviteUrl.isEmpty())
            val first = a.state(local.roomId)
            assertEquals(1, first.activeSeat)
            val shared = first.cards.first().id
            first.cards.forEach { a.vote(first, it.id, if (it.id == shared) yes else no) }
            val second = a.state(local.roomId)
            assertEquals(2, second.activeSeat)
            assertEquals(first.cards.size, second.remaining.size)
            assertTrue(second.matches.isEmpty() && second.decisions.none { it.answers.isNotEmpty() })
            second.cards.forEach { a.vote(second, it.id, yes) }
            val result = a.state(local.roomId)
            assertEquals("COMPLETED", result.status)
            assertEquals(listOf(shared), result.matches)
            assertEquals(listOf(1, first.cards.size), result.stats?.yesByPlayer)
            a.close(local.roomId)
            assertEquals(0, a.catalog(type).sessionsRemaining)
            val oldRoom = c.create(type, pack, 2)
            val company = b.create(type, pack, 3)
            assertEquals("WAITING", c.join(company.code).status)
            assertEquals("WAITING", c.join(company.code).status)
            assertEquals(2, b.state(company.roomId).players.size)
            assertTrue(runCatching { c.state(oldRoom.roomId) }.isFailure)
            val joined = a.join(company.code)
            assertEquals("ACTIVE", joined.status)
            val round = a.state(joined.roomId)
            assertEquals(3, round.players.size)
            assertTrue(round.connected)
            assertTrue(round.cards.any { it.id == shared })
            val reject = round.cards.first { it.id != shared }.id
            for (id in listOf(shared, reject)) {
                a.vote(round, id, yes)
                a.vote(round, id, yes)
                b.vote(round, id, yes)
                val hidden = a.state(round.roomId).decisions.first { it.filmId == id }
                assertTrue(hidden.answers.isEmpty())
                c.vote(round, id, if (id == reject) no else yes)
            }
            val revealed = a.state(round.roomId)
            assertEquals(listOf(shared), revealed.matches)
            assertEquals(3, revealed.decisions.first { it.filmId == reject }.answers.size)
            assertEquals(listOf(shared), a.matches(round.roomId).map { it.id })
            b.close(round.roomId)
            val pair = c.create(type, pack, 2)
            a.join(pair.code)
            val active = c.state(pair.roomId)
            assertNotNull(active.partner)
            c.vote(active, shared, yes)
            a.vote(active, shared, yes)
            assertTrue(shared in c.state(pair.roomId).matches)
            c.close(pair.roomId)
            val after = library.overview(type)
            assertEquals(before.sections, after.sections)
            assertEquals(streak, profiles.profile(users.first().auth).streakDays)
            assertEquals(1, after.jointMatches.count { it.id == shared })
            assertEquals(setOf("COMPANY", "PAIR", "LOCAL"),
                after.jointGroups.filter { shared in it.filmIds }.map { it.kind }.toSet())
            assertTrue(library.overview(ContentType.SERIES).jointGroups.isEmpty())

            val partner = SectionRepository(users[1], stack)
            val partnerBefore = partner.overview(type)
            assertTrue(partnerBefore.jointMatches.any { it.id == shared })
            library.clearJointMatches(ContentType.SERIES)
            assertEquals(after.jointGroups, library.overview(type).jointGroups)
            library.clearJointMatches(type)
            val cleared = library.overview(type)
            assertTrue(cleared.jointMatches.isEmpty())
            assertTrue(cleared.jointGroups.isEmpty())
            assertEquals(before.sections, cleared.sections)
            assertTrue(users.first().jointMatches.read(users.first().owner.value, type).isEmpty())
            assertEquals(partnerBefore.jointMatches, partner.overview(type).jointMatches)
        } finally {
            users.forEach { account ->
                runCatching { profiles.delete(account.auth, mapOf("confirmed" to true)) }
                account.jointMatches.clear(account.owner.value)
                account.endSession()
            }
        }
    }
}
