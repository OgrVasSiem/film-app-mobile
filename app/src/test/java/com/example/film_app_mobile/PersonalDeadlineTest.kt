package com.example.film_app_mobile

import com.example.film_app_mobile.components.parseDeadline
import com.example.film_app_mobile.components.refreshDeadline
import com.example.film_app_mobile.core.models.CatalogSection
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonalDeadlineTest {
    private val deadline = "2026-12-04T15:05:00.125+03:00"

    @Test
    fun personalDeckNeverSchedulesRefreshEvenWithLegacyTimestamp() {
        for (state in listOf("READY", "EXHAUSTED", "NEEDS_SELECTION")) {
            assertNull(CatalogSection("FOR_YOU", state, 0, deadline).refreshDeadline())
        }
    }

    @Test
    fun periodicDeckKeepsServerInstantIncludingOffsetAndFraction() {
        val section = CatalogSection("DAY", "EXHAUSTED", 0, deadline)
        assertEquals(
            Instant.parse("2026-12-04T12:05:00.125Z"),
            parseDeadline(section.refreshDeadline()),
        )
        assertNull(parseDeadline(null))
        assertNull(parseDeadline("invalid"))
    }
}
