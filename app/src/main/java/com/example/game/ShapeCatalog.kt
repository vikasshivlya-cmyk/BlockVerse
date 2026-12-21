package com.example.game

import kotlin.random.Random

/**
 * 24+ varied block shapes + smart fair piece generator + procedural
 * generator for 1000+ Adventure levels, Daily Challenges, and Brain Training puzzles.
 */
object ShapeCatalog {

    private data class ShapeTemplate(
        val id: String,
        val name: String,
        val coords: List<Pair<Int, Int>>,
        val difficulty: Int
    )

    private val templates: List<ShapeTemplate> = listOf(
        // Easy / singles / small bars
        ShapeTemplate("dot", "Dot", listOf(0 to 0), 1),
        ShapeTemplate("h2", "Duo H", listOf(0 to 0, 0 to 1), 1),
        ShapeTemplate("v2", "Duo V", listOf(0 to 0, 1 to 0), 1),
        ShapeTemplate("h3", "Bar 3H", listOf(0 to 0, 0 to 1, 0 to 2), 1),
        ShapeTemplate("v3", "Bar 3V", listOf(0 to 0, 1 to 0, 2 to 0), 1),
        ShapeTemplate("sq2", "Quad", listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), 1),
        ShapeTemplate("sm_l1", "Corner A", listOf(0 to 0, 1 to 0, 1 to 1), 1),
        ShapeTemplate("sm_l2", "Corner B", listOf(0 to 0, 0 to 1, 1 to 0), 1),
        ShapeTemplate("sm_l3", "Corner C", listOf(0 to 0, 0 to 1, 1 to 1), 1),
        ShapeTemplate("sm_l4", "Corner D", listOf(0 to 1, 1 to 0, 1 to 1), 1),

        // Medium bars & tetrominoes
        ShapeTemplate("h4", "Bar 4H", listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), 2),
        ShapeTemplate("v4", "Bar 4V", listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0), 2),
        ShapeTemplate("t_up", "T Up", listOf(0 to 1, 1 to 0, 1 to 1, 1 to 2), 2),
        ShapeTemplate("t_dn", "T Down", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), 2),
        ShapeTemplate("t_lt", "T Left", listOf(0 to 1, 1 to 0, 1 to 1, 2 to 1), 2),
        ShapeTemplate("t_rt", "T Right", listOf(0 to 0, 1 to 0, 1 to 1, 2 to 0), 2),
        ShapeTemplate("l_a", "L Tall", listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1), 2),
        ShapeTemplate("l_b", "J Tall", listOf(0 to 1, 1 to 1, 2 to 0, 2 to 1), 2),
        ShapeTemplate("l_c", "L Wide", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0), 2),
        ShapeTemplate("l_d", "J Wide", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 2), 2),
        ShapeTemplate("s_h", "S Zig", listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1), 2),
        ShapeTemplate("z_h", "Z Zig", listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), 2),
        ShapeTemplate("rect23", "Brick 2x3", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2), 2),
        ShapeTemplate("rect32", "Brick 3x2", listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1, 2 to 0, 2 to 1), 2),

        // Tricky big shapes
        ShapeTemplate("h5", "Bar 5H", listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4), 3),
        ShapeTemplate("v5", "Bar 5V", listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0), 3),
        ShapeTemplate("sq3", "Mega 3x3", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2, 2 to 0, 2 to 1, 2 to 2), 3),
        ShapeTemplate("big_l1", "Big Corner A", listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2), 3),
        ShapeTemplate("big_l2", "Big Corner B", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2), 3),
        ShapeTemplate("plus", "Plus", listOf(0 to 1, 1 to 0, 1 to 1, 1 to 2, 2 to 1), 3)
    )

    fun randomShape(random: Random, maxDifficulty: Int = 3): BlockShape {
        val pool = templates.filter { it.difficulty <= maxDifficulty }
        val chosen = pool[random.nextInt(pool.size)]
        val colorIdx = random.nextInt(7)
        return BlockShape(
            id = chosen.id,
            name = chosen.name,
            cells = chosen.coords.map { GridPos(it.first, it.second) },
            colorIndex = colorIdx,
            difficulty = chosen.difficulty
        )
    }

    /**
     * Generates a varied yet fair tray of 3 pieces tailored to current board occupancy.
     * Guarantees at least 1 piece can fit whenever the board isn't completely packed.
     */
    fun generateFairTray(
        board: List<List<CellState>>,
        nextUidStart: Int,
        random: Random = Random.Default,
        difficultyTier: Int = 1
    ): Pair<List<TrayPiece>, Int> {
        val occupied = board.sumOf { row -> row.count { it.occupied } }
        val fillRatio = occupied.toFloat() / (BOARD_SIZE * BOARD_SIZE)

        val maxDiff = when {
            fillRatio > 0.72f -> 1
            fillRatio > 0.52f -> 2
            difficultyTier >= 3 -> 3
            else -> if (random.nextFloat() < 0.35f) 3 else 2
        }

        val pieces = mutableListOf<TrayPiece>()
        var uid = nextUidStart
        repeat(3) { index ->
            var candidate = randomShape(random, if (index == 0 && fillRatio > 0.55f) 1 else maxDiff)
            // Ensure first piece fits somewhere on the board for fair gameplay
            if (index == 0 && !GameEngine.canShapeFitAnywhere(board, candidate)) {
                val fitting = templates.shuffled(random).firstOrNull { tpl ->
                    val s = BlockShape(tpl.id, tpl.name, tpl.coords.map { GridPos(it.first, it.second) }, 0, tpl.difficulty)
                    GameEngine.canShapeFitAnywhere(board, s)
                }
                if (fitting != null) {
                    candidate = BlockShape(
                        fitting.id,
                        fitting.name,
                        fitting.coords.map { GridPos(it.first, it.second) },
                        random.nextInt(7),
                        fitting.difficulty
                    )
                }
            }
            // Avoid 3 identical shapes in one tray
            var tries = 0
            while (tries < 6 && pieces.any { it.shape.id == candidate.id }) {
                candidate = randomShape(random, maxDiff)
                tries++
            }
            pieces.add(TrayPiece(uid = uid++, shape = candidate))
        }
        return pieces to uid
    }

    /**
     * Generates 1000+ unique, fair Adventure levels with distinct pre-set patterns,
     * collectible objectives, tiers (Beginner -> Master), and balanced move limits.
     */
    fun generateAdventureLevel(levelNumber: Int): LevelConfig {
        val safeLevel = levelNumber.coerceIn(1, 1200)
        val rng = Random(safeLevel * 7919L + 2026L)
        val (tierName, worldName) = when {
            safeLevel <= 10 -> "Beginner" to "Crystal Meadow"
            safeLevel <= 30 -> "Intermediate" to "Neon Archipelago"
            safeLevel <= 75 -> "Advanced" to "Violet Nebula"
            safeLevel <= 200 -> "Expert" to "Solar Citadel"
            else -> "Master" to "Infinity Core"
        }

        val collectiblePool = CollectibleType.entries
        val collectibleType = collectiblePool[(safeLevel - 1) % collectiblePool.size]
        val targetCollectibles = (4 + (safeLevel / 4)).coerceAtMost(16)
        val moveLimit = (18 + (safeLevel / 5)).coerceAtMost(32)
        val targetScore = 220 + safeLevel * 55

        val board = MutableList(BOARD_SIZE) { MutableList(BOARD_SIZE) { CellState() } }

        // Place structured starter blocks (never filling an entire row/col so it's clean!)
        val patternStyle = safeLevel % 5
        val placedPositions = mutableListOf<GridPos>()
        when (patternStyle) {
            0 -> { // Scattered diamond cluster in center
                for (r in 3..6) for (c in 3..6) {
                    if ((r + c) % 2 == 0) {
                        board[r][c] = CellState(true, rng.nextInt(7))
                        placedPositions.add(GridPos(r, c))
                    }
                }
            }
            1 -> { // Four corner anchors
                val corners = listOf(1 to 1, 1 to 2, 2 to 1, 1 to 8, 1 to 7, 2 to 8, 8 to 1, 7 to 1, 8 to 2, 8 to 8, 7 to 8, 8 to 7)
                corners.forEach { (r, c) ->
                    board[r][c] = CellState(true, rng.nextInt(7))
                    placedPositions.add(GridPos(r, c))
                }
            }
            2 -> { // Twin horizontal ledges
                for (c in 1..4) {
                    board[4][c] = CellState(true, rng.nextInt(7))
                    placedPositions.add(GridPos(4, c))
                }
                for (c in 5..8) {
                    board[5][c] = CellState(true, rng.nextInt(7))
                    placedPositions.add(GridPos(5, c))
                }
            }
            3 -> { // Cross frame
                for (i in 2..7) {
                    if (i != 4 && i != 5) {
                        board[i][4] = CellState(true, rng.nextInt(7))
                        board[4][i] = CellState(true, rng.nextInt(7))
                        placedPositions.add(GridPos(i, 4))
                        placedPositions.add(GridPos(4, i))
                    }
                }
            }
            else -> { // Checkerboard ring
                for (r in 2..7) for (c in 2..7) {
                    val onRing = r == 2 || r == 7 || c == 2 || c == 7
                    if (onRing && (r + c) % 2 == 0) {
                        board[r][c] = CellState(true, rng.nextInt(7))
                        placedPositions.add(GridPos(r, c))
                    }
                }
            }
        }

        // Sprinkle extra blocks based on difficulty (capped safely so board stays open)
        val extra = (safeLevel / 6).coerceAtMost(10)
        var added = 0
        var guard = 0
        while (added < extra && guard < 100) {
            guard++
            val r = rng.nextInt(1, BOARD_SIZE - 1)
            val c = rng.nextInt(1, BOARD_SIZE - 1)
            if (!board[r][c].occupied &&
                board[r].count { it.occupied } < 6 &&
                board.count { it[c].occupied } < 6
            ) {
                board[r][c] = CellState(true, rng.nextInt(7))
                placedPositions.add(GridPos(r, c))
                added++
            }
        }

        // Embed collectibles onto occupied cells
        placedPositions.shuffle(rng)
        val actualTarget = targetCollectibles.coerceAtMost(placedPositions.size)
        for (i in 0 until actualTarget) {
            val p = placedPositions[i]
            val cur = board[p.r][p.c]
            board[p.r][p.c] = cur.copy(collectible = collectibleType)
        }

        return LevelConfig(
            levelNumber = safeLevel,
            tierName = tierName,
            worldName = worldName,
            moveLimit = moveLimit,
            targetScore = targetScore,
            objective = AdventureObjective(
                type = collectibleType,
                targetCount = actualTarget,
                collectedCount = 0,
                targetScore = targetScore
            ),
            initialBoard = board.map { it.toList() },
            seed = safeLevel * 7919L
        )
    }

    /** Deterministic puzzle shared by every player for a given calendar date key (YYYY-MM-DD). */
    fun generateDailyChallenge(dateKey: String): LevelConfig {
        val seed = dateKey.hashCode().toLong() * 31337L + 101L
        val rng = Random(seed)
        val board = MutableList(BOARD_SIZE) { MutableList(BOARD_SIZE) { CellState() } }
        val positions = mutableListOf<GridPos>()
        for (r in 2..7) for (c in 2..7) {
            if (rng.nextFloat() < 0.34f &&
                board[r].count { it.occupied } < 5 &&
                board.count { it[c].occupied } < 5
            ) {
                board[r][c] = CellState(true, rng.nextInt(7))
                positions.add(GridPos(r, c))
            }
        }
        positions.shuffle(rng)
        val stars = 6.coerceAtMost(positions.size)
        for (i in 0 until stars) {
            val p = positions[i]
            board[p.r][p.c] = board[p.r][p.c].copy(collectible = CollectibleType.STAR)
        }
        return LevelConfig(
            levelNumber = 0,
            tierName = "Daily Seed",
            worldName = "Daily Challenge · $dateKey",
            moveLimit = 22,
            targetScore = 900,
            objective = AdventureObjective(CollectibleType.STAR, stars, 0, 900),
            initialBoard = board.map { it.toList() },
            seed = seed
        )
    }

    /** Strategic pattern-clearing Brain Training challenges (no fake IQ claims). */
    fun generateBrainPuzzle(stage: Int): LevelConfig {
        val rng = Random(stage * 4099L + 88L)
        val board = MutableList(BOARD_SIZE) { MutableList(BOARD_SIZE) { CellState() } }
        val positions = mutableListOf<GridPos>()
        // Create near-complete tactical rows/columns so smart players can trigger double/triple clears!
        val targetRows = listOf(3, 6)
        targetRows.forEach { r ->
            val gap1 = rng.nextInt(2, 5)
            val gap2 = rng.nextInt(5, 8)
            for (c in 0 until BOARD_SIZE) {
                if (c != gap1 && c != gap2) {
                    board[r][c] = CellState(true, (r + c) % 7)
                    positions.add(GridPos(r, c))
                }
            }
        }
        positions.shuffle(rng)
        val gems = 4.coerceAtMost(positions.size)
        for (i in 0 until gems) {
            val p = positions[i]
            board[p.r][p.c] = board[p.r][p.c].copy(collectible = CollectibleType.CRYSTAL)
        }
        return LevelConfig(
            levelNumber = stage,
            tierName = "Tactical #$stage",
            worldName = "Pattern Studio",
            moveLimit = 10 + (stage % 5),
            targetScore = 450 + stage * 90,
            objective = AdventureObjective(CollectibleType.CRYSTAL, gems, 0, 450 + stage * 90),
            initialBoard = board.map { it.toList() },
            seed = stage * 4099L
        )
    }
}
