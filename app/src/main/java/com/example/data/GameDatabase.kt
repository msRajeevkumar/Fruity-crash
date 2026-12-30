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

@Entity(tableName = "player_state")
data class PlayerStateEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 250,
    val lives: Int = 5,
    val lastLifeLossEpochMs: Long = 0L,
    val highestUnlockedLevel: Int = 1,
    val hammers: Int = 2,
    val shuffles: Int = 2,
    val extraMovesBoosters: Int = 1,
    val colorBombBoosters: Int = 1,
    val dailyStreakDay: Int = 1,
    val lastDailyClaimEpochDay: Long = -1L,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelId: Int,
    val bestScore: Int = 0,
    val stars: Int = 0,
    val completed: Boolean = false,
)

@Dao
interface GameDao {
    @Query("SELECT * FROM player_state WHERE id = 1")
    fun observePlayerState(): Flow<PlayerStateEntity?>

    @Query("SELECT * FROM player_state WHERE id = 1")
    suspend fun getPlayerState(): PlayerStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayerState(state: PlayerStateEntity)

    @Query("SELECT * FROM level_progress ORDER BY levelId ASC")
    fun observeAllLevelProgress(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE levelId = :levelId")
    suspend fun getLevelProgress(levelId: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelProgress(progress: LevelProgressEntity)

    @Query("DELETE FROM level_progress")
    suspend fun clearLevelProgress()
}

@Database(
    entities = [PlayerStateEntity::class, LevelProgressEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "fruity_crash.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
