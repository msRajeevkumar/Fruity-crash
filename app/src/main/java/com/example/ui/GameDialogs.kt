package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.ExposurePlus1
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BoosterType
import com.example.data.DailyRewardSpec
import com.example.data.GameEconomy
import com.example.data.LevelProgressEntity
import com.example.data.PlayerStateEntity
import com.example.game.BoardUiState
import com.example.game.FruitType
import com.example.game.LevelConfig
import com.example.game.LevelObjective
import com.example.game.SpecialType
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.BerryPinkLight
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertDark
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.MintPop
import com.example.ui.theme.MintPopDark
import com.example.ui.theme.PlumMuted
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SkyTealDark
import com.example.ui.theme.SoftCreamCard
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDark

@Composable
fun CandyDialogShell(
    title: String,
    headerTop: Color = BerryPinkLight,
    headerBottom: Color = BerryPink,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val scrimInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88240E32))
            .clickable(interactionSource = scrimInteraction, indication = null) {}
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardShape = RoundedCornerShape(30.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(18.dp, cardShape, spotColor = RoyalPlum)
                .clip(cardShape)
                .background(SoftCreamCard)
                .border(4.dp, SunnyGold, cardShape),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(headerTop, headerBottom)))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .testTag("dialog_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
fun LevelPreviewDialog(
    level: LevelConfig,
    progress: LevelProgressEntity?,
    onPlay: () -> Unit,
    onDismiss: () -> Unit,
) {
    CandyDialogShell(
        title = "Level ${level.id}",
        headerTop = Color(0xFF5DE0FA),
        headerBottom = SkyTeal,
        onDismiss = onDismiss
    ) {
        Text(
            text = "${level.name} • ${level.zoneName}",
            style = MaterialTheme.typography.titleMedium,
            color = PlumMuted
        )
        StarRatingRow(stars = progress?.stars ?: 0, starSize = 36.dp)
        if ((progress?.bestScore ?: 0) > 0) {
            Text(
                text = "Best Score: ${progress!!.bestScore}",
                style = MaterialTheme.typography.labelLarge,
                color = SunnyGoldDark
            )
        }

        // Objectives preview card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFF5EBF8))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "GOALS (${level.moves} Moves)",
                style = MaterialTheme.typography.labelLarge,
                color = RoyalPlum
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                level.objectives.forEach { obj ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        when (obj) {
                            is LevelObjective.CollectFruit -> FruitIcon(fruit = obj.fruit, size = 38.dp)
                            is LevelObjective.ClearJelly -> Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xAA7CEAFF))
                                    .border(2.5.dp, Color.White, RoundedCornerShape(8.dp))
                            )
                            is LevelObjective.ReachScore -> Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = SunnyGold,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Text(
                            text = "${obj.target}",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalPlum
                        )
                    }
                }
            }
        }

        CandyButton(
            onClick = onPlay,
            topColor = Color(0xFF5CF28D),
            bottomColor = MintPop,
            shadowColor = MintPopDark,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("preview_play_button")
        ) {
            Text(
                text = stringResource(R.string.play_now),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
        }
    }
}

@Composable
fun VictoryDialog(
    game: BoardUiState,
    hasNextLevel: Boolean,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onMap: () -> Unit,
) {
    var pop by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { pop = true }
    val starScale by animateFloatAsState(
        targetValue = if (pop) 1f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "victoryStarScale"
    )

    CandyDialogShell(
        title = stringResource(R.string.victory),
        headerTop = Color(0xFF66F79A),
        headerBottom = MintPop,
    ) {
        StarRatingRow(
            stars = game.lastStarsEarned,
            starSize = 46.dp,
            modifier = Modifier.scale(starScale)
        )
        Text(
            text = "Score: ${game.score}",
            style = MaterialTheme.typography.headlineLarge,
            color = RoyalPlum
        )
        if (game.isNewBestScore) {
            Text(
                text = "NEW BEST SCORE!",
                style = MaterialTheme.typography.labelLarge,
                color = BerryPink,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFE2EE))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFFFF1C2))
                .border(2.dp, SunnyGold, RoundedCornerShape(18.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = SunnyGoldDark, modifier = Modifier.size(26.dp))
            Text(
                text = "+${game.lastCoinsEarned} Coins",
                style = MaterialTheme.typography.titleLarge,
                color = RoyalPlum
            )
        }

        if (hasNextLevel) {
            CandyButton(
                onClick = onNextLevel,
                topColor = Color(0xFF5CF28D),
                bottomColor = MintPop,
                shadowColor = MintPopDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("victory_next_button")
            ) {
                Text(stringResource(R.string.next_level), style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CandyButton(
                onClick = onReplay,
                topColor = Color(0xFF5DE0FA),
                bottomColor = SkyTeal,
                shadowColor = SkyTealDark,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.replay), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            CandyButton(
                onClick = onMap,
                topColor = BerryPinkLight,
                bottomColor = BerryPink,
                shadowColor = BerryPinkDark,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.level_map), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
fun GameOverDialog(
    game: BoardUiState,
    coins: Int,
    onContinueCoins: () -> Unit,
    onRetry: () -> Unit,
    onMap: () -> Unit,
) {
    CandyDialogShell(
        title = stringResource(R.string.out_of_moves),
        headerTop = Color(0xFFFF868B),
        headerBottom = CoralAlert,
    ) {
        Text(
            text = "So close! You scored ${game.score} points.",
            style = MaterialTheme.typography.titleMedium,
            color = PlumMuted,
            textAlign = TextAlign.Center
        )

        CandyButton(
            onClick = onContinueCoins,
            enabled = coins >= GameEconomy.CONTINUE_MOVES_COST,
            topColor = Color(0xFFFFE26A),
            bottomColor = SunnyGold,
            shadowColor = SunnyGoldDark,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gameover_continue_button")
        ) {
            Text(
                text = "+5 Moves (${GameEconomy.CONTINUE_MOVES_COST} Coins)",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                color = RoyalPlum
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CandyButton(
                onClick = onRetry,
                topColor = BerryPinkLight,
                bottomColor = BerryPink,
                shadowColor = BerryPinkDark,
                modifier = Modifier
                    .weight(1f)
                    .testTag("gameover_retry_button")
            ) {
                Text(stringResource(R.string.try_again), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            CandyButton(
                onClick = onMap,
                topColor = Color(0xFF5DE0FA),
                bottomColor = SkyTeal,
                shadowColor = SkyTealDark,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.level_map), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
fun NoLivesDialog(
    lives: Int,
    coins: Int,
    countdownText: String,
    onRefillCoins: () -> Unit,
    onDismiss: () -> Unit,
) {
    CandyDialogShell(
        title = stringResource(R.string.no_lives),
        headerTop = Color(0xFFFF868B),
        headerBottom = CoralAlert,
        onDismiss = onDismiss
    ) {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = stringResource(R.string.cd_lives),
            tint = CoralAlert,
            modifier = Modifier.size(64.dp)
        )
        Text(
            text = if (lives >= GameEconomy.MAX_LIVES) {
                "Your hearts are full!"
            } else {
                "Next heart in $countdownText"
            },
            style = MaterialTheme.typography.titleLarge,
            color = RoyalPlum
        )
        CandyButton(
            onClick = onRefillCoins,
            enabled = lives < GameEconomy.MAX_LIVES && coins >= GameEconomy.REFILL_LIVES_COST,
            topColor = Color(0xFF5CF28D),
            bottomColor = MintPop,
            shadowColor = MintPopDark,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("refill_lives_button")
        ) {
            Text(
                text = "Refill All (${GameEconomy.REFILL_LIVES_COST} Coins)",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                color = Color.White
            )
        }
    }
}

@Composable
fun DailyRewardDialog(
    streakDay: Int,
    canClaim: Boolean,
    lastClaimed: DailyRewardSpec?,
    onClaim: () -> Unit,
    onDismiss: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_chest_reward) else null

    CandyDialogShell(
        title = "Daily Rewards",
        headerTop = Color(0xFFFFE26A),
        headerBottom = SunnyGoldDark,
        onDismiss = onDismiss
    ) {
        AsyncImage(
            model = R.drawable.img_chest_reward,
            contentDescription = stringResource(R.string.cd_chest),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(116.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(3.dp, SunnyGold, RoundedCornerShape(22.dp))
        )

        if (lastClaimed != null) {
            Text(
                text = "You received: ${lastClaimed.label}!",
                style = MaterialTheme.typography.titleLarge,
                color = MintPopDark,
                textAlign = TextAlign.Center
            )
        }

        // 7-day grid (4 + 3)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameEconomy.DAILY_REWARDS.take(4).forEach { spec ->
                    DailyTile(
                        spec = spec,
                        isDone = spec.day < streakDay || (spec.day == streakDay && !canClaim),
                        isToday = spec.day == streakDay && canClaim,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameEconomy.DAILY_REWARDS.drop(4).forEach { spec ->
                    DailyTile(
                        spec = spec,
                        isDone = spec.day < streakDay || (spec.day == streakDay && !canClaim),
                        isToday = spec.day == streakDay && canClaim,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        CandyButton(
            onClick = onClaim,
            enabled = canClaim,
            topColor = Color(0xFF5CF28D),
            bottomColor = MintPop,
            shadowColor = MintPopDark,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("claim_daily_button")
        ) {
            Text(
                text = if (canClaim) stringResource(R.string.claim_reward) else stringResource(R.string.claimed),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun DailyTile(
    spec: DailyRewardSpec,
    isDone: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    isToday -> Color(0xFFFFF1BA)
                    isDone -> Color(0xFFDDF7E6)
                    else -> Color(0xFFF3E8F7)
                }
            )
            .border(
                width = if (isToday) 2.5.dp else 1.5.dp,
                color = if (isToday) SunnyGoldDark else if (isDone) MintPop else Color(0xFFE0CBE8),
                shape = shape
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "Day ${spec.day}",
            style = MaterialTheme.typography.labelSmall,
            color = RoyalPlum
        )
        if (isDone) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintPop, modifier = Modifier.size(20.dp))
        } else {
            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = SunnyGoldDark, modifier = Modifier.size(20.dp))
        }
        Text(
            text = "${spec.coins}",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = PlumMuted
        )
    }
}

@Composable
fun ShopDialog(
    playerState: PlayerStateEntity,
    onBuyBooster: (BoosterType) -> Unit,
    onRefillLives: () -> Unit,
    onDismiss: () -> Unit,
) {
    CandyDialogShell(
        title = "Candy Shop",
        headerTop = BerryPinkLight,
        headerBottom = BerryPink,
        onDismiss = onDismiss
    ) {
        CoinsBadge(coins = playerState.coins, onClick = {})

        BoosterShopRow(
            title = "Hammer",
            subtitle = BoosterType.HAMMER.description,
            owned = playerState.hammers,
            price = BoosterType.HAMMER.priceCoins,
            icon = Icons.Rounded.Construction,
            tint = BerryPink,
            canAfford = playerState.coins >= BoosterType.HAMMER.priceCoins,
            onBuy = { onBuyBooster(BoosterType.HAMMER) }
        )
        BoosterShopRow(
            title = "Shuffle",
            subtitle = BoosterType.SHUFFLE.description,
            owned = playerState.shuffles,
            price = BoosterType.SHUFFLE.priceCoins,
            icon = Icons.Rounded.Shuffle,
            tint = SkyTeal,
            canAfford = playerState.coins >= BoosterType.SHUFFLE.priceCoins,
            onBuy = { onBuyBooster(BoosterType.SHUFFLE) }
        )
        BoosterShopRow(
            title = "+5 Moves",
            subtitle = BoosterType.EXTRA_MOVES.description,
            owned = playerState.extraMovesBoosters,
            price = BoosterType.EXTRA_MOVES.priceCoins,
            icon = Icons.Rounded.ExposurePlus1,
            tint = MintPop,
            canAfford = playerState.coins >= BoosterType.EXTRA_MOVES.priceCoins,
            onBuy = { onBuyBooster(BoosterType.EXTRA_MOVES) }
        )
        BoosterShopRow(
            title = "Rainbow Bomb",
            subtitle = BoosterType.COLOR_BOMB.description,
            owned = playerState.colorBombBoosters,
            price = BoosterType.COLOR_BOMB.priceCoins,
            icon = Icons.Rounded.AutoAwesome,
            tint = SunnyGoldDark,
            canAfford = playerState.coins >= BoosterType.COLOR_BOMB.priceCoins,
            onBuy = { onBuyBooster(BoosterType.COLOR_BOMB) }
        )
        BoosterShopRow(
            title = "Full Hearts",
            subtitle = "Refill all 5 lives immediately.",
            owned = playerState.lives,
            price = GameEconomy.REFILL_LIVES_COST,
            icon = Icons.Rounded.Favorite,
            tint = CoralAlert,
            canAfford = playerState.lives < GameEconomy.MAX_LIVES && playerState.coins >= GameEconomy.REFILL_LIVES_COST,
            onBuy = onRefillLives
        )
    }
}

@Composable
private fun BoosterShopRow(
    title: String,
    subtitle: String,
    owned: Int,
    price: Int,
    icon: ImageVector,
    tint: Color,
    canAfford: Boolean,
    onBuy: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFF6ECF8))
            .border(1.5.dp, Color(0xFFE3D0EA), RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("$title (Own: $owned)", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = RoyalPlum)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = PlumMuted, maxLines = 2)
        }
        CandyButton(
            onClick = onBuy,
            enabled = canAfford,
            topColor = Color(0xFFFFE26A),
            bottomColor = SunnyGold,
            shadowColor = SunnyGoldDark,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text("$price", style = MaterialTheme.typography.labelLarge, color = RoyalPlum)
        }
    }
}

@Composable
fun SettingsDialog(
    playerState: PlayerStateEntity,
    showResetConfirm: Boolean,
    onToggleSfx: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onHowToPlay: () -> Unit,
    onRequestReset: (Boolean) -> Unit,
    onConfirmReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    CandyDialogShell(
        title = stringResource(R.string.settings_title),
        headerTop = Color(0xFF5DE0FA),
        headerBottom = SkyTeal,
        onDismiss = onDismiss
    ) {
        SettingsToggleRow(
            icon = Icons.Rounded.VolumeUp,
            label = stringResource(R.string.sound_effects),
            checked = playerState.sfxEnabled,
            onCheckedChange = onToggleSfx
        )
        SettingsToggleRow(
            icon = Icons.Rounded.MusicNote,
            label = stringResource(R.string.background_music),
            checked = playerState.musicEnabled,
            onCheckedChange = onToggleMusic
        )
        SettingsToggleRow(
            icon = Icons.Rounded.Vibration,
            label = stringResource(R.string.haptics),
            checked = playerState.hapticsEnabled,
            onCheckedChange = onToggleHaptics
        )

        CandyButton(
            onClick = onHowToPlay,
            topColor = BerryPinkLight,
            bottomColor = BerryPink,
            shadowColor = BerryPinkDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.how_to_play), style = MaterialTheme.typography.labelLarge, color = Color.White)
        }

        CandyButton(
            onClick = { onRequestReset(true) },
            topColor = Color(0xFFFF868B),
            bottomColor = CoralAlert,
            shadowColor = CoralAlertDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.reset_progress), style = MaterialTheme.typography.labelLarge, color = Color.White)
        }

        Text(
            text = "Fruity Crash v1.0",
            style = MaterialTheme.typography.labelMedium,
            color = PlumMuted
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { onRequestReset(false) },
            title = { Text("Reset all progress?") },
            text = { Text("This clears level stars, coins, and unlocked levels on this device.") },
            confirmButton = {
                TextButton(onClick = onConfirmReset) {
                    Text("Reset", color = CoralAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { onRequestReset(false) }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF6ECF8))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = BerryPink, modifier = Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = RoyalPlum)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MintPop,
            )
        )
    }
}

@Composable
fun PauseDialog(
    playerState: PlayerStateEntity,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onMap: () -> Unit,
) {
    CandyDialogShell(
        title = stringResource(R.string.paused),
        headerTop = BerryPinkLight,
        headerBottom = BerryPink,
        onDismiss = onResume
    ) {
        SettingsToggleRow(
            icon = Icons.Rounded.VolumeUp,
            label = stringResource(R.string.sound_effects),
            checked = playerState.sfxEnabled,
            onCheckedChange = onToggleSfx
        )
        SettingsToggleRow(
            icon = Icons.Rounded.MusicNote,
            label = stringResource(R.string.background_music),
            checked = playerState.musicEnabled,
            onCheckedChange = onToggleMusic
        )
        CandyButton(
            onClick = onResume,
            topColor = Color(0xFF5CF28D),
            bottomColor = MintPop,
            shadowColor = MintPopDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.resume), style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CandyButton(
                onClick = onRestart,
                topColor = Color(0xFFFFE26A),
                bottomColor = SunnyGold,
                shadowColor = SunnyGoldDark,
                modifier = Modifier.weight(1f)
            ) {
                Text("Restart", style = MaterialTheme.typography.labelLarge, color = RoyalPlum)
            }
            CandyButton(
                onClick = onMap,
                topColor = Color(0xFF5DE0FA),
                bottomColor = SkyTeal,
                shadowColor = SkyTealDark,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.level_map), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
fun HowToPlayDialog(onDismiss: () -> Unit) {
    CandyDialogShell(
        title = stringResource(R.string.how_to_play),
        headerTop = Color(0xFF5CF28D),
        headerBottom = MintPop,
        onDismiss = onDismiss
    ) {
        GuideRow(FruitType.STRAWBERRY, SpecialType.NONE, "Match 3", "Swap adjacent fruits to pop 3 or more in a row.")
        GuideRow(FruitType.ORANGE, SpecialType.STRIPED_H, "Match 4", "Creates a Striped Laser Fruit that clears a whole row or column!")
        GuideRow(FruitType.APPLE, SpecialType.WRAPPED, "L or T Shape", "Creates a Wrapped Fruit Bomb that blasts a 3x3 area!")
        GuideRow(FruitType.BLUEBERRY, SpecialType.COLOR_BOMB, "Match 5", "Creates a Rainbow Bomb! Swap with any fruit to clear all of that color.")
        CandyButton(
            onClick = onDismiss,
            topColor = BerryPinkLight,
            bottomColor = BerryPink,
            shadowColor = BerryPinkDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("GOT IT!", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
    }
}

@Composable
private fun GuideRow(
    fruit: FruitType,
    special: SpecialType,
    title: String,
    desc: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF6ECF8))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FruitIcon(fruit = fruit, special = special, size = 46.dp)
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = RoyalPlum)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = PlumMuted)
        }
    }
}
