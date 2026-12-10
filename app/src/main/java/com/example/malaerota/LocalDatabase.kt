package com.example.malaerota

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val destination: String,
    val activitiesJson: String = "[]",
    val packingJson: String = "[]",
    val expensesJson: String = "[]",
    val detailsJson: String = "{}",
    val reservationsJson: String = "[]",
    val updatedAt: Long = 0L,
    val pendingSync: Boolean = true
)

@Dao
interface TripDao {
    @Query("SELECT * FROM trips WHERE ownerUid = :ownerUid ORDER BY destination")
    suspend fun getTrips(ownerUid: String): List<TripEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTrip(trip: TripEntity)

    @Query("UPDATE trips SET pendingSync = 0 WHERE ownerUid = :ownerUid AND id = :id")
    suspend fun markSynced(ownerUid: String, id: String)

    @Query("DELETE FROM trips WHERE ownerUid = :ownerUid AND id = :id")
    suspend fun deleteTrip(ownerUid: String, id: String)
}

@Database(entities = [TripEntity::class], version = 4, exportSchema = false)
abstract class MalaRotaDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips RENAME TO trips_v1")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS trips (
                        id TEXT NOT NULL PRIMARY KEY,
                        ownerUid TEXT NOT NULL,
                        destination TEXT NOT NULL,
                        activitiesJson TEXT NOT NULL,
                        packingJson TEXT NOT NULL,
                        expensesJson TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        pendingSync INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """INSERT INTO trips (id, ownerUid, destination, activitiesJson,
                        packingJson, expensesJson, updatedAt, pendingSync)
                        SELECT CAST(id AS TEXT), 'local', destination, '[]', '[]', '[]', 0, 1
                        FROM trips_v1""".trimIndent()
                )
                db.execSQL("DROP TABLE trips_v1")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(trips)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) if (nameIndex >= 0) columns += cursor.getString(nameIndex)
                }
                db.execSQL("ALTER TABLE trips RENAME TO trips_v2")
                db.execSQL(
                    """CREATE TABLE trips (
                        id TEXT NOT NULL PRIMARY KEY,
                        ownerUid TEXT NOT NULL,
                        destination TEXT NOT NULL,
                        activitiesJson TEXT NOT NULL,
                        packingJson TEXT NOT NULL,
                        expensesJson TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        pendingSync INTEGER NOT NULL
                    )""".trimIndent()
                )
                fun columnOrDefault(name: String, fallback: String) = if (name in columns) "`$name`" else fallback
                db.execSQL(
                    """INSERT INTO trips (id, ownerUid, destination, activitiesJson,
                        packingJson, expensesJson, updatedAt, pendingSync)
                        SELECT ${columnOrDefault("id", "CAST(rowid AS TEXT)")},
                            ${columnOrDefault("ownerUid", "'local'")},
                            ${columnOrDefault("destination", "''")},
                            ${columnOrDefault("activitiesJson", "'[]'")},
                            ${columnOrDefault("packingJson", "'[]'")},
                            ${columnOrDefault("expensesJson", "'[]'")},
                            ${columnOrDefault("updatedAt", "0")},
                            ${columnOrDefault("pendingSync", "1")}
                        FROM trips_v2""".trimIndent()
                )
                db.execSQL("DROP TABLE trips_v2")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN detailsJson TEXT NOT NULL DEFAULT '{}' ")
                db.execSQL("ALTER TABLE trips ADD COLUMN reservationsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        @Volatile private var instance: MalaRotaDatabase? = null

        fun getDatabase(context: Context): MalaRotaDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                MalaRotaDatabase::class.java,
                "mala_rota.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { instance = it }
        }
    }
}

fun TripEntity.toTrip(): Trip {
    val details = runCatching { JSONObject(detailsJson) }.getOrDefault(JSONObject())
    return Trip(
        id = id,
        destination = destination,
        departureDate = details.optString("departureDate"),
        returnDate = details.optString("returnDate"),
        travelers = details.optInt("travelers", 1).coerceAtLeast(1),
        transport = details.optString("transport"),
        departureLocation = details.optString("departureLocation"),
        accommodation = details.optString("accommodation"),
        budget = details.optDouble("budget", 0.0),
        budgetBreakdown = details.optJSONObject("budgetBreakdown")?.let { values ->
            buildMap { values.keys().forEach { key -> put(key, values.optDouble(key, 0.0)) } }
        }.orEmpty(),
        interests = details.optJSONArray("interests")?.let { values ->
            List(values.length()) { index -> values.optString(index) }.filter(String::isNotBlank)
        }.orEmpty(),
        pace = details.optString("pace", "Equilibrado"),
        activities = activitiesJson.toActivityList(),
        packingItems = packingJson.toPackingList(),
        expenses = expensesJson.toExpenseList(),
        reservations = reservationsJson.toReservationList(),
        archived = details.optBoolean("archived", false),
        updatedAt = updatedAt
    )
}

fun Trip.toEntity(ownerUid: String, pendingSync: Boolean = true): TripEntity = TripEntity(
    id = id,
    ownerUid = ownerUid,
    destination = destination,
    activitiesJson = activities.activitiesToJson(),
    packingJson = packingItems.packingToJson(),
    expensesJson = expenses.expensesToJson(),
    detailsJson = JSONObject()
        .put("departureDate", departureDate)
        .put("returnDate", returnDate)
        .put("travelers", travelers)
        .put("transport", transport)
        .put("departureLocation", departureLocation)
        .put("accommodation", accommodation)
        .put("budget", budget)
        .put("budgetBreakdown", JSONObject(budgetBreakdown))
        .put("interests", JSONArray(interests))
        .put("pace", pace)
        .put("archived", archived)
        .toString(),
    reservationsJson = reservations.reservationsToJson(),
    updatedAt = updatedAt,
    pendingSync = pendingSync
)

private fun String.readArray(): JSONArray = runCatching { JSONArray(this) }.getOrDefault(JSONArray())

private fun List<TripActivity>.activitiesToJson() = JSONArray().apply {
    forEach { a -> put(JSONObject().put("id", a.id).put("day", a.day).put("time", a.time)
        .put("title", a.title).put("location", a.location).put("notes", a.notes)) }
}.toString()

private fun String.toActivityList(): List<TripActivity> {
    val array = readArray()
    return List(array.length()) { index ->
        val value = array.opt(index)
        if (value is JSONObject) TripActivity(
            id = value.optInt("id", index + 1), day = value.optInt("day", 1).coerceAtLeast(1),
            time = value.optString("time"), title = value.optString("title", value.optString("name")),
            location = value.optString("location"), notes = value.optString("notes")
        ) else TripActivity(id = index + 1, title = value?.toString().orEmpty())
    }.filter { it.title.isNotBlank() }
}

private fun List<PackingEntry>.packingToJson() = JSONArray().apply {
    forEach { item -> put(JSONObject().put("id", item.id).put("name", item.name).put("packed", item.packed)
        .put("category", item.category).put("quantity", item.quantity).put("essential", item.essential)
        .put("packedQuantity", item.packedQuantity)) }
}.toString()

private fun String.toPackingList(): List<PackingEntry> {
    val array = readArray()
    return List(array.length()) { index ->
        val item = array.optJSONObject(index) ?: JSONObject()
        PackingEntry(item.optInt("id", index + 1), item.optString("name"), item.optBoolean("packed"),
            item.optString("category", "Outros"), item.optInt("quantity", 1).coerceAtLeast(1),
            item.optBoolean("essential", false),
            item.optInt("packedQuantity", if (item.optBoolean("packed")) item.optInt("quantity", 1) else 0)
                .coerceIn(0, item.optInt("quantity", 1).coerceAtLeast(1)))
    }.filter { it.name.isNotBlank() }
}

private fun List<ExpenseEntry>.expensesToJson() = JSONArray().apply {
    forEach { e -> put(JSONObject().put("id", e.id).put("description", e.description).put("amount", e.amount)
        .put("category", e.category).put("date", e.date)) }
}.toString()

private fun String.toExpenseList(): List<ExpenseEntry> {
    val array = readArray()
    return List(array.length()) { index ->
        val e = array.optJSONObject(index) ?: JSONObject()
        ExpenseEntry(e.optInt("id", index + 1), e.optString("description"), e.optDouble("amount"),
            e.optString("category", "Outros"), e.optString("date"))
    }.filter { it.description.isNotBlank() }
}

private fun List<ReservationEntry>.reservationsToJson() = JSONArray().apply {
    forEach { r -> put(JSONObject().put("id", r.id).put("title", r.title).put("type", r.type)
        .put("reference", r.reference).put("startDate", r.startDate).put("endDate", r.endDate)
        .put("startTime", r.startTime).put("endTime", r.endTime).put("address", r.address).put("notes", r.notes)) }
}.toString()

private fun String.toReservationList(): List<ReservationEntry> {
    val array = readArray()
    return List(array.length()) { index ->
        val r = array.optJSONObject(index) ?: JSONObject()
        ReservationEntry(r.optInt("id", index + 1), r.optString("title"), r.optString("type", "Outros"),
            r.optString("reference"), r.optString("startDate"), r.optString("endDate"), r.optString("notes"),
            r.optString("startTime"), r.optString("endTime"), r.optString("address"))
    }.filter { it.title.isNotBlank() }
}
