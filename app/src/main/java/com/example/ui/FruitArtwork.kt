package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.FruitType
import com.example.game.SpecialType
import com.example.ui.theme.AppleDark
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.BlueberryBlue
import com.example.ui.theme.BlueberryDark
import com.example.ui.theme.GrapeDark
import com.example.ui.theme.GrapePurple
import com.example.ui.theme.LemonBright
import com.example.ui.theme.LemonDark
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeDark
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.StrawberryDark
import com.example.ui.theme.StrawberryLeaf
import com.example.ui.theme.StrawberryRed
import com.example.ui.theme.SunnyGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FruitIcon(
    fruit: FruitType,
    special: SpecialType = SpecialType.NONE,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    pulse: Float = 0f,
) {
    val sizedModifier = if (size != null) modifier.size(size) else modifier
    Canvas(modifier = sizedModifier) {
        if (special == SpecialType.COLOR_BOMB) {
            drawColorBomb(pulse)
        } else {
            // Soft contact shadow
            drawOval(
                color = Color(0x3820082E),
                topLeft = Offset(this.size.width * 0.2f, this.size.height * 0.80f),
                size = Size(this.size.width * 0.6f, this.size.height * 0.14f)
            )
            when (fruit) {
                FruitType.STRAWBERRY -> drawStrawberry()
                FruitType.ORANGE -> drawOrange()
                FruitType.LEMON -> drawLemon()
                FruitType.APPLE -> drawApple()
                FruitType.BLUEBERRY -> drawBlueberry()
                FruitType.GRAPE -> drawGrape()
            }
            when (special) {
                SpecialType.STRIPED_H -> drawStripedOverlay(horizontal = true, pulse = pulse)
                SpecialType.STRIPED_V -> drawStripedOverlay(horizontal = false, pulse = pulse)
                SpecialType.WRAPPED -> drawWrappedOverlay(pulse = pulse)
                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawStrawberry() {
    val w = size.width
    val h = size.height
    val body = Path().apply {
        moveTo(w * 0.50f, h * 0.88f)
        cubicTo(w * 0.20f, h * 0.72f, w * 0.12f, h * 0.42f, w * 0.26f, h * 0.26f)
        cubicTo(w * 0.36f, h * 0.18f, w * 0.64f, h * 0.18f, w * 0.74f, h * 0.26f)
        cubicTo(w * 0.88f, h * 0.42f, w * 0.80f, h * 0.72f, w * 0.50f, h * 0.88f)
        close()
    }
    drawPath(
        path = body,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF6D8A), StrawberryRed, StrawberryDark),
            center = Offset(w * 0.38f, h * 0.36f),
            radius = w * 0.55f
        )
    )
    drawPath(body, color = Color(0xFF6B091D), style = Stroke(width = w * 0.045f))

    // Golden seeds
    val seeds = listOf(
        Offset(0.35f, 0.45f), Offset(0.50f, 0.42f), Offset(0.65f, 0.45f),
        Offset(0.38f, 0.60f), Offset(0.52f, 0.57f), Offset(0.64f, 0.60f),
        Offset(0.50f, 0.73f)
    )
    seeds.forEach { pt ->
        drawOval(
            color = SunnyGold,
            topLeft = Offset(w * pt.x - w * 0.025f, h * pt.y - h * 0.036f),
            size = Size(w * 0.05f, h * 0.072f)
        )
    }

    // Green leafy crown
    val leaf = Path().apply {
        moveTo(w * 0.50f, h * 0.31f)
        lineTo(w * 0.26f, h * 0.24f)
        lineTo(w * 0.38f, h * 0.19f)
        lineTo(w * 0.36f, h * 0.12f)
        lineTo(w * 0.50f, h * 0.18f)
        lineTo(w * 0.64f, h * 0.12f)
        lineTo(w * 0.62f, h * 0.19f)
        lineTo(w * 0.74f, h * 0.24f)
        close()
    }
    drawPath(
        leaf,
        brush = Brush.verticalGradient(listOf(Color(0xFF69F062), StrawberryLeaf, Color(0xFF1F7F2E)))
    )
    drawPath(leaf, color = Color(0xFF15571F), style = Stroke(width = w * 0.032f))

    // Gloss highlight
    drawOval(
        color = Color(0xA8FFFFFF),
        topLeft = Offset(w * 0.26f, h * 0.34f),
        size = Size(w * 0.13f, h * 0.18f)
    )
}

private fun DrawScope.drawOrange() {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.50f, h * 0.53f)
    val r = w * 0.36f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFCA55), OrangeBright, OrangeDark),
            center = Offset(w * 0.36f, h * 0.38f),
            radius = r * 1.4f
        ),
        radius = r,
        center = c
    )
    drawCircle(color = Color(0xFF8C3600), radius = r, center = c, style = Stroke(w * 0.045f))

    // Dimples
    val dots = listOf(Offset(0.64f, 0.45f), Offset(0.68f, 0.56f), Offset(0.60f, 0.66f), Offset(0.45f, 0.72f))
    dots.forEach { d ->
        drawCircle(color = Color(0x55B84500), radius = w * 0.022f, center = Offset(w * d.x, h * d.y))
    }

    // Stem + leaf
    drawLine(
        color = Color(0xFF5D3418),
        start = Offset(w * 0.50f, h * 0.18f),
        end = Offset(w * 0.52f, h * 0.10f),
        strokeWidth = w * 0.055f,
        cap = StrokeCap.Round
    )
    val leaf = Path().apply {
        moveTo(w * 0.52f, h * 0.16f)
        quadraticTo(w * 0.66f, h * 0.05f, w * 0.76f, h * 0.17f)
        quadraticTo(w * 0.64f, h * 0.25f, w * 0.52f, h * 0.16f)
        close()
    }
    drawPath(leaf, brush = Brush.linearGradient(listOf(Color(0xFF7AF263), StrawberryLeaf)))
    drawPath(leaf, color = Color(0xFF1A6B27), style = Stroke(w * 0.03f))

    // Gloss arc
    drawOval(
        color = Color(0xB8FFFFFF),
        topLeft = Offset(w * 0.26f, h * 0.30f),
        size = Size(w * 0.18f, h * 0.11f)
    )
}

private fun DrawScope.drawLemon() {
    val w = size.width
    val h = size.height
    rotate(degrees = -28f, pivot = Offset(w * 0.5f, h * 0.52f)) {
        val body = Path().apply {
            moveTo(w * 0.12f, h * 0.52f)
            cubicTo(w * 0.16f, h * 0.20f, w * 0.84f, h * 0.20f, w * 0.88f, h * 0.52f)
            cubicTo(w * 0.84f, h * 0.84f, w * 0.16f, h * 0.84f, w * 0.12f, h * 0.52f)
            close()
        }
        drawPath(
            body,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFB2), LemonBright, LemonDark),
                center = Offset(w * 0.40f, h * 0.38f),
                radius = w * 0.50f
            )
        )
        drawPath(body, color = Color(0xFF8C6A00), style = Stroke(w * 0.045f))

        // Gloss
        drawOval(
            color = Color(0xCCFFFFFF),
            topLeft = Offset(w * 0.28f, h * 0.32f),
            size = Size(w * 0.26f, h * 0.11f)
        )
        // Little citrus pores
        drawCircle(Color(0x55B88D00), w * 0.018f, Offset(w * 0.64f, h * 0.58f))
        drawCircle(Color(0x55B88D00), w * 0.018f, Offset(w * 0.55f, h * 0.65f))
        drawCircle(Color(0x55B88D00), w * 0.016f, Offset(w * 0.72f, h * 0.52f))
    }
}

private fun DrawScope.drawApple() {
    val w = size.width
    val h = size.height
    val body = Path().apply {
        moveTo(w * 0.50f, h * 0.27f)
        cubicTo(w * 0.36f, h * 0.16f, w * 0.14f, h * 0.28f, w * 0.17f, h * 0.56f)
        cubicTo(w * 0.20f, h * 0.82f, w * 0.38f, h * 0.90f, w * 0.50f, h * 0.83f)
        cubicTo(w * 0.62f, h * 0.90f, w * 0.80f, h * 0.82f, w * 0.83f, h * 0.56f)
        cubicTo(w * 0.86f, h * 0.28f, w * 0.64f, h * 0.16f, w * 0.50f, h * 0.27f)
        close()
    }
    drawPath(
        body,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFB5FF78), AppleGreen, AppleDark),
            center = Offset(w * 0.38f, h * 0.40f),
            radius = w * 0.52f
        )
    )
    drawPath(body, color = Color(0xFF145C0D), style = Stroke(w * 0.045f))

    // Stem + leaf
    drawLine(
        color = Color(0xFF5D3418),
        start = Offset(w * 0.50f, h * 0.28f),
        end = Offset(w * 0.53f, h * 0.12f),
        strokeWidth = w * 0.055f,
        cap = StrokeCap.Round
    )
    val leaf = Path().apply {
        moveTo(w * 0.50f, h * 0.22f)
        quadraticTo(w * 0.36f, h * 0.08f, w * 0.28f, h * 0.19f)
        quadraticTo(w * 0.40f, h * 0.28f, w * 0.50f, h * 0.22f)
        close()
    }
    drawPath(leaf, color = Color(0xFF6EF065))
    drawPath(leaf, color = Color(0xFF196E1E), style = Stroke(w * 0.028f))

    // Shine
    drawOval(
        color = Color(0xBBFFFFFF),
        topLeft = Offset(w * 0.25f, h * 0.35f),
        size = Size(w * 0.14f, h * 0.20f)
    )
}

private fun DrawScope.drawBlueberry() {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.50f, h * 0.54f)
    val r = w * 0.36f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF8CE2FF), BlueberryBlue, BlueberryDark),
            center = Offset(w * 0.36f, h * 0.38f),
            radius = r * 1.45f
        ),
        radius = r,
        center = c
    )
    drawCircle(color = Color(0xFF0A2469), radius = r, center = c, style = Stroke(w * 0.045f))

    // Crown star on top
    val crown = Path().apply {
        moveTo(w * 0.37f, h * 0.25f)
        lineTo(w * 0.42f, h * 0.18f)
        lineTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.58f, h * 0.18f)
        lineTo(w * 0.63f, h * 0.25f)
        lineTo(w * 0.50f, h * 0.30f)
        close()
    }
    drawPath(crown, color = Color(0xFF11358C))
    drawCircle(color = Color(0xFF6EC1FF), radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.24f))

    // Gloss dot
    drawOval(
        color = Color(0xC2FFFFFF),
        topLeft = Offset(w * 0.27f, h * 0.36f),
        size = Size(w * 0.16f, h * 0.12f)
    )
    drawCircle(color = Color(0x99FFFFFF), radius = w * 0.035f, center = Offset(w * 0.30f, h * 0.54f))
}

private fun DrawScope.drawGrape() {
    val w = size.width
    val h = size.height
    val berries = listOf(
        Offset(0.36f, 0.38f),
        Offset(0.64f, 0.38f),
        Offset(0.50f, 0.36f),
        Offset(0.32f, 0.55f),
        Offset(0.68f, 0.55f),
        Offset(0.50f, 0.54f),
        Offset(0.41f, 0.72f),
        Offset(0.59f, 0.72f),
        Offset(0.50f, 0.78f),
    )
    // Stem
    drawLine(
        color = Color(0xFF4CA844),
        start = Offset(w * 0.50f, h * 0.26f),
        end = Offset(w * 0.52f, h * 0.11f),
        strokeWidth = w * 0.06f,
        cap = StrokeCap.Round
    )
    berries.forEach { pt ->
        val center = Offset(w * pt.x, h * pt.y)
        val br = w * 0.145f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE0A8FF), GrapePurple, GrapeDark),
                center = Offset(center.x - br * 0.32f, center.y - br * 0.32f),
                radius = br * 1.4f
            ),
            radius = br,
            center = center
        )
        drawCircle(color = Color(0xFF3E0A78), radius = br, center = center, style = Stroke(w * 0.03f))
        drawCircle(
            color = Color(0xAAFFFFFF),
            radius = br * 0.24f,
            center = Offset(center.x - br * 0.30f, center.y - br * 0.30f)
        )
    }
}

private fun DrawScope.drawStripedOverlay(horizontal: Boolean, pulse: Float) {
    val w = size.width
    val h = size.height
    val glowAlpha = 0.55f + 0.35f * sin(pulse * 2f * PI.toFloat())
    val stripeBrush = if (horizontal) {
        Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = glowAlpha), Color.Transparent))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = glowAlpha), Color.Transparent))
    }
    if (horizontal) {
        drawRoundRect(
            brush = stripeBrush,
            topLeft = Offset(w * 0.06f, h * 0.34f),
            size = Size(w * 0.88f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        drawRoundRect(
            brush = stripeBrush,
            topLeft = Offset(w * 0.06f, h * 0.56f),
            size = Size(w * 0.88f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        // Left & right arrows
        val left = Path().apply {
            moveTo(w * 0.08f, h * 0.50f); lineTo(w * 0.22f, h * 0.40f); lineTo(w * 0.22f, h * 0.60f); close()
        }
        val right = Path().apply {
            moveTo(w * 0.92f, h * 0.50f); lineTo(w * 0.78f, h * 0.40f); lineTo(w * 0.78f, h * 0.60f); close()
        }
        drawPath(left, SunnyGold)
        drawPath(left, RoyalPlum, style = Stroke(w * 0.03f))
        drawPath(right, SunnyGold)
        drawPath(right, RoyalPlum, style = Stroke(w * 0.03f))
    } else {
        drawRoundRect(
            brush = stripeBrush,
            topLeft = Offset(w * 0.34f, h * 0.06f),
            size = Size(w * 0.12f, h * 0.88f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        drawRoundRect(
            brush = stripeBrush,
            topLeft = Offset(w * 0.56f, h * 0.06f),
            size = Size(w * 0.12f, h * 0.88f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        val up = Path().apply {
            moveTo(w * 0.50f, h * 0.08f); lineTo(w * 0.40f, h * 0.22f); lineTo(w * 0.60f, h * 0.22f); close()
        }
        val down = Path().apply {
            moveTo(w * 0.50f, h * 0.92f); lineTo(w * 0.40f, h * 0.78f); lineTo(w * 0.60f, h * 0.78f); close()
        }
        drawPath(up, SunnyGold)
        drawPath(up, RoyalPlum, style = Stroke(w * 0.03f))
        drawPath(down, SunnyGold)
        drawPath(down, RoyalPlum, style = Stroke(w * 0.03f))
    }
}

private fun DrawScope.drawWrappedOverlay(pulse: Float) {
    val w = size.width
    val h = size.height
    val r = w * (0.43f + 0.03f * sin(pulse * 2f * PI.toFloat()))
    drawCircle(
        color = SunnyGold.copy(alpha = 0.85f),
        radius = r,
        center = Offset(w * 0.5f, h * 0.5f),
        style = Stroke(width = w * 0.07f)
    )
    drawCircle(
        color = Color.White,
        radius = r,
        center = Offset(w * 0.5f, h * 0.5f),
        style = Stroke(width = w * 0.025f)
    )
}

private fun DrawScope.drawColorBomb(pulse: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    val r = w * 0.40f

    // Glowing halo
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xAAFFF59D), Color(0x55FF3E8A), Color.Transparent),
            center = c,
            radius = w * 0.52f
        ),
        radius = w * 0.52f,
        center = c
    )

    // Chocolate disco base
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF7D4432), Color(0xFF472017), Color(0xFF280D08)),
            center = Offset(w * 0.36f, h * 0.36f),
            radius = r * 1.4f
        ),
        radius = r,
        center = c
    )
    drawCircle(color = SunnyGold, radius = r, center = c, style = Stroke(w * 0.045f))

    // Orbiting rainbow candy sprinkles
    val sprinkleColors = listOf(
        StrawberryRed, OrangeBright, LemonBright, AppleGreen, BlueberryBlue, GrapePurple
    )
    sprinkleColors.forEachIndexed { i, col ->
        val angle = (i * (2.0 * PI / sprinkleColors.size)) + pulse * 2.0 * PI
        val dist = r * 0.62f
        val pt = Offset(c.x + (cos(angle) * dist).toFloat(), c.y + (sin(angle) * dist).toFloat())
        drawCircle(color = Color.White, radius = w * 0.095f, center = pt)
        drawCircle(color = col, radius = w * 0.072f, center = pt)
    }
    drawCircle(color = Color.White, radius = w * 0.09f, center = c)
    drawCircle(color = SunnyGold, radius = w * 0.06f, center = c)
}
