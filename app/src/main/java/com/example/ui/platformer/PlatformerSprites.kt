package com.example.ui.platformer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.example.game.PlatCheckpoint
import com.example.game.PlatCoin
import com.example.game.PlatPlayer
import com.example.game.PlatSpike
import com.example.game.PlatTile
import com.example.game.PlatformStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp HD pixel-art vector renderer for the 60fps platformer world:
 * parallax synthwave mountains, pixel clouds, beveled tile blocks,
 * clear crimson red spike hitboxes, animated spinning coins, fluttering scarf hero.
 */
fun DrawScope.drawParallaxBackdrop(
    camX: Float,
    worldTime: Float,
    skyTop: Color,
    skyBottom: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height

    // Deep cosmic gradient sky
    drawRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBottom)),
        size = size
    )

    // Twinkling pixel stars (layer 0.05x parallax)
    for (i in 0 until 32) {
        val sx = (((i * 173f) - camX * 14f) % (w + 40f) + (w + 40f)) % (w + 40f) - 20f
        val sy = ((i * 89f) % (h * 0.56f))
        val twinkle = (0.45f + 0.55f * sin(worldTime * (1.8f + (i % 4) * 0.6f) + i))
        val starSz = if (i % 5 == 0) 5f else 3f
        drawRect(
            color = Color.White.copy(alpha = twinkle * 0.85f),
            topLeft = Offset(sx, sy),
            size = Size(starSz, starSz)
        )
    }

    // Crisp glowing crescent moon / sun orb
    val moonX = w * 0.78f
    val moonY = h * 0.18f
    drawCircle(accent.copy(alpha = 0.12f), radius = w * 0.20f, center = Offset(moonX, moonY))
    drawCircle(accent.copy(alpha = 0.25f), radius = w * 0.12f, center = Offset(moonX, moonY))
    drawCircle(Color(0xFFFDE68A), radius = w * 0.075f, center = Offset(moonX, moonY))

    // Distant mountain range (layer 0.15x parallax)
    val farPath = Path().apply {
        moveTo(0f, h)
        val step = w / 5f
        val shift = (camX * 26f) % step
        var x = -step - shift
        var idx = ((camX * 26f) / step).toInt()
        while (x < w + step * 2f) {
            val peak = h * (0.48f + (abs((idx * 37) % 10) * 0.02f))
            lineTo(x + step * 0.5f, peak)
            lineTo(x + step, h * 0.68f)
            x += step
            idx++
        }
        lineTo(w, h)
        close()
    }
    drawPath(farPath, color = Color(0xFF17184A))

    // Mid pixel ridges (layer 0.32x parallax)
    val midPath = Path().apply {
        moveTo(0f, h)
        val step = w / 4f
        val shift = (camX * 52f) % step
        var x = -step - shift
        var idx = ((camX * 52f) / step).toInt()
        while (x < w + step * 2f) {
            val peak = h * (0.60f + (abs((idx * 53) % 8) * 0.022f))
            lineTo(x + step * 0.25f, peak)
            lineTo(x + step * 0.72f, peak + 18f)
            lineTo(x + step, h * 0.78f)
            x += step
            idx++
        }
        lineTo(w, h)
        close()
    }
    drawPath(midPath, color = Color(0xFF102448))
}

fun DrawScope.drawPixelPlatform(
    plat: PlatTile,
    worldTime: Float,
    tilePx: Float,
    originX: Float,
    originY: Float
) {
    val rx = originX + plat.currentX(worldTime) * tilePx
    val ry = originY + plat.baseY * tilePx - plat.bounceAnim * tilePx * 0.14f
    val rw = plat.w * tilePx
    val rh = plat.h * tilePx

    // Soft drop shadow for clean figure-ground separation
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(rx + 4f, ry + 6f),
        size = Size(rw, rh),
        cornerRadius = CornerRadius(6f, 6f)
    )

    when (plat.style) {
        PlatformStyle.GRASS -> {
            // Crisp soil body
            drawRoundRect(
                color = Color(0xFF1E2949),
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Pixel brick courses
            val brickW = tilePx * 0.5f
            val brickH = tilePx * 0.4f
            var y = ry + tilePx * 0.34f
            var rowIdx = 0
            while (y < ry + rh - 6f) {
                var x = rx + (if (rowIdx % 2 == 0) 3f else brickW * 0.5f)
                while (x < rx + rw - 8f) {
                    val bw = (brickW - 6f).coerceAtMost(rx + rw - x - 3f)
                    if (bw > 6f) {
                        drawRect(
                            color = Color(0xFF283A63),
                            topLeft = Offset(x, y),
                            size = Size(bw, (brickH - 5f).coerceAtMost(ry + rh - y - 4f))
                        )
                    }
                    x += brickW
                }
                y += brickH
                rowIdx++
            }
            // Bright neon emerald pixel grass cap
            drawRoundRect(
                color = Color(0xFF10E89A),
                topLeft = Offset(rx, ry),
                size = Size(rw, tilePx * 0.28f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRect(
                color = Color(0xFFA7FDE0),
                topLeft = Offset(rx + 3f, ry + 2f),
                size = Size((rw - 6f).coerceAtLeast(0f), tilePx * 0.08f)
            )
            // Pixel drip teeth under cap
            var gx = rx + 6f
            while (gx < rx + rw - 10f) {
                drawRect(
                    color = Color(0xFF09B878),
                    topLeft = Offset(gx, ry + tilePx * 0.24f),
                    size = Size(tilePx * 0.16f, tilePx * 0.12f)
                )
                gx += tilePx * 0.38f
            }
        }
        PlatformStyle.STONE, PlatformStyle.MOVING -> {
            val baseC = if (plat.style == PlatformStyle.MOVING) Color(0xFF334173) else Color(0xFF253257)
            val topC = if (plat.style == PlatformStyle.MOVING) Color(0xFF38BDF8) else Color(0xFF64748B)
            drawRoundRect(
                color = baseC,
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRect(
                color = topC,
                topLeft = Offset(rx + 2f, ry + 2f),
                size = Size((rw - 4f).coerceAtLeast(0f), tilePx * 0.18f)
            )
            if (plat.style == PlatformStyle.MOVING) {
                // Moving arrow rivets
                val cx = rx + rw / 2f
                drawCircle(Color(0xFF00F0FF), tilePx * 0.08f, Offset(cx - tilePx * 0.35f, ry + rh * 0.56f))
                drawCircle(Color(0xFF00F0FF), tilePx * 0.08f, Offset(cx + tilePx * 0.35f, ry + rh * 0.56f))
            }
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2f)
            )
        }
        PlatformStyle.BOUNCE -> {
            // Golden spring bounce pad
            drawRoundRect(
                color = Color(0xFF1F2937),
                topLeft = Offset(rx, ry + rh * 0.45f),
                size = Size(rw, rh * 0.55f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Spring coils
            val coilX = rx + rw * 0.25f
            drawLine(
                Color(0xFFFFE566),
                Offset(coilX, ry + rh * 0.52f),
                Offset(coilX + rw * 0.5f, ry + rh * 0.25f),
                strokeWidth = 4f
            )
            drawRoundRect(
                color = Color(0xFFFFC400),
                topLeft = Offset(rx - 2f, ry),
                size = Size(rw + 4f, rh * 0.42f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRect(
                color = Color(0xFFFFF5B8),
                topLeft = Offset(rx + 4f, ry + 2f),
                size = Size((rw - 8f).coerceAtLeast(0f), rh * 0.12f)
            )
        }
    }
}

/**
 * Draws crisp high-contrast crimson-red pixel-art spikes with an unmistakable
 * hazard hitbox rim so every dangerous edge is readable at 60fps.
 */
fun DrawScope.drawRedSpikeStrip(
    spike: PlatSpike,
    tilePx: Float,
    originX: Float,
    originY: Float,
    showHitbox: Boolean,
    worldTime: Float
) {
    val sx = originX + spike.x * tilePx
    val sy = originY + spike.y * tilePx
    val spikeH = 0.72f * tilePx

    // Hazard warning base strip
    drawRect(
        color = Color(0xFF5A0A1B),
        topLeft = Offset(sx, sy + spikeH - tilePx * 0.14f),
        size = Size(spike.count * tilePx, tilePx * 0.14f)
    )

    for (i in 0 until spike.count) {
        val bx = sx + i * tilePx
        val midX = bx + tilePx * 0.5f
        val baseY = sy + spikeH
        val tipY = sy

        // Outer crimson glow behind spike tip
        drawCircle(
            color = Color(0xFFFF2442).copy(alpha = 0.20f + 0.08f * sin(worldTime * 5f + i)),
            radius = tilePx * 0.36f,
            center = Offset(midX, tipY + spikeH * 0.42f)
        )

        // Left dark bevel half
        val leftFace = Path().apply {
            moveTo(midX, tipY)
            lineTo(bx + tilePx * 0.06f, baseY)
            lineTo(midX, baseY)
            close()
        }
        drawPath(leftFace, Color(0xFFE11D48))

        // Right bright crimson half
        val rightFace = Path().apply {
            moveTo(midX, tipY)
            lineTo(midX, baseY)
            lineTo(bx + tilePx * 0.94f, baseY)
            close()
        }
        drawPath(rightFace, Color(0xFFFF405E))

        // Crisp white specular tip glint
        val outline = Path().apply {
            moveTo(midX, tipY)
            lineTo(bx + tilePx * 0.06f, baseY)
            lineTo(bx + tilePx * 0.94f, baseY)
            close()
        }
        drawPath(outline, Color(0xFFFFB4C0), style = Stroke(width = 2f))
        drawRect(
            color = Color.White.copy(alpha = 0.92f),
            topLeft = Offset(midX - 2.5f, tipY + 1f),
            size = Size(5f, 6f)
        )
    }

    // Clear bright-red inner collision hitbox overlay
    if (showHitbox) {
        val hb = spike.hitbox
        val hx = originX + hb.x * tilePx
        val hy = originY + hb.y * tilePx
        val hw = hb.w * tilePx
        val hh = hb.h * tilePx
        drawRect(
            color = Color(0xFFFF1744).copy(alpha = 0.22f),
            topLeft = Offset(hx, hy),
            size = Size(hw, hh)
        )
        drawRect(
            color = Color(0xFFFF2442),
            topLeft = Offset(hx, hy),
            size = Size(hw, hh),
            style = Stroke(width = 2.4f)
        )
    }
}

fun DrawScope.drawPixelCoin(
    coin: PlatCoin,
    worldTime: Float,
    tilePx: Float,
    originX: Float,
    originY: Float
) {
    if (coin.collected) return
    val cx = originX + coin.x * tilePx
    val cy = originY + (coin.y + sin(worldTime * 4f + coin.id) * 0.12f) * tilePx
    val spinW = (0.35f + 0.65f * abs(cos(worldTime * 4.2f + coin.id * 0.5f))) * tilePx * 0.44f
    val radH = tilePx * 0.44f

    drawCircle(Color(0xFFFFC93C).copy(alpha = 0.22f), tilePx * 0.36f, Offset(cx, cy))
    drawRoundRect(
        color = Color(0xFFF59E0B),
        topLeft = Offset(cx - spinW / 2f, cy - radH / 2f),
        size = Size(spinW.coerceAtLeast(4f), radH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = Color(0xFFFFE566),
        topLeft = Offset(cx - spinW * 0.35f, cy - radH * 0.36f),
        size = Size((spinW * 0.7f).coerceAtLeast(2f), radH * 0.72f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

fun DrawScope.drawCheckpointFlag(
    cp: PlatCheckpoint,
    worldTime: Float,
    tilePx: Float,
    originX: Float,
    originY: Float
) {
    val x = originX + cp.x * tilePx
    val y = originY + cp.y * tilePx
    drawRect(Color(0xFFCBD5E1), Offset(x, y - tilePx * 1.15f), Size(tilePx * 0.14f, tilePx * 1.95f))
    val wave = sin(worldTime * 5f) * 3f
    val flagColor = if (cp.activated) Color(0xFF10F0A0) else Color(0xFF64748B)
    val flag = Path().apply {
        moveTo(x + tilePx * 0.14f, y - tilePx * 1.12f)
        lineTo(x + tilePx * 0.85f, y - tilePx * 0.86f + wave)
        lineTo(x + tilePx * 0.14f, y - tilePx * 0.56f)
        close()
    }
    drawPath(flag, flagColor)
}

fun DrawScope.drawGoalPortal(
    goalX: Float,
    goalY: Float,
    worldTime: Float,
    tilePx: Float,
    originX: Float,
    originY: Float
) {
    val cx = originX + goalX * tilePx
    val cy = originY + goalY * tilePx
    val r = tilePx * 0.92f
    drawCircle(Color(0xFF00F0FF).copy(alpha = 0.22f), r * 1.35f, Offset(cx, cy))
    drawCircle(Color(0xFF8B5CF6).copy(alpha = 0.45f), r, Offset(cx, cy))
    drawCircle(Color(0xFF00F0FF), r * 0.72f, Offset(cx, cy), style = Stroke(width = 5f))
    val inner = r * (0.35f + 0.12f * sin(worldTime * 6f))
    drawCircle(Color.White, inner, Offset(cx, cy))
    // Orbiting pixel sparkles
    for (i in 0 until 4) {
        val a = worldTime * 3.5f + i * (PI.toFloat() / 2f)
        drawRect(
            color = Color(0xFFFFE566),
            topLeft = Offset(cx + cos(a) * r - 4f, cy + sin(a) * r - 4f),
            size = Size(8f, 8f)
        )
    }
}

/**
 * Draws the crisp HD pixel-art Blocky Hero sprite with scarf trail,
 * squash & stretch, running legs animation, and expressive eyes.
 */
fun DrawScope.drawHeroSprite(
    player: PlatPlayer,
    bodyColor: Color,
    invulnTimer: Float,
    tilePx: Float,
    originX: Float,
    originY: Float
) {
    if (!player.alive) return
    if (invulnTimer > 0f && ((invulnTimer * 16f).toInt() % 2 == 0)) return

    // Fluttering scarf trail drawn behind hero
    for (i in player.scarfTrail.indices) {
        val (tx, ty) = player.scarfTrail[i]
        val frac = 1f - (i.toFloat() / player.scarfTrail.size)
        val sz = tilePx * (0.20f * frac + 0.08f)
        drawRect(
            color = Color(0xFFFF2A85).copy(alpha = frac * 0.9f),
            topLeft = Offset(originX + tx * tilePx - sz / 2f, originY + ty * tilePx - sz / 2f),
            size = Size(sz, sz)
        )
    }

    val pw = player.w * tilePx
    val ph = player.h * tilePx
    val left = originX + player.x * tilePx
    val bottom = originY + (player.y + player.h) * tilePx
    val pivot = Offset(left + pw / 2f, bottom)

    scale(scaleX = player.scaleX, scaleY = player.scaleY, pivot = pivot) {
        val top = bottom - ph
        val runSwing = if (player.grounded && abs(player.vx) > 0.6f) sin(player.animTime) * tilePx * 0.12f else 0f

        // Crisp pixel boots / legs
        val legW = pw * 0.24f
        val legH = ph * 0.22f
        drawRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(left + pw * 0.18f + runSwing, bottom - legH),
            size = Size(legW, legH)
        )
        drawRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(left + pw * 0.58f - runSwing, bottom - legH),
            size = Size(legW, legH)
        )

        // Hero cube torso with crisp pixel bevel
        val bodyH = ph * 0.80f
        drawRoundRect(
            color = Color(0xFF082032),
            topLeft = Offset(left, top + 3f),
            size = Size(pw, bodyH),
            cornerRadius = CornerRadius(7f, 7f)
        )
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(left, top),
            size = Size(pw, bodyH * 0.94f),
            cornerRadius = CornerRadius(7f, 7f)
        )
        // Top highlight bar
        drawRect(
            color = Color.White.copy(alpha = 0.48f),
            topLeft = Offset(left + pw * 0.12f, top + bodyH * 0.08f),
            size = Size(pw * 0.56f, bodyH * 0.14f)
        )
        // Neon magenta headband scarf
        drawRect(
            color = Color(0xFFFF2A85),
            topLeft = Offset(left, top + bodyH * 0.24f),
            size = Size(pw, bodyH * 0.16f)
        )

        // Expressive directional pixel eyes
        val faceShift = if (player.facingRight) pw * 0.10f else -pw * 0.10f
        val eyeY = top + bodyH * 0.50f
        val eyeSz = pw * 0.16f
        drawRect(Color(0xFF060E21), Offset(left + pw * 0.22f + faceShift, eyeY), Size(eyeSz, eyeSz * 1.15f))
        drawRect(Color(0xFF060E21), Offset(left + pw * 0.60f + faceShift, eyeY), Size(eyeSz, eyeSz * 1.15f))
        drawRect(Color.White, Offset(left + pw * 0.24f + faceShift, eyeY + 1f), Size(eyeSz * 0.42f, eyeSz * 0.42f))
        drawRect(Color.White, Offset(left + pw * 0.62f + faceShift, eyeY + 1f), Size(eyeSz * 0.42f, eyeSz * 0.42f))
    }
}
