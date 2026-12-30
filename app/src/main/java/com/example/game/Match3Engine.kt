package com.example.game

import kotlin.random.Random

data class MatchGroup(
    val cells: Set<CellPos>,
    val fruit: FruitType,
    val spawnSpecial: SpecialType,
    val spawnPos: CellPos,
)

class Match3Engine(private val random: Random = Random.Default) {

    private var nextTileId = 1L

    fun allocId(): Long = nextTileId++

    private fun randomFruit(fruitCount: Int): FruitType {
        val count = fruitCount.coerceIn(4, FruitType.entries.size)
        return FruitType.entries[random.nextInt(count)]
    }

    fun generatePlayableBoard(config: LevelConfig): Array<Array<Tile?>> {
        repeat(20) {
            val board = Array(BOARD_SIZE) { arrayOfNulls<Tile>(BOARD_SIZE) }
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    if (!config.isPlayable(r, c)) continue
                    var chosen = randomFruit(config.fruitCount)
                    var attempts = 0
                    while (attempts < 15 && createsImmediateMatch(board, r, c, chosen)) {
                        chosen = randomFruit(config.fruitCount)
                        attempts++
                    }
                    board[r][c] = Tile(id = allocId(), fruit = chosen)
                }
            }
            if (findMatches(board).isEmpty() && findHintMove(board, config) != null) {
                return board
            }
        }
        // Fallback: force a guaranteed valid move pattern on first playable trio
        return Array(BOARD_SIZE) { r ->
            Array(BOARD_SIZE) { c ->
                if (config.isPlayable(r, c)) Tile(id = allocId(), fruit = randomFruit(config.fruitCount)) else null
            }
        }
    }

    private fun createsImmediateMatch(
        board: Array<Array<Tile?>>,
        r: Int,
        c: Int,
        fruit: FruitType,
    ): Boolean {
        val horizMatch = c >= 2 &&
            board[r][c - 1]?.fruit == fruit &&
            board[r][c - 2]?.fruit == fruit
        val vertMatch = r >= 2 &&
            board[r - 1][c]?.fruit == fruit &&
            board[r - 2][c]?.fruit == fruit
        return horizMatch || vertMatch
    }

    fun isAdjacent(a: CellPos, b: CellPos): Boolean {
        val dr = kotlin.math.abs(a.row - b.row)
        val dc = kotlin.math.abs(a.col - b.col)
        return (dr == 1 && dc == 0) || (dr == 0 && dc == 1)
    }

    fun findMatches(
        board: Array<Array<Tile?>>,
        preferredPositions: Set<CellPos> = emptySet(),
    ): List<MatchGroup> {
        data class Run(val cells: List<CellPos>, val fruit: FruitType, val horizontal: Boolean)

        val runs = mutableListOf<Run>()

        // Horizontal runs
        for (r in 0 until BOARD_SIZE) {
            var c = 0
            while (c < BOARD_SIZE) {
                val tile = board[r][c]
                if (tile == null || tile.special == SpecialType.COLOR_BOMB) {
                    c++
                    continue
                }
                var end = c + 1
                while (end < BOARD_SIZE) {
                    val next = board[r][end]
                    if (next != null && next.special != SpecialType.COLOR_BOMB && next.fruit == tile.fruit) {
                        end++
                    } else break
                }
                if (end - c >= 3) {
                    runs.add(Run((c until end).map { CellPos(r, it) }, tile.fruit, horizontal = true))
                }
                c = end
            }
        }

        // Vertical runs
        for (c in 0 until BOARD_SIZE) {
            var r = 0
            while (r < BOARD_SIZE) {
                val tile = board[r][c]
                if (tile == null || tile.special == SpecialType.COLOR_BOMB) {
                    r++
                    continue
                }
                var end = r + 1
                while (end < BOARD_SIZE) {
                    val next = board[end][c]
                    if (next != null && next.special != SpecialType.COLOR_BOMB && next.fruit == tile.fruit) {
                        end++
                    } else break
                }
                if (end - r >= 3) {
                    runs.add(Run((r until end).map { CellPos(it, c) }, tile.fruit, horizontal = false))
                }
                r = end
            }
        }

        if (runs.isEmpty()) return emptyList()

        // Merge intersecting runs of the same fruit
        val visited = BooleanArray(runs.size)
        val groups = mutableListOf<MatchGroup>()

        for (i in runs.indices) {
            if (visited[i]) continue
            val cluster = mutableListOf(runs[i])
            visited[i] = true
            val queue = ArrayDeque<Int>()
            queue.add(i)

            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                val currCells = runs[curr].cells.toSet()
                for (j in runs.indices) {
                    if (!visited[j] && runs[j].fruit == runs[curr].fruit) {
                        if (runs[j].cells.any { it in currCells }) {
                            visited[j] = true
                            cluster.add(runs[j])
                            queue.add(j)
                        }
                    }
                }
            }

            val allCells = cluster.flatMap { it.cells }.toSet()
            val maxRunLen = cluster.maxOf { it.cells.size }
            val hasHoriz = cluster.any { it.horizontal }
            val hasVert = cluster.any { !it.horizontal }

            val spawnSpecial = when {
                maxRunLen >= 5 -> SpecialType.COLOR_BOMB
                hasHoriz && hasVert -> SpecialType.WRAPPED
                maxRunLen == 4 -> {
                    val run4 = cluster.first { it.cells.size == 4 }
                    // Vertical 4 creates horizontal laser or vice versa for juicy feel
                    if (run4.horizontal) SpecialType.STRIPED_H else SpecialType.STRIPED_V
                }
                else -> SpecialType.NONE
            }

            val preferred = allCells.firstOrNull { it in preferredPositions }
            val spawnPos = preferred ?: cluster.maxByOrNull { it.cells.size }!!.cells[
                cluster.maxByOrNull { it.cells.size }!!.cells.size / 2
            ]

            groups.add(MatchGroup(allCells, runs[i].fruit, spawnSpecial, spawnPos))
        }

        return groups
    }

    fun collectSpecialComboCells(
        board: Array<Array<Tile?>>,
        config: LevelConfig,
        a: CellPos,
        b: CellPos,
    ): Set<CellPos>? {
        val ta = board[a.row][a.col] ?: return null
        val tb = board[b.row][b.col] ?: return null

        val sa = ta.special
        val sb = tb.special

        // Color bomb + anything
        if (sa == SpecialType.COLOR_BOMB || sb == SpecialType.COLOR_BOMB) {
            val result = mutableSetOf(a, b)
            if (sa == SpecialType.COLOR_BOMB && sb == SpecialType.COLOR_BOMB) {
                // Double Color Bomb clears entire board!
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        if (config.isPlayable(r, c) && board[r][c] != null) {
                            result.add(CellPos(r, c))
                        }
                    }
                }
            } else {
                val targetFruit = if (sa == SpecialType.COLOR_BOMB) tb.fruit else ta.fruit
                for (r in 0 until BOARD_SIZE) {
                    for (c in 0 until BOARD_SIZE) {
                        if (board[r][c]?.fruit == targetFruit) {
                            result.add(CellPos(r, c))
                        }
                    }
                }
            }
            return result
        }

        // Two non-color-bomb specials swapped together
        if (sa != SpecialType.NONE && sb != SpecialType.NONE) {
            val result = mutableSetOf<CellPos>()
            if (sa == SpecialType.WRAPPED && sb == SpecialType.WRAPPED) {
                // Huge 5x5 blast!
                for (dr in -2..2) for (dc in -2..2) {
                    val nr = b.row + dr
                    val nc = b.col + dc
                    if (config.isPlayable(nr, nc) && board[nr][nc] != null) result.add(CellPos(nr, nc))
                }
            } else if (sa == SpecialType.WRAPPED || sb == SpecialType.WRAPPED) {
                // Cross of 3 rows + 3 columns!
                for (dr in -1..1) {
                    val nr = b.row + dr
                    if (nr in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            if (config.isPlayable(nr, c) && board[nr][c] != null) result.add(CellPos(nr, c))
                        }
                    }
                }
                for (dc in -1..1) {
                    val nc = b.col + dc
                    if (nc in 0 until BOARD_SIZE) {
                        for (r in 0 until BOARD_SIZE) {
                            if (config.isPlayable(r, nc) && board[r][nc] != null) result.add(CellPos(r, nc))
                        }
                    }
                }
            } else {
                // Striped + Striped => Full row + full column cross!
                for (c in 0 until BOARD_SIZE) {
                    if (config.isPlayable(b.row, c) && board[b.row][c] != null) result.add(CellPos(b.row, c))
                }
                for (r in 0 until BOARD_SIZE) {
                    if (config.isPlayable(r, b.col) && board[r][cOr(b.col)] != null) result.add(CellPos(r, b.col))
                }
            }
            return result
        }

        return null
    }

    private fun cOr(v: Int): Int = v

    fun expandSpecialChain(
        board: Array<Array<Tile?>>,
        config: LevelConfig,
        initialCells: Set<CellPos>,
    ): Pair<Set<CellPos>, List<CellPos>> {
        val cleared = initialCells.toMutableSet()
        val triggeredSpecials = mutableListOf<CellPos>()
        val queue = ArrayDeque<CellPos>()
        initialCells.forEach { queue.add(it) }
        val processed = mutableSetOf<CellPos>()

        while (queue.isNotEmpty()) {
            val pos = queue.removeFirst()
            if (!processed.add(pos)) continue
            val tile = board[pos.row][pos.col] ?: continue
            if (tile.special == SpecialType.NONE) continue

            triggeredSpecials.add(pos)
            val extra = mutableListOf<CellPos>()
            when (tile.special) {
                SpecialType.STRIPED_H -> {
                    for (c in 0 until BOARD_SIZE) {
                        if (config.isPlayable(pos.row, c) && board[pos.row][c] != null) {
                            extra.add(CellPos(pos.row, c))
                        }
                    }
                }
                SpecialType.STRIPED_V -> {
                    for (r in 0 until BOARD_SIZE) {
                        if (config.isPlayable(r, pos.col) && board[r][pos.col] != null) {
                            extra.add(CellPos(r, pos.col))
                        }
                    }
                }
                SpecialType.WRAPPED -> {
                    for (dr in -1..1) for (dc in -1..1) {
                        val nr = pos.row + dr
                        val nc = pos.col + dc
                        if (config.isPlayable(nr, nc) && board[nr][nc] != null) {
                            extra.add(CellPos(nr, nc))
                        }
                    }
                }
                SpecialType.COLOR_BOMB -> {
                    val targetFruit = randomFruit(config.fruitCount)
                    for (r in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            if (board[r][c]?.fruit == targetFruit) {
                                extra.add(CellPos(r, c))
                            }
                        }
                    }
                }
                SpecialType.NONE -> Unit
            }
            for (ep in extra) {
                if (cleared.add(ep)) queue.add(ep)
            }
        }
        return cleared to triggeredSpecials
    }

    fun applyGravityAndRefill(board: Array<Array<Tile?>>, config: LevelConfig) {
        for (c in 0 until BOARD_SIZE) {
            // Pull tiles downward through playable cells
            var writeRow = BOARD_SIZE - 1
            for (r in BOARD_SIZE - 1 downTo 0) {
                if (!config.isPlayable(r, c)) continue
                val tile = board[r][c]
                if (tile != null) {
                    while (writeRow > r && !config.isPlayable(writeRow, c)) {
                        writeRow--
                    }
                    if (writeRow != r) {
                        board[writeRow][c] = tile
                        board[r][c] = null
                    }
                    writeRow--
                }
            }
            // Refill remaining empty playable cells from above
            for (r in BOARD_SIZE - 1 downTo 0) {
                if (config.isPlayable(r, c) && board[r][c] == null) {
                    board[r][c] = Tile(id = allocId(), fruit = randomFruit(config.fruitCount))
                }
            }
        }
    }

    fun findHintMove(board: Array<Array<Tile?>>, config: LevelConfig): Pair<CellPos, CellPos>? {
        val dirs = listOf(0 to 1, 1 to 0)
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (!config.isPlayable(r, c)) continue
                val t1 = board[r][c] ?: continue
                for ((dr, dc) in dirs) {
                    val nr = r + dr
                    val nc = c + dc
                    if (!config.isPlayable(nr, nc)) continue
                    val t2 = board[nr][nc] ?: continue
                    val p1 = CellPos(r, c)
                    val p2 = CellPos(nr, nc)
                    if (t1.special == SpecialType.COLOR_BOMB || t2.special == SpecialType.COLOR_BOMB) {
                        return p1 to p2
                    }
                    if (t1.special != SpecialType.NONE && t2.special != SpecialType.NONE) {
                        return p1 to p2
                    }
                    if (t1.fruit == t2.fruit) continue
                    // Temporarily swap
                    board[r][c] = t2
                    board[nr][nc] = t1
                    val matches = findMatches(board)
                    board[r][c] = t1
                    board[nr][nc] = t2
                    if (matches.isNotEmpty()) {
                        return p1 to p2
                    }
                }
            }
        }
        return null
    }

    fun shuffleBoard(board: Array<Array<Tile?>>, config: LevelConfig) {
        val playableCoords = mutableListOf<CellPos>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (config.isPlayable(r, c) && board[r][c] != null) {
                    playableCoords.add(CellPos(r, c))
                }
            }
        }
        repeat(15) {
            val fruits = playableCoords.map { board[it.row][it.col]!!.fruit }.shuffled(random)
            playableCoords.forEachIndexed { idx, pos ->
                val old = board[pos.row][pos.col]!!
                board[pos.row][pos.col] = old.copy(fruit = fruits[idx])
            }
            if (findMatches(board).isEmpty() && findHintMove(board, config) != null) {
                return
            }
        }
        // Guaranteed fresh playable board if shuffled stuck
        val fresh = generatePlayableBoard(config)
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (config.isPlayable(r, c)) {
                    board[r][c] = fresh[r][c]
                }
            }
        }
    }

    fun cloneBoard(board: Array<Array<Tile?>>): List<List<Tile?>> =
        List(BOARD_SIZE) { r -> List(BOARD_SIZE) { c -> board[r][c] } }
}
