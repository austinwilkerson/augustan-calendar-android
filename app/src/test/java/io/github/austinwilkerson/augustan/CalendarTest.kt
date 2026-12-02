package io.github.austinwilkerson.augustan

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.*

class CalendarTest {
    @Test
    fun everyCivilDayRoundTripsAcrossCenturies() {
        var civil = LocalDate.of(1999, 1, 1)
        val end = LocalDate.of(2402, 1, 1)
        while (civil < end) {
            val a = Augustan.from(civil)
            assertEquals(civil, a.toGregorian())
            assertTrue(a.month in 0..9)
            assertTrue(a.day in 1..Augustan.daysInMonth(a.year, a.month))
            civil = civil.plusDays(1)
        }
    }

    @Test
    fun specialYearBoundaries() {
        assertEquals(AugustanDate(2023, 9, 5), Augustan.from(LocalDate.parse("2023-12-25")))
        assertEquals(AugustanDate(2023, 9, 6), Augustan.from(LocalDate.parse("2023-12-26")))
        assertEquals(AugustanDate(2024, 0, 1), Augustan.from(LocalDate.parse("2023-12-27")))
        assertEquals(AugustanDate(2025, 0, 1), Augustan.from(LocalDate.parse("2024-12-26")))
        assertEquals(5, Augustan.daysInMonth(2099, 9))
        assertEquals(6, Augustan.daysInMonth(2399, 9))
        assertEquals("0:00:00", Augustan.time(LocalTime.MIDNIGHT))
        assertEquals("5:00:00", Augustan.time(LocalTime.NOON))
        assertEquals("9:99:99", Augustan.time(LocalTime.MAX))
        assertEquals("5:00", Augustan.time(LocalTime.NOON, false))
        assertEquals(2025 to 9, Augustan.step(2026, 0, -1))
        assertEquals(2027 to 0, Augustan.step(2026, 9, 1))
        assertEquals("Spirit", AugustanDate(2026, 0, 1).theme)
        assertEquals("Body", AugustanDate(2026, 0, 10).theme)
        assertEquals("Mind", AugustanDate(2026, 9, 3).theme)
        assertEquals("", AugustanDate(2027, 9, 6).theme)
        assertEquals(
            setOf("Easter and Passover", "High Holy Day"),
            AugustanDate(2026, 3, 1).observances.toSet(),
        )
    }

    @Test
    fun canonicalNamesAndValidationInvariants() {
        assertEquals("Greenma", Augustan.names("seasonal")[4])
        assertEquals("Pentember", Augustan.names("numerical")[4])
        assertEquals("Hexember", Augustan.names("numerical")[5])
        assertEquals("Octember", Augustan.names("numerical")[7])
        assertEquals("Noveday", Augustan.weekdays[8])
        assertEquals("Deceday", Augustan.weekdays[9])
        assertEquals("Xms", AugustanDate(2026, 9, 5).shortHeaderLabel)
        assertEquals("Lp", AugustanDate(2023, 9, 6).shortHeaderLabel)

        assertThrows(IllegalArgumentException::class.java) { AugustanDate(2026, 9, 6) }
        assertThrows(IllegalArgumentException::class.java) { AugustanDate(2026, -1, 1) }
        assertThrows(IllegalArgumentException::class.java) { AugustanDate(2026, 10, 1) }
        assertThrows(IllegalArgumentException::class.java) { AugustanDate(2026, 0, 0) }
        assertThrows(IllegalArgumentException::class.java) { AugustanDate(2026, 0, 41) }
    }

    @Test
    fun attributionFormattingAvoidsRedundancy() {
        assertEquals(
            "Psalms 104:24 (KJV)",
            Quote.formatAttribution("Psalms", "Psalms 104:24 (KJV)"),
        )
        assertEquals(
            "Marcus Aurelius · Meditations, trans. Meric Casaubon",
            Quote.formatAttribution("Marcus Aurelius", "Meditations, trans. Meric Casaubon"),
        )
        assertEquals(
            "Ralph Waldo Emerson · Essays",
            Quote.formatAttribution("Ralph Waldo Emerson", "Essays"),
        )
        assertEquals("Anonymous", Quote.formatAttribution("Anonymous", ""))
    }

    @Test
    fun localCivilDateSurvivesDstAndZoneChanges() {
        for (zone in listOf("America/Louisville", "UTC", "Pacific/Kiritimati", "America/Los_Angeles")) {
            for (day in listOf("2026-03-08", "2026-11-01", "2023-12-26")) {
                val civil = LocalDate.parse(day)
                for (hour in 0..23) {
                    val local = civil.atTime(hour, 0).atZone(ZoneId.of(zone))
                    assertEquals(civil, Augustan.from(local.toLocalDate()).toGregorian())
                }
            }
        }
        assertEquals(365.0 / 366, Augustan.progress(LocalDate.parse("2023-12-26"), LocalTime.MIDNIGHT).toDouble(), 0.000001)
        assertEquals(0f, Augustan.progress(LocalDate.parse("2023-12-27"), LocalTime.MIDNIGHT))
    }

    @Test
    fun quotesCoverEveryDayWithoutRepeating() {
        val data = JSONObject(File("src/main/assets/quotes.json").readText())
        val days = data.getJSONObject("days")
        val seen = HashSet<String>()
        var date = Augustan.yearStart(2026)
        var count = 0
        while (date < Augustan.yearStart(2036)) {
            val q = days.getJSONObject(date.toString())
            assertEquals(3, q.length())
            val text = q.getString("text").lowercase().replace(Regex("[^a-z0-9]"), "")
            assertTrue("Repeat at $date", seen.add(text))
            assertTrue(q.getString("source").isNotBlank())
            assertTrue(q.getString("author").isNotBlank())
            count++
            date = date.plusDays(1)
        }
        assertEquals(3653, count)
        assertEquals(count, days.length())
    }
}
