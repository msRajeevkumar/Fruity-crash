package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.ExposurePlus1
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoosterType
import com.example.data.PlayerStateEntity
import com.example.game.BOARD_SIZE
import com.example.game.BlastEffect
import com.example.game.BoardUiState
import com.example.game.CellPos
import com.example.game.FloatingLabel
import com.example.game.LevelObjective
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.JellyBorder
import com.example.ui.theme.JellyFrost
import com.example.ui.theme.MintPop
import com.example.ui.theme.PlumBoardBg
import com.example.ui.theme.PlumCellDark
import com.example.ui.theme.PlumCellLight
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SoftCreamCard
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDark
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameBoardScreen(
    game: BoardUiState,
    playerState: PlayerStateEntity,
    onCellTap: (CellPos) -> Unit,
    onSwipeSwap: (CellPos, CellPos) -> Unit,
    onBoosterClick: (BoosterType) -> Unit,
    onPauseClick: () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "boardPulse")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "specialPulse"
    )
    val hintScale by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(650, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "hintScale"
    )

    // Subtle camera shake on big blasts
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(game.shakeTick) {
        if (game.shakeTick > 0) {
            listOf(9f, -9f, 6f, -6f, 3f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(34))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncBgImage(
            resId = R.drawable.img_board_bg,
            contentDescription = stringResource(R.string.cd_board_bg),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Card
            GameHudCard(
                game = game,
                onPauseClick = onPauseClick
            )

            // Active booster banner
            if (game.activeBooster != null) {
                Text(
                    text = if (game.activeBooster == BoosterType.HAMMER) {
                        "Hammer active — tap any fruit to smash!"
                    } else {
                        "Rainbow active — tap any fruit to transform!"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(BerryPink)
                        .border(2.dp, SunnyGold, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Responsive 8x8 Board
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(1f)
                    .offset(x = shakeOffset.value.dp)
                    .shadow(14.dp, RoundedCornerShape(24.dp), spotColor = RoyalPlum)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF6B328A), PlumBoardBg))
                    )
                    .border(4.dp, SunnyGold.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                    .padding(6.dp)
            ) {
                val boardSizeDp = minOf(maxWidth, maxHeight)
                val cellDp = boardSizeDp / BOARD_SIZE
                val cellPx = with(LocalDensity.current) { cellDp.toPx() }
                val latestOnTap by rememberUpdatedState(onCellTap)
                val latestOnSwipe by rememberUpdatedState(onSwipeSwap)

                Box(
                    modifier = Modifier
                        .size(boardSizeDp)
                        .align(Alignment.Center)
                        .pointerInput(game.level.id) {
                            detectTapGestures { offset ->
                                val col = (offset.x / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                                val row = (offset.y / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                                latestOnTap(CellPos(row, col))
                            }
                        }
                        .pointerInput(game.level.id) {
                            var startCell: CellPos? = null
                            var totalDx = 0f
                            var totalDy = 0f
                            var swapped = false
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val c = (offset.x / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                                    val r = (offset.y / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                                    startCell = CellPos(r, c)
                                    totalDx = 0f
                                    totalDy = 0f
                                    swapped = false
                                },
                                onDragEnd = { startCell = null },
                                onDragCancel = { startCell = null },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val origin = startCell ?: return@detectDragGestures
                                    if (swapped) return@detectDragGestures
                                    totalDx += dragAmount.x
                                    totalDy += dragAmount.y
                                    val threshold = cellPx * 0.28f
                                    if (abs(totalDx) > threshold || abs(totalDy) > threshold) {
                                        swapped = true
                                        val target = if (abs(totalDx) > abs(totalDy)) {
                                            CellPos(origin.row, origin.col + if (totalDx > 0) 1 else -1)
                                        } else {
                                            CellPos(origin.row + if (totalDy > 0) 1 else -1, origin.col)
                                        }
                                        if (target.row in 0 until BOARD_SIZE && target.col in 0 until BOARD_SIZE) {
                                            latestOnSwipe(origin, target)
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    // Checkerboard cells & jelly frost layers
                    for (r in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            if (!game.level.isPlayable(r, c)) continue
                            val isLight = (r + c) % 2 == 0
                            val jellyLayer = game.jelly.getOrNull(r)?.getOrNull(c) ?: 0
                            val isSelected = game.selectedCell == CellPos(r, c)

                            Box(
                                modifier = Modifier
                                    .offset(x = cellDp * c, y = cellDp * r)
                                    .size(cellDp)
                                    .padding(1.5.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isLight) PlumCellLight else PlumCellDark)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.5.dp, SunnyGold, RoundedCornerShape(10.dp))
                                        } else Modifier
                                    )
                            ) {
                                if (jellyLayer > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                if (jellyLayer >= 2) {
                                                    Color(0x997CEAFF)
                                                } else {
                                                    JellyFrost
                                                }
                                            )
                                            .border(
                                                width = if (jellyLayer >= 2) 2.5.dp else 1.5.dp,
                                                color = JellyBorder,
                                                shape = RoundedCornerShape(9.dp)
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Animated fruit tiles keyed by unique tile ID
                    for (r in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            val tile = game.board.getOrNull(r)?.getOrNull(c) ?: continue
                            val isHinted = CellPos(r, c) in game.hintCells
                            val isSelected = CellPos(r, c) == game.selectedCell

                            key(tile.id) {
                                val animX by animateDpAsState(
                                    targetValue = cellDp * c,
                                    animationSpec = spring(
                                        dampingRatio = 0.72f,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "tileX"
                                )
                                val animY by animateDpAsState(
                                    targetValue = cellDp * r,
                                    animationSpec = spring(
                                        dampingRatio = 0.70f,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "tileY"
                                )
                                val tileScale = when {
                                    isSelected -> 1.14f
                                    isHinted -> hintScale
                                    else -> 1f
                                }
                                Box(
                                    modifier = Modifier
                                        .offset(x = animX, y = animY)
                                        .size(cellDp)
                                        .padding(2.dp)
                                        .scale(tileScale),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FruitIcon(
                                        fruit = tile.fruit,
                                        special = tile.special,
                                        pulse = pulse,
                                        modifier = Modifier.fillMaxSize(0.92f)
                                    )
                                }
                            }
                        }
                    }

                    // Blast particles, laser beams, shockwaves, lightning arcs
                    game.effects.forEach { effect ->
                        key(effect.id) {
                            BlastEffectLayer(effect = effect, cellDp = cellDp)
                        }
                    }

                    // Floating score & combo popups
                    game.labels.forEach { label ->
                        key(label.id) {
                            FloatingLabelItem(label = label, cellDp = cellDp)
                        }
                    }
                }
            }

            // Bottom Booster Bar
            BoosterBar(
                playerState = playerState,
                activeBooster = game.activeBooster,
                onBoosterClick = onBoosterClick
            )
        }
    }
}

@Composable
private fun GameHudCard(
    game: BoardUiState,
    onPauseClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    val scoreRatio = (game.score.toFloat() / game.level.star3.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val earnedStars = game.earnedStars()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, shape, spotColor = RoyalPlum)
            .clip(shape)
            .background(SoftCreamCard.copy(alpha = 0.96f))
            .border(3.dp, Color.White, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Moves left pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (game.movesLeft <= 5) CoralAlert else BerryPink
                    )
                    .border(2.dp, SunnyGold, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${game.movesLeft}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "MOVES",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            // Objectives chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            ) {
                game.level.objectives.forEach { obj ->
                    val (done, target) = game.objectiveProgress(obj)
                    val isComplete = done >= target
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isComplete) Color(0xFFD8F7E3) else Color(0xFFF3E7F7))
                            .border(
                                1.5.dp,
                                if (isComplete) MintPop else Color(0xFFDFC7E8),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        when (obj) {
                            is LevelObjective.CollectFruit -> FruitIcon(fruit = obj.fruit, size = 24.dp)
                            is LevelObjective.ClearJelly -> {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xAA7CEAFF))
                                        .border(2.dp, Color.White, RoundedCornerShape(5.dp))
                                )
                            }
                            is LevelObjective.ReachScore -> {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = SunnyGoldDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (isComplete) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MintPop,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = "${(target - done).coerceAtLeast(0)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FredokaFontFamily,
                                    fontSize = 14.sp
                                ),
                                color = RoyalPlum
                            )
                        }
                    }
                }
            }

            // Pause button
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFF3E7F7))
            ) {
                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier.testTag("game_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = RoyalPlum
                    )
                }
            }
        }

        // Level label, Score, & 3-star progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Lv.${game.level.id}",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = BerryPinkDark
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE7D7EE))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(scoreRatio)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(SunnyGold, BerryPink))
                        )
                )
            }
            StarRatingRow(stars = earnedStars, starSize = 16.dp)
            Text(
                text = "${game.score}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FredokaFontFamily,
                    fontSize = 14.sp
                ),
                color = RoyalPlum
            )
        }
    }
}

@Composable
private fun BoosterBar(
    playerState: PlayerStateEntity,
    activeBooster: BoosterType?,
    onBoosterClick: (BoosterType) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(SoftCreamCard.copy(alpha = 0.95f))
            .border(2.dp, Color.White, RoundedCornerShape(24.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BoosterItem(
            label = "Hammer",
            icon = Icons.Rounded.Construction,
            count = playerState.hammers,
            isSelected = activeBooster == BoosterType.HAMMER,
            accent = BerryPink,
            onClick = { onBoosterClick(BoosterType.HAMMER) },
            modifier = Modifier
                .weight(1f)
                .testTag("booster_hammer_button")
        )
        BoosterItem(
            label = "Shuffle",
            icon = Icons.Rounded.Shuffle,
            count = playerState.shuffles,
            isSelected = false,
            accent = SkyTeal,
            onClick = { onBoosterClick(BoosterType.SHUFFLE) },
            modifier = Modifier
                .weight(1f)
                .testTag("booster_shuffle_button")
        )
        BoosterItem(
            label = "+5 Moves",
            icon = Icons.Rounded.ExposurePlus1,
            count = playerState.extraMovesBoosters,
            isSelected = false,
            accent = MintPop,
            onClick = { onBoosterClick(BoosterType.EXTRA_MOVES) },
            modifier = Modifier
                .weight(1f)
                .testTag("booster_moves_button")
        )
        BoosterItem(
            label = "Rainbow",
            icon = Icons.Rounded.AutoAwesome,
            count = playerState.colorBombBoosters,
            isSelected = activeBooster == BoosterType.COLOR_BOMB,
            accent = SunnyGoldDark,
            onClick = { onBoosterClick(BoosterType.COLOR_BOMB) },
            modifier = Modifier
                .weight(1f)
                .testTag("booster_rainbow_button")
        )
    }
}

@Composable
private fun BoosterItem(
    label: String,
    icon: ImageVector,
    count: Int,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(shape)
            .background(if (isSelected) accent.copy(alpha = 0.22f) else Color(0xFFF6ECF8))
            .border(
                width = if (isSelected) 2.5.dp else 1.5.dp,
                color = if (isSelected) accent else Color(0xFFE3D0EA),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = RoyalPlum,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (count > 0) accent else Color(0xFF9E8CA8))
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (count > 0) "$count" else "+",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color.White)
            )
        }
    }
}

@Composable
private fun BlastEffectLayer(
    effect: BlastEffect,
    cellDp: Dp,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(effect.id) {
        progress.animateTo(1f, tween(480, easing = LinearEasing))
    }
    val p = progress.value

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cellPx = cellDp.toPx()
        when (effect) {
            is BlastEffect.Burst -> {
                val cx = (effect.col + 0.5f) * cellPx
                val cy = (effect.row + 0.5f) * cellPx
                val alpha = (1f - p).coerceIn(0f, 1f)
                val maxDist = cellPx * 1.15f * p
                for (i in 0 until effect.count) {
                    val angle = i * (2.0 * PI / effect.count)
                    val px = cx + (cos(angle) * maxDist).toFloat()
                    val py = cy + (sin(angle) * maxDist).toFloat() + (p * p * cellPx * 0.25f)
                    val r = cellPx * (0.14f * (1f - p * 0.7f))
                    drawCircle(color = effect.color.copy(alpha = alpha), radius = r, center = Offset(px, py))
                    drawCircle(color = Color.White.copy(alpha = alpha * 0.8f), radius = r * 0.45f, center = Offset(px, py))
                }
            }
            is BlastEffect.Beam -> {
                val alpha = (1f - p).coerceIn(0f, 1f)
                val thickness = cellPx * (0.72f * (1f - p * 0.55f))
                if (effect.horizontal) {
                    val y = (effect.row + 0.5f) * cellPx
                    drawRoundRect(
                        color = effect.color.copy(alpha = alpha * 0.75f),
                        topLeft = Offset(0f, y - thickness / 2f),
                        size = Size(size.width, thickness),
                        cornerRadius = CornerRadius(thickness / 2f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = thickness * 0.35f,
                        cap = StrokeCap.Round
                    )
                } else {
                    val x = (effect.col + 0.5f) * cellPx
                    drawRoundRect(
                        color = effect.color.copy(alpha = alpha * 0.75f),
                        topLeft = Offset(x - thickness / 2f, 0f),
                        size = Size(thickness, size.height),
                        cornerRadius = CornerRadius(thickness / 2f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = thickness * 0.35f,
                        cap = StrokeCap.Round
                    )
                }
            }
            is BlastEffect.Shockwave -> {
                val cx = (effect.col + 0.5f) * cellPx
                val cy = (effect.row + 0.5f) * cellPx
                val alpha = (1f - p).coerceIn(0f, 1f)
                drawCircle(
                    color = effect.color.copy(alpha = alpha * 0.85f),
                    radius = cellPx * (0.4f + p * 1.9f),
                    center = Offset(cx, cy),
                    style = Stroke(width = cellPx * 0.18f * (1f - p * 0.6f))
                )
            }
            is BlastEffect.Lightning -> {
                val alpha = (1f - p).coerceIn(0f, 1f)
                val start = Offset((effect.fromCol + 0.5f) * cellPx, (effect.fromRow + 0.5f) * cellPx)
                val end = Offset((effect.toCol + 0.5f) * cellPx, (effect.toRow + 0.5f) * cellPx)
                drawLine(
                    color = effect.color.copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = 10f * (1f - p * 0.4f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun FloatingLabelItem(
    label: FloatingLabel,
    cellDp: Dp,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(label.id) {
        progress.animateTo(1f, tween(820, easing = EaseInOutSine))
    }
    val p = progress.value
    val yOffset = cellDp * label.row - (38.dp * p)
    val xOffset = cellDp * label.col - 36.dp
    val alpha = if (p < 0.7f) 1f else ((1f - p) / 0.3f).coerceIn(0f, 1f)
    val fontSize = if (label.isLarge) 20.sp else 16.sp

    Box(
        modifier = Modifier
            .offset(x = xOffset.coerceAtLeast(4.dp), y = yOffset.coerceAtLeast(0.dp))
            .alpha(alpha)
            .scale(0.85f + 0.25f * sin(p.coerceAtMost(0.5f) * PI.toFloat())),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FredokaFontFamily,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                drawStyle = Stroke(width = 7f, join = StrokeJoin.Round)
            ),
            color = RoyalPlum,
            maxLines = 1
        )
        Text(
            text = label.text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FredokaFontFamily,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold
            ),
            color = label.color,
            maxLines = 1
        )
    }
}
