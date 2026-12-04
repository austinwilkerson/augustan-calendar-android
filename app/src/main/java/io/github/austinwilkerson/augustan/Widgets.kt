package io.github.austinwilkerson.augustan

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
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

private data class WidgetPalette(
    val dark: Boolean,
    val useXmlDynamicResources: Boolean,
    val bgRes: Int,
    val todayBgRes: Int,
    val titleColor: Int,
    val textColor: Int,
    val mutedColor: Int,
    val accentColor: Int,
    val todayTextColor: Int,
)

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

        private fun resolvePalette(context: Context, appearance: String, dynamicColor: Boolean): WidgetPalette {
            val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val dark = when (appearance) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }
            val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val useDynamic = supportsDynamic && dynamicColor
            val useXmlDynamic = appearance == "system" && useDynamic

            val bgRes = when {
                useXmlDynamic -> R.drawable.widget_background
                useDynamic && dark -> R.drawable.widget_background_dynamic_dark
                useDynamic && !dark -> R.drawable.widget_background_dynamic_light
                dark -> R.drawable.widget_background_classic_dark
                else -> R.drawable.widget_background_classic_light
            }
            val todayBgRes = when {
                useXmlDynamic -> R.drawable.widget_day_today
                useDynamic && dark -> R.drawable.widget_day_today_dynamic_dark
                useDynamic && !dark -> R.drawable.widget_day_today_dynamic_light
                dark -> R.drawable.widget_day_today_classic_dark
                else -> R.drawable.widget_day_today_classic_light
            }

            return if (useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) {
                    WidgetPalette(
                        dark = true,
                        useXmlDynamicResources = useXmlDynamic,
                        bgRes = bgRes,
                        todayBgRes = todayBgRes,
                        titleColor = context.getColor(android.R.color.system_accent1_200),
                        textColor = context.getColor(android.R.color.system_neutral1_50),
                        mutedColor = context.getColor(android.R.color.system_neutral2_200),
                        accentColor = context.getColor(android.R.color.system_accent1_200),
                        todayTextColor = context.getColor(android.R.color.system_accent1_100),
                    )
                } else {
                    WidgetPalette(
                        dark = false,
                        useXmlDynamicResources = useXmlDynamic,
                        bgRes = bgRes,
                        todayBgRes = todayBgRes,
                        titleColor = context.getColor(android.R.color.system_accent1_600),
                        textColor = context.getColor(android.R.color.system_neutral1_900),
                        mutedColor = context.getColor(android.R.color.system_neutral2_700),
                        accentColor = context.getColor(android.R.color.system_accent1_600),
                        todayTextColor = context.getColor(android.R.color.system_accent1_900),
                    )
                }
            } else if (dark) {
                WidgetPalette(
                    dark = true,
                    useXmlDynamicResources = false,
                    bgRes = bgRes,
                    todayBgRes = todayBgRes,
                    titleColor = Color.parseColor("#C4DDBA"),
                    textColor = Color.parseColor("#E6EFEA"),
                    mutedColor = Color.parseColor("#B5C9BE"),
                    accentColor = Color.parseColor("#C4DDBA"),
                    todayTextColor = Color.parseColor("#DDEDDC"),
                )
            } else {
                WidgetPalette(
                    dark = false,
                    useXmlDynamicResources = false,
                    bgRes = bgRes,
                    todayBgRes = todayBgRes,
                    titleColor = Color.parseColor("#2F5238"),
                    textColor = Color.parseColor("#18221D"),
                    mutedColor = Color.parseColor("#45574C"),
                    accentColor = Color.parseColor("#2F5238"),
                    todayTextColor = Color.parseColor("#122618"),
                )
            }
        }

        private fun dayThemeColor(theme: String, dark: Boolean): Int? = when (theme) {
            "Spirit" -> Color.parseColor(if (dark) "#A8C875" else "#4A6B11")
            "Soul" -> Color.parseColor(if (dark) "#7BB4E0" else "#256395")
            "Mind" -> Color.parseColor(if (dark) "#C2A0E4" else "#663399")
            "Body" -> Color.parseColor(if (dark) "#E2B17D" else "#9A5B1A")
            else -> null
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
            val appearance = prefs.getString("appearance", "system") ?: "system"
            val dynamicColor = prefs.getBoolean("dynamic_color", true)
            val showQuotes = prefs.getBoolean("quotes", true)
            val showThemes = prefs.getBoolean("themes", true)
            val showHoly = prefs.getBoolean("holy", true)
            val palette = resolvePalette(context, appearance, dynamicColor)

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
                    views.setInt(R.id.widget_root, "setBackgroundResource", palette.bgRes)
                    // When system + Material You is active on Android 12+, keep XML @color/widget_*
                    // references untouched so the launcher dynamically re-themes on wallpaper/mode switches.
                    if (!palette.useXmlDynamicResources) {
                        views.setTextColor(R.id.widget_title, palette.titleColor)
                        views.setTextColor(R.id.widget_time, palette.textColor)
                        views.setTextColor(R.id.widget_subtitle, palette.mutedColor)
                        views.setTextColor(R.id.widget_quote, palette.textColor)
                        views.setTextColor(R.id.widget_author, palette.mutedColor)
                        views.setTextColor(R.id.widget_refresh, palette.accentColor)
                    }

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

                                if (isToday) {
                                    cell.setInt(R.id.month_day, "setBackgroundResource", palette.todayBgRes)
                                    cell.setTextColor(R.id.month_day, palette.todayTextColor)
                                } else {
                                    val themeHex = if (showThemes) dayThemeColor(d.theme, palette.dark) else null
                                    if (themeHex != null) {
                                        cell.setTextColor(R.id.month_day, themeHex)
                                    } else if (!palette.useXmlDynamicResources) {
                                        cell.setTextColor(R.id.month_day, palette.textColor)
                                    }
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
