package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

data class DailyRewardSpec(
    val day: Int,
    val coins: Int,
    val hammers: Int = 0,
    val shuffles: Int = 0,
    val extraMoves: Int = 0,
    val colorBombs: Int = 0,
    val refillLives: Boolean = false,
    val label: String,
)

enum class BoosterType(
    val title: String,
    val priceCoins: Int,
    val description: String,
) {
    HAMMER("Hammer", 80, "Crush any single fruit tile without using a move."),
    SHUFFLE("Shuffle", 60, "Mix up all fruits on the board for fresh matches."),
    EXTRA_MOVES("+5 Moves", 100, "Add 5 extra moves to keep playing this level."),
    COLOR_BOMB("Rainbow", 150, "Turn any fruit into a Rainbow Color Bomb."),
}

object GameEconomy {
    const val MAX_LIVES = 5
    const val LIFE_REGEN_INTERVAL_MS = 15L * 60L * 1000L // 15 minutes
    const val REFILL_LIVES_COST = 120
    const val CONTINUE_MOVES_COST = 90
    const val TOTAL_LEVELS = 20

    val DAILY_REWARDS = listOf(
        DailyRewardSpec(1, coins = 60, label = "60 Coins"),
        DailyRewardSpec(2, coins = 80, shuffles = 1, label = "80 + Shuffle"),
        DailyRewardSpec(3, coins = 100, hammers = 1, label = "100 + Hammer"),
        DailyRewardSpec(4, coins = 120, extraMoves = 1, label = "120 + 5 Moves"),
        DailyRewardSpec(5, coins = 150, hammers = 1, shuffles = 1, label = "150 + Boosts"),
        DailyRewardSpec(6, coins = 180, refillLives = true, label = "180 + Hearts"),
        DailyRewardSpec(7, coins = 300, colorBombs = 1, hammers = 1, refillLives = true, label = "Mega Chest!"),
    )

    fun currentEpochDay(nowMs: Long = System.currentTimeMillis()): Long {
        return TimeUnit.MILLISECONDS.toDays(nowMs)
    }
}

class GameRepository(private val dao: GameDao) {

    val playerState: Flow<PlayerStateEntity> = dao.observePlayerState().map { state ->
        state ?: PlayerStateEntity()
    }

    val levelProgressMap: Flow<Map<Int, LevelProgressEntity>> = dao.observeAllLevelProgress()
        .map { list -> list.associateBy { it.levelId } }

    suspend fun ensureInitialized() {
        if (dao.getPlayerState() == null) {
            dao.upsertPlayerState(PlayerStateEntity())
        }
        refreshRegeneratedLives()
    }

    suspend fun refreshRegeneratedLives(nowMs: Long = System.currentTimeMillis()): PlayerStateEntity {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        if (current.lives >= GameEconomy.MAX_LIVES) {
            if (current.lastLifeLossEpochMs != 0L) {
                val fixed = current.copy(lastLifeLossEpochMs = 0L)
                dao.upsertPlayerState(fixed)
                return fixed
            }
            return current
        }
        val anchor = if (current.lastLifeLossEpochMs <= 0L) nowMs else current.lastLifeLossEpochMs
        val elapsed = (nowMs - anchor).coerceAtLeast(0L)
        val gained = (elapsed / GameEconomy.LIFE_REGEN_INTERVAL_MS).toInt()
        return if (gained > 0) {
            val newLives = (current.lives + gained).coerceAtMost(GameEconomy.MAX_LIVES)
            val newAnchor = if (newLives >= GameEconomy.MAX_LIVES) {
                0L
            } else {
                anchor + gained * GameEconomy.LIFE_REGEN_INTERVAL_MS
            }
            val updated = current.copy(lives = newLives, lastLifeLossEpochMs = newAnchor)
            dao.upsertPlayerState(updated)
            updated
        } else if (current.lastLifeLossEpochMs <= 0L) {
            val updated = current.copy(lastLifeLossEpochMs = anchor)
            dao.upsertPlayerState(updated)
            updated
        } else {
            current
        }
    }

    suspend fun consumeLife(): PlayerStateEntity {
        val current = refreshRegeneratedLives()
        if (current.lives <= 0) return current
        val newLives = current.lives - 1
        val anchor = if (current.lives >= GameEconomy.MAX_LIVES) {
            System.currentTimeMillis()
        } else {
            current.lastLifeLossEpochMs
        }
        val updated = current.copy(lives = newLives, lastLifeLossEpochMs = anchor)
        dao.upsertPlayerState(updated)
        return updated
    }

    suspend fun refillLivesWithCoins(): Boolean {
        val current = refreshRegeneratedLives()
        if (current.lives >= GameEconomy.MAX_LIVES) return false
        if (current.coins < GameEconomy.REFILL_LIVES_COST) return false
        dao.upsertPlayerState(
            current.copy(
                coins = current.coins - GameEconomy.REFILL_LIVES_COST,
                lives = GameEconomy.MAX_LIVES,
                lastLifeLossEpochMs = 0L,
            )
        )
        return true
    }

    suspend fun spendCoinsForContinue(): Boolean {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        if (current.coins < GameEconomy.CONTINUE_MOVES_COST) return false
        dao.upsertPlayerState(current.copy(coins = current.coins - GameEconomy.CONTINUE_MOVES_COST))
        return true
    }

    suspend fun buyBooster(type: BoosterType): Boolean {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        if (current.coins < type.priceCoins) return false
        val updated = when (type) {
            BoosterType.HAMMER -> current.copy(coins = current.coins - type.priceCoins, hammers = current.hammers + 1)
            BoosterType.SHUFFLE -> current.copy(coins = current.coins - type.priceCoins, shuffles = current.shuffles + 1)
            BoosterType.EXTRA_MOVES -> current.copy(coins = current.coins - type.priceCoins, extraMovesBoosters = current.extraMovesBoosters + 1)
            BoosterType.COLOR_BOMB -> current.copy(coins = current.coins - type.priceCoins, colorBombBoosters = current.colorBombBoosters + 1)
        }
        dao.upsertPlayerState(updated)
        return true
    }

    suspend fun consumeBooster(type: BoosterType): Boolean {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        val updated = when (type) {
            BoosterType.HAMMER -> if (current.hammers > 0) current.copy(hammers = current.hammers - 1) else return false
            BoosterType.SHUFFLE -> if (current.shuffles > 0) current.copy(shuffles = current.shuffles - 1) else return false
            BoosterType.EXTRA_MOVES -> if (current.extraMovesBoosters > 0) current.copy(extraMovesBoosters = current.extraMovesBoosters - 1) else return false
            BoosterType.COLOR_BOMB -> if (current.colorBombBoosters > 0) current.copy(colorBombBoosters = current.colorBombBoosters - 1) else return false
        }
        dao.upsertPlayerState(updated)
        return true
    }

    suspend fun recordVictory(levelId: Int, score: Int, stars: Int): Int {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        val existing = dao.getLevelProgress(levelId)
        val firstClear = existing == null || !existing.completed
        val coinReward = (if (firstClear) 40 else 15) + stars * 15 + (levelId * 2)

        val updatedProgress = LevelProgressEntity(
            levelId = levelId,
            bestScore = maxOf(existing?.bestScore ?: 0, score),
            stars = maxOf(existing?.stars ?: 0, stars),
            completed = true,
        )
        dao.upsertLevelProgress(updatedProgress)

        val nextUnlocked = (levelId + 1).coerceAtMost(GameEconomy.TOTAL_LEVELS)
        dao.upsertPlayerState(
            current.copy(
                coins = current.coins + coinReward,
                highestUnlockedLevel = maxOf(current.highestUnlockedLevel, nextUnlocked),
            )
        )
        return coinReward
    }

    fun canClaimDailyReward(state: PlayerStateEntity): Boolean {
        return state.lastDailyClaimEpochDay < GameEconomy.currentEpochDay()
    }

    fun getCurrentStreakDay(state: PlayerStateEntity): Int {
        val today = GameEconomy.currentEpochDay()
        if (state.lastDailyClaimEpochDay < 0L) return 1
        val diff = today - state.lastDailyClaimEpochDay
        return when {
            diff == 0L -> state.dailyStreakDay
            diff == 1L -> (state.dailyStreakDay % 7) + 1
            else -> 1
        }
    }

    suspend fun claimDailyReward(): DailyRewardSpec? {
        val current = refreshRegeneratedLives()
        val today = GameEconomy.currentEpochDay()
        if (current.lastDailyClaimEpochDay >= today) return null

        val day = getCurrentStreakDay(current)
        val spec = GameEconomy.DAILY_REWARDS.first { it.day == day }
        dao.upsertPlayerState(
            current.copy(
                coins = current.coins + spec.coins,
                hammers = current.hammers + spec.hammers,
                shuffles = current.shuffles + spec.shuffles,
                extraMovesBoosters = current.extraMovesBoosters + spec.extraMoves,
                colorBombBoosters = current.colorBombBoosters + spec.colorBombs,
                lives = if (spec.refillLives) GameEconomy.MAX_LIVES else current.lives,
                lastLifeLossEpochMs = if (spec.refillLives) 0L else current.lastLifeLossEpochMs,
                dailyStreakDay = day,
                lastDailyClaimEpochDay = today,
            )
        )
        return spec
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        dao.upsertPlayerState(current.copy(sfxEnabled = enabled))
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        dao.upsertPlayerState(current.copy(musicEnabled = enabled))
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        dao.upsertPlayerState(current.copy(hapticsEnabled = enabled))
    }

    suspend fun resetAllProgress() {
        val current = dao.getPlayerState() ?: PlayerStateEntity()
        dao.clearLevelProgress()
        dao.upsertPlayerState(
            PlayerStateEntity(
                sfxEnabled = current.sfxEnabled,
                musicEnabled = current.musicEnabled,
                hapticsEnabled = current.hapticsEnabled,
            )
        )
    }
}
