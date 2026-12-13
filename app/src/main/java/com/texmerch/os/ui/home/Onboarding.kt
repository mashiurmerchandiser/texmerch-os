package com.texmerch.os.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.texmerch.os.ui.GlyphTile
import com.texmerch.os.ui.MainViewModel

private data class Step(val glyph: String, val title: String, val body: String)

private val steps = listOf(
    Step("yarn", "TEXMERCH OS", "The Professional Textile & Merchandising Experience. Your home screen becomes a textile engineer's and merchandiser's workspace."),
    Step("shirt", "Your work, at a glance", "Track styles, samples, bookings, T&A, quality and shipments. Calculate GSM, counts, consumption and FOB. Records stay on this phone."),
    Step("gear", "Permissions, only when useful", "Nothing is requested now.\n\n• Internet: used only for weather or your own AI server, if you turn them on.\n• Notifications: asked when you enable deadline reminders.\n• Widgets: Android asks you to allow adding them.\n• Photos and documents: you pick single files; no storage access."),
    Step("apps", "Make it your home screen", "Android will ask you to choose the default home app. You can switch back at any time in Settings → Apps → Default apps.")
)

@Composable
fun Onboarding(model: MainViewModel, requestHome: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(28.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(20.dp)) {
        Spacer(Modifier.height(48.dp))
        AnimatedContent(index, label = "step") { i ->
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                GlyphTile(steps[i].glyph, 96.dp)
                Text(steps[i].title, style = MaterialTheme.typography.headlineLarge)
                Text(steps[i].body, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (index < steps.lastIndex) {
            Button({ index++ }, Modifier.fillMaxWidth()) { Text("Continue") }
        } else {
            Button(requestHome, Modifier.fillMaxWidth()) { Text("Set as default launcher") }
            OutlinedButton({ model.finishOnboarding(demo = true) }, Modifier.fillMaxWidth()) { Text("Finish with sample (DEMO) data") }
            TextButton({ model.finishOnboarding(demo = false) }, Modifier.fillMaxWidth()) { Text("Finish with an empty workspace") }
        }
        if (index > 0) TextButton({ index-- }) { Text("Back") }
    }
}
