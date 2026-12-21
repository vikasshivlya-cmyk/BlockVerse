package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AvatarConfig
import com.example.game.MascotMood
import com.example.ui.theme.LocalVibeTheme
import kotlin.math.abs

/**
 * Original Blockverse mascot: BLOCKY — an expressive glossy 3D cube character
 * with blinking eyes, rosy cheeks, mood reactions, and customizable accessories.
 */
@Composable
fun BlockyMascot(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    bodyColor: Color? = null,
    accessoryIndex: Int = 0,
    expressionOverride: Int? = null,
    reducedMotion: Boolean = false
) {
    val theme = LocalVibeTheme.current
    val resolvedColor = bodyColor ?: theme.primary
    val transition = rememberInfiniteTransition(label = "blocky_motion")

    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    MascotMood.EXCITED, MascotMood.VICTORY, MascotMood.CELEBRATE -> 420
                    MascotMood.THINKING -> 1600
                    MascotMood.SAD -> 2000
                    else -> 1200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )

    val blinkPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )

    val isBlinking = blinkPhase > 0.94f && mood != MascotMood.HAPPY && mood != MascotMood.VICTORY

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Blocky mascot feeling ${mood.name.lowercase()}" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val floatY = when (mood) {
            MascotMood.VICTORY, MascotMood.CELEBRATE -> -h * 0.08f * bob
            MascotMood.EXCITED -> -h * 0.06f * bob
            MascotMood.SAD -> h * 0.03f * bob
            else -> -h * 0.035f * bob
        }
        val tilt = when {
            reducedMotion -> 0f
            mood == MascotMood.VICTORY -> (bob - 0.5f) * 14f
            mood == MascotMood.EXCITED -> (bob - 0.5f) * 8f
            mood == MascotMood.THINKING -> -5f
            mood == MascotMood.SAD -> 4f
            else -> 0f
        }

        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.22f, h * 0.86f),
            size = Size(w * 0.56f, h * 0.10f)
        )

        translate(top = floatY) {
            rotate(degrees = tilt, pivot = Offset(w / 2f, h * 0.52f)) {
                drawBlockyBody(
                    w = w,
                    h = h,
                    baseColor = resolvedColor,
                    secondaryColor = theme.secondary,
                    mood = mood,
                    isBlinking = isBlinking,
                    accessoryIndex = accessoryIndex,
                    expressionOverride = expressionOverride
                )
            }
        }
    }
}

private fun DrawScope.drawBlockyBody(
    w: Float,
    h: Float,
    baseColor: Color,
    secondaryColor: Color,
    mood: MascotMood,
    isBlinking: Boolean,
    accessoryIndex: Int,
    expressionOverride: Int?
) {
    val cubeSize = w * 0.68f
    val left = (w - cubeSize) / 2f
    val top = h * 0.20f
    val cr = cubeSize * 0.26f

    val topTint = lerpColor(baseColor, Color.White, 0.32f)
    val deepTint = lerpColor(baseColor, Color(0xFF0A0F2C), 0.42f)

    // Back 3D bevel edge
    drawRoundRect(
        color = deepTint,
        topLeft = Offset(left, top + cubeSize * 0.08f),
        size = Size(cubeSize, cubeSize),
        cornerRadius = CornerRadius(cr, cr)
    )

    // Main glossy cube body
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(topTint, baseColor, lerpColor(baseColor, secondaryColor, 0.25f)),
            start = Offset(left, top),
            end = Offset(left + cubeSize, top + cubeSize)
        ),
        topLeft = Offset(left, top),
        size = Size(cubeSize, cubeSize),
        cornerRadius = CornerRadius(cr, cr)
    )

    // Specular highlight pill
    drawRoundRect(
        color = Color.White.copy(alpha = 0.42f),
        topLeft = Offset(left + cubeSize * 0.14f, top + cubeSize * 0.09f),
        size = Size(cubeSize * 0.44f, cubeSize * 0.14f),
        cornerRadius = CornerRadius(cr, cr)
    )

    // Subtle crisp outline
    drawRoundRect(
        color = Color.White.copy(alpha = 0.30f),
        topLeft = Offset(left, top),
        size = Size(cubeSize, cubeSize),
        cornerRadius = CornerRadius(cr, cr),
        style = Stroke(width = w * 0.022f)
    )

    // Face coordinates
    val eyeY = top + cubeSize * 0.44f
    val leftEyeX = left + cubeSize * 0.31f
    val rightEyeX = left + cubeSize * 0.69f
    val cheekY = eyeY + cubeSize * 0.14f

    // Rosy cheeks
    val cheekColor = Color(0xFFFF6EA8).copy(alpha = if (mood == MascotMood.SAD) 0.2f else 0.55f)
    drawOval(
        color = cheekColor,
        topLeft = Offset(leftEyeX - cubeSize * 0.13f, cheekY - cubeSize * 0.05f),
        size = Size(cubeSize * 0.16f, cubeSize * 0.09f)
    )
    drawOval(
        color = cheekColor,
        topLeft = Offset(rightEyeX - cubeSize * 0.03f, cheekY - cubeSize * 0.05f),
        size = Size(cubeSize * 0.16f, cubeSize * 0.09f)
    )

    val eyeColor = Color(0xFF0A1026)
    val effectiveMood = when (expressionOverride) {
        0 -> MascotMood.IDLE
        1 -> MascotMood.HAPPY
        2 -> MascotMood.EXCITED
        3 -> MascotMood.VICTORY
        4 -> MascotMood.THINKING
        else -> mood
    }

    // Eyes
    if (isBlinking || effectiveMood == MascotMood.HAPPY || effectiveMood == MascotMood.VICTORY || effectiveMood == MascotMood.CELEBRATE) {
        val stroke = Stroke(width = w * 0.042f, cap = StrokeCap.Round)
        listOf(leftEyeX, rightEyeX).forEach { ex ->
            val p = Path().apply {
                val er = cubeSize * 0.09f
                moveTo(ex - er, eyeY + er * 0.3f)
                quadraticTo(ex, eyeY - er * 0.8f, ex + er, eyeY + er * 0.3f)
            }
            drawPath(p, color = eyeColor, style = stroke)
        }
    } else if (effectiveMood == MascotMood.SAD) {
        val er = cubeSize * 0.075f
        drawCircle(eyeColor, er, Offset(leftEyeX, eyeY + cubeSize * 0.02f))
        drawCircle(eyeColor, er, Offset(rightEyeX, eyeY + cubeSize * 0.02f))
        drawCircle(Color.White, er * 0.36f, Offset(leftEyeX - er * 0.25f, eyeY - er * 0.1f))
        drawCircle(Color.White, er * 0.36f, Offset(rightEyeX - er * 0.25f, eyeY - er * 0.1f))
    } else {
        val er = cubeSize * (if (effectiveMood == MascotMood.EXCITED) 0.095f else 0.082f)
        drawCircle(eyeColor, er, Offset(leftEyeX, eyeY))
        drawCircle(eyeColor, er, Offset(rightEyeX, eyeY))
        drawCircle(Color.White, er * 0.4f, Offset(leftEyeX - er * 0.28f, eyeY - er * 0.3f))
        drawCircle(Color.White, er * 0.4f, Offset(rightEyeX - er * 0.28f, eyeY - er * 0.3f))
    }

    // Mouth
    val mouthY = top + cubeSize * 0.65f
    val mx = left + cubeSize * 0.5f
    val mouthStroke = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
    when (effectiveMood) {
        MascotMood.EXCITED, MascotMood.VICTORY, MascotMood.CELEBRATE -> {
            drawOval(
                color = eyeColor,
                topLeft = Offset(mx - cubeSize * 0.12f, mouthY - cubeSize * 0.04f),
                size = Size(cubeSize * 0.24f, cubeSize * 0.17f)
            )
            drawOval(
                color = Color(0xFFFF5E8E),
                topLeft = Offset(mx - cubeSize * 0.07f, mouthY + cubeSize * 0.04f),
                size = Size(cubeSize * 0.14f, cubeSize * 0.08f)
            )
        }
        MascotMood.SAD -> {
            val mp = Path().apply {
                moveTo(mx - cubeSize * 0.12f, mouthY + cubeSize * 0.06f)
                quadraticTo(mx, mouthY - cubeSize * 0.05f, mx + cubeSize * 0.12f, mouthY + cubeSize * 0.06f)
            }
            drawPath(mp, eyeColor, style = mouthStroke)
        }
        MascotMood.THINKING -> {
            drawLine(
                color = eyeColor,
                start = Offset(mx - cubeSize * 0.10f, mouthY + cubeSize * 0.02f),
                end = Offset(mx + cubeSize * 0.10f, mouthY - cubeSize * 0.02f),
                strokeWidth = w * 0.04f,
                cap = StrokeCap.Round
            )
        }
        else -> {
            val mp = Path().apply {
                moveTo(mx - cubeSize * 0.12f, mouthY)
                quadraticTo(mx, mouthY + cubeSize * 0.12f, mx + cubeSize * 0.12f, mouthY)
            }
            drawPath(mp, eyeColor, style = mouthStroke)
        }
    }

    // Accessories (0=None, 1=Crown, 2=Headphones, 3=Shades, 4=Halo, 5=Sprout)
    when (accessoryIndex) {
        1 -> { // Crown
            val crown = Path().apply {
                moveTo(left + cubeSize * 0.24f, top + cubeSize * 0.04f)
                lineTo(left + cubeSize * 0.20f, top - cubeSize * 0.22f)
                lineTo(left + cubeSize * 0.39f, top - cubeSize * 0.08f)
                lineTo(left + cubeSize * 0.50f, top - cubeSize * 0.28f)
                lineTo(left + cubeSize * 0.61f, top - cubeSize * 0.08f)
                lineTo(left + cubeSize * 0.80f, top - cubeSize * 0.22f)
                lineTo(left + cubeSize * 0.76f, top + cubeSize * 0.04f)
                close()
            }
            drawPath(crown, Color(0xFFFFC93C))
            drawPath(crown, Color(0xFFFFF5B8), style = Stroke(width = w * 0.018f))
        }
        2 -> { // Headphones
            drawArc(
                color = Color(0xFF1F2937),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(left - cubeSize * 0.06f, top - cubeSize * 0.14f),
                size = Size(cubeSize * 1.12f, cubeSize * 0.65f),
                style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = Color(0xFFFF2A85),
                topLeft = Offset(left - cubeSize * 0.12f, eyeY - cubeSize * 0.14f),
                size = Size(cubeSize * 0.16f, cubeSize * 0.28f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFF00F0FF),
                topLeft = Offset(left + cubeSize * 0.96f, eyeY - cubeSize * 0.14f),
                size = Size(cubeSize * 0.16f, cubeSize * 0.28f),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
        3 -> { // Cool shades
            drawRoundRect(
                color = Color(0xFF090D16),
                topLeft = Offset(left + cubeSize * 0.14f, eyeY - cubeSize * 0.10f),
                size = Size(cubeSize * 0.30f, cubeSize * 0.20f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = Color(0xFF090D16),
                topLeft = Offset(left + cubeSize * 0.56f, eyeY - cubeSize * 0.10f),
                size = Size(cubeSize * 0.30f, cubeSize * 0.20f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawLine(
                color = Color(0xFF090D16),
                start = Offset(left + cubeSize * 0.44f, eyeY - cubeSize * 0.02f),
                end = Offset(left + cubeSize * 0.56f, eyeY - cubeSize * 0.02f),
                strokeWidth = w * 0.032f
            )
            drawLine(
                color = Color(0xFF00F0FF).copy(alpha = 0.65f),
                start = Offset(left + cubeSize * 0.18f, eyeY - cubeSize * 0.04f),
                end = Offset(left + cubeSize * 0.32f, eyeY + cubeSize * 0.04f),
                strokeWidth = w * 0.02f
            )
        }
        4 -> { // Halo
            drawOval(
                color = Color(0xFFFFE57F),
                topLeft = Offset(left + cubeSize * 0.20f, top - cubeSize * 0.24f),
                size = Size(cubeSize * 0.60f, cubeSize * 0.16f),
                style = Stroke(width = w * 0.04f)
            )
        }
        5 -> { // Sprout
            drawLine(
                color = Color(0xFF2EE59D),
                start = Offset(mx, top + cubeSize * 0.02f),
                end = Offset(mx, top - cubeSize * 0.16f),
                strokeWidth = w * 0.032f,
                cap = StrokeCap.Round
            )
            drawOval(
                color = Color(0xFF2EE59D),
                topLeft = Offset(mx - cubeSize * 0.18f, top - cubeSize * 0.24f),
                size = Size(cubeSize * 0.20f, cubeSize * 0.12f)
            )
            drawOval(
                color = Color(0xFF6EF5B9),
                topLeft = Offset(mx, top - cubeSize * 0.26f),
                size = Size(cubeSize * 0.20f, cubeSize * 0.12f)
            )
        }
    }
}

@Composable
fun BlockyBannerRow(
    mood: MascotMood,
    message: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val theme = LocalVibeTheme.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(theme.surface)
            .border(1.dp, theme.boardBorder.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BlockyMascot(
            mood = mood,
            size = 40.dp,
            reducedMotion = reducedMotion
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = theme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
fun PlayerAvatarView(
    avatar: AvatarConfig,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val theme = LocalVibeTheme.current
    val bodyColor = theme.blockColors[abs(avatar.bodyColorIndex) % theme.blockColors.size]
    val frameBrush = when (avatar.frameIndex % 4) {
        1 -> Brush.linearGradient(listOf(Color(0xFFFFD166), Color(0xFFFF9F1C)))
        2 -> Brush.linearGradient(listOf(Color(0xFFFF2A85), Color(0xFF8B5CF6)))
        3 -> Brush.linearGradient(listOf(Color(0xFF00F0FF), Color(0xFFFF2A85), Color(0xFFFFC93C)))
        else -> Brush.linearGradient(listOf(theme.primary, theme.secondary))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.34f))
            .background(theme.boardOuter)
            .border(2.5.dp, frameBrush, RoundedCornerShape(size * 0.34f)),
        contentAlignment = Alignment.Center
    ) {
        BlockyMascot(
            mood = MascotMood.IDLE,
            size = size * 0.86f,
            bodyColor = bodyColor,
            accessoryIndex = avatar.accessoryIndex,
            expressionOverride = avatar.expressionIndex,
            reducedMotion = true
        )
    }
}

fun lerpColor(a: Color, b: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * clamped,
        green = a.green + (b.green - a.green) * clamped,
        blue = a.blue + (b.blue - a.blue) * clamped,
        alpha = a.alpha + (b.alpha - a.alpha) * clamped
    )
}
