package io.github.austinwilkerson.augustan

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun themeColor(theme: String, dark: Boolean): Color = if (dark) {
    when (theme) {
        "Spirit" -> Color(0xFFA8C875)
        "Soul" -> Color(0xFF7BB4E0)
        "Mind" -> Color(0xFFC2A0E4)
        "Body" -> Color(0xFFE2B17D)
        else -> Color(0xFFC4DDBA)
    }
} else {
    when (theme) {
        "Spirit" -> Color(0xFF4A6B11)
        "Soul" -> Color(0xFF256395)
        "Mind" -> Color(0xFF663399)
        "Body" -> Color(0xFF9A5B1A)
        else -> Color(0xFF2F5238)
    }
}

private val AugustanDarkColors = darkColorScheme(
    primary = Color(0xFFC4DDBA),
    onPrimary = Color(0xFF14241F),
    primaryContainer = Color(0xFF263B31),
    onPrimaryContainer = Color(0xFFDDEDDC),
    secondary = Color(0xFF9FB8A8),
    onSecondary = Color(0xFF14241F),
    secondaryContainer = Color(0xFF22322B),
    onSecondaryContainer = Color(0xFFD5E6DA),
    background = Color(0xFF101916),
    onBackground = Color(0xFFE6EFEA),
    surface = Color(0xFF18231F),
    onSurface = Color(0xFFE6EFEA),
    surfaceVariant = Color(0xFF21302A),
    onSurfaceVariant = Color(0xFFB5C9BE),
    outline = Color(0xFF546B60),
)

private val AugustanLightColors = lightColorScheme(
    primary = Color(0xFF2F5238),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E9D9),
    onPrimaryContainer = Color(0xFF14281A),
    secondary = Color(0xFF496354),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFEBE3),
    onSecondaryContainer = Color(0xFF1B2E24),
    background = Color(0xFFF4F6F0),
    onBackground = Color(0xFF18221D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18221D),
    surfaceVariant = Color(0xFFE6ECE4),
    onSurfaceVariant = Color(0xFF46594E),
    outline = Color(0xFF778A7F),
)

private val GREGORIAN_LONG = DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu")
private val STANDARD_CLOCK = DateTimeFormatter.ofPattern("h:mm:ss a z")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences("settings", MODE_PRIVATE) }
            var naming by remember { mutableStateOf(prefs.getString("names", "disciple") ?: "disciple") }
            var appearance by remember { mutableStateOf(prefs.getString("appearance", "system") ?: "system") }
            var showThemes by remember { mutableStateOf(prefs.getBoolean("themes", true)) }
            var showHoly by remember { mutableStateOf(prefs.getBoolean("holy", true)) }
            var showQuotes by remember { mutableStateOf(prefs.getBoolean("quotes", true)) }
            val dark = appearance == "dark" || (appearance == "system" && isSystemInDarkTheme())

            DisposableEffect(dark) {
                val barStyle = if (dark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                onDispose {}
            }

            fun save() {
                prefs.edit()
                    .putString("names", naming)
                    .putString("appearance", appearance)
                    .putBoolean("themes", showThemes)
                    .putBoolean("holy", showHoly)
                    .putBoolean("quotes", showQuotes)
                    .apply()
                WidgetRefresh.updateAsync(applicationContext)
            }

            MaterialTheme(colorScheme = if (dark) AugustanDarkColors else AugustanLightColors) {
                var todayCivil by remember { mutableStateOf(LocalDate.now()) }
                val today = remember(todayCivil) { Augustan.from(todayCivil) }
                var selectedEpochDay by rememberSaveable { mutableStateOf(todayCivil.toEpochDay()) }
                var followToday by rememberSaveable { mutableStateOf(true) }
                var settings by rememberSaveable { mutableStateOf(false) }

                BackHandler(enabled = settings) { settings = false }

                LaunchedEffect(todayCivil, followToday) {
                    if (followToday) selectedEpochDay = todayCivil.toEpochDay()
                }

                val selected = remember(selectedEpochDay) {
                    Augustan.from(LocalDate.ofEpochDay(selectedEpochDay))
                }
                val selectedCivil = remember(selectedEpochDay) {
                    LocalDate.ofEpochDay(selectedEpochDay)
                }

                val quote by produceState<Quote?>(initialValue = null, selectedCivil, showQuotes) {
                    value = if (showQuotes) {
                        withContext(Dispatchers.IO) {
                            Quotes.forDate(applicationContext, selectedCivil)
                        }
                    } else {
                        null
                    }
                }

                fun select(date: AugustanDate, follow: Boolean) {
                    selectedEpochDay = date.toGregorian().toEpochDay()
                    followToday = follow
                }

                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "AUGUSTAN",
                                letterSpacing = 3.sp,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { settings = !settings }) {
                                Text(if (settings) "Calendar" else "Settings")
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                today.label(naming),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${today.year}  ·  ${todayCivil.format(GREGORIAN_LONG)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        DecimalClockCard(
                            today = today,
                            onDateChange = { civil ->
                                if (civil != todayCivil) todayCivil = civil
                            },
                        )

                        if (settings) {
                            Text("Make it yours", style = MaterialTheme.typography.headlineSmall)
                            Text("Month names", style = MaterialTheme.typography.titleSmall)
                            Column(Modifier.selectableGroup()) {
                                listOf("disciple", "numerical", "seasonal").forEach { value ->
                                    val isSelected = naming == value
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .selectable(
                                                selected = isSelected,
                                                role = Role.RadioButton,
                                                onClick = {
                                                    naming = value
                                                    save()
                                                },
                                            )
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(selected = isSelected, onClick = null)
                                        Spacer(Modifier.width(12.dp))
                                        Text(value.replaceFirstChar { it.uppercase() })
                                    }
                                }
                            }
                            Text("Appearance", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("system", "light", "dark").forEach { value ->
                                    FilterChip(
                                        selected = appearance == value,
                                        onClick = {
                                            appearance = value
                                            save()
                                        },
                                        label = { Text(value.replaceFirstChar { it.uppercase() }) },
                                    )
                                }
                            }
                            Toggle("Spirit, Soul, Mind and Body markings", showThemes) {
                                showThemes = it
                                save()
                            }
                            Toggle("Religious observances", showHoly) {
                                showHoly = it
                                save()
                            }
                            Toggle("Daily quotes", showQuotes) {
                                showQuotes = it
                                save()
                            }
                            Text(
                                "Add widgets from your home screen’s widget picker. Clock widgets show a time snapshot and refresh while the device is awake; Android may delay background updates. Tap Refresh for the current time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Nine 40-day months. Ten-day weeks. Thomas closes the year with Christmas and, before an upcoming Gregorian leap year, Leap Day. Noon is 5:00:00. Observances follow fixed Augustan dates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Quotes are assigned permanently to local civil dates for Augustan years 2026–2035. No cycling or repeat fallback. Outside this period, update the quote collection.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Open source · MIT · Created by Austin Wilkerson",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = {
                                    val (nextYear, nextMonth) = Augustan.step(selected.year, selected.month, -1)
                                    val clampedDay = selected.day.coerceAtMost(Augustan.daysInMonth(nextYear, nextMonth))
                                    select(AugustanDate(nextYear, nextMonth, clampedDay), follow = false)
                                }) { Text("Previous") }
                                Text(
                                    "${Augustan.names(naming)[selected.month]} ${selected.year}",
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                TextButton(onClick = {
                                    val (nextYear, nextMonth) = Augustan.step(selected.year, selected.month, 1)
                                    val clampedDay = selected.day.coerceAtMost(Augustan.daysInMonth(nextYear, nextMonth))
                                    select(AugustanDate(nextYear, nextMonth, clampedDay), follow = false)
                                }) { Text("Next") }
                            }

                            if (selected.month < 9) {
                                repeat(4) { week ->
                                    Card(
                                        Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    ) {
                                        Column(Modifier.padding(6.dp)) {
                                            Text(
                                                "WEEK ${selected.month * 4 + week + 1}",
                                                modifier = Modifier.padding(8.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            repeat(2) { half ->
                                                Row(Modifier.fillMaxWidth()) {
                                                    repeat(5) { col ->
                                                        val day = week * 10 + half * 5 + col + 1
                                                        val cell = AugustanDate(selected.year, selected.month, day)
                                                        DayCell(
                                                            date = cell,
                                                            naming = naming,
                                                            selected = selected,
                                                            today = today,
                                                            dark = dark,
                                                            themes = showThemes,
                                                            holy = showHoly,
                                                            modifier = Modifier.weight(1f),
                                                        ) { select(cell, follow = cell == today) }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Card(
                                    Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                ) {
                                    Column(Modifier.padding(6.dp)) {
                                        Text(
                                            "FESTIVAL DAYS",
                                            modifier = Modifier.padding(8.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(Modifier.fillMaxWidth()) {
                                            repeat(Augustan.daysInMonth(selected.year, 9)) { index ->
                                                val cell = AugustanDate(selected.year, 9, index + 1)
                                                DayCell(
                                                    date = cell,
                                                    naming = naming,
                                                    selected = selected,
                                                    today = today,
                                                    dark = dark,
                                                    themes = showThemes,
                                                    holy = showHoly,
                                                    modifier = Modifier.weight(1f),
                                                ) { select(cell, follow = cell == today) }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${selected.label(naming)}, ${selected.year}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        selectedCivil.format(GREGORIAN_LONG),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (selected != today || !followToday) {
                                    FilledTonalButton(onClick = { select(today, follow = true) }) {
                                        Text("Today")
                                    }
                                }
                            }

                            if (showHoly && selected.observances.isNotEmpty()) {
                                Text(
                                    selected.observances.joinToString(" · "),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            if (showQuotes) {
                                Card(
                                    Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                ) {
                                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            if (selected.theme.isEmpty()) "DAILY REFLECTION" else selected.theme.uppercase(Locale.ROOT),
                                            color = if (showThemes && selected.theme.isNotEmpty()) {
                                                themeColor(selected.theme, dark)
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            letterSpacing = 1.5.sp,
                                        )
                                        val activeQuote = quote
                                        if (activeQuote != null) {
                                            Text("“${activeQuote.text}”", style = MaterialTheme.typography.titleLarge)
                                            Text(
                                                activeQuote.attribution,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        } else {
                                            Text(
                                                "No quote assigned for this date. The collection covers Augustan years 2026–2035.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DecimalClockCard(today: AugustanDate, onDateChange: (LocalDate) -> Unit) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val current = ZonedDateTime.now()
                now = current
                onDateChange(current.toLocalDate())
                val msOfDay = current.toLocalTime().toNanoOfDay() / 1_000_000L
                val waitMs = 864L - (msOfDay % 864L) + 2L
                delay(waitMs)
            }
        }
    }

    val progress = Augustan.progress(now.toLocalDate(), now.toLocalTime())
    val dayPct = (Augustan.dayFraction(now.toLocalTime()) * 100.0).coerceAtMost(99.9)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                Augustan.time(now.toLocalTime()),
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${now.format(STANDARD_CLOCK)}  ·  ${String.format(Locale.ROOT, "%.1f", dayPct)}% of today",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "${(progress * 100).toInt()}% of Augustan ${today.year}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun Toggle(label: String, value: Boolean, changed: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = value, role = Role.Switch, onValueChange = changed)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = value, onCheckedChange = null)
    }
}

@Composable
fun DayCell(
    date: AugustanDate,
    naming: String,
    selected: AugustanDate,
    today: AugustanDate,
    dark: Boolean,
    themes: Boolean,
    holy: Boolean,
    modifier: Modifier,
    click: () -> Unit,
) {
    val isSelected = date == selected
    val isToday = date == today
    val description = buildString {
        append(date.label(naming))
        append(", ")
        append(date.weekdayLabel)
        if (isToday) append(", today")
        if (themes && date.theme.isNotEmpty()) append(", ${date.theme}")
        if (holy && date.observances.isNotEmpty()) append(", ${date.observances.joinToString(", ")}")
    }
    val cellShape = MaterialTheme.shapes.small
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val borderMod = if (isToday && !isSelected) {
        Modifier.border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), cellShape)
    } else {
        Modifier
    }

    Column(
        modifier
            .padding(2.dp)
            .clip(cellShape)
            .background(containerColor, cellShape)
            .then(borderMod)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                this.selected = isSelected
            }
            .clickable(onClick = click)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            date.shortHeaderLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "${date.day}",
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 18.sp,
            color = contentColor,
        )
        Row(
            Modifier.height(6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (themes && date.theme.isNotEmpty()) {
                Box(Modifier.size(16.dp, 3.dp).background(themeColor(date.theme, dark)))
            }
            if (holy && date.observances.isNotEmpty()) {
                Box(
                    Modifier
                        .size(4.dp)
                        .background(contentColor, CircleShape),
                )
            }
        }
    }
}
