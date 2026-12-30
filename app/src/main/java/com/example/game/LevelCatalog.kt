package com.example.game

object LevelCatalog {

    private fun fullMask(): List<List<Boolean>> =
        List(BOARD_SIZE) { List(BOARD_SIZE) { true } }

    private fun cornerCutMask(): List<List<Boolean>> =
        List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                val isCorner = (r == 0 || r == 7) && (c == 0 || c == 7)
                !isCorner
            }
        }

    private fun diamondMask(): List<List<Boolean>> =
        List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                val dr = kotlin.math.abs(r - 3.5f)
                val dc = kotlin.math.abs(c - 3.5f)
                dr + dc <= 5.5f
            }
        }

    private fun centerHoleMask(): List<List<Boolean>> =
        List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                !(r in 3..4 && c in 3..4)
            }
        }

    private fun hourglassMask(): List<List<Boolean>> =
        List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                !((r == 3 || r == 4) && (c == 0 || c == 7))
            }
        }

    private fun emptyJelly(): List<List<Int>> =
        List(BOARD_SIZE) { List(BOARD_SIZE) { 0 } }

    private fun jellyBox(rRange: IntRange, cRange: IntRange, layers: Int = 1, mask: List<List<Boolean>>): List<List<Int>> =
        List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                if (mask[r][c] && r in rRange && c in cRange) layers else 0
            }
        }

    private fun jellyChecker(layers: Int = 1, mask: List<List<Boolean>>): List<List<Int>> =
        List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                if (mask[r][c] && r in 1..6 && c in 1..6 && (r + c) % 2 == 0) layers else 0
            }
        }

    private fun countJelly(grid: List<List<Int>>): Int =
        grid.sumOf { row -> row.count { it > 0 } }

    val levels: List<LevelConfig> by lazy {
        val full = fullMask()
        val corners = cornerCutMask()
        val diamond = diamondMask()
        val hole = centerHoleMask()
        val hourglass = hourglassMask()

        val j1 = jellyBox(2..5, 2..5, 1, full)
        val j2 = jellyBox(2..5, 1..6, 1, corners)
        val j3 = jellyBox(1..6, 2..5, 1, hourglass)
        val j4 = jellyChecker(1, full)
        val j5 = jellyBox(2..5, 2..5, 2, hole)
        val j6 = jellyChecker(2, corners)
        val j7 = jellyBox(1..6, 1..6, 1, diamond)
        val j8 = List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                if (!corners[r][c]) 0
                else if (r in 2..5 && c in 2..5) 2
                else if (r in 1..6 && c in 1..6) 1
                else 0
            }
        }

        listOf(
            // Zone 1: Strawberry Meadow
            LevelConfig(1, "Sweet Start", "Strawberry Meadow", 18, 4, 800, 1500, 2400,
                listOf(LevelObjective.ReachScore(800)), full, emptyJelly()),
            LevelConfig(2, "Berry Patch", "Strawberry Meadow", 20, 4, 1200, 2200, 3400,
                listOf(LevelObjective.CollectFruit(FruitType.STRAWBERRY, 14), LevelObjective.CollectFruit(FruitType.LEMON, 14)),
                full, emptyJelly()),
            LevelConfig(3, "Frosty Square", "Strawberry Meadow", 22, 4, 1500, 2600, 3900,
                listOf(LevelObjective.ClearJelly(countJelly(j1))), full, j1),
            LevelConfig(4, "Sunny Mix", "Strawberry Meadow", 22, 5, 1800, 3000, 4500,
                listOf(LevelObjective.CollectFruit(FruitType.ORANGE, 18), LevelObjective.CollectFruit(FruitType.APPLE, 18)),
                corners, emptyJelly()),
            LevelConfig(5, "Meadow Twist", "Strawberry Meadow", 24, 5, 2200, 3600, 5200,
                listOf(LevelObjective.ClearJelly(countJelly(j2)), LevelObjective.CollectFruit(FruitType.STRAWBERRY, 14)),
                corners, j2),

            // Zone 2: Citrus Grove
            LevelConfig(6, "Zesty Splash", "Citrus Grove", 22, 5, 2500, 4000, 5800,
                listOf(LevelObjective.ReachScore(2500), LevelObjective.CollectFruit(FruitType.LEMON, 20)),
                full, emptyJelly()),
            LevelConfig(7, "Grove Gate", "Citrus Grove", 24, 5, 2600, 4200, 6200,
                listOf(LevelObjective.ClearJelly(countJelly(j3))), hourglass, j3),
            LevelConfig(8, "Checker Treat", "Citrus Grove", 25, 5, 2800, 4500, 6500,
                listOf(LevelObjective.ClearJelly(countJelly(j4))), full, j4),
            LevelConfig(9, "Citrus Ring", "Citrus Grove", 24, 5, 3000, 4800, 6800,
                listOf(LevelObjective.CollectFruit(FruitType.ORANGE, 22), LevelObjective.CollectFruit(FruitType.BLUEBERRY, 22)),
                hole, emptyJelly()),
            LevelConfig(10, "Golden Harvest", "Citrus Grove", 26, 5, 3400, 5200, 7400,
                listOf(LevelObjective.ClearJelly(countJelly(j5)), LevelObjective.ReachScore(3400)),
                hole, j5),

            // Zone 3: Berry Lagoon
            LevelConfig(11, "Lagoon Jewel", "Berry Lagoon", 25, 5, 3600, 5600, 7800,
                listOf(LevelObjective.ClearJelly(countJelly(j7))), diamond, j7),
            LevelConfig(12, "Blueberry Wave", "Berry Lagoon", 24, 6, 3800, 5800, 8200,
                listOf(LevelObjective.CollectFruit(FruitType.BLUEBERRY, 24), LevelObjective.CollectFruit(FruitType.GRAPE, 20)),
                full, emptyJelly()),
            LevelConfig(13, "Double Frost", "Berry Lagoon", 26, 5, 4000, 6200, 8600,
                listOf(LevelObjective.ClearJelly(countJelly(j6))), corners, j6),
            LevelConfig(14, "Apple Breeze", "Berry Lagoon", 25, 6, 4200, 6400, 9000,
                listOf(LevelObjective.CollectFruit(FruitType.APPLE, 24), LevelObjective.CollectFruit(FruitType.STRAWBERRY, 24)),
                hourglass, emptyJelly()),
            LevelConfig(15, "Berry Cascade", "Berry Lagoon", 27, 6, 4600, 7000, 9800,
                listOf(LevelObjective.ClearJelly(countJelly(j8))), corners, j8),

            // Zone 4: Rainbow Orchard
            LevelConfig(16, "Prism Path", "Rainbow Orchard", 26, 6, 4800, 7400, 10400,
                listOf(LevelObjective.ReachScore(4800), LevelObjective.CollectFruit(FruitType.GRAPE, 26)),
                diamond, emptyJelly()),
            LevelConfig(17, "Frost Citadel", "Rainbow Orchard", 28, 6, 5000, 7600, 10800,
                listOf(LevelObjective.ClearJelly(countJelly(j5)), LevelObjective.CollectFruit(FruitType.LEMON, 22)),
                hole, j5),
            LevelConfig(18, "Orchard Party", "Rainbow Orchard", 27, 6, 5200, 8000, 11200,
                listOf(LevelObjective.CollectFruit(FruitType.STRAWBERRY, 22), LevelObjective.CollectFruit(FruitType.ORANGE, 22), LevelObjective.CollectFruit(FruitType.BLUEBERRY, 22)),
                full, emptyJelly()),
            LevelConfig(19, "Starlight Jam", "Rainbow Orchard", 28, 6, 5600, 8500, 12000,
                listOf(LevelObjective.ClearJelly(countJelly(j6)), LevelObjective.ReachScore(5600)),
                corners, j6),
            LevelConfig(20, "Rainbow Finale", "Rainbow Orchard", 30, 6, 6500, 9800, 14000,
                listOf(LevelObjective.ClearJelly(countJelly(j8)), LevelObjective.CollectFruit(FruitType.GRAPE, 24), LevelObjective.ReachScore(6500)),
                corners, j8),
        )
    }

    fun getLevel(id: Int): LevelConfig =
        levels.firstOrNull { it.id == id } ?: levels.first()
}
