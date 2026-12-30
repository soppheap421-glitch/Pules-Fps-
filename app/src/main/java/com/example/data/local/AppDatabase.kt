package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BoostLogEntity
import com.example.data.model.GameProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameProfileDao {
    @Query("SELECT * FROM game_profiles ORDER BY lastBoostedAt DESC, addedAt DESC")
    fun observeAllProfiles(): Flow<List<GameProfileEntity>>

    @Query("SELECT * FROM game_profiles WHERE packageName = :pkg LIMIT 1")
    suspend fun getProfile(pkg: String): GameProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: GameProfileEntity)

    @Query("DELETE FROM game_profiles WHERE packageName = :pkg")
    suspend fun deleteProfile(pkg: String)

    @Query("UPDATE game_profiles SET boostCount = boostCount + 1, lastBoostedAt = :timestamp WHERE packageName = :pkg")
    suspend fun recordBoost(pkg: String, timestamp: Long)
}

@Dao
interface BoostLogDao {
    @Query("SELECT * FROM boost_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeRecentLogs(): Flow<List<BoostLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BoostLogEntity)

    @Query("DELETE FROM boost_logs")
    suspend fun clearAllLogs()
}

@Database(
    entities = [GameProfileEntity::class, BoostLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PulseDatabase : RoomDatabase() {
    abstract fun gameProfileDao(): GameProfileDao
    abstract fun boostLogDao(): BoostLogDao

    companion object {
        @Volatile
        private var INSTANCE: PulseDatabase? = null

        fun getInstance(context: Context): PulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulseDatabase::class.java,
                    "pulse_fps_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class PerformanceRepository(private val database: PulseDatabase) {
    val gameProfiles: Flow<List<GameProfileEntity>> = database.gameProfileDao().observeAllProfiles()
    val boostLogs: Flow<List<BoostLogEntity>> = database.boostLogDao().observeRecentLogs()

    suspend fun saveGameProfile(profile: GameProfileEntity) {
        database.gameProfileDao().upsertProfile(profile)
    }

    suspend fun removeGameProfile(packageName: String) {
        database.gameProfileDao().deleteProfile(packageName)
    }

    suspend fun recordGameBoost(packageName: String, timestamp: Long = System.currentTimeMillis()) {
        database.gameProfileDao().recordBoost(packageName, timestamp)
    }

    suspend fun insertBoostLog(log: BoostLogEntity) {
        database.boostLogDao().insertLog(log)
    }

    suspend fun clearLogs() {
        database.boostLogDao().clearAllLogs()
    }
}
