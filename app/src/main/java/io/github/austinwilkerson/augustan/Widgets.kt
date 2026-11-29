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

open class AugustanWidget : AppWidgetProvider() {
    override fun onUpdate(context:Context, manager:AppWidgetManager, ids:IntArray) { WidgetRefresh.update(context) }
    override fun onAppWidgetOptionsChanged(context:Context, manager:AppWidgetManager, id:Int, options:Bundle) { WidgetRefresh.update(context) }
    override fun onDisabled(context:Context) { WidgetRefresh.update(context) }
}
class CompactWidget : AugustanWidget()
class QuoteWidget : AugustanWidget()
class CalendarWidget : AugustanWidget()
class WidgetRefresh : BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) { update(context) }
    companion object {
        fun update(context:Context) {
            val manager=AppWidgetManager.getInstance(context)
            val now=ZonedDateTime.now()
            val date=Augustan.from(now.toLocalDate())
            val prefs=context.getSharedPreferences("settings",Context.MODE_PRIVATE)
            val naming=prefs.getString("names","disciple")!!
            val quote=if(prefs.getBoolean("quotes",true)) Quotes.forDate(context,now.toLocalDate()) else null
            val open=PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val refresh=PendingIntent.getBroadcast(context,0,Intent(context,WidgetRefresh::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            var count=0
            listOf(CompactWidget::class.java,QuoteWidget::class.java,CalendarWidget::class.java).forEach { type ->
                manager.getAppWidgetIds(ComponentName(context,type)).forEach { id ->
                    count++
                    val views=RemoteViews(context.packageName,R.layout.widget)
                    views.setTextViewText(R.id.widget_title,"${date.label(naming)} · ${date.year}")
                    views.setTextViewText(R.id.widget_time,Augustan.time(now.toLocalTime(),false))
                    views.setTextViewText(R.id.widget_subtitle,"${now.format(DateTimeFormatter.ofPattern("MMM d · h:mm a"))} snapshot")
                    views.setOnClickPendingIntent(R.id.widget_root,open)
                    views.setOnClickPendingIntent(R.id.widget_refresh,refresh)
                    views.removeAllViews(R.id.widget_grid)
                    views.setViewVisibility(R.id.widget_quote,if(type==QuoteWidget::class.java) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.widget_author,if(type==QuoteWidget::class.java) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.widget_quote,quote?.let { "“${it.text}”" } ?: if(prefs.getBoolean("quotes",true)) "No quote assigned for this date. Update the collection." else "Quotes are hidden in settings.")
                    views.setTextViewText(R.id.widget_author,quote?.let { "${it.author} · ${it.source}" } ?: "")
                    if(type==CalendarWidget::class.java) {
                        val days=Augustan.daysInMonth(date.year,date.month)
                        val columns=if(date.month==9) days else 10
                        for(start in 1..days step columns) {
                            val row=RemoteViews(context.packageName,R.layout.widget_row)
                            for(day in start until (start+columns).coerceAtMost(days+1)) {
                                val cell=RemoteViews(context.packageName,R.layout.widget_day)
                                val d=AugustanDate(date.year,date.month,day)
                                val marked=prefs.getBoolean("holy",true) && d.observances.isNotEmpty()
                                cell.setTextViewText(R.id.month_day,"${if(day==date.day) "[" else ""}$day${if(day==date.day) "]" else if(marked) "·" else ""}")
                                val color=if(prefs.getBoolean("themes",true)) when(d.theme) {"Spirit"->"#A8C875";"Soul"->"#7BB4E0";"Mind"->"#C2A0E4";"Body"->"#E2B17D";else->"#FFFFFF"} else "#FFFFFF"
                                cell.setTextColor(R.id.month_day,Color.parseColor(color))
                                cell.setContentDescription(R.id.month_day,"${d.label(naming)}${if(day==date.day) ", today" else ""}")
                                row.addView(R.id.month_row,cell)
                            }
                            views.addView(R.id.widget_grid,row)
                        }
                    }
                    manager.updateAppWidget(id,views)
                }
            }
            val alarm=context.getSystemService(AlarmManager::class.java)
            alarm.cancel(refresh)
            // RTC does not wake a sleeping device. Inexact alarms may be batched by Android.
            if(count>0) {
                val millis=now.toLocalTime().toNanoOfDay()/1000000L
                val next=System.currentTimeMillis()+(86400L-millis%86400L)
                alarm.set(AlarmManager.RTC,next,refresh)
            }
        }
    }
}
