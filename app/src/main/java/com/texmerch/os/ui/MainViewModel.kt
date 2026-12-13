package com.texmerch.os.ui

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.texmerch.os.data.*
import com.texmerch.os.domain.DemoData
import com.texmerch.os.domain.Record
import com.texmerch.os.work.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    val prefs = Prefs(app)
    val appRepo = AppRepository(app)

    /** null until the first read, so onboarding does not flash. */
    val settings = prefs.settings.map<Settings, Settings?> { it }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val records = db.records().observe().map { rows -> rows.map { it.toRecord() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val home = db.home().observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    /** null while loading, so shortcuts are not reported missing too early. */
    val apps = MutableStateFlow<List<AppEntry>?>(null)

    /** Navigation: routes such as "drawer", "tracker/sample", "calc/gsm". Empty means home. */
    val stack = mutableStateListOf<String>()
    var homeSignal by mutableStateOf(0)
        private set

    init {
        viewModelScope.launch {
            appRepo.changes().collect { apps.value = withContext(Dispatchers.IO) { appRepo.load() } }
        }
    }

    fun open(route: String) { if (stack.lastOrNull() != route) stack.add(route) }
    fun back() { stack.removeLastOrNull() }
    fun goHome() { stack.clear(); homeSignal++ }

    fun toast(text: String) = Toast.makeText(getApplication(), text, Toast.LENGTH_SHORT).show()

    fun set(key: String, value: String?) = viewModelScope.launch { prefs.set(key, value) }
    fun setDocuments(docs: List<Pair<String, String>>) = viewModelScope.launch { prefs.setDocuments(docs) }

    fun save(record: Record) = viewModelScope.launch { db.records().save(RecordRow.from(record)) }
    fun saveAll(records: List<Record>) = viewModelScope.launch { db.records().insertAll(records.map { RecordRow.from(it) }) }
    fun delete(record: Record) = viewModelScope.launch { db.records().delete(record.id) }
    fun loadDemo() = viewModelScope.launch {
        db.records().deleteDemo()
        db.records().insertAll(DemoData.records(LocalDate.now().toEpochDay()).map { RecordRow.from(it) })
    }
    fun removeDemo() = viewModelScope.launch { db.records().deleteDemo() }

    /** First run: textile shortcuts on page 2 and the phone's basic apps in the dock. */
    fun finishOnboarding(demo: Boolean) = viewModelScope.launch {
        if (demo) db.records().insertAll(DemoData.records(LocalDate.now().toEpochDay()).map { RecordRow.from(it) })
        if (db.home().all().isEmpty()) {
            val starters = listOf("library/fabrics", "calc/gsm", "colors", "calc/consumption", "tracker/production",
                "tracker/quality", "buyermail", "tracker/shipment", "library/testing", "ai")
            val shortcuts = starters.mapIndexed { i, route ->
                HomeItem(page = 1, position = i, kind = "module", ref = route, label = modules.first { it.route == route }.label)
            }
            val installed = withContext(Dispatchers.IO) { appRepo.load() }
            val dock = listOf("dialer", "messag", "chrome", "camera").mapNotNull { key ->
                installed.firstOrNull { it.component.packageName.contains(key, ignoreCase = true) }
            }.distinctBy { it.key }.mapIndexed { i, a -> HomeItem(page = -1, position = i, kind = "app", ref = a.key, label = a.label) }
            db.home().saveAll(shortcuts + dock)
        }
        prefs.set("onboarded", "true")
    }

    fun addHome(page: Int, kind: String, ref: String, label: String) = viewModelScope.launch {
        val position = (db.home().all().filter { it.page == page }.maxOfOrNull { it.position } ?: -1) + 1
        db.home().save(HomeItem(page = page, position = position, kind = kind, ref = ref, label = label))
        toast(if (page < 0) "Added to dock" else "Added to page ${page + 1}")
    }

    fun updateHome(item: HomeItem) = viewModelScope.launch { db.home().save(item) }
    fun removeHome(item: HomeItem) = viewModelScope.launch { db.home().delete(item) }

    fun shift(item: HomeItem, by: Int) = viewModelScope.launch {
        val list = db.home().all().filter { it.page == item.page }.toMutableList()
        val from = list.indexOfFirst { it.id == item.id }
        val to = from + by
        if (from < 0 || to !in list.indices) return@launch
        list.add(to, list.removeAt(from))
        db.home().saveAll(list.mapIndexed { i, it -> it.copy(position = i) })
    }

    fun removeLastPage() = viewModelScope.launch {
        val pages = prefs.current().pages
        if (pages <= 1) return@launch
        if (db.home().all().any { it.page == pages - 1 }) toast("Empty the last page before removing it")
        else prefs.set("pages", (pages - 1).toString())
    }

    fun setReminders(enabled: Boolean, hour: Int) = viewModelScope.launch {
        prefs.set("reminders", enabled.toString())
        prefs.set("reminderHour", hour.toString())
        Reminders.schedule(getApplication(), enabled, hour)
    }

    fun backup(uri: Uri) = viewModelScope.launch {
        runCatching { Backup.export(getApplication(), uri) }
            .onSuccess { toast("Backup saved") }.onFailure { toast("Backup failed: ${it.message}") }
    }

    fun restore(uri: Uri) = viewModelScope.launch {
        runCatching { Backup.restore(getApplication(), uri) }
            .onSuccess {
                val s = prefs.current()
                Reminders.schedule(getApplication(), s.reminders, s.reminderHour)
                toast("Restored $it records")
            }.onFailure { toast("Restore failed: ${it.message}") }
    }

    fun refreshWeather(force: Boolean = false) = viewModelScope.launch {
        val s = prefs.current()
        if (!s.weatherOn) return@launch
        val cached = Weather.decode(s.weatherCache)
        if (!force && cached != null && System.currentTimeMillis() - cached.fetchedAt < 30 * 60_000) return@launch
        runCatching { WeatherApi.fetch(s.city) }
            .onSuccess { prefs.set("weatherCache", it.encode()) }
            .onFailure { if (force) toast("Weather unavailable: ${it.message}") }
    }
}
