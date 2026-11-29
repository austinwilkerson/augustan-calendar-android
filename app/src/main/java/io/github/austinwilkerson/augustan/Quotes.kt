package io.github.austinwilkerson.augustan

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

data class Quote(val text: String, val author: String, val source: String)
object Quotes {
    @Volatile private var data: JSONObject? = null
    fun forDate(context: Context, date: LocalDate): Quote? {
        val root = data ?: synchronized(this) {
            data ?: JSONObject(context.assets.open("quotes.json").bufferedReader().use { it.readText() }).also { data = it }
        }
        val q = root.getJSONObject("days").optJSONObject(date.toString()) ?: return null
        return Quote(q.getString("text"), q.getString("author"), q.getString("source"))
    }
}
