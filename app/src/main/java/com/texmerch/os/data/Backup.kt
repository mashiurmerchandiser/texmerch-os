package com.texmerch.os.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.texmerch.os.domain.Trackers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Local JSON backup. Secrets, device widgets and file permissions are not exported. */
object Backup {
    private val excluded = setOf("aiToken", "documents", "weatherCache")

    suspend fun export(context: Context, target: Uri) = withContext(Dispatchers.IO) {
        val db = AppDatabase.get(context)
        val records = JSONArray(db.records().all().map {
            JSONObject().put("type", it.type).put("title", it.title).put("status", it.status)
                .put("due", it.due ?: JSONObject.NULL).put("fields", JSONObject(it.fieldsJson)).put("demo", it.demo)
        })
        val home = JSONArray(db.home().all().filter { it.kind != "widget" }.map {
            JSONObject().put("page", it.page).put("position", it.position).put("kind", it.kind).put("ref", it.ref).put("label", it.label)
        })
        val settings = JSONObject(Prefs(context).current().values.filterKeys { it !in excluded } as Map<*, *>)
        val root = JSONObject().put("app", "texmerch").put("version", 1)
            .put("records", records).put("home", home).put("settings", settings)
        val stream = context.contentResolver.openOutputStream(target, "wt") ?: error("Cannot open the file")
        stream.use { it.write(root.toString(2).toByteArray()) }
    }

    /** Parses and validates everything before touching existing data. */
    suspend fun restore(context: Context, source: Uri): Int = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(source) ?: error("Cannot open the file")
        val root = JSONObject(stream.use { it.readBytes().decodeToString() })
        require(root.optString("app") == "texmerch" && root.optInt("version") == 1) { "Not a TEXMERCH OS backup" }
        val known = Trackers.all.map { it.key }.toSet()
        val ra = root.getJSONArray("records")
        val records = (0 until ra.length()).map { ra.getJSONObject(it) }.filter { it.getString("type") in known }.map {
            RecordRow(0, it.getString("type"), it.getString("title"), it.getString("status"),
                if (it.isNull("due")) null else it.getLong("due"), it.getJSONObject("fields").toString(), it.optBoolean("demo"))
        }
        val ha = root.getJSONArray("home")
        val home = (0 until ha.length()).map { ha.getJSONObject(it) }.map {
            HomeItem(0, it.getInt("page"), it.getInt("position"), it.getString("kind"), it.getString("ref"), it.getString("label"))
        }
        val s = root.getJSONObject("settings")
        val settings = s.keys().asSequence().filter { it !in excluded }.associateWith { s.getString(it) }

        val db = AppDatabase.get(context)
        db.withTransaction {
            db.records().clear(); db.records().insertAll(records)
            db.home().clearShortcuts(); db.home().saveAll(home)
        }
        val prefs = Prefs(context)
        val keep = prefs.current().values.filterKeys { it in excluded }
        prefs.replaceAll(settings + keep)
        records.size
    }
}
