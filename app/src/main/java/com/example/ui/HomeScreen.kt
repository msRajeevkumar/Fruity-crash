package com.example.ui

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerStateEntity
import com.example.game.FruitType
import com.example.game.SpecialType
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.BerryPinkLight
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.MintPop
import com.example.ui.theme.MintPopDark
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SkyTealDark
import com.example.ui.theme.SoftCreamCard
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDark

@Composable
fun HomeScreen(
    playerState: PlayerStateEntity,
    totalStars: Int,
    maxStars: Int,
    lifeCountdownText: String,
    dailyReady: Boolean,
    onPlayClick: () -> Unit,
    onLevelsClick: () -> Unit,
    onDailyClick: () -> Unit,
    onShopClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLivesClick: () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "homeFloat")
    val bobY by inf.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(2200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "bobY"
    )
    val playPulse by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(tween(1100, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "playPulse"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncBgImage(
            resId = R.drawable.img_home_bg,
            contentDescription = stringResource(R.string.cd_home_bg),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Lives, Coins, Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LivesBadge(
                        lives = playerState.lives,
                        countdownText = lifeCountdownText,
                        onClick = onLivesClick,
                        modifier = Modifier.testTag("home_lives_badge")
                    )
                    CoinsBadge(
                        coins = playerState.coins,
                        onClick = onShopClick,
                        modifier = Modifier.testTag("home_coins_badge")
                    )
                }

                Box(
                    modifier = Modifier
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(SoftCreamCard.copy(alpha = 0.96f))
                        .border(2.dp, Color.White, CircleShape)
                ) {
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = RoyalPlum,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.65f))

            // Glossy floating emblem with orbiting fruits
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = bobY.dp),
                contentAlignment = Alignment.Center
            ) {
                // Flanking decorative fruits
                FruitIcon(
                    fruit = FruitType.STRAWBERRY,
                    size = 70.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 18.dp, y = (-12).dp)
                        .rotate(-18f)
                )
                FruitIcon(
                    fruit = FruitType.ORANGE,
                    special = SpecialType.STRIPED_H,
                    size = 64.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-18).dp, y = (-8).dp)
                        .rotate(16f)
                )
                FruitIcon(
                    fruit = FruitType.BLUEBERRY,
                    size = 56.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 30.dp, y = 26.dp)
                        .rotate(12f)
                )
                FruitIcon(
                    fruit = FruitType.LEMON,
                    size = 58.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-24).dp, y = 24.dp)
                        .rotate(-15f)
                )

                // Main glossy title badge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 22.dp)
                        .shadow(16.dp, RoundedCornerShape(34.dp), spotColor = BerryPinkDark)
                        .clip(RoundedCornerShape(34.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(BerryPinkLight, BerryPink, BerryPinkDark)
                            )
                        )
                        .border(4.dp, SunnyGold, RoundedCornerShape(34.dp))
                        .padding(horizontal = 28.dp, vertical = 18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "FRUITY",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = FredokaFontFamily,
                                fontSize = 44.sp,
                                drawStyle = Stroke(width = 10f, join = StrokeJoin.Round)
                            ),
                            color = RoyalPlum
                        )
                        Text(
                            text = "FRUITY",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = FredokaFontFamily,
                                fontSize = 44.sp
                            ),
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier.offset(y = (-8).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "CRASH",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = FredokaFontFamily,
                                fontSize = 48.sp,
                                drawStyle = Stroke(width = 12f, join = StrokeJoin.Round)
                            ),
                            color = RoyalPlum
                        )
                        Text(
                            text = "CRASH",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = FredokaFontFamily,
                                fontSize = 48.sp
                            ),
                            color = SunnyGold
                        )
                    }
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.offset(y = (-6).dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stars & Level progress pill
            Row(
                modifier = Modifier
                    .shadow(4.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(RoyalPlum.copy(alpha = 0.78f))
                    .border(2.dp, SunnyGold.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = stringResource(R.string.cd_star),
                    tint = SunnyGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$totalStars / $maxStars",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.5.dp, height = 16.dp)
                        .background(Color.White.copy(alpha = 0.35f))
                )
                Text(
                    text = "Level ${playerState.highestUnlockedLevel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = SunnyGold
                )
            }

            Spacer(modifier = Modifier.weight(0.95f))

            // Primary PLAY button
            CandyButton(
                onClick = onPlayClick,
                topColor = Color(0xFF5CF28D),
                bottomColor = MintPop,
                shadowColor = MintPopDark,
                contentPadding = PaddingValues(horizontal = 44.dp, vertical = 14.dp),
                modifier = Modifier
                    .scale(playPulse)
                    .fillMaxWidth(0.76f)
                    .testTag("home_play_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${stringResource(R.string.play_now)} ${playerState.highestUnlockedLevel}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Secondary quick navigation cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeTileButton(
                    title = stringResource(R.string.levels_title),
                    icon = Icons.Rounded.Map,
                    accentTop = Color(0xFF5DE0FA),
                    accentBottom = SkyTeal,
                    shadowColor = SkyTealDark,
                    onClick = onLevelsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_levels_button")
                )
                HomeTileButton(
                    title = stringResource(R.string.daily_reward),
                    icon = Icons.Rounded.CardGiftcard,
                    accentTop = Color(0xFFFFE26A),
                    accentBottom = SunnyGold,
                    shadowColor = SunnyGoldDark,
                    showBadge = dailyReady,
                    onClick = onDailyClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_daily_button")
                )
                HomeTileButton(
                    title = stringResource(R.string.shop_title),
                    icon = Icons.Rounded.Storefront,
                    accentTop = BerryPinkLight,
                    accentBottom = BerryPink,
                    shadowColor = BerryPinkDark,
                    onClick = onShopClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_shop_button")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HomeTileButton(
    title: String,
    icon: ImageVector,
    accentTop: Color,
    accentBottom: Color,
    shadowColor: Color,
    showBadge: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        CandyButton(
            onClick = onClick,
            topColor = accentTop,
            bottomColor = accentBottom,
            shadowColor = shadowColor,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = (-4).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF2442))
                    .border(2.dp, Color.White, CircleShape)
            )
        }
    }
}
