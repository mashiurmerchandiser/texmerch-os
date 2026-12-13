package com.texmerch.os.ui.home

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.texmerch.os.MainActivity
import com.texmerch.os.data.AppEntry
import com.texmerch.os.data.HomeItem
import com.texmerch.os.data.Settings
import com.texmerch.os.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(model: MainViewModel, settings: Settings, activity: MainActivity) {
    val items by model.home.collectAsStateWithLifecycle()
    val apps by model.apps.collectAsStateWithLifecycle()
    val pager = rememberPagerState { settings.pages }
    var sheet by remember { mutableStateOf<String?>(null) }
    var menuItem by remember { mutableStateOf<HomeItem?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(model.homeSignal) { sheet = null; menuItem = null; pager.animateScrollToPage(0) }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { input -> photoFile(context).outputStream().use(input::copyTo) }
                }.isSuccess
            }
            if (ok) {
                model.set("wallpaper", "photo")
                model.set("photoStamp", System.currentTimeMillis().toString())
            } else model.toast("Could not read that photo")
        }
    }

    fun gesture(route: String) { if (route != "none") model.open(route) }

    Box(Modifier.fillMaxSize()) {
        Wallpaper(settings.wallpaper, settings.values["photoStamp"].orEmpty())
        Column(
            Modifier.fillMaxSize().systemBarsPadding()
                .pointerInput(settings.swipeUp, settings.swipeDown) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total < -120) gesture(settings.swipeUp) else if (total > 120) gesture(settings.swipeDown)
                        }
                    ) { _, delta -> total += delta }
                }
                .pointerInput(settings.doubleTap) {
                    detectTapGestures(onLongPress = { sheet = "edit" }, onDoubleTap = { gesture(settings.doubleTap) })
                }
        ) {
            HorizontalPager(pager, Modifier.weight(1f)) { page ->
                // The scroll container consumes drags, so the swipe gestures are also handled at its limits.
                val scroll = rememberScrollState()
                Column(
                    Modifier.fillMaxSize()
                        .then(swipeAtEdges(scroll, { gesture(settings.swipeUp) }, { gesture(settings.swipeDown) }))
                        .verticalScroll(scroll).padding(16.dp),
                    Arrangement.spacedBy(12.dp)
                ) {
                    if (page == 0) HomeCards(model, settings, activity)
                    val pageItems = items.filter { it.page == page }
                    pageItems.filter { it.kind == "widget" }.forEach { item ->
                        HostedWidget(item, activity) { menuItem = item }
                    }
                    ShortcutGrid(pageItems.filter { it.kind != "widget" }, apps, settings, model) { menuItem = it }
                    if (page > 0 && pageItems.isEmpty()) {
                        Panel(onClick = { sheet = "edit" }) { Text("Empty page. Tap or long-press to add apps and widgets.") }
                    }
                }
            }
            Text(
                (0 until settings.pages).joinToString("  ") { if (it == pager.currentPage) "◆" else "◇" },
                Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.primary
            )
            Surface(Modifier.padding(12.dp).fillMaxWidth(), MaterialTheme.shapes.extraLarge, MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                Column(Modifier.padding(8.dp)) {
                    val dock = items.filter { it.page == -1 }
                    if (dock.isNotEmpty()) ShortcutGrid(dock, apps, settings, model, labels = false) { menuItem = it }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                        TextButton({ model.open("drawer") }) { Text("All apps") }
                        TextButton({ model.open("workspace") }) { Text("Workspace") }
                        TextButton({ sheet = "edit" }) { Text("Customise") }
                    }
                }
            }
        }
    }

    val page = pager.currentPage
    when (sheet) {
        "edit" -> MenuDialog("Customise page ${page + 1}", listOf(
            "Add app" to { model.open("drawer") },
            "Add textile shortcut" to { sheet = "module" },
            "Add widget" to { sheet = "widget" },
            "Wallpaper" to { sheet = "wallpaper" },
            "Home screen cards" to { model.open("cards") },
            "Add page" to { model.set("pages", (settings.pages + 1).coerceAtMost(7).toString()); Unit },
            "Remove last page" to { model.removeLastPage(); Unit },
            "Settings" to { model.open("settings") }
        )) { if (sheet == "edit") sheet = null }

        "module" -> MenuDialog("Add shortcut", modules.map { m -> m.label to { model.addHome(page, "module", m.route, m.label); Unit } }) { sheet = null }

        "wallpaper" -> MenuDialog("Wallpaper", wallpapers.map { (key, name) ->
            name to {
                if (key == "photo") pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                else model.set("wallpaper", key)
                Unit
            }
        } + ("Change phone wallpaper…" to { activity.safeStart(Intent(Intent.ACTION_SET_WALLPAPER)) })) { sheet = null }

        "widget" -> {
            val providers = remember { AppWidgetManager.getInstance(context).installedProviders }
            val choices = providers.map { info ->
                val owner = if (info.provider.packageName == context.packageName) "TEXMERCH" else info.provider.packageName.substringAfterLast('.')
                "${info.loadLabel(context.packageManager)} · $owner" to { activity.addWidget(info, page) }
            }.sortedBy { if (it.first.endsWith("TEXMERCH")) "0${it.first}" else "1${it.first}" }
            MenuDialog("Add widget", choices) { sheet = null }
        }
    }

    menuItem?.let { item -> ItemMenu(item, apps, settings, model, activity) { menuItem = null } }
}

@Composable
private fun ItemMenu(item: HomeItem, apps: List<AppEntry>?, settings: Settings, model: MainViewModel, activity: MainActivity, onDismiss: () -> Unit) {
    var mode by remember { mutableStateOf("menu") }
    val app = apps?.firstOrNull { it.key == item.ref }
    when (mode) {
        "rename" -> TextDialog("Rename shortcut", item.label, onDismiss) { if (it.isNotEmpty()) model.updateHome(item.copy(label = it)) }
        "icon" -> app?.let { IconPicker(it, model, onDismiss) }
        "page" -> MenuDialog("Move to", (0 until settings.pages).map { p ->
            "Page ${p + 1}" to { model.updateHome(item.copy(page = p, position = 999)); onDismiss() }
        } + ("Dock" to { model.updateHome(item.copy(page = -1, position = 999)); onDismiss() }), { if (mode == "page") mode = "menu" })
        else -> {
            val actions = buildList<Pair<String, () -> Unit>> {
                add("Move earlier" to { model.shift(item, -1); onDismiss() })
                add("Move later" to { model.shift(item, 1); onDismiss() })
                if (item.kind != "widget") {
                    add("Move to page or dock" to { mode = "page" })
                    add("Rename" to { mode = "rename" })
                }
                if (app != null) {
                    add("Change icon" to { mode = "icon" })
                    add("App info / uninstall" to { model.appRepo.showInfo(app); onDismiss() })
                }
                add("Remove from home" to {
                    if (item.kind == "widget") item.ref.toIntOrNull()?.let(activity.widgetHost::deleteAppWidgetId)
                    model.removeHome(item)
                    onDismiss()
                })
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(item.label) },
                text = { Column { actions.forEach { (label, action) -> TextButton(action, Modifier.fillMaxWidth()) { Text(label, Modifier.fillMaxWidth()) } } } },
                confirmButton = { TextButton(onDismiss) { Text("Close") } }
            )
        }
    }
}

@Composable
fun IconPicker(app: AppEntry, model: MainViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Icon for ${app.label}") },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                TextButton({ model.set("icon:${app.key}", "original"); onDismiss() }) { Text("Original app icon") }
                TextButton({ model.set("icon:${app.key}", null); onDismiss() }) { Text("Automatic") }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    glyphs.keys.forEach { g ->
                        Box(Modifier.combinedClickable { model.set("icon:${app.key}", g); onDismiss() }) { GlyphTile(g, 48.dp) }
                    }
                }
                Text("Icons change inside TEXMERCH OS only.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Close") } }
    )
}

@Composable
private fun ShortcutGrid(items: List<HomeItem>, apps: List<AppEntry>?, settings: Settings, model: MainViewModel, labels: Boolean = true, onLong: (HomeItem) -> Unit) {
    items.chunked(settings.columns).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { item ->
                val app = if (item.kind == "app") apps?.firstOrNull { it.key == item.ref } else null
                val missing = item.kind == "app" && apps != null && app == null
                Column(
                    Modifier.weight(1f).combinedClickable(
                        onClickLabel = item.label,
                        onLongClick = { onLong(item) },
                        onClick = {
                            when {
                                item.kind == "module" -> model.open(item.ref)
                                app != null -> model.appRepo.launch(app)
                                missing -> onLong(item)
                            }
                        }
                    ).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        app != null -> AppIcon(app, settings)
                        item.kind == "module" -> GlyphTile(modules.firstOrNull { it.route == item.ref }?.glyph ?: "apps", settings.iconSize.dp)
                        else -> GlyphTile("apps", settings.iconSize.dp)
                    }
                    if (labels || missing) Text(
                        if (missing) "Not installed" else item.label,
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        color = if (missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            repeat(settings.columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun HostedWidget(item: HomeItem, activity: MainActivity, onOptions: () -> Unit) {
    val id = item.ref.toIntOrNull() ?: return
    val info = AppWidgetManager.getInstance(activity).getAppWidgetInfo(id)
    Column(Modifier.fillMaxWidth()) {
        // The widget handles its own touches, so options are on a separate header.
        TextButton(onOptions, Modifier.align(Alignment.End)) { Text("${item.label}  ⋮", style = MaterialTheme.typography.labelSmall) }
        if (info == null) Panel(onClick = onOptions) { Text("This widget's app is no longer available.") }
        else BoxWithConstraints(Modifier.fillMaxWidth()) {
            val density = activity.resources.displayMetrics.density
            val height = (info.minHeight / density).coerceIn(110f, 360f)
            val width = maxWidth.value.toInt()
            key(id) {
                AndroidView(
                    factory = { activity.widgetHost.createView(activity.applicationContext, id, info) },
                    update = { view ->
                        @Suppress("DEPRECATION")
                        view.updateAppWidgetSize(null, width, height.toInt(), width, height.toInt())
                    },
                    modifier = Modifier.fillMaxWidth().height(height.dp)
                )
            }
        }
    }
}
