package com.example.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "parking_lots")
data class ParkingLotEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortName: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val mapX: Float,
    val mapY: Float,
    val totalBays: Int,
    val openBays: Int,
    val status: String,
    val zonesCsv: String,
    val walkMinutes: Int,
    val lightingNote: String,
    val staffFriendly: Boolean,
    val updatedAtMillis: Long
) {
    fun lotStatus(): LotStatus = runCatching { LotStatus.valueOf(status) }.getOrDefault(LotStatus.OPEN)
    fun zonesList(): List<String> = zonesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "active_spot")
data class ActiveSpotEntity(
    @PrimaryKey val id: Int = 1,
    val lotId: String,
    val lotName: String,
    val zoneCode: String,
    val landmarkChip: String,
    val note: String,
    val photoUri: String?,
    val latitude: Double,
    val longitude: Double,
    val mapX: Float,
    val mapY: Float,
    val savedAtMillis: Long,
    val savedOffline: Boolean = true
)

@Entity(tableName = "guard_alerts")
data class GuardAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val lotId: String,
    val lotName: String,
    val zoneCode: String,
    val issueType: String,
    val note: String,
    val photoUri: String?,
    val stage: String,
    val etaMinutes: Int,
    val createdAtMillis: Long
) {
    fun alertStage(): AlertStage = runCatching { AlertStage.valueOf(stage) }.getOrDefault(AlertStage.SENT_TO_GUARD)
    fun alertIssue(): AlertIssueType = runCatching { AlertIssueType.valueOf(issueType) }.getOrDefault(AlertIssueType.BOXED_IN)
}

@Dao
interface ParkingLotDao {
    @Query("SELECT * FROM parking_lots")
    fun observeLots(): Flow<List<ParkingLotEntity>>

    @Query("SELECT * FROM parking_lots WHERE id = :id")
    suspend fun findLot(id: String): ParkingLotEntity?

    @Query("SELECT COUNT(*) FROM parking_lots")
    suspend fun getLotCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lots: List<ParkingLotEntity>)

    @Query("UPDATE parking_lots SET openBays = :openBays, status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :lotId")
    suspend fun updateLotFullness(lotId: String, openBays: Int, status: String, updatedAtMillis: Long)
}

@Dao
interface ActiveSpotDao {
    @Query("SELECT * FROM active_spot WHERE id = 1")
    fun observeActiveSpot(): Flow<ActiveSpotEntity?>

    @Query("SELECT * FROM active_spot WHERE id = 1")
    suspend fun getActiveSpotOnce(): ActiveSpotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSpot(spot: ActiveSpotEntity)

    @Query("DELETE FROM active_spot")
    suspend fun clearSpot()
}

@Dao
interface GuardAlertDao {
    @Query("SELECT * FROM guard_alerts ORDER BY createdAtMillis DESC")
    fun observeAlerts(): Flow<List<GuardAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: GuardAlertEntity): Long

    @Query("UPDATE guard_alerts SET stage = :stage, etaMinutes = :etaMinutes WHERE id = :alertId")
    suspend fun updateAlertStage(alertId: Int, stage: String, etaMinutes: Int)

    @Query("DELETE FROM guard_alerts WHERE id = :alertId")
    suspend fun deleteAlert(alertId: Int)
}

@Database(
    entities = [ParkingLotEntity::class, ActiveSpotEntity::class, GuardAlertEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ParkPinDatabase : RoomDatabase() {
    abstract fun parkingLotDao(): ParkingLotDao
    abstract fun activeSpotDao(): ActiveSpotDao
    abstract fun guardAlertDao(): GuardAlertDao

    companion object {
        @Volatile
        private var INSTANCE: ParkPinDatabase? = null

        fun getInstance(context: Context): ParkPinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParkPinDatabase::class.java,
                    "parkpin_campus.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
