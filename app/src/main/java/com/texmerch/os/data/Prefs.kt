package com.texmerch.os.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore("settings")

/** All settings live in one string map so that backup and restore cover every key. */
data class Settings(val values: Map<String, String> = emptyMap()) {
    private fun s(k: String, d: String) = values[k] ?: d
    val onboarded get() = s("onboarded", "false") == "true"
    val theme get() = s("theme", "system")
    val wallpaper get() = s("wallpaper", "twill")
    val accent get() = s("accent", "gold")
    val font get() = s("font", "sans")
    val iconSize get() = s("iconSize", "54").toIntOrNull() ?: 54
    val columns get() = s("columns", "4").toIntOrNull() ?: 4
    val pages get() = s("pages", "2").toIntOrNull() ?: 2
    val themedIcons get() = s("themedIcons", "true") == "true"
    val swipeUp get() = s("swipeUp", "drawer")
    val swipeDown get() = s("swipeDown", "drawer/search")
    val doubleTap get() = s("doubleTap", "calc/gsm")
    val cards get() = s("cards", "clock,search,weather,summary,deadlines,quote").split(',').filter { it.isNotBlank() }
    val city get() = s("city", "Dhaka")
    val weatherOn get() = s("weatherOn", "false") == "true"
    val weatherCache get() = s("weatherCache", "")
    val aiUrl get() = s("aiUrl", "")
    val aiToken get() = s("aiToken", "")
    val reminders get() = s("reminders", "false") == "true"
    val reminderHour get() = s("reminderHour", "9").toIntOrNull() ?: 9
    val name get() = s("name", "")
    val role get() = s("role", "")
    val company get() = s("company", "")

    /** Per-app icon choice: a themed glyph name, or "original". */
    fun iconOverride(appKey: String) = values["icon:$appKey"]
    fun labelOverride(appKey: String) = values["label:$appKey"]
    fun hidden(appKey: String) = values["hidden:$appKey"] == "true"
    val documents: List<Pair<String, String>>
        get() = JSONArray(s("documents", "[]")).let { a ->
            (0 until a.length()).map { a.getJSONObject(it).let { o -> o.getString("name") to o.getString("uri") } }
        }
}

class Prefs(private val context: Context) {
    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(p.asMap().entries.associate { it.key.name to it.value.toString() })
    }

    suspend fun current() = settings.first()

    suspend fun set(key: String, value: String?) {
        context.dataStore.edit {
            val k = stringPreferencesKey(key)
            if (value.isNullOrEmpty()) it.remove(k) else it[k] = value
        }
    }

    suspend fun setDocuments(docs: List<Pair<String, String>>) =
        set("documents", JSONArray(docs.map { JSONObject().put("name", it.first).put("uri", it.second) }).toString())

    suspend fun replaceAll(values: Map<String, String>) {
        context.dataStore.edit { p ->
            p.clear()
            values.forEach { (k, v) -> p[stringPreferencesKey(k)] = v }
        }
    }
}
