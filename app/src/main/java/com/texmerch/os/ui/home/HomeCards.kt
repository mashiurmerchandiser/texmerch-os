package com.texmerch.os.ui.home

import android.content.Intent
import android.provider.AlarmClock
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.texmerch.os.MainActivity
import com.texmerch.os.data.Settings
import com.texmerch.os.data.Weather
import com.texmerch.os.domain.Quotes
import com.texmerch.os.domain.Summaries
import com.texmerch.os.ui.MainViewModel
import com.texmerch.os.ui.Panel
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

val cardNames = linkedMapOf(
    "clock" to "Clock and date", "search" to "Search bar", "weather" to "Weather", "summary" to "Daily work summary",
    "deadlines" to "Upcoming deadlines", "quote" to "Daily quote", "calc" to "Quick textile calculator"
)

@Composable
fun HomeCards(model: MainViewModel, settings: Settings, activity: MainActivity) {
    val records by model.records.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000L * (60 - value.second))
        }
    }
    val today = now.toLocalDate().toEpochDay()

    settings.cards.forEach { card ->
        when (card) {
            "clock" -> Column(Modifier.fillMaxWidth().clickable { activity.safeStart(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }) {
                val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
                Text(now.format(DateTimeFormatter.ofPattern(pattern)), fontSize = 72.sp, fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground)
                Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
            "search" -> Surface({ model.open("drawer/search") }, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f)) {
                Text("Search apps, tools and records", Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            "weather" -> {
                val weather = if (settings.weatherOn) Weather.decode(settings.weatherCache) else null
                Panel(onClick = { if (settings.weatherOn) model.refreshWeather(true) else model.open("settings") }) {
                    if (weather != null) {
                        val age = (System.currentTimeMillis() - weather.fetchedAt) / 60_000
                        Text("${weather.city}  ${weather.temp.toInt()}°C  ${weather.condition}", style = MaterialTheme.typography.titleMedium)
                        Text("Humidity ${weather.humidity}% · High ${weather.max.toInt()}° Low ${weather.min.toInt()}°")
                        Text("Open-Meteo.com · updated $age min ago · tap to refresh", style = MaterialTheme.typography.labelSmall)
                    } else Text(if (settings.weatherOn) "Tap to load weather for ${settings.city}" else "Weather is off. Tap to turn it on in Settings.")
                }
            }
            "summary" -> Panel(onClick = { model.open("workspace") }) {
                Text("Today's work", style = MaterialTheme.typography.titleMedium)
                val samples = Summaries.open(records, "sample").size
                val styles = Summaries.open(records, "style").size
                val tasks = Summaries.open(records, "task").size
                val overdue = Summaries.deadlines(records, today, 0).count { it.due!! < today }
                Text("$styles active styles · $samples open samples · $tasks tasks · $overdue overdue")
                if (records.any { it.demo }) Text("Includes DEMO data", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            "deadlines" -> Panel {
                Text("Upcoming deadlines", style = MaterialTheme.typography.titleMedium)
                val due = Summaries.deadlines(records, today, 14)
                if (due.isEmpty()) Text("Nothing due in the next 14 days.")
                due.take(5).forEach { r ->
                    Row(Modifier.fillMaxWidth().clickable { model.open("tracker/${r.type}") }.padding(vertical = 6.dp), Arrangement.SpaceBetween) {
                        Text((if (r.demo) "DEMO · " else "") + r.title + " · " + r.type, Modifier.weight(1f))
                        Text(Summaries.relative(r.due, today), color = if (r.due!! < today) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                }
            }
            "quote" -> Panel { Text("“${Quotes.forDay(today)}”", style = MaterialTheme.typography.bodyMedium) }
            "calc" -> Panel(onClick = { model.open("calculators") }) {
                Text("Quick textile calculator", style = MaterialTheme.typography.titleMedium)
                Text("GSM · Yarn count · Consumption · FOB")
            }
        }
    }
}
