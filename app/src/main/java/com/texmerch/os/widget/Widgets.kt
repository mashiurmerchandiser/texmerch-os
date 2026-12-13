package com.texmerch.os.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.texmerch.os.MainActivity
import com.texmerch.os.data.AppDatabase
import com.texmerch.os.domain.Record
import com.texmerch.os.domain.Summaries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

private val navy = Color(0xFF142B45)
private val gold = ColorProvider(Color(0xFFC6A76A))
private val silver = ColorProvider(Color(0xFFDCE2E8))
private val heading = TextStyle(color = gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
private val body = TextStyle(color = silver, fontSize = 12.sp)

private fun openRoute(context: Context, route: String) = actionStartActivity(
    Intent(context, MainActivity::class.java).putExtra("route", route)
        .setData(Uri.parse("texmerch://$route")) // makes each PendingIntent distinct
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
)

@Composable
private fun Frame(content: @Composable ColumnScope.() -> Unit) {
    Column(GlanceModifier.fillMaxSize().background(navy).cornerRadius(20.dp).padding(14.dp), content = content)
}

/** A titled list widget backed by the records table. */
abstract class ListWidget(private val title: String, private val route: String) : GlanceAppWidget() {
    abstract fun lines(records: List<Record>, today: Long): List<String>

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val flow = AppDatabase.get(context).records().observe().map { rows -> rows.map { it.toRecord() } }
        val initial = flow.first()
        provideContent {
            val records by flow.collectAsState(initial)
            val lines = lines(records, LocalDate.now().toEpochDay())
            Frame {
                Text(
                    title + if (records.any { it.demo }) " · DEMO" else "", style = heading,
                    modifier = GlanceModifier.fillMaxWidth().clickable(openRoute(context, route))
                )
                Spacer(GlanceModifier.height(6.dp))
                if (lines.isEmpty()) Text("Nothing pending", style = body)
                else LazyColumn {
                    items(lines) { line ->
                        Text(line, style = body, maxLines = 2,
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp).clickable(openRoute(context, route)))
                    }
                }
            }
        }
    }
}

private fun Record.line(today: Long, detail: String) = "$title · $detail · ${Summaries.relative(due, today)}"

class SamplesWidget : ListWidget("Pending samples", "tracker/sample") {
    override fun lines(records: List<Record>, today: Long) =
        Summaries.open(records, "sample").map { it.line(today, "${it.fields["stage"].orEmpty()} ${it.status}") }
}

class DeadlinesWidget : ListWidget("T&A deadlines", "tracker/tna") {
    override fun lines(records: List<Record>, today: Long) =
        Summaries.open(records, "tna").filter { it.due != null }.map { it.line(today, it.fields["style"].orEmpty()) }
}

class StylesWidget : ListWidget("Active styles", "tracker/style") {
    override fun lines(records: List<Record>, today: Long) = Summaries.open(records, "style").map { it.line(today, it.status) }
}

class FabricWidget : ListWidget("Fabric booking balance", "tracker/fabric") {
    override fun lines(records: List<Record>, today: Long): List<String> {
        val open = Summaries.open(records, "fabric")
        if (open.isEmpty()) return emptyList()
        val b = Summaries.fabricBalance(records)
        return listOf("To book %.0f kg · To receive %.0f kg".format(b.toBook, b.toReceive)) + open.map { it.line(today, it.status) }
    }
}

class ShipmentWidget : ListWidget("Shipment status", "tracker/shipment") {
    override fun lines(records: List<Record>, today: Long) = Summaries.open(records, "shipment").map { it.line(today, it.status) }
}

// Widgets cannot take typed input, so the quick calculator uses steppers.
private val gsmKey = intPreferencesKey("gsm")
private val widthKey = intPreferencesKey("width")
private val fieldParam = ActionParameters.Key<String>("field")
private val stepParam = ActionParameters.Key<Int>("step")

class StepAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val field = parameters[fieldParam] ?: return
        val step = parameters[stepParam] ?: return
        updateAppWidgetState(context, glanceId) { p ->
            if (field == "gsm") p[gsmKey] = ((p[gsmKey] ?: 160) + step).coerceIn(40, 600)
            else p[widthKey] = ((p[widthKey] ?: 72) + step).coerceIn(20, 120)
        }
        CalcWidget().update(context, glanceId)
    }
}

@Composable
private fun Stepper(label: String, value: Int, field: String, step: Int) {
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$label  $value", style = body, modifier = GlanceModifier.defaultWeight())
        listOf("−" to -step, "+" to step).forEach { (sign, delta) ->
            Text(sign, style = TextStyle(color = gold, fontSize = 24.sp),
                modifier = GlanceModifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable(actionRunCallback<StepAction>(actionParametersOf(fieldParam to field, stepParam to delta))))
        }
    }
}

class CalcWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val gsm = prefs[gsmKey] ?: 160
            val width = prefs[widthKey] ?: 72
            val metresPerKg = 1000.0 / (gsm * width * 0.0254)
            Frame {
                Text("Fabric yield: %.2f m/kg".format(metresPerKg), style = heading,
                    modifier = GlanceModifier.fillMaxWidth().clickable(openRoute(context, "calc/weight")))
                Stepper("GSM", gsm, "gsm", 10)
                Stepper("Width (inch)", width, "width", 2)
            }
        }
    }
}

class SamplesReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = SamplesWidget() }
class DeadlinesReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = DeadlinesWidget() }
class StylesReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = StylesWidget() }
class FabricReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = FabricWidget() }
class ShipmentReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = ShipmentWidget() }
class CalcReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = CalcWidget() }

object Widgets {
    suspend fun refresh(context: Context) {
        listOf(SamplesWidget(), DeadlinesWidget(), StylesWidget(), FabricWidget(), ShipmentWidget())
            .forEach { runCatching { it.updateAll(context) } }
    }

    fun refreshAsync(context: Context) {
        CoroutineScope(Dispatchers.Default).launch { refresh(context) }
    }
}
