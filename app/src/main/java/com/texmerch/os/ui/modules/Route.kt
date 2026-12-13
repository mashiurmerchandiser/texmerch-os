package com.texmerch.os.ui.modules

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.combinedClickable
import com.texmerch.os.MainActivity
import com.texmerch.os.data.Settings
import com.texmerch.os.ui.*
import com.texmerch.os.ui.home.cardNames

@Composable
fun Route(route: String, model: MainViewModel, settings: Settings, activity: MainActivity) {
    val name = route.substringBefore('/')
    val arg = route.substringAfter('/', "")
    // key() gives each route its own remembered state.
    key(route) {
        when (name) {
            "workspace" -> Workspace(model)
            "calculators" -> CalculatorList(model)
            "calc" -> CalculatorScreen(arg, model)
            "library" -> LibraryScreen(arg, model)
            "tracker" -> TrackerScreen(arg, model)
            "colors" -> ColorScreen(model)
            "documents" -> DocumentScreen(model, settings, activity)
            "career" -> CareerScreen(model, settings)
            "ai" -> AiScreen(model, settings)
            "buyermail" -> BuyerMailScreen(model, activity)
            "settings" -> SettingsScreen(model, settings, activity)
            "cards" -> CardsScreen(model, settings)
            else -> Workspace(model)
        }
    }
}

@Composable
private fun Workspace(model: MainViewModel) {
    Screen("Workspace", model::back) { m ->
        LazyVerticalGrid(GridCells.Adaptive(92.dp), m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            modules.groupBy { it.group }.forEach { (group, list) ->
                item(span = { GridItemSpan(maxLineSpan) }) { Text(group, style = MaterialTheme.typography.titleMedium) }
                items(list) { mod ->
                    Column(Modifier.combinedClickable { model.open(mod.route) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        GlyphTile(mod.glyph, 56.dp)
                        Text(mod.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/** Show, hide and reorder the cards on the first home page. */
@Composable
private fun CardsScreen(model: MainViewModel, settings: Settings) {
    val active = settings.cards.filter { it in cardNames }
    fun save(list: List<String>) { model.set("cards", list.joinToString(",").ifEmpty { "," }) }
    fun move(i: Int, by: Int) {
        val list = active.toMutableList()
        list.add(i + by, list.removeAt(i))
        save(list)
    }
    Screen("Home screen cards", model::back) { m ->
        LazyColumn(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Shown, in order", style = MaterialTheme.typography.titleMedium) }
            active.forEachIndexed { i, key ->
                item(key) {
                    Panel {
                        Text(cardNames.getValue(key))
                        Row {
                            TextButton({ move(i, -1) }, enabled = i > 0) { Text("Up") }
                            TextButton({ move(i, 1) }, enabled = i < active.lastIndex) { Text("Down") }
                            TextButton({ save(active - key) }) { Text("Hide") }
                        }
                    }
                }
            }
            item { Text("Hidden", style = MaterialTheme.typography.titleMedium) }
            (cardNames.keys - active.toSet()).forEach { key ->
                item(key) { OutlinedButton({ save(active + key) }, Modifier.fillMaxWidth()) { Text("Show ${cardNames.getValue(key)}") } }
            }
        }
    }
}
