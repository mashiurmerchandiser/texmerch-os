package com.texmerch.os.data

import android.content.Context
import androidx.room.*
import com.texmerch.os.domain.Record
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

@Entity(tableName = "records", indices = [Index("type"), Index("due")])
data class RecordRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, val title: String, val status: String, val due: Long?,
    val fieldsJson: String, val demo: Boolean
) {
    fun toRecord(): Record {
        val json = JSONObject(fieldsJson)
        return Record(id, type, title, status, due, json.keys().asSequence().associateWith { json.getString(it) }, demo)
    }

    companion object {
        fun from(r: Record) = RecordRow(r.id, r.type, r.title, r.status, r.due, JSONObject(r.fields as Map<*, *>).toString(), r.demo)
    }
}

/** A shortcut or widget placed on a home page. Page -1 is the dock. */
@Entity(tableName = "home_items")
data class HomeItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val page: Int, val position: Int,
    val kind: String,   // app | module | widget
    val ref: String,    // app key, module route or appWidgetId
    val label: String
)

@Dao
interface RecordDao {
    @Query("SELECT * FROM records ORDER BY due IS NULL, due, id DESC") fun observe(): Flow<List<RecordRow>>
    @Query("SELECT * FROM records") suspend fun all(): List<RecordRow>
    @Upsert suspend fun save(row: RecordRow)
    @Insert suspend fun insertAll(rows: List<RecordRow>)
    @Query("DELETE FROM records WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM records WHERE demo = 1") suspend fun deleteDemo()
    @Query("DELETE FROM records") suspend fun clear()
}

@Dao
interface HomeDao {
    @Query("SELECT * FROM home_items ORDER BY page, position, id") fun observe(): Flow<List<HomeItem>>
    @Query("SELECT * FROM home_items ORDER BY page, position, id") suspend fun all(): List<HomeItem>
    @Upsert suspend fun save(item: HomeItem)
    @Upsert suspend fun saveAll(items: List<HomeItem>)
    @Delete suspend fun delete(item: HomeItem)
    @Query("DELETE FROM home_items WHERE kind != 'widget'") suspend fun clearShortcuts()
}

@Database(entities = [RecordRow::class, HomeItem::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun records(): RecordDao
    abstract fun home(): HomeDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "texmerch.db")
                .build().also { instance = it }
        }
    }
}
