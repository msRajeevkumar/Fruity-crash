package com.example.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.BerryPinkLight
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SoftCreamCard
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDark

@Composable
fun AsyncBgImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
fun CandyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topColor: Color = BerryPinkLight,
    bottomColor: Color = BerryPink,
    shadowColor: Color = BerryPinkDark,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipHeight by animateDpAsState(
        targetValue = if (pressed || !enabled) 1.dp else 5.dp,
        animationSpec = spring(stiffness = 700f),
        label = "candyBtnLip"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) 4.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "candyBtnOffset"
    )
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .shadow(if (pressed) 2.dp else 8.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(shape)
            .background(if (enabled) shadowColor else Color(0xFF9F8CA6))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(bottom = lipHeight)
    ) {
        Box(
            modifier = Modifier
                .offset(y = pressOffset * 0.25f)
                .clip(shape)
                .background(
                    if (enabled) {
                        Brush.verticalGradient(listOf(topColor, bottomColor))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFFCBBFD0), Color(0xFFB3A6BA)))
                    }
                )
                .border(2.dp, Color.White.copy(alpha = 0.55f), shape)
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            // Top glossy sheen stripe
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-8).dp)
                    .height(10.dp)
                    .widthIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun ResourcePill(
    icon: @Composable () -> Unit,
    value: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    val clickableMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(SoftCreamCard.copy(alpha = 0.96f))
            .border(2.dp, Color.White, shape)
            .then(clickableMod)
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            color = RoyalPlum,
            maxLines = 1
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = BerryPinkDark,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LivesBadge(
    lives: Int,
    countdownText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ResourcePill(
        icon = {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = stringResource(R.string.cd_lives),
                tint = CoralAlert,
                modifier = Modifier.size(22.dp)
            )
        },
        value = "$lives",
        subtitle = if (lives < 5 && countdownText.isNotEmpty()) countdownText else null,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun CoinsBadge(
    coins: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ResourcePill(
        icon = {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = stringResource(R.string.cd_coins),
                tint = SunnyGoldDark,
                modifier = Modifier.size(22.dp)
            )
        },
        value = "$coins",
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun StarRatingRow(
    stars: Int,
    starSize: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..3) {
            val filled = i <= stars
            Icon(
                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = stringResource(R.string.cd_star),
                tint = if (filled) SunnyGold else Color(0xFFB5A3BF),
                modifier = Modifier.size(if (i == 2) starSize * 1.18f else starSize)
            )
        }
    }
}
