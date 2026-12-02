package io.github.austinwilkerson.augustan

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

data class Quote(val text: String, val author: String, val source: String) {
    val attribution: String
        get() = formatAttribution(author, source)

    companion object {
        fun formatAttribution(author: String, source: String): String {
            val cleanAuthor = author.trim()
            val cleanSource = source.trim()
            return when {
                cleanSource.isEmpty() -> cleanAuthor
                cleanAuthor.isEmpty() -> cleanSource
                cleanSource.startsWith(cleanAuthor) -> cleanSource
                else -> "$cleanAuthor · $cleanSource"
            }
        }
    }
}

object Quotes {
    @Volatile
    private var cache: Map<String, Quote>? = null

    fun forDate(context: Context, date: LocalDate): Quote? {
        val map = cache ?: synchronized(this) {
            cache ?: load(context.applicationContext).also { cache = it }
        }
        return map[date.toString()]
    }

    private fun load(context: Context): Map<String, Quote> {
        val raw = context.assets.open("quotes.json").bufferedReader().use { it.readText() }
        val days = JSONObject(raw).getJSONObject("days")
        val result = HashMap<String, Quote>(days.length())
        val keys = days.keys()
        while (keys.hasNext()) {
            val dateKey = keys.next()
            val entry = days.getJSONObject(dateKey)
            result[dateKey] = Quote(
                text = entry.getString("text"),
                author = entry.getString("author"),
                source = entry.getString("source"),
            )
        }
        return result
    }
}
