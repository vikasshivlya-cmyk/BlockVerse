package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.game.BOARD_SIZE
import com.example.game.BlockShape
import com.example.game.BlockSkin
import com.example.game.CellState
import com.example.game.CollectibleType
import com.example.game.FloatingText
import com.example.game.GameEngine
import com.example.game.GridPos
import com.example.game.LineSweep
import com.example.game.Particle
import com.example.game.PowerUpType
import com.example.game.Shockwave
import com.example.ui.theme.ColorblindBlockColors
import com.example.ui.theme.LocalVibeTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders a single 3D-inspired block cell supporting all 7 Blockverse skins,
 * optional colorblind shape markers, and collectible emblems.
 */
fun DrawScope.drawStyledBlockCell(
    topLeft: Offset,
    cellSize: Float,
    colorIndex: Int,
    skin: BlockSkin,
    palette: List<Color>,
    colorblindMode: Boolean,
    alpha: Float = 1f,
    collectible: CollectibleType? = null,
    shimmerPhase: Float = 0f,
    isHighlightedClear: Boolean = false
) {
    val gap = cellSize * 0.06f
    val x = topLeft.x + gap
    val y = topLeft.y + gap
    val s = cellSize - gap * 2f
    val cr = CornerRadius(s * 0.24f, s * 0.24f)

    val rawColor = if (isHighlightedClear) {
        Color(0xFFFFFFFF)
    } else {
        palette[colorIndex.coerceIn(0, palette.lastIndex)]
    }
    val base = rawColor.copy(alpha = alpha)
    val bright = lerpColor(rawColor, Color.White, 0.42f).copy(alpha = alpha)
    val dark = lerpColor(rawColor, Color(0xFF060A1D), 0.45f).copy(alpha = alpha)

    when (skin) {
        BlockSkin.NEON_GLASS -> {
            drawRoundRect(
                color = base.copy(alpha = alpha * 0.26f),
                topLeft = Offset(x, y),
                size = Size(s, s),
                cornerRadius = cr
            )
            drawRoundRect(
                color = bright,
                topLeft = Offset(x + 1f, y + 1f),
                size = Size(s - 2f, s - 2f),
                cornerRadius = cr,
                style = Stroke(width = (s * 0.11f).coerceAtLeast(2f))
            )
            drawRoundRect(
                color = Color.White.copy(alpha = alpha * 0.35f),
                topLeft = Offset(x + s * 0.16f, y + s * 0.16f),
                size = Size(s * 0.35f, s * 0.12f),
                cornerRadius = CornerRadius(s * 0.1f, s * 0.1f)
            )
        }
        BlockSkin.CRYSTAL -> {
            drawRoundRect(color = dark, topLeft = Offset(x, y + s * 0.06f), size = Size(s, s), cornerRadius = cr)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(bright, base, dark), Offset(x, y), Offset(x + s, y + s)),
                topLeft = Offset(x, y),
                size = Size(s, s),
                cornerRadius = cr
            )
            val facet = Path().apply {
                moveTo(x + s * 0.5f, y + s * 0.08f)
                lineTo(x + s * 0.90f, y + s * 0.5f)
                lineTo(x + s * 0.5f, y + s * 0.90f)
                lineTo(x + s * 0.10f, y + s * 0.5f)
                close()
            }
            drawPath(facet, color = Color.White.copy(alpha = alpha * 0.22f))
        }
        BlockSkin.METALLIC -> {
            drawRoundRect(color = dark, topLeft = Offset(x, y + s * 0.06f), size = Size(s, s), cornerRadius = cr)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(bright, base, lerpColor(base, Color.White, 0.25f), dark),
                    startY = y,
                    endY = y + s
                ),
                topLeft = Offset(x, y),
                size = Size(s, s),
                cornerRadius = cr
            )
            drawRoundRect(
                color = Color.White.copy(alpha = alpha * 0.45f),
                topLeft = Offset(x + s * 0.08f, y + s * 0.08f),
                size = Size(s * 0.84f, s * 0.14f),
                cornerRadius = CornerRadius(s * 0.1f, s * 0.1f)
            )
        }
        BlockSkin.RAINBOW -> {
            val shift = (colorIndex * 0.15f + shimmerPhase) % 1f
            val c1 = palette[(colorIndex + (shift * 3).toInt()) % palette.size].copy(alpha = alpha)
            val c2 = palette[(colorIndex + 2 + (shift * 3).toInt()) % palette.size].copy(alpha = alpha)
            drawRoundRect(color = dark, topLeft = Offset(x, y + s * 0.07f), size = Size(s, s), cornerRadius = cr)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(c1, Color.White.copy(alpha = alpha * 0.85f), c2), Offset(x, y), Offset(x + s, y + s)),
                topLeft = Offset(x, y),
                size = Size(s, s),
                cornerRadius = cr
            )
            drawRoundRect(
                brush = Brush.linearGradient(listOf(c1, c2), Offset(x, y + s), Offset(x + s, y)),
                topLeft = Offset(x + s * 0.08f, y + s * 0.08f),
                size = Size(s * 0.84f, s * 0.84f),
                cornerRadius = CornerRadius(s * 0.18f, s * 0.18f)
            )
        }
        BlockSkin.LIQUID -> {
            val wave = sin((shimmerPhase * 2 * PI + colorIndex).toFloat()) * 0.18f
            val topC = lerpColor(rawColor, Color(0xFF00F0FF), (0.3f + wave).coerceIn(0f, 1f)).copy(alpha = alpha)
            drawRoundRect(color = dark, topLeft = Offset(x, y + s * 0.06f), size = Size(s, s), cornerRadius = cr)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topC, base), y, y + s),
                topLeft = Offset(x, y),
                size = Size(s, s),
                cornerRadius = cr
            )
            drawOval(
                color = Color.White.copy(alpha = alpha * 0.36f),
                topLeft = Offset(x + s * 0.14f, y + s * 0.12f),
                size = Size(s * 0.56f, s * 0.24f)
            )
        }
        BlockSkin.HOLOGRAPHIC -> {
            val holoA = lerpColor(rawColor, Color(0xFFE2E8F0), 0.35f).copy(alpha = alpha)
            val holoB = lerpColor(rawColor, Color(0xFFFF6EC7), 0.4f).copy(alpha = alpha)
            val holoC = lerpColor(rawColor, Color(0xFF00F0FF), 0.4f).copy(alpha = alpha)
            val dx = sin(shimmerPhase * 2f * PI.toFloat()) * s * 0.3f
            drawRoundRect(color = dark, topLeft = Offset(x, y + s * 0.06f), size = Size(s, s), cornerRadius = cr)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(holoA, holoB, holoC, Color.White.copy(alpha = alpha * 0.9f)),
                    start = Offset(x + dx, y),
                    end = Offset(x + s - dx, y + s)
                ),
                topLeft = Offset(x, y),
                size = Size(s, s),
                cornerRadius = cr
            )
            drawRoundRect(
                color = Color.White.copy(alpha = alpha * 0.55f),
                topLeft = Offset(x, y),
                size = Size(s, s),
                cornerRadius = cr,
                style = Stroke(width = (s * 0.06f).coerceAtLeast(1.5f))
            )
        }
        BlockSkin.GLOSSY -> {
            drawRoundRect(color = dark, topLeft = Offset(x, y + s * 0.08f), size = Size(s, s - s * 0.04f), cornerRadius = cr)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(bright, base), Offset(x, y), Offset(x, y + s)),
                topLeft = Offset(x, y),
                size = Size(s, s * 0.92f),
                cornerRadius = cr
            )
            // Glossy inner bevel highlight
            drawRoundRect(
                color = Color.White.copy(alpha = alpha * 0.38f),
                topLeft = Offset(x + s * 0.14f, y + s * 0.10f),
                size = Size(s * 0.52f, s * 0.18f),
                cornerRadius = CornerRadius(s * 0.14f, s * 0.14f)
            )
            // Subtle corner sparkle dot
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.45f),
                radius = s * 0.06f,
                center = Offset(x + s * 0.78f, y + s * 0.18f)
            )
        }
    }

    // Colorblind shape pattern marker
    if (colorblindMode && collectible == null && alpha > 0.6f) {
        val cx = x + s / 2f
        val cy = y + s / 2f
        val r = s * 0.18f
        val markerColor = Color(0xFF0A0F24).copy(alpha = 0.62f)
        when (colorIndex % 7) {
            0 -> drawCircle(markerColor, r, Offset(cx, cy))
            1 -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 1.2f); lineTo(cx + r * 1.2f, cy)
                    lineTo(cx, cy + r * 1.2f); lineTo(cx - r * 1.2f, cy); close()
                }
                drawPath(p, markerColor)
            }
            2 -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 1.1f); lineTo(cx + r * 1.1f, cy + r * 0.9f)
                    lineTo(cx - r * 1.1f, cy + r * 0.9f); close()
                }
                drawPath(p, markerColor)
            }
            3 -> drawRect(markerColor, Offset(cx - r, cy - r), Size(r * 2, r * 2))
            4 -> drawCircle(markerColor, r, Offset(cx, cy), style = Stroke(width = s * 0.09f))
            5 -> {
                drawLine(markerColor, Offset(cx - r, cy - r), Offset(cx + r, cy + r), strokeWidth = s * 0.09f)
                drawLine(markerColor, Offset(cx + r, cy - r), Offset(cx - r, cy + r), strokeWidth = s * 0.09f)
            }
            else -> drawRect(markerColor, Offset(cx - r * 1.3f, cy - r * 0.45f), Size(r * 2.6f, r * 0.9f))
        }
    }

    // Adventure / Daily / Brain collectible overlay
    if (collectible != null) {
        val cx = x + s / 2f
        val cy = y + s / 2f
        val r = s * 0.30f
        // Halo ring
        drawCircle(Color.Black.copy(alpha = 0.36f), r * 1.12f, Offset(cx, cy))
        when (collectible) {
            CollectibleType.STAR -> drawStar(Offset(cx, cy), r, Color(0xFFFFE566))
            CollectibleType.GEM -> {
                val g = Path().apply {
                    moveTo(cx, cy - r); lineTo(cx + r * 0.85f, cy)
                    lineTo(cx, cy + r); lineTo(cx - r * 0.85f, cy); close()
                }
                drawPath(g, Color(0xFF00F0FF))
                drawPath(g, Color.White, style = Stroke(width = s * 0.05f))
            }
            CollectibleType.FRUIT -> {
                drawCircle(Color(0xFFFF4D8D), r * 0.85f, Offset(cx, cy + r * 0.08f))
                drawCircle(Color(0xFF6EF5B9), r * 0.34f, Offset(cx, cy - r * 0.72f))
                drawCircle(Color.White.copy(alpha = 0.7f), r * 0.22f, Offset(cx - r * 0.25f, cy - r * 0.1f))
            }
            CollectibleType.CRYSTAL -> {
                val c = Path().apply {
                    moveTo(cx, cy - r); lineTo(cx + r * 0.75f, cy + r * 0.75f)
                    lineTo(cx - r * 0.75f, cy + r * 0.75f); close()
                }
                drawPath(c, Color(0xFFC084FC))
                drawPath(c, Color.White, style = Stroke(width = s * 0.05f))
            }
            CollectibleType.ORB -> {
                drawCircle(Color(0xFF38F9D7), r * 0.88f, Offset(cx, cy))
                drawCircle(Color.White, r * 0.42f, Offset(cx, cy))
            }
        }
    }
}

private fun DrawScope.drawStar(center: Offset, outerR: Float, color: Color) {
    val innerR = outerR * 0.46f
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * PI / 5.0
        val rad = if (i % 2 == 0) outerR else innerR
        val px = center.x + (cos(angle) * rad).toFloat()
        val py = center.y + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color)
    drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.6f))
}

@Composable
fun PuzzleBoardView(
    board: List<List<CellState>>,
    skin: BlockSkin,
    colorblindMode: Boolean,
    shimmerPhase: Float,
    previewShape: BlockShape?,
    previewAnchor: GridPos?,
    activePowerUp: PowerUpType?,
    particles: List<Particle>,
    shockwaves: List<Shockwave>,
    lineSweeps: List<LineSweep>,
    floatingTexts: List<FloatingText>,
    boardShakeOffset: Offset,
    onBoardPositioned: (LayoutCoordinates) -> Unit,
    onCellTap: (r: Int, c: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalVibeTheme.current
    val palette = if (colorblindMode) ColorblindBlockColors else theme.blockColors

    val canPlacePreview = if (previewShape != null && previewAnchor != null) {
        GameEngine.canPlace(board, previewShape, previewAnchor.r, previewAnchor.c)
    } else false

    val clearPreview = if (previewShape != null && previewAnchor != null && canPlacePreview) {
        GameEngine.previewClearLines(board, previewShape, previewAnchor.r, previewAnchor.c)
    } else GameEngine.ClearPreview(emptySet(), emptySet())

    val floatingPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .onGloballyPositioned { onBoardPositioned(it) }
            .pointerInput(board, activePowerUp, previewShape) {
                detectTapGestures { offset ->
                    val pad = size.width * 0.025f
                    val inner = size.width - pad * 2f
                    val cell = inner / BOARD_SIZE
                    val c = ((offset.x - pad) / cell).toInt()
                    val r = ((offset.y - pad) / cell).toInt()
                    if (r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE) {
                        onCellTap(r, c)
                    }
                }
            }
    ) {
        val sx = boardShakeOffset.x
        val sy = boardShakeOffset.y
        val pad = size.width * 0.025f
        val innerSize = size.width - pad * 2f
        val cellSize = innerSize / BOARD_SIZE

        // Outer glass bezel
        drawRoundRect(
            color = theme.boardOuter,
            topLeft = Offset(sx, sy),
            size = size,
            cornerRadius = CornerRadius(size.width * 0.048f, size.width * 0.048f)
        )
        drawRoundRect(
            color = if (activePowerUp != null) theme.accent.copy(alpha = 0.85f) else theme.boardBorder,
            topLeft = Offset(sx + 2f, sy + 2f),
            size = Size(size.width - 4f, size.height - 4f),
            cornerRadius = CornerRadius(size.width * 0.046f, size.width * 0.046f),
            style = Stroke(width = if (activePowerUp != null) 5f else 3f)
        )

        // Cells & empty grid
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val tx = sx + pad + c * cellSize
                val ty = sy + pad + r * cellSize
                val gap = cellSize * 0.06f
                val isPreviewClearLine = r in clearPreview.rows || c in clearPreview.cols

                drawRoundRect(
                    color = if ((r + c) % 2 == 0) theme.boardCellEmpty else theme.boardCellEmptyAlt,
                    topLeft = Offset(tx + gap, ty + gap),
                    size = Size(cellSize - gap * 2f, cellSize - gap * 2f),
                    cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
                )

                val cell = board[r][c]
                if (cell.occupied) {
                    drawStyledBlockCell(
                        topLeft = Offset(tx, ty),
                        cellSize = cellSize,
                        colorIndex = cell.colorIndex,
                        skin = skin,
                        palette = palette,
                        colorblindMode = colorblindMode,
                        collectible = cell.collectible,
                        shimmerPhase = shimmerPhase,
                        isHighlightedClear = isPreviewClearLine
                    )
                } else if (isPreviewClearLine) {
                    drawRoundRect(
                        color = theme.accent.copy(alpha = 0.22f),
                        topLeft = Offset(tx + gap, ty + gap),
                        size = Size(cellSize - gap * 2f, cellSize - gap * 2f),
                        cornerRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
                    )
                }
            }
        }

        // Ghost placement preview
        if (previewShape != null && previewAnchor != null) {
            for (cell in previewShape.cells) {
                val r = previewAnchor.r + cell.r
                val c = previewAnchor.c + cell.c
                if (r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE) {
                    val tx = sx + pad + c * cellSize
                    val ty = sy + pad + r * cellSize
                    if (canPlacePreview) {
                        drawStyledBlockCell(
                            topLeft = Offset(tx, ty),
                            cellSize = cellSize,
                            colorIndex = previewShape.colorIndex,
                            skin = skin,
                            palette = palette,
                            colorblindMode = false,
                            alpha = 0.45f,
                            shimmerPhase = shimmerPhase
                        )
                    } else {
                        val gap = cellSize * 0.08f
                        drawRoundRect(
                            color = Color(0xFFFF4D6D).copy(alpha = 0.42f),
                            topLeft = Offset(tx + gap, ty + gap),
                            size = Size(cellSize - gap * 2f, cellSize - gap * 2f),
                            cornerRadius = CornerRadius(cellSize * 0.2f, cellSize * 0.2f)
                        )
                    }
                }
            }
        }

        // Line-clearing light sweep beams
        for (sweep in lineSweeps) {
            val alpha = (1f - sweep.progress).coerceIn(0f, 1f)
            if (sweep.isRow) {
                val topY = sy + pad + sweep.index * cellSize
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, sweep.color.copy(alpha = alpha * 0.85f), Color.White.copy(alpha = alpha * 0.9f), sweep.color.copy(alpha = alpha * 0.85f), Color.Transparent),
                        startY = topY,
                        endY = topY + cellSize
                    ),
                    topLeft = Offset(sx + pad, topY),
                    size = Size(innerSize, cellSize)
                )
            } else {
                val leftX = sx + pad + sweep.index * cellSize
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, sweep.color.copy(alpha = alpha * 0.85f), Color.White.copy(alpha = alpha * 0.9f), sweep.color.copy(alpha = alpha * 0.85f), Color.Transparent),
                        startX = leftX,
                        endX = leftX + cellSize
                    ),
                    topLeft = Offset(leftX, sy + pad),
                    size = Size(cellSize, innerSize)
                )
            }
        }

        // Shockwaves
        for (sw in shockwaves) {
            val rad = min(size.width, size.height) * 0.62f * sw.progress
            val alpha = (1f - sw.progress).coerceIn(0f, 1f)
            drawCircle(
                color = sw.color.copy(alpha = alpha * 0.65f),
                radius = rad,
                center = Offset(sw.cx * size.width, sw.cy * size.height),
                style = Stroke(width = (1f - sw.progress) * 14f + 2f)
            )
        }

        // Particles
        for (p in particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val px = p.x * size.width
            val py = p.y * size.height
            if (p.isSquare) {
                drawRoundRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(px - p.radius, py - p.radius),
                    size = Size(p.radius * 2f, p.radius * 2f),
                    cornerRadius = CornerRadius(p.radius * 0.4f, p.radius * 0.4f)
                )
            } else {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius,
                    center = Offset(px, py)
                )
            }
        }

        // Floating score numbers
        if (floatingTexts.isNotEmpty()) {
            drawIntoCanvas { canvas ->
                for (ft in floatingTexts) {
                    val alpha = ((1f - ft.progress) * 1.4f).coerceIn(0f, 1f)
                    val px = ft.x * size.width
                    val py = (ft.y - ft.progress * 0.14f) * size.height
                    floatingPaint.textSize = (cellSize * 0.56f * ft.scale)
                    floatingPaint.color = android.graphics.Color.argb(
                        (alpha * 255).toInt(), 8, 12, 30
                    )
                    canvas.nativeCanvas.drawText(ft.text, px + 2f, py + 3f, floatingPaint)
                    floatingPaint.color = android.graphics.Color.argb(
                        (alpha * 255).toInt(),
                        (ft.color.red * 255).toInt(),
                        (ft.color.green * 255).toInt(),
                        (ft.color.blue * 255).toInt()
                    )
                    canvas.nativeCanvas.drawText(ft.text, px, py, floatingPaint)
                }
            }
        }
    }
}
