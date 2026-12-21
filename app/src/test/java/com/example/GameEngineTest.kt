package com.example

import com.example.game.BOARD_SIZE
import com.example.game.BlockShape
import com.example.game.CellState
import com.example.game.CollectibleType
import com.example.game.GameEngine
import com.example.game.GridPos
import com.example.game.PowerUpType
import com.example.game.ShapeCatalog
import com.example.game.TrayPiece
import com.example.game.emptyBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun placementPreventsOverlapAndBounds() {
        val board = emptyBoard().map { it.toMutableList() }.toMutableList()
        board[2][2] = CellState(occupied = true, colorIndex = 1)
        val dot = BlockShape("dot", "Dot", listOf(GridPos(0, 0)), 0)
        assertFalse(GameEngine.canPlace(board, dot, 2, 2))
        assertFalse(GameEngine.canPlace(board, dot, -1, 0))
        assertFalse(GameEngine.canPlace(board, dot, BOARD_SIZE, 0))
        assertNull(GameEngine.placePiece(board, dot, 2, 2, 0, 0))
        assertTrue(GameEngine.canPlace(board, dot, 2, 3))
    }

    @Test
    fun simultaneousRowAndColumnClearWithComboAndCollectible() {
        val board = emptyBoard().map { it.toMutableList() }.toMutableList()
        for (c in 0 until BOARD_SIZE) {
            if (c != 5) board[5][c] = CellState(occupied = true, colorIndex = 2, collectible = if (c == 0) CollectibleType.STAR else null)
        }
        for (r in 0 until BOARD_SIZE) {
            if (r != 5) board[r][5] = CellState(occupied = true, colorIndex = 3)
        }
        val dot = BlockShape("dot", "Dot", listOf(GridPos(0, 0)), 4)

        val preview = GameEngine.previewClearLines(board, dot, 5, 5)
        assertEquals(setOf(5), preview.rows)
        assertEquals(setOf(5), preview.cols)
        assertEquals(2, preview.totalLines)

        val out = GameEngine.placePiece(board, dot, 5, 5, currentCombo = 1, currentStreakGrace = 1)
        assertNotNull(out)
        out!!
        assertEquals(2, out.totalLinesCleared)
        assertEquals(2, out.newCombo)
        assertEquals(1, out.collectedCount)
        assertFalse(out.newBoard[5][5].occupied)
        assertTrue(out.pointsEarned > 400)
    }

    @Test
    fun powerUpsClearExpectedCells() {
        val board = emptyBoard().map { it.toMutableList() }.toMutableList()
        board[4][4] = CellState(true, 1)
        board[4][5] = CellState(true, 2)
        board[3][4] = CellState(true, 1)
        board[0][0] = CellState(true, 1)

        val hammer = GameEngine.applyTargetedPowerUp(board, PowerUpType.HAMMER, 4, 4)
        assertTrue(hammer.success)
        assertFalse(hammer.newBoard[4][4].occupied)
        assertTrue(hammer.newBoard[4][5].occupied)

        val bomb = GameEngine.applyTargetedPowerUp(board, PowerUpType.BOMB, 4, 4)
        assertTrue(bomb.success)
        assertEquals(3, bomb.clearedPositions.size)

        val rainbow = GameEngine.applyTargetedPowerUp(board, PowerUpType.RAINBOW, 4, 4)
        assertTrue(rainbow.success)
        assertEquals(3, rainbow.clearedPositions.size) // all colorIndex=1 cells
        assertTrue(rainbow.newBoard[4][5].occupied)

        val laser = GameEngine.applyTargetedPowerUp(board, PowerUpType.LASER, 4, 0)
        assertTrue(laser.success)
        assertEquals(2, laser.clearedPositions.size)
    }

    @Test
    fun gameOverDetectedWhenNoTrayPieceFits() {
        val full = List(BOARD_SIZE) { List(BOARD_SIZE) { CellState(true, 0) } }
        val tray = listOf(TrayPiece(1, BlockShape("dot", "Dot", listOf(GridPos(0, 0)), 0)))
        assertFalse(GameEngine.hasAnyValidMove(full, tray))
    }

    @Test
    fun adventureLevelsGenerateDistinctFairBoards() {
        val lvl1 = ShapeCatalog.generateAdventureLevel(1)
        val lvl25 = ShapeCatalog.generateAdventureLevel(25)
        val lvl1050 = ShapeCatalog.generateAdventureLevel(1050)
        assertNotNull(lvl1.objective)
        assertTrue(lvl1.objective!!.targetCount > 0)
        assertEquals("Beginner", lvl1.tierName)
        assertEquals("Intermediate", lvl25.tierName)
        assertEquals("Master", lvl1050.tierName)
    }
}
