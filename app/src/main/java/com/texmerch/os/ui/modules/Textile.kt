package com.texmerch.os.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.texmerch.os.domain.Calculators
import com.texmerch.os.domain.ColorLibrary
import com.texmerch.os.domain.Knowledge
import com.texmerch.os.ui.*

@Composable
fun CalculatorList(model: MainViewModel) {
    Screen("Textile calculators", model::back) { m ->
        LazyColumn(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Calculators.all) { c ->
                Panel(onClick = { model.open("calc/${c.id}") }) {
                    Text(c.title, style = MaterialTheme.typography.titleMedium)
                    Text(c.formula, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun CalculatorScreen(id: String, model: MainViewModel) {
    val calc = remember(id) { Calculators.all.firstOrNull { it.id == id } ?: Calculators.all.first() }
    val values = rememberSaveable(id, saver = listSaver<SnapshotStateMap<String, String>, String>(
        save = { map -> map.entries.flatMap { listOf(it.key, it.value) } },
        restore = { list -> mutableStateMapOf<String, String>().apply { list.chunked(2).forEach { put(it[0], it[1]) } } }
    )) { mutableStateMapOf<String, String>().apply { calc.inputs.forEach { put(it.key, it.default) } } }
    val result = runCatching { calc.compute(values.toMap()) }

    Screen(calc.title, model::back) { m ->
        Column(m.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
            Text(calc.formula, style = MaterialTheme.typography.bodySmall)
            calc.inputs.forEach { input ->
                if (input.options.isNotEmpty()) {
                    Choice(input.label, input.options.map { it to it }, values[input.key].orEmpty()) { values[input.key] = it }
                } else OutlinedTextField(
                    values[input.key].orEmpty(), { values[input.key] = it.replace(',', '.') }, Modifier.fillMaxWidth(),
                    label = { Text(input.label) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            Panel {
                result.onSuccess { outs ->
                    outs.forEach { out ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(out.label)
                            Text("%.${out.decimals}f %s".format(out.value, out.unit), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }.onFailure { Text(it.message ?: "Check the inputs", color = MaterialTheme.colorScheme.error) }
            }
            Text("Default values are examples. Confirm results against your mill and buyer standards.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun LibraryScreen(key: String, model: MainViewModel) {
    val library = remember(key) { Knowledge.libraries.firstOrNull { it.key == key } ?: Knowledge.libraries.first() }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = library.entries.filter {
        it.title.contains(query, true) || it.tag.contains(query, true) || it.body.contains(query, true)
    }
    Screen(library.title, model::back) { m ->
        LazyColumn(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search") }, singleLine = true) }
            items(shown) { e ->
                Panel {
                    Text(e.title, style = MaterialTheme.typography.titleMedium)
                    Text(e.tag, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    Text(e.body)
                }
            }
            item { Text("Reference summary only. Check the current edition of each standard and the buyer manual.", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
fun ColorScreen(model: MainViewModel) {
    val clipboard = LocalClipboardManager.current
    Screen("Color Lab", model::back) { m ->
        LazyColumn(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(
                    "TEXMERCH's own colour names, in a familiar swatch-card style. Not affiliated with Pantone and not for shade matching: approve physical lab dips under a light box.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            items(ColorLibrary.shades) { shade ->
                val hex = "#%06X".format(shade.hex and 0xFFFFFF)
                Panel(onClick = { clipboard.setText(AnnotatedString("${shade.code} ${shade.name} $hex")); model.toast("Copied $hex") }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).background(Color(shade.hex), MaterialTheme.shapes.small))
                        Column {
                            Text(shade.name, style = MaterialTheme.typography.titleMedium)
                            Text("${shade.code} · $hex · tap to copy", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
