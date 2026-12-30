package com.example.ui

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.data.PlayerStateEntity
import com.example.game.LevelCatalog
import com.example.game.LevelConfig
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.BerryPinkLight
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.MintPop
import com.example.ui.theme.MintPopDark
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SoftCreamCard
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDark
import kotlin.math.sin

@Composable
fun LevelMapScreen(
    playerState: PlayerStateEntity,
    progressMap: Map<Int, LevelProgressEntity>,
    lifeCountdownText: String,
    onBackClick: () -> Unit,
    onLivesClick: () -> Unit,
    onCoinsClick: () -> Unit,
    onLevelSelected: (Int) -> Unit,
) {
    val levels = LevelCatalog.levels
    val scrollState = rememberScrollState()
    val inf = rememberInfiniteTransition(label = "nodePulse")
    val currentScale by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(900, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "currentScale"
    )

    // Auto-scroll toward bottom where Level 1 starts (or current unlocked level)
    LaunchedEffect(Unit) {
        val ratio = 1f - ((playerState.highestUnlockedLevel - 1).toFloat() / levels.size.toFloat())
        scrollState.scrollTo((scrollState.maxValue * ratio).toInt().coerceIn(0, scrollState.maxValue))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncBgImage(
            resId = R.drawable.img_map_bg,
            contentDescription = stringResource(R.string.cd_map_bg),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Sticky top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(SoftCreamCard.copy(alpha = 0.96f))
                        .border(2.dp, Color.White, CircleShape)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("map_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = RoyalPlum
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LivesBadge(
                        lives = playerState.lives,
                        countdownText = lifeCountdownText,
                        onClick = onLivesClick
                    )
                    CoinsBadge(
                        coins = playerState.coins,
                        onClick = onCoinsClick
                    )
                }
            }

            // Winding S-curve orchard path (Level 20 at top, Level 1 at bottom)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                val reversed = levels.reversed()
                val stepHeight = 104.dp
                val totalHeight = stepHeight * reversed.size + 40.dp

                Box(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .height(totalHeight)
                ) {
                    // Dotted cream path linking adjacent level nodes
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerX = size.width / 2f
                        val amp = size.width * 0.28f
                        val stepPx = stepHeight.toPx()
                        val pts = reversed.mapIndexed { idx, level ->
                            val x = centerX + sin((level.id - 1) * 0.95).toFloat() * amp
                            val y = idx * stepPx + 50.dp.toPx()
                            Offset(x, y)
                        }
                        for (i in 0 until pts.lastIndex) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.92f),
                                start = pts[i],
                                end = pts[i + 1],
                                strokeWidth = 10.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 18f), 0f)
                            )
                        }
                    }

                    // Zone banners & level nodes
                    reversed.forEachIndexed { idx, level ->
                        val offsetFraction = sin((level.id - 1) * 0.95).toFloat() * 0.28f
                        val yPos = stepHeight * idx + 12.dp
                        val unlocked = level.id <= playerState.highestUnlockedLevel
                        val isCurrent = level.id == playerState.highestUnlockedLevel
                        val progress = progressMap[level.id]

                        if (level.id == 20 || level.id == 15 || level.id == 10 || level.id == 5) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = yPos - 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = level.zoneName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = RoyalPlum,
                                    modifier = Modifier
                                        .shadow(3.dp, RoundedCornerShape(14.dp))
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SoftCreamCard.copy(alpha = 0.94f))
                                        .border(1.5.dp, SunnyGold, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = yPos),
                            contentAlignment = Alignment.Center
                        ) {
                            LevelNode(
                                level = level,
                                unlocked = unlocked,
                                isCurrent = isCurrent,
                                stars = progress?.stars ?: 0,
                                pulseScale = if (isCurrent) currentScale else 1f,
                                onClick = { onLevelSelected(level.id) },
                                modifier = Modifier
                                    .offset(x = (offsetFraction * 320f).dp)
                                    .testTag("level_node_${level.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelNode(
    level: LevelConfig,
    unlocked: Boolean,
    isCurrent: Boolean,
    stars: Int,
    pulseScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(pulseScale)
                .size(66.dp)
                .shadow(if (isCurrent) 10.dp else 5.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    when {
                        !unlocked -> Brush.verticalGradient(listOf(Color(0xFFB5A7BD), Color(0xFF8B7B94)))
                        isCurrent -> Brush.verticalGradient(listOf(Color(0xFF66F79A), MintPop, MintPopDark))
                        else -> Brush.verticalGradient(listOf(BerryPinkLight, BerryPink, BerryPinkDark))
                    }
                )
                .border(
                    width = if (isCurrent) 4.dp else 3.dp,
                    color = if (isCurrent) SunnyGold else Color.White,
                    shape = CircleShape
                )
                .clickable(onClick = onClick)
        ) {
            if (unlocked) {
                Text(
                    text = "${level.id}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.cd_lock),
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        if (unlocked && stars > 0) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(RoyalPlum.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                for (i in 1..3) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (i <= stars) SunnyGold else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        } else if (isCurrent) {
            Text(
                text = "PLAY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FredokaFontFamily,
                    color = Color.White
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SunnyGoldDark)
                    .padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
    }
}
