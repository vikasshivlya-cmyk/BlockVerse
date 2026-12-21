package com.example.game

/**
 * Pure Kotlin deterministic engine for the 10x10 Blockverse board.
 * Handles placement validation, line-clear previews, simultaneous row+col clears,
 * combo multipliers, power-ups, victory/game-over checks, and rewards.
 */
object GameEngine {

    data class ClearPreview(
        val rows: Set<Int>,
        val cols: Set<Int>
    ) {
        val totalLines: Int get() = rows.size + cols.size
    }

    data class PlacementOutcome(
        val newBoard: List<List<CellState>>,
        val placedCells: List<GridPos>,
        val clearedRows: List<Int>,
        val clearedCols: List<Int>,
        val clearedPositions: List<GridPos>,
        val collectedCount: Int,
        val pointsEarned: Int,
        val newCombo: Int,
        val newStreakGrace: Int
    ) {
        val totalLinesCleared: Int get() = clearedRows.size + clearedCols.size
    }

    data class PowerUpOutcome(
        val newBoard: List<List<CellState>>,
        val clearedPositions: List<GridPos>,
        val collectedCount: Int,
        val pointsEarned: Int,
        val success: Boolean
    )

    fun canPlace(
        board: List<List<CellState>>,
        shape: BlockShape,
        anchorR: Int,
        anchorC: Int
    ): Boolean {
        for (cell in shape.cells) {
            val r = anchorR + cell.r
            val c = anchorC + cell.c
            if (r !in 0 until BOARD_SIZE || c !in 0 until BOARD_SIZE) return false
            if (board[r][c].occupied) return false
        }
        return true
    }

    fun canShapeFitAnywhere(board: List<List<CellState>>, shape: BlockShape): Boolean {
        for (r in 0..(BOARD_SIZE - shape.rows)) {
            for (c in 0..(BOARD_SIZE - shape.cols)) {
                if (canPlace(board, shape, r, c)) return true
            }
        }
        return false
    }

    fun hasAnyValidMove(board: List<List<CellState>>, tray: List<TrayPiece>): Boolean {
        return tray.any { !it.used && canShapeFitAnywhere(board, it.shape) }
    }

    /** Computes which rows and columns WOULD clear if shape is placed at (anchorR, anchorC). */
    fun previewClearLines(
        board: List<List<CellState>>,
        shape: BlockShape,
        anchorR: Int,
        anchorC: Int
    ): ClearPreview {
        if (!canPlace(board, shape, anchorR, anchorC)) {
            return ClearPreview(emptySet(), emptySet())
        }
        val placed = shape.cells.map { GridPos(anchorR + it.r, anchorC + it.c) }.toSet()
        val rows = mutableSetOf<Int>()
        val cols = mutableSetOf<Int>()
        for (r in 0 until BOARD_SIZE) {
            if ((0 until BOARD_SIZE).all { c -> board[r][c].occupied || GridPos(r, c) in placed }) {
                rows.add(r)
            }
        }
        for (c in 0 until BOARD_SIZE) {
            if ((0 until BOARD_SIZE).all { r -> board[r][c].occupied || GridPos(r, c) in placed }) {
                cols.add(c)
            }
        }
        return ClearPreview(rows, cols)
    }

    fun placePiece(
        board: List<List<CellState>>,
        shape: BlockShape,
        anchorR: Int,
        anchorC: Int,
        currentCombo: Int,
        currentStreakGrace: Int
    ): PlacementOutcome? {
        if (!canPlace(board, shape, anchorR, anchorC)) return null

        val mutable = board.map { it.toMutableList() }.toMutableList()
        val placedPositions = mutableListOf<GridPos>()
        for (cell in shape.cells) {
            val r = anchorR + cell.r
            val c = anchorC + cell.c
            mutable[r][c] = CellState(occupied = true, colorIndex = shape.colorIndex)
            placedPositions.add(GridPos(r, c))
        }

        val fullRows = (0 until BOARD_SIZE).filter { r -> mutable[r].all { it.occupied } }
        val fullCols = (0 until BOARD_SIZE).filter { c -> (0 until BOARD_SIZE).all { r -> mutable[r][c].occupied } }
        val linesCleared = fullRows.size + fullCols.size

        val clearedPositions = mutableSetOf<GridPos>()
        var collected = 0
        for (r in fullRows) {
            for (c in 0 until BOARD_SIZE) {
                if (mutable[r][c].collectible != null) collected++
                clearedPositions.add(GridPos(r, c))
            }
        }
        for (c in fullCols) {
            for (r in 0 until BOARD_SIZE) {
                if (GridPos(r, c) !in clearedPositions && mutable[r][c].collectible != null) collected++
                clearedPositions.add(GridPos(r, c))
            }
        }
        for (pos in clearedPositions) {
            mutable[pos.r][pos.c] = CellState()
        }

        val placementPoints = shape.cells.size * 10
        val newCombo: Int
        val newGrace: Int
        val clearPoints: Int
        if (linesCleared > 0) {
            newCombo = currentCombo + 1
            newGrace = 2
            val baseLinePts = when (linesCleared) {
                1 -> 100
                2 -> 280
                3 -> 540
                else -> linesCleared * 240
            }
            val multiplier = 1.0 + (newCombo - 1) * 0.5
            clearPoints = (baseLinePts * multiplier).toInt() + collected * 60
        } else {
            if (currentStreakGrace > 0) {
                newCombo = currentCombo
                newGrace = currentStreakGrace - 1
            } else {
                newCombo = 0
                newGrace = 0
            }
            clearPoints = 0
        }

        return PlacementOutcome(
            newBoard = mutable.map { it.toList() },
            placedCells = placedPositions,
            clearedRows = fullRows,
            clearedCols = fullCols,
            clearedPositions = clearedPositions.toList(),
            collectedCount = collected,
            pointsEarned = placementPoints + clearPoints,
            newCombo = newCombo,
            newStreakGrace = newGrace
        )
    }

    fun applyTargetedPowerUp(
        board: List<List<CellState>>,
        type: PowerUpType,
        targetR: Int,
        targetC: Int
    ): PowerUpOutcome {
        if (targetR !in 0 until BOARD_SIZE || targetC !in 0 until BOARD_SIZE) {
            return PowerUpOutcome(board, emptyList(), 0, 0, false)
        }
        val mutable = board.map { it.toMutableList() }.toMutableList()
        val cleared = mutableListOf<GridPos>()
        var collected = 0

        fun clearCell(r: Int, c: Int) {
            if (r !in 0 until BOARD_SIZE || c !in 0 until BOARD_SIZE) return
            val cell = mutable[r][c]
            if (cell.occupied) {
                if (cell.collectible != null) collected++
                mutable[r][c] = CellState()
                cleared.add(GridPos(r, c))
            }
        }

        when (type) {
            PowerUpType.HAMMER -> {
                if (!mutable[targetR][targetC].occupied) {
                    return PowerUpOutcome(board, emptyList(), 0, 0, false)
                }
                clearCell(targetR, targetC)
            }
            PowerUpType.BOMB -> {
                for (dr in -1..1) for (dc in -1..1) {
                    clearCell(targetR + dr, targetC + dc)
                }
                if (cleared.isEmpty()) return PowerUpOutcome(board, emptyList(), 0, 0, false)
            }
            PowerUpType.RAINBOW -> {
                val cell = mutable[targetR][targetC]
                if (!cell.occupied) return PowerUpOutcome(board, emptyList(), 0, 0, false)
                val targetColor = cell.colorIndex
                for (r in 0 until BOARD_SIZE) for (c in 0 until BOARD_SIZE) {
                    if (mutable[r][c].occupied && mutable[r][c].colorIndex == targetColor) {
                        clearCell(r, c)
                    }
                }
            }
            PowerUpType.LASER -> {
                for (c in 0 until BOARD_SIZE) clearCell(targetR, c)
                if (cleared.isEmpty()) return PowerUpOutcome(board, emptyList(), 0, 0, false)
            }
            else -> return PowerUpOutcome(board, emptyList(), 0, 0, false)
        }

        return PowerUpOutcome(
            newBoard = mutable.map { it.toList() },
            clearedPositions = cleared,
            collectedCount = collected,
            pointsEarned = cleared.size * 25 + collected * 60,
            success = true
        )
    }

    fun calculateStars(score: Int, targetScore: Int, movesLeft: Int): Int {
        if (targetScore <= 0) return 1
        return when {
            score >= (targetScore * 1.45f).toInt() || movesLeft >= 8 -> 3
            score >= (targetScore * 1.05f).toInt() || movesLeft >= 4 -> 2
            else -> 1
        }
    }

    fun calculateRewards(mode: GameMode, score: Int, isVictory: Boolean, stars: Int): Triple<Int, Int, Int> {
        val baseCoins = (score / 18).coerceIn(15, 220)
        val bonusCoins = if (isVictory) 60 + stars * 30 else 0
        val coins = baseCoins + bonusCoins
        val gems = when {
            mode == GameMode.DAILY && isVictory -> 5
            isVictory && stars == 3 -> 3
            isVictory -> 1
            score >= 1500 -> 2
            else -> 0
        }
        val xp = (score / 12).coerceIn(20, 320) + if (isVictory) 90 else 0
        return Triple(coins, gems, xp)
    }

    fun checkNewlyUnlockedAchievements(
        progress: PlayerProgress,
        sessionScore: Int,
        sessionBestCombo: Int,
        wonBattle: Boolean = false
    ): List<AchievementDef> {
        val already = progress.unlockedAchievements
        val newly = mutableListOf<AchievementDef>()
        for (def in AllAchievements) {
            if (def.id in already) continue
            val earned = when (def.id) {
                "first_clear" -> progress.stats.totalLinesCleared >= 1
                "combo_3" -> maxOf(progress.stats.bestCombo, sessionBestCombo) >= 3
                "combo_5" -> maxOf(progress.stats.bestCombo, sessionBestCombo) >= 5
                "score_1000" -> sessionScore >= 1000 || progress.stats.highScoreClassic >= 1000
                "score_5000" -> sessionScore >= 5000 || progress.stats.highScoreClassic >= 5000
                "adv_5" -> progress.stats.levelsCompleted >= 5
                "adv_15" -> progress.stats.levelsCompleted >= 15
                "daily_3" -> progress.stats.dailyStreak >= 3
                "lines_100" -> progress.stats.totalLinesCleared >= 100
                "image_1" -> progress.stats.imagePuzzlesSolved >= 1
                "secret_theme" -> "liquid_chrome" in progress.unlockedThemes || "holographic" in progress.unlockedSkins
                "battle_1" -> wonBattle || progress.stats.battlesWon >= 1
                else -> false
            }
            if (earned) newly.add(def)
        }
        return newly
    }
}
