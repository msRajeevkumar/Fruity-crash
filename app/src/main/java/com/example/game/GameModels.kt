package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.BlueberryBlue
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.LemonBright
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.StrawberryRed

const val BOARD_SIZE = 8

enum class FruitType(val displayName: String, val particleColor: Color) {
    STRAWBERRY("Berry", StrawberryRed),
    ORANGE("Orange", OrangeBright),
    LEMON("Lemon", LemonBright),
    APPLE("Apple", AppleGreen),
    BLUEBERRY("Blueberry", BlueberryBlue),
    GRAPE("Grape", GrapePurple),
}

enum class SpecialType {
    NONE,
    STRIPED_H,
    STRIPED_V,
    WRAPPED,
    COLOR_BOMB,
}

data class Tile(
    val id: Long,
    val fruit: FruitType,
    val special: SpecialType = SpecialType.NONE,
)

data class CellPos(val row: Int, val col: Int)

sealed interface LevelObjective {
    val target: Int

    data class CollectFruit(val fruit: FruitType, override val target: Int) : LevelObjective
    data class ClearJelly(override val target: Int) : LevelObjective
    data class ReachScore(override val target: Int) : LevelObjective
}

data class LevelConfig(
    val id: Int,
    val name: String,
    val zoneName: String,
    val moves: Int,
    val fruitCount: Int,
    val star1: Int,
    val star2: Int,
    val star3: Int,
    val objectives: List<LevelObjective>,
    val mask: List<List<Boolean>>,
    val jelly: List<List<Int>>,
) {
    fun isPlayable(r: Int, c: Int): Boolean =
        r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE && mask[r][c]
}

sealed interface BlastEffect {
    val id: Long

    data class Burst(
        override val id: Long,
        val row: Int,
        val col: Int,
        val color: Color,
        val count: Int = 10,
    ) : BlastEffect

    data class Beam(
        override val id: Long,
        val row: Int,
        val col: Int,
        val horizontal: Boolean,
        val color: Color,
    ) : BlastEffect

    data class Shockwave(
        override val id: Long,
        val row: Int,
        val col: Int,
        val color: Color,
    ) : BlastEffect

    data class Lightning(
        override val id: Long,
        val fromRow: Int,
        val fromCol: Int,
        val toRow: Int,
        val toCol: Int,
        val color: Color,
    ) : BlastEffect
}

data class FloatingLabel(
    val id: Long,
    val row: Float,
    val col: Float,
    val text: String,
    val color: Color,
    val isLarge: Boolean = false,
)

enum class AppScreen {
    HOME,
    LEVEL_MAP,
    PLAYING,
}

enum class ActiveOverlay {
    NONE,
    LEVEL_PREVIEW,
    DAILY_REWARD,
    SHOP,
    SETTINGS,
    PAUSE,
    VICTORY,
    GAME_OVER,
    NO_LIVES,
    HOW_TO_PLAY,
}
