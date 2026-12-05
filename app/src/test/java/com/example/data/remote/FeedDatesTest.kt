package com.example.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class FeedDatesTest {

    private val now = Instant.parse("2026-12-04T12:00:00Z").toEpochMilli()
    private fun ms(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test
    fun `parses RFC 1123 with numeric offset, GMT and single digit day`() {
        assertEquals(ms("2026-12-01T14:30:00Z"), FeedDates.parse("Tue, 01 Dec 2026 14:30:00 +0000", now))
        assertEquals(ms("2026-12-01T09:05:00Z"), FeedDates.parse("Tue, 01 Dec 2026 09:05:00 GMT", now))
        assertEquals(ms("2026-12-01T09:05:00Z"), FeedDates.parse("Tue, 1 Dec 2026 09:05:00 GMT", now))
        assertEquals(ms("2026-12-02T23:00:00Z"), FeedDates.parse("Wed, 02 Dec 2026 18:00:00 -0500", now))
    }

    @Test
    fun `parses RFC dates without weekday and with named zones`() {
        assertEquals(ms("2026-12-01T14:30:00Z"), FeedDates.parse("01 Dec 2026 14:30:00 +0000", now))
        assertEquals(ms("2026-12-01T19:30:00Z"), FeedDates.parse("Tue, 01 Dec 2026 14:30:00 EST", now))
    }

    @Test
    fun `parses ISO 8601 variants`() {
        assertEquals(ms("2026-11-26T08:00:00Z"), FeedDates.parse("2026-11-26T08:00:00+00:00", now))
        assertEquals(ms("2026-12-02T18:59:59Z"), FeedDates.parse("2026-12-02T18:59:59Z", now))
        assertEquals(ms("2026-12-02T18:59:59Z"), FeedDates.parse("2026-12-02T18:59:59.000Z", now))
        assertEquals(ms("2026-12-01T10:00:00Z"), FeedDates.parse("2026-12-01T10:00:00.000+0000", now))
        assertEquals(ms("2026-12-01T10:00:00Z"), FeedDates.parse("2026-12-01T10:00:00", now))
        assertEquals(ms("2026-12-01T00:00:00Z"), FeedDates.parse("2026-12-01", now))
    }

    @Test
    fun `tolerates surrounding and internal whitespace from XML text nodes`() {
        assertEquals(ms("2026-12-01T14:30:00Z"), FeedDates.parse("\n   Tue, 01 Dec 2026   14:30:00 +0000\n", now))
    }

    @Test
    fun `unparseable blank or null dates return null, never now`() {
        assertNull(FeedDates.parse("sometime last week", now))
        assertNull(FeedDates.parse("", now))
        assertNull(FeedDates.parse(null, now))
        // The old bug: Atom published+updated concatenated into one string
        assertNull(FeedDates.parse("2026-11-26T08:00:00+00:002026-12-03T10:00:00+00:00", now))
    }

    @Test
    fun `dates far in the future are rejected`() {
        assertNull(FeedDates.parse("2027-06-01T00:00:00Z", now))
        // small clock skew is fine
        assertEquals(ms("2026-12-05T00:00:00Z"), FeedDates.parse("2026-12-05T00:00:00Z", now))
    }

    @Test
    fun `unknown sentinel is not a known date`() {
        assertFalse(FeedDates.isKnown(FeedDates.UNKNOWN))
        assertTrue(FeedDates.isKnown(ms("2026-12-01T00:00:00Z")))
    }
}
