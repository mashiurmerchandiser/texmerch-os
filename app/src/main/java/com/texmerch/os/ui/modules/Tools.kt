package com.texmerch.os.ui.modules

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.texmerch.os.MainActivity
import com.texmerch.os.data.AiClient
import com.texmerch.os.data.Settings
import com.texmerch.os.domain.Summaries
import com.texmerch.os.ui.*
import kotlinx.coroutines.launch

@Composable
fun DocumentScreen(model: MainViewModel, settings: Settings, activity: MainActivity) {
    val context = LocalContext.current
    val docs = settings.documents
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: "Document"
        model.setDocuments(docs.filter { it.second != uri.toString() } + (name to uri.toString()))
    }
    Screen("PDF and document shortcuts", model::back) { m ->
        LazyColumn(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Button({ pick.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) { Text("Pin a document") } }
            items(docs) { (name, uri) ->
                Panel(onClick = {
                    val target = Uri.parse(uri)
                    activity.safeStart(
                        Intent(Intent.ACTION_VIEW).setDataAndType(target, context.contentResolver.getType(target) ?: "*/*")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    )
                }) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    TextButton({
                        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        model.setDocuments(docs.filter { it.second != uri })
                    }) { Text("Unpin") }
                }
            }
        }
    }
}

@Composable
fun CareerScreen(model: MainViewModel, settings: Settings) {
    val records by model.records.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<String?>(null) }
    val career = records.filter { it.type == "career" }
    Screen("Career dashboard", model::back) { m ->
        Column(m.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
            Panel {
                Text(settings.name.ifBlank { "Your name" }, style = MaterialTheme.typography.headlineSmall)
                Text(listOf(settings.role, settings.company).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Add your role and company" })
                Row {
                    listOf("name" to "Name", "role" to "Role", "company" to "Company").forEach { (k, l) -> TextButton({ editing = k }) { Text(l) } }
                }
            }
            Panel {
                val achieved = career.count { it.status == "Achieved" }
                Text("Progress: $achieved of ${career.size} items achieved", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator({ if (career.isEmpty()) 0f else achieved.toFloat() / career.size }, Modifier.fillMaxWidth())
                career.groupBy { it.fields["kind"] ?: "Other" }.forEach { (kind, list) -> Text("$kind: ${list.size}") }
            }
            Panel {
                Text("Workspace record", style = MaterialTheme.typography.titleMedium)
                Text("Styles shipped: ${records.count { it.type == "style" && it.status == "Shipped" && !it.demo }}")
                Text("Samples approved: ${records.count { it.type == "sample" && it.status == "Approved" && !it.demo }}")
                Text("Open tasks: ${Summaries.open(records, "task").size}")
            }
            Button({ model.open("tracker/career") }, Modifier.fillMaxWidth()) { Text("Goals, skills and certifications") }
        }
    }
    editing?.let { key ->
        TextDialog("Edit $key", settings.values[key].orEmpty(), { editing = null }) { model.set(key, it) }
    }
}

@Composable
fun AiScreen(model: MainViewModel, settings: Settings) {
    var prompt by rememberSaveable { mutableStateOf("") }
    var reply by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Screen("AI Assistant", model::back) { m ->
        Column(m.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
            if (settings.aiUrl.isBlank()) {
                Panel {
                    Text("The assistant needs your own server. It is not set up yet.")
                    Text("Deploy the small server in the project's /server folder, then enter its https address and access token in Settings. No AI key is stored in this app.")
                    Button({ model.open("settings") }) { Text("Open Settings") }
                }
            } else {
                Text("Your question is sent to your server. Do not include confidential buyer data unless your company allows it.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(prompt, { prompt = it }, Modifier.fillMaxWidth(), label = { Text("Ask about textiles or merchandising") }, minLines = 3)
                Button({
                    busy = true
                    scope.launch {
                        reply = runCatching { AiClient.ask(settings.aiUrl, settings.aiToken, prompt) }.getOrElse { "Request failed: ${it.message}" }
                        busy = false
                    }
                }, enabled = prompt.isNotBlank() && !busy) { Text("Send") }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (reply.isNotBlank()) Panel { SelectionContainer { Text(reply) } }
            }
        }
    }
}

private val mailTemplates = listOf(
    "Sample submission" to "Dear [Buyer],\n\nWe have dispatched the [stage] sample for style [style] by [courier], tracking number [number].\nKindly share your comments by [date] so we can keep the T&A.\n\nBest regards,",
    "Approval follow-up" to "Dear [Buyer],\n\nA gentle follow-up on approval for style [style], submitted on [date]. Your feedback by [date] will help us protect the shipment date.\n\nBest regards,",
    "Delay notice" to "Dear [Buyer],\n\nWe want to inform you early that [milestone] for style [style] is delayed by [days] days due to [reason].\nOur recovery plan: [plan]. Revised date: [date].\n\nBest regards,",
    "Shipment advice" to "Dear [Buyer],\n\nPO [number], style [style], has shipped. ETD [date], ETA [date], B/L or AWB [number]. Documents are attached.\n\nBest regards,"
)

@Composable
fun BuyerMailScreen(model: MainViewModel, activity: MainActivity) {
    val records by model.records.collectAsStateWithLifecycle()
    var choosing by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun compose(to: String, t: Pair<String, String>) = activity.safeStart(
        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(to, "@") + "?subject=" + Uri.encode(t.first) + "&body=" + Uri.encode(t.second)))
    )
    Screen("Buyer Mail", model::back) { m ->
        LazyColumn(m, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Opens a draft in your email app. Nothing is sent automatically.", style = MaterialTheme.typography.bodySmall) }
            items(mailTemplates) { t ->
                Panel(onClick = { choosing = t }) {
                    Text(t.first, style = MaterialTheme.typography.titleMedium)
                    Text(t.second, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                }
            }
        }
    }
    choosing?.let { t ->
        val buyers = records.filter { it.type == "buyer" && !it.fields["email"].isNullOrBlank() }
        MenuDialog("Send to", buyers.map { b -> b.title to { compose(b.fields.getValue("email"), t) } } +
            ("Choose in email app" to { compose("", t) })) { choosing = null }
    }
}
