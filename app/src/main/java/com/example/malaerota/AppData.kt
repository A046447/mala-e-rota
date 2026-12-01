package com.example.malaerota

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

internal val ink=Color(0xFF183C47)
internal val teal=Color(0xFF167D79)
internal val mint=Color(0xFFD7EEE7)
internal val bg=Color(0xFFF5F8F7)
internal val muted=Color(0xFF687B80)
internal val white=Color.White

internal data class Trip(val id:Long,
    val name:String,
    val dest:String,
    val start:String,
    val end:String,
    val transport:String="",
    val stay:String="",
    val people:Int=1,
    val budget:Double=0.0,
    val archived:Boolean=false)

internal data class Item(val id:Long,
    val name:String,
    val category:String,
    val qty:Int,
    val ready:Boolean=false)

internal data class Expense(val id:Long,
    val name:String,
    val category:String,
    val amount:Double,
    val date:String="Hoje",
    val originalAmount:Double?=null,
    val originalCurrency:String?=null,
    val exchangeRate:Double?=null,
    val rateDate:String?=null)

internal data class Booking(val id:Long,
    val name:String,
    val type:String,
    val dates:String,
    val ref:String,
    val notes:String)

internal data class Activity(val id:Long,
    val day:Int,
    val time:String,
    val name:String,
    val place:String,
    val notes:String)

internal class Store(c:Context, storageKey:String="default") {
    internal val p=c.getSharedPreferences(if(storageKey=="default") "mala_rota_v1" else "mala_rota_$storageKey",
        Context.MODE_PRIVATE)
    private val selectedAtStartup = p.getLong("selected", 101L).takeIf { it != 0L } ?: 101L
    private val database = MalaRotaDatabase.create(c, selectedAtStartup,
        if(storageKey=="default") "mala_rota.db" else "mala_rota_$storageKey.db")
    private val dao = database.localDataDao()
    private val legacyMigration = migrateLegacyData()
    val trips=mutableStateListOf<Trip>().apply {
        addAll(dao.getTrips().map { it.toTrip() })
    }
    val items=mutableStateListOf<Item>().apply {
        addAll(dao.getItems(selectedAtStartup).map { it.toItem() })
    }
    val expenses=mutableStateListOf<Expense>().apply {
        addAll(dao.getExpenses(selectedAtStartup).map { it.toExpense() })
    }
    val bookings=mutableStateListOf<Booking>().apply {
        addAll(dao.getBookings(selectedAtStartup).map { it.toBooking() })
    }
    val activities=mutableStateListOf<Activity>().apply {
        addAll(dao.getActivities(selectedAtStartup).map { it.toActivity() })
    }
    var selected by mutableLongStateOf(p.getLong("selected", selectedAtStartup).takeIf { it != 0L } ?: selectedAtStartup)
    val trip:Trip? get()=trips.firstOrNull {
        it.id==selected
    }
    ?:trips.firstOrNull {
        !it.archived
    }
    private fun <T> parse(array: JSONArray, mapper: (JSONObject) -> T): List<T> =
        (0 until array.length()).mapNotNull { index ->
            runCatching { mapper(array.getJSONObject(index)) }.getOrNull()
        }

    private fun legacyArray(key: String): JSONArray = runCatching {
        JSONArray(p.getString(key, "[]"))
    }.getOrDefault(JSONArray())

    private fun legacyTrips() = parse(legacyArray("trips")) { Trip(
        it.getLong("id"), it.getString("name"), it.getString("dest"), it.getString("start"), it.getString("end"),
        it.optString("transport"), it.optString("stay"), it.optInt("people", 1), it.optDouble("budget", 0.0), it.optBoolean("archived")
    ) }
    private fun legacyItems() = parse(legacyArray("items")) { Item(
        it.getLong("id"), it.getString("name"), it.getString("category"), it.optInt("qty", 1), it.optBoolean("ready")
    ) }
    private fun legacyExpenses() = parse(legacyArray("expenses")) { Expense(
        it.getLong("id"), it.getString("name"), it.getString("category"), it.getDouble("amount"), it.optString("date"),
        it.optDouble("originalAmount").takeIf { _ -> it.has("originalAmount") && !it.isNull("originalAmount") },
        it.optString("originalCurrency").takeIf(String::isNotBlank),
        it.optDouble("exchangeRate").takeIf { _ -> it.has("exchangeRate") && !it.isNull("exchangeRate") },
        it.optString("rateDate").takeIf(String::isNotBlank)
    ) }
    private fun legacyBookings() = parse(legacyArray("bookings")) { Booking(
        it.getLong("id"), it.getString("name"), it.optString("type"), it.optString("dates"), it.optString("ref"), it.optString("notes")
    ) }
    private fun legacyActivities() = parse(legacyArray("activities")) { Activity(
        it.getLong("id"), it.optInt("day", 1), it.optString("time"), it.getString("name"), it.optString("place"), it.optString("notes")
    ) }

    private fun migrateLegacyData() {
        if (p.getBoolean("room_migrated", false)) return
        database.runInTransaction {
            if (dao.tripCount() == 0) dao.insertTrips(legacyTrips().mapIndexed { i, row -> row.toEntity(i) })
            if (dao.itemCount() == 0) dao.insertItems(legacyItems().mapIndexed { i, row -> row.toEntity(i, selectedAtStartup) })
            if (dao.expenseCount() == 0) dao.insertExpenses(legacyExpenses().mapIndexed { i, row -> row.toEntity(i, selectedAtStartup) })
            if (dao.bookingCount() == 0) dao.insertBookings(legacyBookings().mapIndexed { i, row -> row.toEntity(i, selectedAtStartup) })
            if (dao.activityCount() == 0) dao.insertActivities(legacyActivities().mapIndexed { i, row -> row.toEntity(i, selectedAtStartup) })
        }
        p.edit().remove("trips").remove("items").remove("expenses").remove("bookings").remove("activities")
            .putBoolean("room_migrated", true).apply()
    }

    fun select(id:Long) {
        selected=id
        p.edit().putLong("selected",
            id).apply()
        items.clear(); items.addAll(dao.getItems(id).map { it.toItem() })
        expenses.clear(); expenses.addAll(dao.getExpenses(id).map { it.toExpense() })
        bookings.clear(); bookings.addAll(dao.getBookings(id).map { it.toBooking() })
        activities.clear(); activities.addAll(dao.getActivities(id).map { it.toActivity() })
    }
    fun saveTrips() {
        database.runInTransaction { dao.clearTrips(); dao.insertTrips(trips.mapIndexed { i, row -> row.toEntity(i) }) }
    }
    fun saveItems() {
        database.runInTransaction {
            dao.clearItems(selected)
            if (items.isNotEmpty()) dao.insertItems(items.mapIndexed { i, row -> row.toEntity(i, selected) })
        }
    }
    fun saveExpenses() {
        database.runInTransaction {
            dao.clearExpenses(selected)
            if (expenses.isNotEmpty()) dao.insertExpenses(expenses.mapIndexed { i, row -> row.toEntity(i, selected) })
        }
    }
    fun saveBookings() {
        database.runInTransaction {
            dao.clearBookings(selected)
            if (bookings.isNotEmpty()) dao.insertBookings(bookings.mapIndexed { i, row -> row.toEntity(i, selected) })
        }
    }
    fun saveActivities() {
        database.runInTransaction {
            dao.clearActivities(selected)
            if (activities.isNotEmpty()) dao.insertActivities(activities.mapIndexed { i, row -> row.toEntity(i, selected) })
        }
    }
    fun putTrip(x:Trip) {
        val i=trips.indexOfFirst {
            it.id==x.id
        }
        if(i<0)trips.add(x)else trips[i]=x
        select(x.id)
        saveTrips()
    }

    fun close() = database.close()
}


internal const val MAX_TRIP_DAYS = 60

private val tripDateFormatter = java.time.format.DateTimeFormatter
    .ofPattern("dd/MM/uuuu")
    .withResolverStyle(java.time.format.ResolverStyle.STRICT)

internal fun validTripDates(start: String, end: String): Boolean = runCatching {
    val departure = java.time.LocalDate.parse(start.trim(), tripDateFormatter)
    val returnDate = java.time.LocalDate.parse(end.trim(), tripDateFormatter)
    !returnDate.isBefore(departure) &&
        java.time.temporal.ChronoUnit.DAYS.between(departure, returnDate) + 1 <= MAX_TRIP_DAYS
}.getOrDefault(false)

internal fun positiveTravelerCount(value: String): Int? = value.trim().toIntOrNull()?.takeIf { it > 0 }

internal fun tripDayCount(trip: Trip?): Int = runCatching {
    val value = requireNotNull(trip)
    val start = java.time.LocalDate.parse(value.start.trim(), tripDateFormatter)
    val end = java.time.LocalDate.parse(value.end.trim(), tripDateFormatter)
    java.time.temporal.ChronoUnit.DAYS.between(start, end).toInt() + 1
}.getOrDefault(1).coerceIn(1, MAX_TRIP_DAYS)

