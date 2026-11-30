package com.example.malaerota

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "trips")
internal data class TripEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val dest: String,
    val start: String,
    val end: String,
    val transport: String,
    val stay: String,
    val people: Int,
    val budget: Double,
    val archived: Boolean,
    val position: Int,
)

@Entity(tableName = "packing_items")
internal data class ItemEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "trip_id", defaultValue = "0") val tripId: Long,
    val name: String,
    val category: String,
    val qty: Int,
    val ready: Boolean,
    val position: Int,
)

@Entity(tableName = "expenses")
internal data class ExpenseEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "trip_id", defaultValue = "0") val tripId: Long,
    val name: String,
    val category: String,
    val amount: Double,
    val date: String,
    val originalAmount: Double?,
    val originalCurrency: String?,
    val exchangeRate: Double?,
    val rateDate: String?,
    val position: Int,
)

@Entity(tableName = "bookings")
internal data class BookingEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "trip_id", defaultValue = "0") val tripId: Long,
    val name: String,
    val type: String,
    val dates: String,
    val ref: String,
    val notes: String,
    val position: Int,
)

@Entity(tableName = "activities")
internal data class ActivityEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "trip_id", defaultValue = "0") val tripId: Long,
    val day: Int,
    val time: String,
    val name: String,
    val place: String,
    val notes: String,
    val position: Int,
)

@androidx.room.Dao
internal interface LocalDataDao {
    @Query("SELECT * FROM trips ORDER BY position") fun getTrips(): List<TripEntity>
    @Query("SELECT COUNT(*) FROM trips") fun tripCount(): Int
    @Query("DELETE FROM trips") fun clearTrips()
    @Insert fun insertTrips(rows: List<TripEntity>)

    @Query("SELECT * FROM packing_items WHERE trip_id = :tripId ORDER BY position") fun getItems(tripId: Long): List<ItemEntity>
    @Query("SELECT * FROM packing_items ORDER BY trip_id, position") fun getAllItems(): List<ItemEntity>
    @Query("SELECT COUNT(*) FROM packing_items") fun itemCount(): Int
    @Query("DELETE FROM packing_items WHERE trip_id = :tripId") fun clearItems(tripId: Long)
    @Query("DELETE FROM packing_items") fun clearAllItems()
    @Insert fun insertItems(rows: List<ItemEntity>)

    @Query("SELECT * FROM expenses WHERE trip_id = :tripId ORDER BY position") fun getExpenses(tripId: Long): List<ExpenseEntity>
    @Query("SELECT * FROM expenses ORDER BY trip_id, position") fun getAllExpenses(): List<ExpenseEntity>
    @Query("SELECT COUNT(*) FROM expenses") fun expenseCount(): Int
    @Query("DELETE FROM expenses WHERE trip_id = :tripId") fun clearExpenses(tripId: Long)
    @Query("DELETE FROM expenses") fun clearAllExpenses()
    @Insert fun insertExpenses(rows: List<ExpenseEntity>)

    @Query("SELECT * FROM bookings WHERE trip_id = :tripId ORDER BY position") fun getBookings(tripId: Long): List<BookingEntity>
    @Query("SELECT * FROM bookings ORDER BY trip_id, position") fun getAllBookings(): List<BookingEntity>
    @Query("SELECT COUNT(*) FROM bookings") fun bookingCount(): Int
    @Query("DELETE FROM bookings WHERE trip_id = :tripId") fun clearBookings(tripId: Long)
    @Query("DELETE FROM bookings") fun clearAllBookings()
    @Insert fun insertBookings(rows: List<BookingEntity>)

    @Query("SELECT * FROM activities WHERE trip_id = :tripId ORDER BY position") fun getActivities(tripId: Long): List<ActivityEntity>
    @Query("SELECT * FROM activities ORDER BY trip_id, position") fun getAllActivities(): List<ActivityEntity>
    @Query("SELECT COUNT(*) FROM activities") fun activityCount(): Int
    @Query("DELETE FROM activities WHERE trip_id = :tripId") fun clearActivities(tripId: Long)
    @Query("DELETE FROM activities") fun clearAllActivities()
    @Insert fun insertActivities(rows: List<ActivityEntity>)
}

@Database(
    entities = [TripEntity::class, ItemEntity::class, ExpenseEntity::class, BookingEntity::class, ActivityEntity::class],
    version = 2,
    exportSchema = false,
)
internal abstract class MalaRotaDatabase : RoomDatabase() {
    abstract fun localDataDao(): LocalDataDao

    companion object {
        private fun assignOldRowsToSelectedTrip(tripId: Long) = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("packing_items", "expenses", "bookings", "activities").forEach { table ->
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `trip_id` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE `$table` SET `trip_id` = $tripId")
                }
            }
        }

        fun create(context: Context, selectedTripId: Long, databaseName: String): MalaRotaDatabase =
            Room.databaseBuilder(context.applicationContext, MalaRotaDatabase::class.java, databaseName)
                .addMigrations(assignOldRowsToSelectedTrip(selectedTripId))
                // Keep the current simple synchronous Store interface; these tables hold small user-entered lists.
                .allowMainThreadQueries()
                .build()
    }
}

internal fun TripEntity.toTrip() = Trip(id, name, dest, start, end, transport, stay, people, budget, archived)
internal fun ItemEntity.toItem() = Item(id, name, category, qty, ready)
internal fun ExpenseEntity.toExpense() = Expense(id, name, category, amount, date, originalAmount, originalCurrency, exchangeRate, rateDate)
internal fun BookingEntity.toBooking() = Booking(id, name, type, dates, ref, notes)
internal fun ActivityEntity.toActivity() = Activity(id, day, time, name, place, notes)

internal fun Trip.toEntity(position: Int) = TripEntity(id, name, dest, start, end, transport, stay, people, budget, archived, position)
internal fun Item.toEntity(position: Int, tripId: Long) = ItemEntity(id, tripId, name, category, qty, ready, position)
internal fun Expense.toEntity(position: Int, tripId: Long) = ExpenseEntity(id, tripId, name, category, amount, date, originalAmount, originalCurrency, exchangeRate, rateDate, position)
internal fun Booking.toEntity(position: Int, tripId: Long) = BookingEntity(id, tripId, name, type, dates, ref, notes, position)
internal fun Activity.toEntity(position: Int, tripId: Long) = ActivityEntity(id, tripId, day, time, name, place, notes, position)

