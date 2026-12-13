package com.texmerch.os.ui.home

import android.app.SearchManager
import android.content.Intent
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.texmerch.os.data.AppEntry
import com.texmerch.os.data.Settings
import com.texmerch.os.ui.*

@Composable
fun Drawer(model: MainViewModel, settings: Settings, focusSearch: Boolean) {
    val apps by model.apps.collectAsStateWithLifecycle()
    val records by model.records.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showHidden by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AppEntry?>(null) }
    var mode by remember { mutableStateOf("menu") }
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (focusSearch) focus.requestFocus() }

    fun label(a: AppEntry) = settings.labelOverride(a.key) ?: a.label
    val shown = apps.orEmpty()
        .filter { (showHidden || !settings.hidden(it.key)) && label(it).contains(query.trim(), ignoreCase = true) }
        .sortedBy { label(it).lowercase() }

    Screen("All apps", model::back, actions = { TextButton({ showHidden = !showHidden }) { Text(if (showHidden) "Hide hidden" else "Show hidden") } }) { m ->
        Column(m) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().focusRequester(focus), label = { Text("Search") }, singleLine = true)
            if (apps == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyVerticalGrid(GridCells.Fixed(settings.columns), Modifier.weight(1f).padding(top = 8.dp)) {
                if (query.isNotBlank()) {
                    val tools = modules.filter { it.label.contains(query.trim(), true) }
                    val found = records.filter { r -> r.title.contains(query.trim(), true) }.take(8)
                    items(tools, span = { GridItemSpan(maxLineSpan) }) { t ->
                        TextButton({ model.open(t.route) }) { Text("Tool: ${t.label}") }
                    }
                    items(found, span = { GridItemSpan(maxLineSpan) }) { r ->
                        TextButton({ model.open("tracker/${r.type}") }) { Text("Record: ${r.title} (${r.type}, ${r.status})") }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        TextButton({
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query))
                            }.onFailure { model.toast("No web search app found") }
                        }) { Text("Search the web for “$query”") }
                    }
                }
                items(shown, key = { it.key }) { app ->
                    Column(
                        Modifier.combinedClickable(onClick = { model.appRepo.launch(app) }, onLongClick = { selected = app; mode = "menu" })
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIcon(app, settings)
                        Text(label(app), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    val app = selected ?: return
    val close = { selected = null }
    when (mode) {
        "rename" -> TextDialog("Rename inside TEXMERCH OS", label(app), close) {
            model.set("label:${app.key}", it.takeIf { name -> name != app.label })
        }
        "icon" -> IconPicker(app, model, close)
        "page" -> MenuDialog("Add to", (0 until settings.pages).map { p ->
            "Page ${p + 1}" to { model.addHome(p, "app", app.key, label(app)); close() }
        } + ("Dock" to { model.addHome(-1, "app", app.key, label(app)); close() })) { if (mode == "page") close() }
        else -> AlertDialog(
            onDismissRequest = close,
            title = { Text(label(app)) },
            text = {
                Column {
                    listOf<Pair<String, () -> Unit>>(
                        "Add to home or dock" to { mode = "page" },
                        "Rename" to { mode = "rename" },
                        "Change icon" to { mode = "icon" },
                        (if (settings.hidden(app.key)) "Unhide" else "Hide from drawer") to {
                            model.set("hidden:${app.key}", if (settings.hidden(app.key)) null else "true"); close()
                        },
                        "App info / uninstall" to { model.appRepo.showInfo(app); close() }
                    ).forEach { (text, action) -> TextButton(action, Modifier.fillMaxWidth()) { Text(text, Modifier.fillMaxWidth()) } }
                }
            },
            confirmButton = { TextButton(close) { Text("Close") } }
        )
    }
}
