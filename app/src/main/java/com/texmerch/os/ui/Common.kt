package com.texmerch.os.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.texmerch.os.R
import com.texmerch.os.data.AppEntry
import com.texmerch.os.data.Settings
import com.texmerch.os.ui.theme.Gold
import com.texmerch.os.ui.theme.Navy

/** Glyphs available for themed app icons and module shortcuts. */
val glyphs: Map<String, Int> = mapOf(
    "mail" to R.drawable.ic_mail, "table" to R.drawable.ic_table, "sheet" to R.drawable.ic_sheet, "globe" to R.drawable.ic_globe,
    "drive" to R.drawable.ic_drive, "calc" to R.drawable.ic_calc, "camera" to R.drawable.ic_camera, "phone" to R.drawable.ic_phone,
    "message" to R.drawable.ic_message, "play" to R.drawable.ic_play, "pin" to R.drawable.ic_pin, "calendar" to R.drawable.ic_calendar,
    "clock" to R.drawable.ic_clock, "gear" to R.drawable.ic_gear, "photo" to R.drawable.ic_photo, "store" to R.drawable.ic_store,
    "apps" to R.drawable.ic_apps, "fabric_lab" to R.drawable.ic_fabric_lab, "yarn" to R.drawable.ic_yarn, "color" to R.drawable.ic_color,
    "pattern" to R.drawable.ic_pattern, "production" to R.drawable.ic_production, "quality" to R.drawable.ic_quality,
    "buyer_mail" to R.drawable.ic_buyer_mail, "shipment" to R.drawable.ic_shipment, "testing" to R.drawable.ic_testing, "ai" to R.drawable.ic_ai,
    "book" to R.drawable.ic_book, "people" to R.drawable.ic_people, "shirt" to R.drawable.ic_shirt, "roll" to R.drawable.ic_roll,
    "trims" to R.drawable.ic_trims, "note" to R.drawable.ic_note, "task" to R.drawable.ic_task, "career" to R.drawable.ic_career,
    "cost" to R.drawable.ic_cost, "doc" to R.drawable.ic_doc
)

data class Module(val route: String, val label: String, val glyph: String, val group: String)

val modules = listOf(
    Module("library/fabrics", "Fabric Lab", "fabric_lab", "Textile"),
    Module("calc/gsm", "Yarn & GSM", "yarn", "Textile"),
    Module("calculators", "Calculators", "calc", "Textile"),
    Module("colors", "Color Lab", "color", "Textile"),
    Module("calc/consumption", "Pattern", "pattern", "Textile"),
    Module("library/testing", "Testing Lab", "testing", "Textile"),
    Module("library/dyeing", "Dye & Finish", "color", "Textile"),
    Module("library/printing", "Print & Wash", "roll", "Textile"),
    Module("library/dictionary", "Dictionary", "book", "Textile"),
    Module("tracker/production", "Production", "production", "Merchandising"),
    Module("tracker/quality", "Quality", "quality", "Merchandising"),
    Module("buyermail", "Buyer Mail", "buyer_mail", "Merchandising"),
    Module("tracker/shipment", "Shipment", "shipment", "Merchandising"),
    Module("tracker/style", "Styles", "shirt", "Merchandising"),
    Module("tracker/sample", "Samples", "pattern", "Merchandising"),
    Module("tracker/fabric", "Fabric Booking", "roll", "Merchandising"),
    Module("tracker/trims", "Trims", "trims", "Merchandising"),
    Module("tracker/tna", "T&A", "calendar", "Merchandising"),
    Module("tracker/buyer", "Buyers", "people", "Merchandising"),
    Module("tracker/supplier", "Suppliers", "people", "Merchandising"),
    Module("calc/fob", "FOB Costing", "cost", "Merchandising"),
    Module("tracker/task", "Tasks", "task", "Workspace"),
    Module("tracker/note", "Notes", "note", "Workspace"),
    Module("documents", "Documents", "doc", "Workspace"),
    Module("career", "Career", "career", "Workspace"),
    Module("ai", "AI Assistant", "ai", "Workspace"),
    Module("settings", "Settings", "gear", "Workspace")
)

/** Keyword mapping from package name to glyph. Order matters. */
private val iconRules = listOf(
    "android.gm" to "mail", "outlook" to "mail", "mail" to "mail", "editors.sheets" to "sheet", "office.excel" to "table",
    "apps.docs.editors" to "doc", "apps.docs" to "drive", "chrome" to "globe", "browser" to "globe", "calculator" to "calc",
    "camera" to "camera", "dialer" to "phone", "incallui" to "phone", "messag" to "message", "mms" to "message", "whatsapp" to "message",
    "youtube" to "play", "maps" to "pin", "calendar" to "calendar", "deskclock" to "clock", "clock" to "clock", "settings" to "gear",
    "photos" to "photo", "gallery" to "photo", "vending" to "store", "contacts" to "people", "documentsui" to "doc", "filemanager" to "drive"
)

fun glyphFor(app: AppEntry, settings: Settings): String? {
    val override = settings.iconOverride(app.key)
    if (override == "original") return null
    if (override != null) return override
    if (!settings.themedIcons) return null
    val pkg = app.component.packageName.lowercase()
    return iconRules.firstOrNull { pkg.contains(it.first) }?.second
}

@Composable
fun GlyphTile(glyph: String, size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.26f)).background(Navy).drawBehind {
            // fine twill weave
            val step = this.size.width / 9
            var x = -this.size.height
            while (x < this.size.width) {
                drawLine(Gold.copy(alpha = 0.13f), Offset(x, this.size.height), Offset(x + this.size.height, 0f), 2f)
                x += step
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Image(painterResource(glyphs[glyph] ?: R.drawable.ic_apps), null, Modifier.size(size * 0.62f), colorFilter = ColorFilter.tint(Gold))
    }
}

@Composable
fun AppIcon(app: AppEntry, settings: Settings, size: Dp = settings.iconSize.dp) {
    val glyph = glyphFor(app, settings)
    if (glyph != null) GlyphTile(glyph, size)
    else {
        val bitmap = remember(app.key, app.icon) { app.icon.toBitmap(144, 144).asImageBitmap() }
        Image(bitmap, null, Modifier.size(size))
    }
}

@Composable
fun Screen(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}, fab: @Composable () -> Unit = {}, content: @Composable (Modifier) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = actions
            )
        },
        floatingActionButton = fab
    ) { padding -> content(Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) }
}

@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f))
    val body: @Composable ColumnScope.() -> Unit = { Column(Modifier.padding(16.dp), Arrangement.spacedBy(6.dp), content = content) }
    if (onClick != null) Card(onClick, modifier.fillMaxWidth(), colors = colors, content = body)
    else Card(modifier.fillMaxWidth(), colors = colors, content = body)
}

/** A simple list-of-actions dialog used for long-press menus and pickers. */
@Composable
fun MenuDialog(title: String, items: List<Pair<String, () -> Unit>>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                items.forEach { (label, action) ->
                    TextButton(onClick = { onDismiss(); action() }, modifier = Modifier.fillMaxWidth()) {
                        Text(label, Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Close") } }
    )
}

@Composable
fun TextDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true) },
        confirmButton = { TextButton({ onSave(text.trim()); onDismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun Choice(label: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, name) -> FilterChip(selected == value, { onSelect(value) }, { Text(name) }) }
        }
    }
}
