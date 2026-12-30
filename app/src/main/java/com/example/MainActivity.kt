package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SoundManager
import com.example.data.GameDatabase
import com.example.data.GameEconomy
import com.example.data.GameRepository
import com.example.game.ActiveOverlay
import com.example.game.AppScreen
import com.example.game.GameViewModel
import com.example.game.LevelCatalog
import com.example.ui.DailyRewardDialog
import com.example.ui.GameBoardScreen
import com.example.ui.GameOverDialog
import com.example.ui.HomeScreen
import com.example.ui.HowToPlayDialog
import com.example.ui.LevelMapScreen
import com.example.ui.LevelPreviewDialog
import com.example.ui.NoLivesDialog
import com.example.ui.PauseDialog
import com.example.ui.SettingsDialog
import com.example.ui.ShopDialog
import com.example.ui.VictoryDialog
import com.example.ui.theme.FruityCrashTheme
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SunnyGold

class MainActivity : ComponentActivity() {

    private lateinit var soundManager: SoundManager
    private lateinit var viewModel: GameViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = GameDatabase.getInstance(applicationContext)
        val repository = GameRepository(database.gameDao())
        soundManager = SoundManager(applicationContext)
        viewModel = ViewModelProvider(
            this,
            GameViewModel.Factory(repository, soundManager)
        )[GameViewModel::class.java]

        setContent {
            FruityCrashTheme {
                FruityCrashApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        soundManager.onResume()
    }

    override fun onPause() {
        super.onPause()
        soundManager.onPause()
    }

    override fun onDestroy() {
        soundManager.release()
        super.onDestroy()
    }
}

@Composable
private fun FruityCrashApp(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val progressMap by viewModel.levelProgressMap.collectAsStateWithLifecycle()

    val canNavigateBack = uiState.overlay != ActiveOverlay.NONE || uiState.screen != AppScreen.HOME
    BackHandler(enabled = canNavigateBack) {
        viewModel.onBackPressed()
    }

    val totalStars = progressMap.values.sumOf { it.stars }
    val maxStars = GameEconomy.TOTAL_LEVELS * 3

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = uiState.screen,
            label = "screenTransition"
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> HomeScreen(
                    playerState = playerState,
                    totalStars = totalStars,
                    maxStars = maxStars,
                    lifeCountdownText = uiState.lifeCountdownText,
                    dailyReady = viewModel.canClaimDaily(),
                    onPlayClick = { viewModel.playNextUnlockedLevel() },
                    onLevelsClick = { viewModel.openLevelMap() },
                    onDailyClick = { viewModel.openOverlay(ActiveOverlay.DAILY_REWARD) },
                    onShopClick = { viewModel.openOverlay(ActiveOverlay.SHOP) },
                    onSettingsClick = { viewModel.openOverlay(ActiveOverlay.SETTINGS) },
                    onLivesClick = { viewModel.openOverlay(ActiveOverlay.NO_LIVES) },
                )
                AppScreen.LEVEL_MAP -> LevelMapScreen(
                    playerState = playerState,
                    progressMap = progressMap,
                    lifeCountdownText = uiState.lifeCountdownText,
                    onBackClick = { viewModel.goHome() },
                    onLivesClick = { viewModel.openOverlay(ActiveOverlay.NO_LIVES) },
                    onCoinsClick = { viewModel.openOverlay(ActiveOverlay.SHOP) },
                    onLevelSelected = { id -> viewModel.openLevelPreview(id) },
                )
                AppScreen.PLAYING -> GameBoardScreen(
                    game = uiState.game,
                    playerState = playerState,
                    onCellTap = { pos -> viewModel.onCellTapped(pos) },
                    onSwipeSwap = { from, to -> viewModel.onSwipeSwap(from, to) },
                    onBoosterClick = { type -> viewModel.onBoosterButtonClicked(type) },
                    onPauseClick = { viewModel.openOverlay(ActiveOverlay.PAUSE) },
                )
            }
        }

        // Overlays & Modal Dialogs
        when (uiState.overlay) {
            ActiveOverlay.NONE -> Unit
            ActiveOverlay.LEVEL_PREVIEW -> {
                val cfg = LevelCatalog.getLevel(uiState.previewLevelId)
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LevelPreviewDialog(
                        level = cfg,
                        progress = progressMap[cfg.id],
                        onPlay = { viewModel.startLevel(cfg.id) },
                        onDismiss = { viewModel.closeOverlay() },
                    )
                }
            }
            ActiveOverlay.VICTORY -> {
                val nextId = uiState.game.level.id + 1
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    VictoryDialog(
                        game = uiState.game,
                        hasNextLevel = nextId <= GameEconomy.TOTAL_LEVELS,
                        onNextLevel = { viewModel.startLevel(nextId) },
                        onReplay = { viewModel.restartCurrentLevel() },
                        onMap = { viewModel.openLevelMap() },
                    )
                }
            }
            ActiveOverlay.GAME_OVER -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GameOverDialog(
                        game = uiState.game,
                        coins = playerState.coins,
                        onContinueCoins = { viewModel.continueWithCoins() },
                        onRetry = { viewModel.restartCurrentLevel() },
                        onMap = { viewModel.openLevelMap() },
                    )
                }
            }
            ActiveOverlay.NO_LIVES -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    NoLivesDialog(
                        lives = playerState.lives,
                        coins = playerState.coins,
                        countdownText = uiState.lifeCountdownText,
                        onRefillCoins = { viewModel.refillLivesWithCoins() },
                        onDismiss = { viewModel.closeOverlay() },
                    )
                }
            }
            ActiveOverlay.DAILY_REWARD -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    DailyRewardDialog(
                        streakDay = viewModel.currentDailyStreakDay(),
                        canClaim = viewModel.canClaimDaily(),
                        lastClaimed = uiState.lastDailyClaimed,
                        onClaim = { viewModel.claimDailyReward() },
                        onDismiss = { viewModel.closeOverlay() },
                    )
                }
            }
            ActiveOverlay.SHOP -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ShopDialog(
                        playerState = playerState,
                        onBuyBooster = { type -> viewModel.buyBooster(type) },
                        onRefillLives = { viewModel.refillLivesWithCoins() },
                        onDismiss = { viewModel.closeOverlay() },
                    )
                }
            }
            ActiveOverlay.SETTINGS -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SettingsDialog(
                        playerState = playerState,
                        showResetConfirm = uiState.showResetConfirm,
                        onToggleSfx = { viewModel.toggleSfx(it) },
                        onToggleMusic = { viewModel.toggleMusic(it) },
                        onToggleHaptics = { viewModel.toggleHaptics(it) },
                        onHowToPlay = { viewModel.openOverlay(ActiveOverlay.HOW_TO_PLAY) },
                        onRequestReset = { viewModel.requestResetConfirm(it) },
                        onConfirmReset = { viewModel.confirmResetProgress() },
                        onDismiss = { viewModel.closeOverlay() },
                    )
                }
            }
            ActiveOverlay.PAUSE -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PauseDialog(
                        playerState = playerState,
                        onResume = { viewModel.closeOverlay() },
                        onRestart = { viewModel.restartCurrentLevel() },
                        onToggleSfx = { viewModel.toggleSfx(it) },
                        onToggleMusic = { viewModel.toggleMusic(it) },
                        onMap = { viewModel.quitCurrentLevelToMap() },
                    )
                }
            }
            ActiveOverlay.HOW_TO_PLAY -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    HowToPlayDialog(
                        onDismiss = { viewModel.openOverlay(ActiveOverlay.SETTINGS) }
                    )
                }
            }
        }

        // Animated Floating Toast Notification
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 86.dp, start = 24.dp, end = 24.dp)
        ) {
            Text(
                text = uiState.toastMessage.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier
                    .shadow(8.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(RoyalPlum.copy(alpha = 0.94f))
                    .border(2.dp, SunnyGold, RoundedCornerShape(22.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}
