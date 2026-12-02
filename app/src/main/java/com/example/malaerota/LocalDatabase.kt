package com.example.malaerota

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: Int,
    val destination: String
)

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY id")
    suspend fun getTrips(): List<TripEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTrip(trip: TripEntity)

    @Delete
    suspend fun deleteTrip(trip: TripEntity)
}

@Database(entities = [TripEntity::class], version = 1, exportSchema = false)
abstract class MalaRotaDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        @Volatile
        private var instance: MalaRotaDatabase? = null

        fun getDatabase(context: Context): MalaRotaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MalaRotaDatabase::class.java,
                    "mala_rota.db"
                ).build().also { instance = it }
            }
    }
}

fun TripEntity.toTrip(): Trip = Trip(id = id, destination = destination)

fun Trip.toEntity(): TripEntity = TripEntity(id = id, destination = destination)

