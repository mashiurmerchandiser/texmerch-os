package com.texmerch.os.ui.modules

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.texmerch.os.domain.*
import com.texmerch.os.ui.*
import java.time.LocalDate

@Composable
fun TrackerScreen(key: String, model: MainViewModel) {
    val tracker = remember(key) { Trackers.all.firstOrNull { it.key == key } ?: Trackers.byKey("task") }
    val records by model.records.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var openOnly by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Record?>(null) }
    var confirmDelete by remember { mutableStateOf<Record?>(null) }
    val today = LocalDate.now().toEpochDay()

    val shown = records.filter { r ->
        r.type == tracker.key && (!openOnly || Summaries.isOpen(r)) &&
            (r.title.contains(query, true) || r.fields.values.any { it.contains(query, true) })
    }

    Screen(
        tracker.title, model::back,
        fab = {
            FloatingActionButton({ editing = Record(type = tracker.key, title = "", status = tracker.statuses.first()) }) {
                Icon(Icons.Default.Add, "Add")
            }
        }
    ) { m ->
        LazyColumn(m, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
            item {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search") }, singleLine = true)
                if (tracker.doneStatuses.isNotEmpty()) FilterChip(openOnly, { openOnly = !openOnly }, { Text("Open only") })
            }
            if (tracker.key == "fabric") item {
                val b = Summaries.fabricBalance(records)
                Panel { Text("Still to book: %.0f kg · Booked, not received: %.0f kg".format(b.toBook, b.toReceive)) }
            }
            if (shown.isEmpty()) item { Panel { Text("No entries. Tap + to add one.") } }
            items(shown, key = { it.id }) { r ->
                Panel(onClick = { editing = r }) {
                    Text((if (r.demo) "DEMO · " else "") + r.title, style = MaterialTheme.typography.titleMedium)
                    val due = r.due?.let { " · ${Summaries.formatDay(it)}" + if (Summaries.isOpen(r)) " (${Summaries.relative(it, today)})" else "" }.orEmpty()
                    Text(r.status + due, color = if (r.due != null && r.due < today && Summaries.isOpen(r))
                        MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    tracker.fields.filter { !r.fields[it.key].isNullOrBlank() }.take(4).forEach {
                        Text("${it.label}: ${r.fields[it.key]}", style = MaterialTheme.typography.bodySmall, maxLines = 3)
                    }
                    Row {
                        if (tracker.key == "style" && r.due != null) TextButton({
                            if (records.any { it.type == "tna" && it.fields["style"] == r.title }) model.toast("A T&A already exists for this style")
                            else {
                                model.saveAll(TnaPlan.generate(r.title, r.due).map { it.copy(demo = r.demo) })
                                model.toast("T&A plan created")
                                model.open("tracker/tna")
                            }
                        }) { Text("Create T&A") }
                        TextButton({ confirmDelete = r }) { Text("Delete") }
                    }
                }
            }
        }
    }

    editing?.let { record ->
        RecordEditor(tracker, record, onDismiss = { editing = null }) { model.save(it); editing = null }
    }
    confirmDelete?.let { r ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete ${r.title}?") },
            text = { Text("This cannot be undone.") },
            confirmButton = { TextButton({ model.delete(r); confirmDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton({ confirmDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DateField(label: String, day: Long?, onChange: (Long?) -> Unit) {
    val context = LocalContext.current
    Row {
        OutlinedButton({
            val start = day?.let(LocalDate::ofEpochDay) ?: LocalDate.now()
            DatePickerDialog(context, { _, y, mo, d -> onChange(LocalDate.of(y, mo + 1, d).toEpochDay()) },
                start.year, start.monthValue - 1, start.dayOfMonth).show()
        }, Modifier.weight(1f)) { Text("$label: ${day?.let(Summaries::formatDay) ?: "not set"}") }
        if (day != null) TextButton({ onChange(null) }) { Text("Clear") }
    }
}

@Composable
private fun RecordEditor(tracker: Tracker, record: Record, onDismiss: () -> Unit, onSave: (Record) -> Unit) {
    var title by remember { mutableStateOf(record.title) }
    var status by remember { mutableStateOf(record.status) }
    var due by remember { mutableStateOf(record.due) }
    val fields = remember { mutableStateMapOf<String, String>().apply { putAll(record.fields) } }
    val badNumber = tracker.fields.firstOrNull {
        it.kind == FieldKind.NUMBER && !fields[it.key].isNullOrBlank() && (fields[it.key]?.toDoubleOrNull()?.let { n -> n >= 0 } != true)
    }

    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.systemBarsPadding().imePadding().padding(16.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                    Text(if (record.id == 0L) "New entry" else "Edit entry", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(tracker.titleLabel) })
                    if (tracker.statuses.size > 1) Choice("Status", tracker.statuses.map { it to it }, status) { status = it }
                    tracker.dueLabel?.let { DateField(it, due) { d -> due = d } }
                    tracker.fields.forEach { f ->
                        when (f.kind) {
                            FieldKind.CHOICE -> Choice(f.label, f.options.map { it to it }, fields[f.key].orEmpty()) { fields[f.key] = it }
                            FieldKind.DATE -> DateField(f.label, fields[f.key]?.let(Summaries::parseDay)) {
                                if (it == null) fields.remove(f.key) else fields[f.key] = Summaries.formatDay(it)
                            }
                            else -> OutlinedTextField(
                                fields[f.key].orEmpty(), { fields[f.key] = it }, Modifier.fillMaxWidth(), label = { Text(f.label) },
                                singleLine = f.kind != FieldKind.LONG, minLines = if (f.kind == FieldKind.LONG) 3 else 1,
                                isError = badNumber?.key == f.key,
                                keyboardOptions = if (f.kind == FieldKind.NUMBER) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default
                            )
                        }
                    }
                }
                badNumber?.let { Text("${it.label} must be a positive number", color = MaterialTheme.colorScheme.error) }
                Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onDismiss, Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        { onSave(record.copy(title = title.trim(), status = status, due = due, fields = fields.filterValues { it.isNotBlank() })) },
                        Modifier.weight(1f), enabled = title.isNotBlank() && badNumber == null
                    ) { Text("Save") }
                }
            }
        }
    }
}
