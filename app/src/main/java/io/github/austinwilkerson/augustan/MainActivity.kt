package io.github.austinwilkerson.augustan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun themeColor(theme: String) = when(theme) {
    "Spirit" -> Color(0xFF6B8E23); "Soul" -> Color(0xFF4682B4)
    "Mind" -> Color(0xFF9971C1); "Body" -> Color(0xFFCD853F)
    else -> Color(0xFF78958A)
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences("settings", MODE_PRIVATE) }
            var naming by remember { mutableStateOf(prefs.getString("names", "disciple")!!) }
            var appearance by remember { mutableStateOf(prefs.getString("appearance", "system")!!) }
            var showThemes by remember { mutableStateOf(prefs.getBoolean("themes", true)) }
            var showHoly by remember { mutableStateOf(prefs.getBoolean("holy", true)) }
            var showQuotes by remember { mutableStateOf(prefs.getBoolean("quotes", true)) }
            val dark = appearance == "dark" || (appearance == "system" && isSystemInDarkTheme())
            fun save() {
                prefs.edit().putString("names", naming).putString("appearance", appearance)
                    .putBoolean("themes", showThemes).putBoolean("holy", showHoly).putBoolean("quotes", showQuotes).apply()
                WidgetRefresh.update(this@MainActivity)
            }
            MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFFC4DDBA), background = Color(0xFF101916), surface = Color(0xFF18231F))
                else lightColorScheme(primary = Color(0xFF385C3F), background = Color(0xFFF4F6F0), surface = Color(0xFFFFFFFF))) {
                var now by remember { mutableStateOf(ZonedDateTime.now()) }
                LaunchedEffect(Unit) { while (true) { now = ZonedDateTime.now(); delay(500) } }
                val today = Augustan.from(now.toLocalDate())
                var selected by remember { mutableStateOf(today) }
                var followToday by remember { mutableStateOf(true) }
                LaunchedEffect(today) { if (followToday) selected = today }
                var settings by remember { mutableStateOf(false) }
                val quote = remember(selected) { Quotes.forDate(this@MainActivity, selected.toGregorian()) }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("AUGUSTAN", letterSpacing = 3.sp, style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { settings = !settings }) { Text(if(settings) "Calendar" else "Settings") }
                        }
                        Text(today.label(naming), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text("${today.year}  ·  ${now.toLocalDate().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu"))}", style = MaterialTheme.typography.bodyMedium)
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(Augustan.time(now.toLocalTime()), style = MaterialTheme.typography.displayMedium)
                                Text("${now.format(DateTimeFormatter.ofPattern("h:mm:ss a z"))}  ·  ${String.format(Locale.ROOT,"%.1f", (Augustan.dayFraction(now.toLocalTime())*100).coerceAtMost(99.9))}% of today")
                                LinearProgressIndicator(progress = { Augustan.progress(now.toLocalDate(), now.toLocalTime()) }, modifier = Modifier.fillMaxWidth())
                                Text("${(Augustan.progress(now.toLocalDate(), now.toLocalTime())*100).toInt()}% of Augustan ${today.year}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (settings) {
                            Text("Make it yours", style = MaterialTheme.typography.headlineSmall)
                            Text("Month names")
                            listOf("disciple", "numerical", "seasonal").forEach { value ->
                                Row(Modifier.fillMaxWidth().clickable { naming=value; save() }, verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = naming==value, onClick={naming=value; save()}); Text(value.replaceFirstChar { it.uppercase() })
                                }
                            }
                            Text("Appearance")
                            Row { listOf("system", "light", "dark").forEach { value ->
                                FilterChip(selected = appearance==value, onClick={appearance=value;save()}, label={Text(value.replaceFirstChar { it.uppercase() })}, modifier=Modifier.padding(end=8.dp))
                            } }
                            Toggle("Spirit, Soul, Mind and Body markings", showThemes) { showThemes=it;save() }
                            Toggle("Religious observances", showHoly) { showHoly=it;save() }
                            Toggle("Daily quotes", showQuotes) { showQuotes=it;save() }
                            Text("Add widgets from your home screen’s widget picker. Clock widgets show a time snapshot and refresh while the device is awake; Android may delay background updates. Tap Refresh for the current time.", style=MaterialTheme.typography.bodyMedium)
                            Text("Nine 40-day months. Ten-day weeks. Thomas closes the year with Christmas and, before an upcoming Gregorian leap year, Leap Day. Noon is 5:00:00. Observances follow fixed Augustan dates.")
                            Text("Quotes are assigned permanently to local civil dates for Augustan years 2026–2035. No cycling or repeat fallback. Outside this period, update the quote collection.")
                            Text("Open source · MIT · Created by Austin Wilkerson", style=MaterialTheme.typography.labelMedium)
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                                TextButton(onClick = { val p=Augustan.step(selected.year,selected.month,-1); selected=AugustanDate(p.first,p.second,1);followToday=false }) { Text("Previous") }
                                Text("${Augustan.names(naming)[selected.month]} ${selected.year}", modifier=Modifier.weight(1f), textAlign=TextAlign.Center, fontWeight=FontWeight.Bold)
                                TextButton(onClick = { val p=Augustan.step(selected.year,selected.month,1); selected=AugustanDate(p.first,p.second,1);followToday=false }) { Text("Next") }
                            }
                            if (selected.month < 9) {
                                repeat(4) { week ->
                                    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(6.dp)) {
                                        Text("WEEK ${selected.month*4+week+1}", modifier=Modifier.padding(8.dp), style=MaterialTheme.typography.labelSmall)
                                        repeat(2) { half -> Row(Modifier.fillMaxWidth()) {
                                            repeat(5) { col ->
                                                val day=week*10+half*5+col+1
                                                val cell=AugustanDate(selected.year,selected.month,day)
                                                DayCell(cell, selected, today, showThemes, showHoly, Modifier.weight(1f)) {selected=cell;followToday=false}
                                            }
                                        } }
                                    } }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth()) {
                                    repeat(Augustan.daysInMonth(selected.year,9)) { index ->
                                        val cell=AugustanDate(selected.year,9,index+1)
                                        DayCell(cell,selected,today,showThemes,showHoly,Modifier.weight(1f)) {selected=cell;followToday=false}
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                                Text(selected.label(naming), style=MaterialTheme.typography.titleLarge)
                                TextButton(onClick={selected=today;followToday=true}) {Text("Today")}
                            }
                            Text(selected.toGregorian().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu")))
                            if (showHoly && selected.observances.isNotEmpty()) Text(selected.observances.joinToString(" · "),fontWeight=FontWeight.SemiBold)
                            if (showQuotes) {
                                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                                    Text(if(selected.theme.isEmpty()) "DAILY REFLECTION" else selected.theme.uppercase(), color=if(showThemes) themeColor(selected.theme) else MaterialTheme.colorScheme.primary, style=MaterialTheme.typography.labelLarge)
                                    if(quote!=null) {
                                        Text("“${quote.text}”",style=MaterialTheme.typography.titleLarge)
                                        Text(quote.author,fontWeight=FontWeight.SemiBold)
                                        Text(quote.source,style=MaterialTheme.typography.bodySmall)
                                    } else Text("No quote assigned for this date. The collection covers Augustan years 2026–2035.")
                                } }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable fun Toggle(label:String, value:Boolean, changed:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
        Text(label,Modifier.weight(1f));Switch(value,changed)
    }
}
@Composable fun DayCell(date:AugustanDate, selected:AugustanDate, today:AugustanDate, themes:Boolean, holy:Boolean, modifier:Modifier, click:()->Unit) {
    Column(modifier.padding(2.dp).background(if(date==selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, MaterialTheme.shapes.small).clickable(onClick=click).padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Text(if(date.month==9) "${date.day}" else Augustan.weekdays[(date.day-1)%10].take(3),style=MaterialTheme.typography.labelSmall)
        Text("${date.day}${if(date==today) "•" else ""}",fontWeight=if(date==today) FontWeight.Bold else FontWeight.Normal, fontSize=18.sp)
        Row(Modifier.height(6.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            if(themes && date.theme.isNotEmpty()) Box(Modifier.size(16.dp,3.dp).background(themeColor(date.theme)))
            if(holy && date.observances.isNotEmpty()) Text("•",fontSize=8.sp)
        }
    }
}
