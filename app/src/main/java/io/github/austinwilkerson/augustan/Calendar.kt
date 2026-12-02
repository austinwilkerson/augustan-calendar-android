package io.github.austinwilkerson.augustan

import java.time.LocalDate
import java.time.LocalTime
import java.time.Year
import java.time.temporal.ChronoUnit
import java.util.Locale

data class AugustanDate(val year: Int, val month: Int, val day: Int) {
    init {
        require(month in 0..9) { "Augustan month must be in 0..9, got $month" }
        val maxDay = Augustan.daysInMonth(year, month)
        require(day in 1..maxDay) { "Augustan day must be in 1..$maxDay for $year/$month, got $day" }
    }

    fun toGregorian(): LocalDate = Augustan.yearStart(year).plusDays((month * 40 + day - 1).toLong())

    val theme: String
        get() = if (month == 9) listOf("Spirit", "Soul", "Mind", "Body", "", "")[day - 1]
        else mapOf(1 to "Spirit", 5 to "Soul", 6 to "Mind", 0 to "Body")[day % 10] ?: ""

    val week: Int?
        get() = if (month == 9) null else month * 4 + (day - 1) / 10 + 1

    val weekdayLabel: String
        get() = if (month == 9) Augustan.thomasLabels[day - 1] else Augustan.weekdays[(day - 1) % 10]

    val shortHeaderLabel: String
        get() = if (month == 9) Augustan.thomasShortLabels[day - 1] else Augustan.weekdays[(day - 1) % 10].take(3)

    val observances: List<String>
        get() = buildList {
            if (month < 9 && day == 1) add("High Holy Day")
            mapOf(
                0 to 11 to "Epiphany",
                2 to 40 to "Crucifixion Remembered",
                3 to 1 to "Easter and Passover",
                4 to 11 to "Pentecost",
                9 to 1 to "Feast of the Christ",
                9 to 4 to "Christmas Eve",
                9 to 5 to "Christmas",
                9 to 6 to "Leap Day",
            )[month to day]?.let { add(it) }
        }

    fun label(system: String = "disciple") = "${Augustan.names(system)[month]} $day"
}

object Augustan {
    val disciples = listOf(
        "Petras", "Jacobus", "Ionus", "Andreas", "Philippos",
        "Bartholomeus", "Matteus", "Judas", "Simonus", "Thomas",
    )
    val weekdays = listOf(
        "Primeday", "Biday", "Triday", "Quartaday", "Pentaday",
        "Hexaday", "Septeday", "Octoday", "Noveday", "Deceday",
    )
    val thomasLabels = listOf("Feast", "Soul", "Mind", "Body", "Christmas", "Leap Day")
    val thomasShortLabels = listOf("Fst", "Sou", "Mnd", "Bdy", "Xms", "Lp")

    fun names(system: String) = when (system) {
        "numerical" -> listOf(
            "Primember", "Biember", "Triember", "Quartember", "Pentember",
            "Hexember", "September", "Octember", "November", "December",
        )
        "seasonal" -> listOf(
            "Winterma", "Frostma", "Springma", "Bloomma", "Greenma",
            "Summama", "Heatma", "Harvestma", "Autumnma", "Coldma",
        )
        else -> disciples
    }

    fun yearStart(year: Int): LocalDate =
        LocalDate.of(year - 1, 12, if (Year.isLeap(year.toLong())) 27 else 26)

    fun daysInMonth(year: Int, month: Int): Int {
        require(month in 0..9) { "Augustan month must be in 0..9, got $month" }
        return if (month == 9) {
            if (Year.isLeap((year + 1).toLong())) 6 else 5
        } else {
            40
        }
    }

    fun from(date: LocalDate): AugustanDate {
        val year = date.year + if (date >= yearStart(date.year + 1)) 1 else 0
        val offset = ChronoUnit.DAYS.between(yearStart(year), date).toInt()
        return AugustanDate(year, offset / 40, offset % 40 + 1)
    }

    fun time(time: LocalTime, seconds: Boolean = true): String {
        val ticks = time.toNanoOfDay() / 864000000L
        return if (seconds) {
            String.format(Locale.ROOT, "%d:%02d:%02d", ticks / 10000, ticks / 100 % 100, ticks % 100)
        } else {
            String.format(Locale.ROOT, "%d:%02d", ticks / 10000, ticks / 100 % 100)
        }
    }

    fun dayFraction(time: LocalTime) = time.toNanoOfDay() / 86400000000000.0

    fun progress(date: LocalDate, time: LocalTime): Float {
        val p = from(date)
        return ((p.month * 40 + p.day - 1 + dayFraction(time)) /
            if (Year.isLeap((p.year + 1).toLong())) 366 else 365).toFloat()
    }

    fun step(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = year * 10 + month + delta
        return Math.floorDiv(total, 10) to Math.floorMod(total, 10)
    }
}
