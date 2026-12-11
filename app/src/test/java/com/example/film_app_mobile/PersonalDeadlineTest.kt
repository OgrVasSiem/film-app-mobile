package com.example.film_app_mobile

import com.example.film_app_mobile.components.parseDeadline
import com.example.film_app_mobile.components.remainingSeconds
import kotlin.time.Instant
import org.junit.Assert.*
import org.junit.Test

class PersonalDeadlineTest {
    @Test fun remainingTimeUsesServerInstantIncludingOffsetAndFraction() {
        val end = requireNotNull(parseDeadline("2026-12-04T15:05:00.125+03:00"))
        assertEquals(240L, remainingSeconds(end, Instant.parse("2026-12-04T12:01:00.125Z")))
        assertEquals(1L, remainingSeconds(end, Instant.parse("2026-12-04T12:05:00Z")))
        assertEquals(0L, remainingSeconds(end, Instant.parse("2026-12-04T12:06:00Z")))
        assertNull(parseDeadline(null))
        assertNull(parseDeadline("invalid"))
    }
}
