package com.example.game

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.data.BoosterType
import com.example.data.DailyRewardSpec
import com.example.data.GameEconomy
import com.example.data.GameRepository
import com.example.data.LevelProgressEntity
import com.example.data.PlayerStateEntity
import com.example.ui.theme.BerryPink
import com.example.ui.theme.MintPop
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SunnyGold
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BoardUiState(
    val level: LevelConfig = LevelCatalog.getLevel(1),
    val board: List<List<Tile?>> = emptyList(),
    val jelly: List<List<Int>> = emptyList(),
    val score: Int = 0,
    val movesLeft: Int = 20,
    val comboCount: Int = 0,
    val collectedFruits: Map<FruitType, Int> = emptyMap(),
    val jellyRemaining: Int = 0,
    val selectedCell: CellPos? = null,
    val activeBooster: BoosterType? = null,
    val hintCells: Set<CellPos> = emptySet(),
    val isBusy: Boolean = false,
    val effects: List<BlastEffect> = emptyList(),
    val labels: List<FloatingLabel> = emptyList(),
    val shakeTick: Int = 0,
    val lastCoinsEarned: Int = 0,
    val lastStarsEarned: Int = 0,
    val isNewBestScore: Boolean = false,
) {
    fun objectiveProgress(obj: LevelObjective): Pair<Int, Int> = when (obj) {
        is LevelObjective.CollectFruit -> (collectedFruits[obj.fruit] ?: 0).coerceAtMost(obj.target) to obj.target
        is LevelObjective.ClearJelly -> {
            val total = level.jelly.sumOf { row -> row.count { it > 0 } }
            (total - jellyRemaining).coerceAtLeast(0).coerceAtMost(obj.target) to obj.target
        }
        is LevelObjective.ReachScore -> score.coerceAtMost(obj.target) to obj.target
    }

    fun allObjectivesComplete(): Boolean = level.objectives.all { obj ->
        val (done, target) = objectiveProgress(obj)
        done >= target
    }

    fun earnedStars(): Int = when {
        score >= level.star3 -> 3
        score >= level.star2 -> 2
        score >= level.star1 -> 1
        allObjectivesComplete() -> 1
        else -> 0
    }
}

data class GameUiState(
    val screen: AppScreen = AppScreen.HOME,
    val overlay: ActiveOverlay = ActiveOverlay.NONE,
    val previewLevelId: Int = 1,
    val game: BoardUiState = BoardUiState(),
    val lastDailyClaimed: DailyRewardSpec? = null,
    val lifeCountdownText: String = "",
    val toastMessage: String? = null,
    val showResetConfirm: Boolean = false,
)

class GameViewModel(
    private val repository: GameRepository,
    val soundManager: SoundManager,
) : ViewModel() {

    private val engine = Match3Engine()
    private var rawBoard: Array<Array<Tile?>> = Array(BOARD_SIZE) { arrayOfNulls(BOARD_SIZE) }
    private var rawJelly: Array<IntArray> = Array(BOARD_SIZE) { IntArray(BOARD_SIZE) }

    private var nextEffectId = 1L
    private var hintJob: Job? = null
    private var toastJob: Job? = null
    private var cascadeJob: Job? = null
    private var lifeDeductedForCurrentRun = false

    val playerState: StateFlow<PlayerStateEntity> = repository.playerState
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayerStateEntity())

    val levelProgressMap: StateFlow<Map<Int, LevelProgressEntity>> = repository.levelProgressMap
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.playerState.collect { state ->
                soundManager.updateSettings(
                    sfx = state.sfxEnabled,
                    music = state.musicEnabled,
                    haptics = state.hapticsEnabled
                )
            }
        }
        startLifeCountdownLoop()
    }

    private fun startLifeCountdownLoop() {
        viewModelScope.launch {
            while (true) {
                val state = repository.refreshRegeneratedLives()
                val text = if (state.lives >= GameEconomy.MAX_LIVES) {
                    "FULL"
                } else {
                    val elapsed = (System.currentTimeMillis() - state.lastLifeLossEpochMs).coerceAtLeast(0L)
                    val remainingMs = (GameEconomy.LIFE_REGEN_INTERVAL_MS - elapsed).coerceAtLeast(0L)
                    val mins = (remainingMs / 60_000L).toInt()
                    val secs = ((remainingMs % 60_000L) / 1000L).toInt()
                    "%d:%02d".format(mins, secs)
                }
                _uiState.update { it.copy(lifeCountdownText = text) }
                delay(1000L)
            }
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2100L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    fun canClaimDaily(): Boolean = repository.canClaimDailyReward(playerState.value)

    fun currentDailyStreakDay(): Int = repository.getCurrentStreakDay(playerState.value)

    // Navigation & overlays
    fun openLevelMap() {
        soundManager.playClick()
        cancelGameplayLoops()
        _uiState.update { it.copy(screen = AppScreen.LEVEL_MAP, overlay = ActiveOverlay.NONE) }
    }

    fun goHome() {
        soundManager.playClick()
        cancelGameplayLoops()
        _uiState.update { it.copy(screen = AppScreen.HOME, overlay = ActiveOverlay.NONE) }
    }

    fun openOverlay(overlay: ActiveOverlay) {
        soundManager.playClick()
        _uiState.update { it.copy(overlay = overlay, lastDailyClaimed = null) }
    }

    fun closeOverlay() {
        soundManager.playClick()
        _uiState.update { it.copy(overlay = ActiveOverlay.NONE, showResetConfirm = false) }
    }

    fun openLevelPreview(levelId: Int) {
        soundManager.playClick()
        if (levelId > playerState.value.highestUnlockedLevel) {
            showToast("Clear Level ${levelId - 1} to unlock!")
            return
        }
        _uiState.update { it.copy(previewLevelId = levelId, overlay = ActiveOverlay.LEVEL_PREVIEW) }
    }

    fun playNextUnlockedLevel() {
        val nextId = playerState.value.highestUnlockedLevel.coerceIn(1, GameEconomy.TOTAL_LEVELS)
        openLevelPreview(nextId)
    }

    fun startLevel(levelId: Int) {
        soundManager.playClick()
        viewModelScope.launch {
            val state = repository.refreshRegeneratedLives()
            if (state.lives <= 0) {
                _uiState.update { it.copy(overlay = ActiveOverlay.NO_LIVES) }
                return@launch
            }
            val config = LevelCatalog.getLevel(levelId)
            rawBoard = engine.generatePlayableBoard(config)
            rawJelly = Array(BOARD_SIZE) { r -> IntArray(BOARD_SIZE) { c -> config.jelly[r][c] } }
            lifeDeductedForCurrentRun = false

            val boardState = BoardUiState(
                level = config,
                board = engine.cloneBoard(rawBoard),
                jelly = rawJelly.map { it.toList() },
                score = 0,
                movesLeft = config.moves,
                jellyRemaining = countJellyRemaining(),
            )
            _uiState.update {
                it.copy(
                    screen = AppScreen.PLAYING,
                    overlay = ActiveOverlay.NONE,
                    game = boardState,
                )
            }
            scheduleHintTimer()
        }
    }

    fun quitCurrentLevelToMap() {
        soundManager.playClick()
        cancelGameplayLoops()
        viewModelScope.launch {
            if (!lifeDeductedForCurrentRun && _uiState.value.game.score > 0 && !_uiState.value.game.allObjectivesComplete()) {
                repository.consumeLife()
                lifeDeductedForCurrentRun = true
            }
            _uiState.update { it.copy(screen = AppScreen.LEVEL_MAP, overlay = ActiveOverlay.NONE) }
        }
    }

    fun restartCurrentLevel() {
        val id = _uiState.value.game.level.id
        cancelGameplayLoops()
        startLevel(id)
    }

    fun onBackPressed(): Boolean {
        val current = _uiState.value
        if (current.overlay != ActiveOverlay.NONE) {
            if (current.overlay == ActiveOverlay.VICTORY || current.overlay == ActiveOverlay.GAME_OVER) {
                openLevelMap()
            } else {
                closeOverlay()
            }
            return true
        }
        return when (current.screen) {
            AppScreen.PLAYING -> {
                openOverlay(ActiveOverlay.PAUSE)
                true
            }
            AppScreen.LEVEL_MAP -> {
                goHome()
                true
            }
            AppScreen.HOME -> false
        }
    }

    // Tile interaction
    fun onCellTapped(pos: CellPos) {
        val state = _uiState.value.game
        if (state.isBusy || _uiState.value.overlay != ActiveOverlay.NONE) return
        if (!state.level.isPlayable(pos.row, pos.col)) return
        if (rawBoard[pos.row][pos.col] == null) return

        val activeBooster = state.activeBooster
        if (activeBooster == BoosterType.HAMMER) {
            useHammerOn(pos)
            return
        }
        if (activeBooster == BoosterType.COLOR_BOMB) {
            useColorBombOn(pos)
            return
        }

        val selected = state.selectedCell
        if (selected == null) {
            soundManager.playClick()
            _uiState.update { it.copy(game = it.game.copy(selectedCell = pos, hintCells = emptySet())) }
        } else if (selected == pos) {
            _uiState.update { it.copy(game = it.game.copy(selectedCell = null)) }
        } else if (engine.isAdjacent(selected, pos)) {
            attemptSwap(selected, pos)
        } else {
            soundManager.playClick()
            _uiState.update { it.copy(game = it.game.copy(selectedCell = pos)) }
        }
    }

    fun onSwipeSwap(from: CellPos, to: CellPos) {
        val state = _uiState.value.game
        if (state.isBusy || _uiState.value.overlay != ActiveOverlay.NONE) return
        if (state.activeBooster != null) return
        if (!state.level.isPlayable(from.row, from.col) || !state.level.isPlayable(to.row, to.col)) return
        if (!engine.isAdjacent(from, to)) return
        attemptSwap(from, to)
    }

    private fun attemptSwap(a: CellPos, b: CellPos) {
        val tileA = rawBoard[a.row][a.col] ?: return
        val tileB = rawBoard[b.row][b.col] ?: return

        hintJob?.cancel()
        _uiState.update {
            it.copy(game = it.game.copy(isBusy = true, selectedCell = null, hintCells = emptySet()))
        }

        cascadeJob = viewModelScope.launch {
            soundManager.playSwap()
            rawBoard[a.row][a.col] = tileB
            rawBoard[b.row][b.col] = tileA
            _uiState.update { it.copy(game = it.game.copy(board = engine.cloneBoard(rawBoard))) }
            delay(130L)

            val config = _uiState.value.game.level
            // Check special-special or Color Bomb combo first!
            val specialComboCells = engine.collectSpecialComboCells(rawBoard, config, a, b)
            if (specialComboCells != null) {
                soundManager.playColorBomb()
                val newEffects = mutableListOf<BlastEffect>()
                if (tileA.special == SpecialType.COLOR_BOMB || tileB.special == SpecialType.COLOR_BOMB) {
                    val origin = if (tileA.special == SpecialType.COLOR_BOMB) b else a
                    for (cell in specialComboCells) {
                        if (cell != origin) {
                            newEffects.add(
                                BlastEffect.Lightning(
                                    id = nextEffectId++,
                                    fromRow = origin.row,
                                    fromCol = origin.col,
                                    toRow = cell.row,
                                    toCol = cell.col,
                                    color = rawBoard[cell.row][cell.col]?.fruit?.particleColor ?: SunnyGold
                                )
                            )
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        game = it.game.copy(
                            movesLeft = (it.game.movesLeft - 1).coerceAtLeast(0),
                            shakeTick = it.game.shakeTick + 1,
                        )
                    )
                }
                emitEffects(newEffects)
                clearCellsAndScore(specialComboCells, comboStep = 1, emptyList())
                delay(180L)
                engine.applyGravityAndRefill(rawBoard, config)
                _uiState.update { it.copy(game = it.game.copy(board = engine.cloneBoard(rawBoard))) }
                delay(170L)
                runCascadeLoop(startCombo = 2)
                return@launch
            }

            val matches = engine.findMatches(rawBoard, setOf(a, b))
            if (matches.isEmpty()) {
                // Revert invalid swap
                soundManager.playInvalid()
                rawBoard[a.row][a.col] = tileA
                rawBoard[b.row][b.col] = tileB
                _uiState.update {
                    it.copy(game = it.game.copy(board = engine.cloneBoard(rawBoard), isBusy = false))
                }
                scheduleHintTimer()
                return@launch
            }

            // Valid swap!
            _uiState.update {
                it.copy(game = it.game.copy(movesLeft = (it.game.movesLeft - 1).coerceAtLeast(0)))
            }
            resolveMatchGroupsAndCascade(matches, startCombo = 1)
        }
    }

    private suspend fun runCascadeLoop(startCombo: Int) {
        var combo = startCombo
        while (true) {
            val matches = engine.findMatches(rawBoard)
            if (matches.isEmpty()) break
            resolveMatchGroupsAndCascadeStep(matches, combo)
            combo++
            if (combo > 18) break
        }
        finalizeTurn()
    }

    private suspend fun resolveMatchGroupsAndCascade(initialMatches: List<MatchGroup>, startCombo: Int) {
        resolveMatchGroupsAndCascadeStep(initialMatches, startCombo)
        runCascadeLoop(startCombo + 1)
    }

    private suspend fun resolveMatchGroupsAndCascadeStep(matches: List<MatchGroup>, combo: Int) {
        val config = _uiState.value.game.level
        val allMatched = matches.flatMap { it.cells }.toSet()
        clearCellsAndScore(allMatched, comboStep = combo, spawnGroups = matches)
        delay(175L)
        engine.applyGravityAndRefill(rawBoard, config)
        _uiState.update { it.copy(game = it.game.copy(board = engine.cloneBoard(rawBoard))) }
        delay(165L)
    }

    private fun clearCellsAndScore(
        initialCells: Set<CellPos>,
        comboStep: Int,
        spawnGroups: List<MatchGroup>,
    ) {
        val config = _uiState.value.game.level
        val (expanded, triggeredSpecials) = engine.expandSpecialChain(rawBoard, config, initialCells)

        val effects = mutableListOf<BlastEffect>()
        val labels = mutableListOf<FloatingLabel>()
        val collectedDelta = mutableMapOf<FruitType, Int>()

        // Emit special beams & shockwaves
        var shouldShake = triggeredSpecials.isNotEmpty() || comboStep >= 3
        for (sp in triggeredSpecials) {
            val t = rawBoard[sp.row][sp.col] ?: continue
            when (t.special) {
                SpecialType.STRIPED_H -> {
                    soundManager.playStripedBlast()
                    effects.add(BlastEffect.Beam(nextEffectId++, sp.row, sp.col, true, t.fruit.particleColor))
                }
                SpecialType.STRIPED_V -> {
                    soundManager.playStripedBlast()
                    effects.add(BlastEffect.Beam(nextEffectId++, sp.row, sp.col, false, t.fruit.particleColor))
                }
                SpecialType.WRAPPED -> {
                    soundManager.playBombBlast()
                    effects.add(BlastEffect.Shockwave(nextEffectId++, sp.row, sp.col, t.fruit.particleColor))
                }
                SpecialType.COLOR_BOMB -> {
                    soundManager.playColorBomb()
                    shouldShake = true
                }
                SpecialType.NONE -> Unit
            }
        }

        val spawnsByPos = spawnGroups.filter { it.spawnSpecial != SpecialType.NONE }.associateBy { it.spawnPos }
        var jellyClearedCount = 0

        for (cell in expanded) {
            val tile = rawBoard[cell.row][cell.col]
            if (tile != null) {
                collectedDelta[tile.fruit] = (collectedDelta[tile.fruit] ?: 0) + 1
                effects.add(
                    BlastEffect.Burst(
                        id = nextEffectId++,
                        row = cell.row,
                        col = cell.col,
                        color = tile.fruit.particleColor,
                        count = if (triggeredSpecials.isNotEmpty()) 12 else 7,
                    )
                )
            }
            if (rawJelly[cell.row][cell.col] > 0) {
                rawJelly[cell.row][cell.col] -= 1
                jellyClearedCount++
            }
            val spawn = spawnsByPos[cell]
            if (spawn != null) {
                rawBoard[cell.row][cell.col] = Tile(
                    id = engine.allocId(),
                    fruit = spawn.fruit,
                    special = spawn.spawnSpecial
                )
            } else {
                rawBoard[cell.row][cell.col] = null
            }
        }

        val basePoints = expanded.size * 30 + jellyClearedCount * 60 + triggeredSpecials.size * 120
        val earned = (basePoints * (1.0 + (comboStep - 1) * 0.45)).toInt()

        if (triggeredSpecials.isEmpty()) {
            soundManager.playPop(comboStep)
        }

        // Floating score label at centroid
        if (expanded.isNotEmpty()) {
            val avgR = expanded.map { it.row }.average().toFloat()
            val avgC = expanded.map { it.col }.average().toFloat()
            labels.add(
                FloatingLabel(
                    id = nextEffectId++,
                    row = avgR,
                    col = avgC,
                    text = "+$earned",
                    color = if (comboStep >= 2) SunnyGold else Color.White,
                    isLarge = comboStep >= 2 || triggeredSpecials.isNotEmpty()
                )
            )
            val hypeWord = when {
                comboStep >= 5 -> "DIVINE! x$comboStep"
                comboStep == 4 -> "AMAZING! x4"
                comboStep == 3 -> "JUICY! x3"
                comboStep == 2 -> "SWEET!"
                expanded.size >= 5 -> "TASTY!"
                else -> null
            }
            if (hypeWord != null) {
                labels.add(
                    FloatingLabel(
                        id = nextEffectId++,
                        row = (avgR - 0.7f).coerceAtLeast(0.4f),
                        col = avgC,
                        text = hypeWord,
                        color = when {
                            comboStep >= 4 -> BerryPink
                            comboStep == 3 -> SkyTeal
                            else -> MintPop
                        },
                        isLarge = true
                    )
                )
            }
        }

        _uiState.update { ui ->
            val updatedCollected = ui.game.collectedFruits.toMutableMap()
            collectedDelta.forEach { (fruit, count) ->
                updatedCollected[fruit] = (updatedCollected[fruit] ?: 0) + count
            }
            ui.copy(
                game = ui.game.copy(
                    board = engine.cloneBoard(rawBoard),
                    jelly = rawJelly.map { it.toList() },
                    score = ui.game.score + earned,
                    comboCount = comboStep,
                    collectedFruits = updatedCollected,
                    jellyRemaining = countJellyRemaining(),
                    shakeTick = if (shouldShake) ui.game.shakeTick + 1 else ui.game.shakeTick,
                )
            )
        }

        emitEffects(effects)
        emitLabels(labels)
    }

    private fun emitEffects(newEffects: List<BlastEffect>) {
        if (newEffects.isEmpty()) return
        val ids = newEffects.map { it.id }.toSet()
        _uiState.update { it.copy(game = it.game.copy(effects = it.game.effects + newEffects)) }
        viewModelScope.launch {
            delay(520L)
            _uiState.update { ui ->
                ui.copy(game = ui.game.copy(effects = ui.game.effects.filterNot { it.id in ids }))
            }
        }
    }

    private fun emitLabels(newLabels: List<FloatingLabel>) {
        if (newLabels.isEmpty()) return
        val ids = newLabels.map { it.id }.toSet()
        _uiState.update { it.copy(game = it.game.copy(labels = it.game.labels + newLabels)) }
        viewModelScope.launch {
            delay(850L)
            _uiState.update { ui ->
                ui.copy(game = ui.game.copy(labels = ui.game.labels.filterNot { it.id in ids }))
            }
        }
    }

    private suspend fun finalizeTurn() {
        val g = _uiState.value.game
        if (g.allObjectivesComplete()) {
            // Bonus celebration: convert remaining moves to extra score!
            var bonusMoves = g.movesLeft
            while (bonusMoves > 0) {
                bonusMoves--
                val bonusPts = 150
                soundManager.playCoin()
                val randCell = findRandomPlayableCell()
                if (randCell != null) {
                    emitEffects(
                        listOf(
                            BlastEffect.Burst(
                                id = nextEffectId++,
                                row = randCell.row,
                                col = randCell.col,
                                color = SunnyGold,
                                count = 8
                            )
                        )
                    )
                    emitLabels(
                        listOf(
                            FloatingLabel(
                                id = nextEffectId++,
                                row = randCell.row.toFloat(),
                                col = randCell.col.toFloat(),
                                text = "+$bonusPts",
                                color = SunnyGold,
                                isLarge = true
                            )
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        game = it.game.copy(
                            movesLeft = bonusMoves,
                            score = it.game.score + bonusPts
                        )
                    )
                }
                delay(90L)
            }

            val finalGame = _uiState.value.game
            val stars = finalGame.earnedStars().coerceAtLeast(1)
            val prevBest = levelProgressMap.value[finalGame.level.id]?.bestScore ?: 0
            val coinsEarned = repository.recordVictory(finalGame.level.id, finalGame.score, stars)
            soundManager.playVictory()
            _uiState.update {
                it.copy(
                    overlay = ActiveOverlay.VICTORY,
                    game = it.game.copy(
                        isBusy = false,
                        comboCount = 0,
                        lastCoinsEarned = coinsEarned,
                        lastStarsEarned = stars,
                        isNewBestScore = finalGame.score > prevBest,
                    )
                )
            }
            return
        }

        if (g.movesLeft <= 0) {
            soundManager.playGameOver()
            if (!lifeDeductedForCurrentRun) {
                repository.consumeLife()
                lifeDeductedForCurrentRun = true
            }
            _uiState.update {
                it.copy(
                    overlay = ActiveOverlay.GAME_OVER,
                    game = it.game.copy(isBusy = false, comboCount = 0)
                )
            }
            return
        }

        // Deadlock check -> auto shuffle!
        if (engine.findHintMove(rawBoard, g.level) == null) {
            showToast("No moves left — reshuffling!")
            delay(350L)
            engine.shuffleBoard(rawBoard, g.level)
            soundManager.playStripedBlast()
            _uiState.update {
                it.copy(game = it.game.copy(board = engine.cloneBoard(rawBoard), isBusy = false, comboCount = 0))
            }
        } else {
            _uiState.update { it.copy(game = it.game.copy(isBusy = false, comboCount = 0)) }
        }
        scheduleHintTimer()
    }

    private fun findRandomPlayableCell(): CellPos? {
        val list = mutableListOf<CellPos>()
        for (r in 0 until BOARD_SIZE) for (c in 0 until BOARD_SIZE) {
            if (_uiState.value.game.level.isPlayable(r, c) && rawBoard[r][c] != null) list.add(CellPos(r, c))
        }
        return list.randomOrNull()
    }

    private fun scheduleHintTimer() {
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            delay(4000L)
            val ui = _uiState.value
            if (ui.screen == AppScreen.PLAYING && ui.overlay == ActiveOverlay.NONE && !ui.game.isBusy) {
                val hint = engine.findHintMove(rawBoard, ui.game.level)
                if (hint != null) {
                    _uiState.update {
                        it.copy(game = it.game.copy(hintCells = setOf(hint.first, hint.second)))
                    }
                }
            }
        }
    }

    // Boosters
    fun onBoosterButtonClicked(type: BoosterType) {
        val ui = _uiState.value
        if (ui.game.isBusy) return
        val owned = boosterCount(type)
        if (owned <= 0) {
            soundManager.playClick()
            openOverlay(ActiveOverlay.SHOP)
            return
        }
        when (type) {
            BoosterType.HAMMER, BoosterType.COLOR_BOMB -> {
                soundManager.playClick()
                val next = if (ui.game.activeBooster == type) null else type
                _uiState.update { it.copy(game = it.game.copy(activeBooster = next, selectedCell = null)) }
                if (next != null) {
                    showToast(
                        if (next == BoosterType.HAMMER) "Tap any fruit to smash it!"
                        else "Tap any fruit to turn it Rainbow!"
                    )
                }
            }
            BoosterType.SHUFFLE -> {
                viewModelScope.launch {
                    if (repository.consumeBooster(BoosterType.SHUFFLE)) {
                        soundManager.playStripedBlast()
                        engine.shuffleBoard(rawBoard, ui.game.level)
                        _uiState.update {
                            it.copy(
                                game = it.game.copy(
                                    board = engine.cloneBoard(rawBoard),
                                    hintCells = emptySet(),
                                    activeBooster = null
                                )
                            )
                        }
                        showToast("Board shuffled!")
                        scheduleHintTimer()
                    }
                }
            }
            BoosterType.EXTRA_MOVES -> {
                viewModelScope.launch {
                    if (repository.consumeBooster(BoosterType.EXTRA_MOVES)) {
                        soundManager.playReward()
                        _uiState.update {
                            it.copy(
                                game = it.game.copy(
                                    movesLeft = it.game.movesLeft + 5,
                                    activeBooster = null
                                )
                            )
                        }
                        showToast("+5 Moves added!")
                    }
                }
            }
        }
    }

    private fun useHammerOn(pos: CellPos) {
        viewModelScope.launch {
            if (!repository.consumeBooster(BoosterType.HAMMER)) return@launch
            _uiState.update { it.copy(game = it.game.copy(isBusy = true, activeBooster = null)) }
            soundManager.playBombBlast()
            clearCellsAndScore(setOf(pos), comboStep = 1, spawnGroups = emptyList())
            delay(180L)
            engine.applyGravityAndRefill(rawBoard, _uiState.value.game.level)
            _uiState.update { it.copy(game = it.game.copy(board = engine.cloneBoard(rawBoard))) }
            delay(160L)
            runCascadeLoop(startCombo = 2)
        }
    }

    private fun useColorBombOn(pos: CellPos) {
        viewModelScope.launch {
            val tile = rawBoard[pos.row][pos.col] ?: return@launch
            if (!repository.consumeBooster(BoosterType.COLOR_BOMB)) return@launch
            soundManager.playColorBomb()
            rawBoard[pos.row][pos.col] = tile.copy(special = SpecialType.COLOR_BOMB)
            emitEffects(
                listOf(BlastEffect.Shockwave(nextEffectId++, pos.row, pos.col, SunnyGold))
            )
            _uiState.update {
                it.copy(
                    game = it.game.copy(
                        board = engine.cloneBoard(rawBoard),
                        activeBooster = null
                    )
                )
            }
            showToast("Swap it with any fruit!")
        }
    }

    fun boosterCount(type: BoosterType): Int {
        val p = playerState.value
        return when (type) {
            BoosterType.HAMMER -> p.hammers
            BoosterType.SHUFFLE -> p.shuffles
            BoosterType.EXTRA_MOVES -> p.extraMovesBoosters
            BoosterType.COLOR_BOMB -> p.colorBombBoosters
        }
    }

    // Shop / Economy / Daily Rewards / Settings
    fun continueWithCoins() {
        viewModelScope.launch {
            if (repository.spendCoinsForContinue()) {
                soundManager.playReward()
                lifeDeductedForCurrentRun = false
                _uiState.update {
                    it.copy(
                        overlay = ActiveOverlay.NONE,
                        game = it.game.copy(movesLeft = it.game.movesLeft + 5)
                    )
                }
                scheduleHintTimer()
            } else {
                soundManager.playInvalid()
                showToast("Not enough coins!")
            }
        }
    }

    fun buyBooster(type: BoosterType) {
        viewModelScope.launch {
            if (repository.buyBooster(type)) {
                soundManager.playCoin()
                showToast("Bought 1 ${type.title}!")
            } else {
                soundManager.playInvalid()
                showToast("Need ${type.priceCoins} coins")
            }
        }
    }

    fun refillLivesWithCoins() {
        viewModelScope.launch {
            if (playerState.value.lives >= GameEconomy.MAX_LIVES) {
                showToast("Hearts are already full!")
                return@launch
            }
            if (repository.refillLivesWithCoins()) {
                soundManager.playReward()
                showToast("Hearts refilled!")
                if (_uiState.value.overlay == ActiveOverlay.NO_LIVES) {
                    closeOverlay()
                }
            } else {
                soundManager.playInvalid()
                showToast("Need ${GameEconomy.REFILL_LIVES_COST} coins")
            }
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val spec = repository.claimDailyReward()
            if (spec != null) {
                soundManager.playReward()
                _uiState.update { it.copy(lastDailyClaimed = spec) }
            } else {
                showToast("Come back tomorrow for Day ${currentDailyStreakDay()}!")
            }
        }
    }

    fun toggleSfx(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSfxEnabled(enabled)
            if (enabled) soundManager.playClick()
        }
    }

    fun toggleMusic(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMusicEnabled(enabled)
            soundManager.playClick()
        }
    }

    fun toggleHaptics(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticsEnabled(enabled)
            soundManager.playClick()
        }
    }

    fun requestResetConfirm(show: Boolean) {
        soundManager.playClick()
        _uiState.update { it.copy(showResetConfirm = show) }
    }

    fun confirmResetProgress() {
        viewModelScope.launch {
            soundManager.playInvalid()
            repository.resetAllProgress()
            _uiState.update { it.copy(showResetConfirm = false, overlay = ActiveOverlay.NONE, screen = AppScreen.HOME) }
            showToast("Progress reset")
        }
    }

    private fun countJellyRemaining(): Int {
        var count = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (rawJelly[r][c] > 0) count++
            }
        }
        return count
    }

    private fun cancelGameplayLoops() {
        hintJob?.cancel()
        cascadeJob?.cancel()
    }

    override fun onCleared() {
        cancelGameplayLoops()
        toastJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val repository: GameRepository,
        private val soundManager: SoundManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(repository, soundManager) as T
        }
    }
}
