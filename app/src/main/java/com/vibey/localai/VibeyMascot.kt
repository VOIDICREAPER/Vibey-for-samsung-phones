package com.vibey.localai

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun VibeyMascot(
    isThinking: Boolean,
    isBoosted: Boolean,
    isAutomating: Boolean,
    size: Dp = 42.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vibey_anim")

    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 350 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )

    val eyeScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isThinking) 0.35f else 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 280 else 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blink"
    )

    val primaryGlow = when {
        isAutomating -> Color(0xFFFFBE0B)
        isBoosted -> Color(0xFF00F5D4)
        else -> Color(0xFF8AB4F8)
    }
    val secondaryGlow = Color(0xFF9B5DE5)

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val yShift = bobOffset

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f + yShift),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.5f, h * 0.52f + yShift)
        )

        if (isBoosted) {
            val leftBolt = Path().apply {
                moveTo(w * 0.28f, h * 0.24f + yShift)
                lineTo(w * 0.20f, h * 0.06f + yShift)
                lineTo(w * 0.38f, h * 0.18f + yShift)
                close()
            }
            val rightBolt = Path().apply {
                moveTo(w * 0.72f, h * 0.24f + yShift)
                lineTo(w * 0.80f, h * 0.06f + yShift)
                lineTo(w * 0.62f, h * 0.18f + yShift)
                close()
            }
            drawPath(leftBolt, color = primaryGlow)
            drawPath(rightBolt, color = primaryGlow)
        }

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(primaryGlow, secondaryGlow)),
            topLeft = Offset(w * 0.18f, h * 0.18f + yShift),
            size = Size(w * 0.64f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
        )

        drawRoundRect(
            color = Color(0xFF050505),
            topLeft = Offset(w * 0.25f, h * 0.31f + yShift),
            size = Size(w * 0.50f, h * 0.26f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )

        val eyeHeight = (h * 0.11f) * eyeScale
        val eyeY = h * 0.44f - (eyeHeight / 2f) + yShift
        drawRoundRect(
            color = primaryGlow,
            topLeft = Offset(w * 0.33f, eyeY),
            size = Size(w * 0.10f, eyeHeight.coerceAtLeast(3f)),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = primaryGlow,
            topLeft = Offset(w * 0.57f, eyeY),
            size = Size(w * 0.10f, eyeHeight.coerceAtLeast(3f)),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }
}
