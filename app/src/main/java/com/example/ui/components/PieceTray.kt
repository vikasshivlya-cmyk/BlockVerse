package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.BlockSkin
import com.example.game.TrayPiece
import com.example.ui.theme.ColorblindBlockColors
import com.example.ui.theme.LocalVibeTheme
import kotlin.math.min

/**
 * 3-piece tray supporting both Tap-to-Select AND smooth Drag-onto-Board controls.
 */
@Composable
fun PieceTray(
    tray: List<TrayPiece>,
    selectedIndex: Int?,
    skin: BlockSkin,
    colorblindMode: Boolean,
    shimmerPhase: Float,
    canFitFlags: List<Boolean>,
    onSelect: (Int) -> Unit,
    onDragStart: (Int, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalVibeTheme.current
    val palette = if (colorblindMode) ColorblindBlockColors else theme.blockColors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(98.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tray.forEachIndexed { index, piece ->
            val isSelected = selectedIndex == index && !piece.used
            val fits = canFitFlags.getOrNull(index) ?: true
            var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        when {
                            isSelected -> theme.primary.copy(alpha = 0.20f)
                            else -> theme.surface
                        }
                    )
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = when {
                            isSelected -> theme.primary
                            !piece.used && !fits -> Color(0x88FF4D6D)
                            else -> theme.boardBorder.copy(alpha = 0.45f)
                        },
                        shape = RoundedCornerShape(18.dp)
                    )
                    .alpha(if (piece.used) 0.18f else if (fits) 1f else 0.52f)
                    .onGloballyPositioned { slotCoords = it }
                    .semantics {
                        contentDescription = if (piece.used) "Used piece slot" else "Piece ${piece.shape.name}"
                    }
                    .clickable(enabled = !piece.used) { onSelect(index) }
                    .pointerInput(piece.uid, piece.used) {
                        if (piece.used) return@pointerInput
                        detectDragGestures(
                            onDragStart = { localOffset ->
                                val root = slotCoords?.positionInRoot() ?: Offset.Zero
                                onDragStart(index, root + localOffset)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val root = slotCoords?.positionInRoot() ?: Offset.Zero
                                onDragMove(root + change.position)
                            },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragCancel() }
                        )
                    }
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!piece.used) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val shape = piece.shape
                        val maxCellW = size.width / maxOf(shape.cols, 3)
                        val maxCellH = size.height / maxOf(shape.rows, 3)
                        val cellSize = min(maxCellW, maxCellH) * 0.90f
                        val totalW = cellSize * shape.cols
                        val totalH = cellSize * shape.rows
                        val startX = (size.width - totalW) / 2f
                        val startY = (size.height - totalH) / 2f

                        for (cell in shape.cells) {
                            drawStyledBlockCell(
                                topLeft = Offset(startX + cell.c * cellSize, startY + cell.r * cellSize),
                                cellSize = cellSize,
                                colorIndex = shape.colorIndex,
                                skin = skin,
                                palette = palette,
                                colorblindMode = colorblindMode,
                                shimmerPhase = shimmerPhase
                            )
                        }
                    }
                }
            }
        }
    }
}
