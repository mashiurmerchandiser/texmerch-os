package com.texmerch.os.ui.modules

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.texmerch.os.MainActivity
import com.texmerch.os.data.Settings
import com.texmerch.os.ui.*
import com.texmerch.os.ui.theme.accents

@Composable
fun SettingsScreen(model: MainViewModel, settings: Settings, activity: MainActivity) {
    var editing by remember { mutableStateOf<Pair<String, String>?>(null) }
    var explainNotifications by remember { mutableStateOf(false) }
    var restoreFrom by remember { mutableStateOf<Uri?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) model.setReminders(true, settings.reminderHour) else model.toast("Reminders stay off without notification permission")
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(model::backup) }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { restoreFrom = it }

    Screen("Settings", model::back) { m ->
        Column(m.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
            Panel {
                Text("Launcher", style = MaterialTheme.typography.titleMedium)
                Text(if (activity.isDefaultHome()) "TEXMERCH OS is your default home app." else "TEXMERCH OS is not the default home app.")
                Button(activity::requestDefaultHome) { Text("Change default home app") }
            }
            Panel {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Choice("Theme", listOf("system" to "System", "light" to "Light", "dark" to "Dark"), settings.theme) { model.set("theme", it) }
                Choice("Accent (dark mode)", accents.keys.map { it to it.replaceFirstChar(Char::uppercase) }, settings.accent) { model.set("accent", it) }
                Choice("Font", listOf("sans" to "Sans", "serif" to "Serif", "condensed" to "Condensed", "mono" to "Mono"), settings.font) { model.set("font", it) }
                Choice("Icon size", listOf("44" to "Small", "54" to "Medium", "64" to "Large"), settings.iconSize.toString()) { model.set("iconSize", it) }
                Choice("Grid columns", listOf("3" to "3", "4" to "4", "5" to "5"), settings.columns.toString()) { model.set("columns", it) }
                Choice("Textile icons for known apps", listOf("true" to "On", "false" to "Off"), settings.themedIcons.toString()) { model.set("themedIcons", it) }
                Choice("Wallpaper", wallpapers.filter { it.first != "photo" || photoFile(activity).exists() }, settings.wallpaper) { model.set("wallpaper", it) }
                Text("Pick a new photo from Customise → Wallpaper on the home screen.", style = MaterialTheme.typography.bodySmall)
            }
            Panel {
                Text("Gestures", style = MaterialTheme.typography.titleMedium)
                val targets = listOf("none" to "None", "drawer" to "All apps", "drawer/search" to "Search", "workspace" to "Workspace",
                    "calc/gsm" to "GSM", "tracker/task" to "Tasks")
                Choice("Swipe up", targets, settings.swipeUp) { model.set("swipeUp", it) }
                Choice("Swipe down", targets, settings.swipeDown) { model.set("swipeDown", it) }
                Choice("Double tap on empty space", targets, settings.doubleTap) { model.set("doubleTap", it) }
            }
            Panel {
                Text("Weather", style = MaterialTheme.typography.titleMedium)
                Text("Sends the city name to Open-Meteo.com. No location permission.", style = MaterialTheme.typography.bodySmall)
                Choice("Weather", listOf("true" to "On", "false" to "Off"), settings.weatherOn.toString()) {
                    model.set("weatherOn", it).invokeOnCompletion { model.refreshWeather(true) }
                }
                OutlinedButton({ editing = "city" to "City" }) { Text("City: ${settings.city}") }
            }
            Panel {
                Text("Deadline reminders", style = MaterialTheme.typography.titleMedium)
                Choice("Daily digest", listOf("true" to "On", "false" to "Off"), settings.reminders.toString()) {
                    if (it == "false") model.setReminders(false, settings.reminderHour)
                    else if (Build.VERSION.SDK_INT >= 33) explainNotifications = true
                    else model.setReminders(true, settings.reminderHour)
                }
                Choice("Around", listOf("8" to "8:00", "9" to "9:00", "10" to "10:00", "17" to "17:00"), settings.reminderHour.toString()) {
                    model.setReminders(settings.reminders, it.toInt())
                }
            }
            Panel {
                Text("AI assistant server", style = MaterialTheme.typography.titleMedium)
                OutlinedButton({ editing = "aiUrl" to "https address ending in /ask" }) { Text(settings.aiUrl.ifBlank { "Set server address" }) }
                OutlinedButton({ editing = "aiToken" to "Your server's access token" }) { Text(if (settings.aiToken.isBlank()) "Set access token" else "Access token saved") }
            }
            Panel {
                Text("Data", style = MaterialTheme.typography.titleMedium)
                Text("Backups are readable JSON files. Keep them private.", style = MaterialTheme.typography.bodySmall)
                Button({ export.launch("texmerch-backup.json") }) { Text("Back up") }
                OutlinedButton({ import.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) { Text("Restore") }
                TextButton({ model.loadDemo() }) { Text("Load DEMO data") }
                TextButton({ model.removeDemo() }) { Text("Remove DEMO data") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    editing?.let { (key, label) ->
        TextDialog(label, settings.values[key] ?: if (key == "city") settings.city else "", { editing = null }) { value ->
            if (key == "aiUrl" && value.isNotEmpty() && !value.startsWith("https://")) model.toast("The address must start with https://")
            else model.set(key, value).invokeOnCompletion { if (key == "city") model.refreshWeather(true) }
        }
    }
    if (explainNotifications) AlertDialog(
        onDismissRequest = { explainNotifications = false },
        title = { Text("Allow notifications?") },
        text = { Text("TEXMERCH OS uses them only for one daily summary of deadlines due within two days, including overdue ones.") },
        confirmButton = { TextButton({ explainNotifications = false; permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Continue") } },
        dismissButton = { TextButton({ explainNotifications = false }) { Text("Not now") } }
    )
    restoreFrom?.let { uri ->
        AlertDialog(
            onDismissRequest = { restoreFrom = null },
            title = { Text("Replace current data?") },
            text = { Text("Records, shortcuts and settings will be replaced by the backup. Placed widgets stay.") },
            confirmButton = { TextButton({ model.restore(uri); restoreFrom = null }) { Text("Restore") } },
            dismissButton = { TextButton({ restoreFrom = null }) { Text("Cancel") } }
        )
    }
}
