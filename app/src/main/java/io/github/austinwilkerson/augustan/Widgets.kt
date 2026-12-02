package io.github.austinwilkerson.augustan

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors

open class AugustanWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetRefresh.updateAsync(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        WidgetRefresh.updateAsync(context)
    }

    override fun onDisabled(context: Context) {
        WidgetRefresh.updateAsync(context)
    }
}

class CompactWidget : AugustanWidget()
class QuoteWidget : AugustanWidget()
class CalendarWidget : AugustanWidget()

class WidgetRefresh : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        executor.execute {
            try {
                update(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
        private val SNAPSHOT_FMT = DateTimeFormatter.ofPattern("MMM d · h:mm a")

        fun updateAsync(context: Context) {
            val appContext = context.applicationContext
            executor.execute { update(appContext) }
        }

        fun update(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val compactIds = manager.getAppWidgetIds(ComponentName(context, CompactWidget::class.java))
            val quoteIds = manager.getAppWidgetIds(ComponentName(context, QuoteWidget::class.java))
            val calendarIds = manager.getAppWidgetIds(ComponentName(context, CalendarWidget::class.java))
            val totalWidgets = compactIds.size + quoteIds.size + calendarIds.size

            val refresh = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, WidgetRefresh::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val alarm = context.getSystemService(AlarmManager::class.java)
            alarm.cancel(refresh)
            if (totalWidgets == 0) return

            val now = ZonedDateTime.now()
            val date = Augustan.from(now.toLocalDate())
            val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val naming = prefs.getString("names", "disciple") ?: "disciple"
            val showQuotes = prefs.getBoolean("quotes", true)
            val showThemes = prefs.getBoolean("themes", true)
            val showHoly = prefs.getBoolean("holy", true)

            // Only parse/load quotes.json when at least one QuoteWidget is active and quotes are enabled.
            val quote = if (quoteIds.isNotEmpty() && showQuotes) {
                Quotes.forDate(context, now.toLocalDate())
            } else {
                null
            }

            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val groups = listOf(
                CompactWidget::class.java to compactIds,
                QuoteWidget::class.java to quoteIds,
                CalendarWidget::class.java to calendarIds,
            )

            for ((type, ids) in groups) {
                for (id in ids) {
                    val views = RemoteViews(context.packageName, R.layout.widget)
                    views.setTextViewText(R.id.widget_title, "${date.label(naming)} · ${date.year}")
                    views.setTextViewText(R.id.widget_time, Augustan.time(now.toLocalTime(), false))
                    views.setTextViewText(R.id.widget_subtitle, "${now.format(SNAPSHOT_FMT)} snapshot")
                    views.setOnClickPendingIntent(R.id.widget_root, open)
                    views.setOnClickPendingIntent(R.id.widget_refresh, refresh)
                    views.removeAllViews(R.id.widget_grid)

                    val isQuoteWidget = type == QuoteWidget::class.java
                    views.setViewVisibility(R.id.widget_quote, if (isQuoteWidget) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.widget_author, if (isQuoteWidget) View.VISIBLE else View.GONE)
                    if (isQuoteWidget) {
                        views.setTextViewText(
                            R.id.widget_quote,
                            quote?.let { "“${it.text}”" }
                                ?: if (showQuotes) {
                                    "No quote assigned for this date. Update the collection."
                                } else {
                                    "Quotes are hidden in settings."
                                },
                        )
                        views.setTextViewText(R.id.widget_author, quote?.attribution ?: "")
                    }

                    if (type == CalendarWidget::class.java) {
                        val days = Augustan.daysInMonth(date.year, date.month)
                        val columns = if (date.month == 9) days else 10
                        for (start in 1..days step columns) {
                            val row = RemoteViews(context.packageName, R.layout.widget_row)
                            for (day in start until (start + columns).coerceAtMost(days + 1)) {
                                val cell = RemoteViews(context.packageName, R.layout.widget_day)
                                val d = AugustanDate(date.year, date.month, day)
                                val isToday = day == date.day
                                val marked = showHoly && d.observances.isNotEmpty()
                                cell.setTextViewText(R.id.month_day, if (marked && !isToday) "$day·" else "$day")
                                val colorHex = if (showThemes) {
                                    when (d.theme) {
                                        "Spirit" -> "#A8C875"
                                        "Soul" -> "#7BB4E0"
                                        "Mind" -> "#C2A0E4"
                                        "Body" -> "#E2B17D"
                                        else -> "#FFFFFF"
                                    }
                                } else {
                                    "#FFFFFF"
                                }
                                cell.setTextColor(R.id.month_day, Color.parseColor(colorHex))
                                if (isToday) {
                                    cell.setInt(R.id.month_day, "setBackgroundResource", R.drawable.widget_day_today)
                                }
                                cell.setContentDescription(
                                    R.id.month_day,
                                    "${d.label(naming)}${if (isToday) ", today" else ""}",
                                )
                                row.addView(R.id.month_row, cell)
                            }
                            views.addView(R.id.widget_grid, row)
                        }
                    }

                    manager.updateAppWidget(id, views)
                }
            }

            // RTC does not wake a sleeping device. Inexact alarms may be batched by Android.
            val millis = now.toLocalTime().toNanoOfDay() / 1_000_000L
            val next = System.currentTimeMillis() + (86400L - millis % 86400L)
            alarm.set(AlarmManager.RTC, next, refresh)
        }
    }
}
