package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SfxType
import com.example.audio.SoundEngine
import com.example.data.GameRepository
import com.example.data.LocalGameRepository
import com.example.game.AchievementDef
import com.example.game.AppScreen
import com.example.game.AvatarConfig
import com.example.game.BOARD_SIZE
import com.example.game.BattleChallenge
import com.example.game.BlockSkin
import com.example.game.FloatingText
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.GameSessionState
import com.example.game.GraphicsQuality
import com.example.game.GridPos
import com.example.game.LeaderboardEntry
import com.example.game.LineSweep
import com.example.game.MascotMood
import com.example.game.Particle
import com.example.game.PlayerProgress
import com.example.game.PowerUpType
import com.example.game.ScoreHistoryItem
import com.example.game.ScoreSnapshot
import com.example.game.SettingsState
import com.example.game.ShapeCatalog
import com.example.game.Shockwave
import com.example.ui.theme.AllVibeThemes
import com.example.ui.theme.themeById
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GameRepository = LocalGameRepository(application)
    val sound = SoundEngine()

    private val _screen = MutableStateFlow(AppScreen.SPLASH)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _progress = MutableStateFlow(repository.loadProgress())
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private val _session = MutableStateFlow(GameSessionState())
    val session: StateFlow<GameSessionState> = _session.asStateFlow()

    private val _particles = MutableStateFlow<List<Particle>>(emptyList())
    val particles: StateFlow<List<Particle>> = _particles.asStateFlow()

    private val _shockwaves = MutableStateFlow<List<Shockwave>>(emptyList())
    val shockwaves: StateFlow<List<Shockwave>> = _shockwaves.asStateFlow()

    private val _lineSweeps = MutableStateFlow<List<LineSweep>>(emptyList())
    val lineSweeps: StateFlow<List<LineSweep>> = _lineSweeps.asStateFlow()

    private val _floatingTexts = MutableStateFlow<List<FloatingText>>(emptyList())
    val floatingTexts: StateFlow<List<FloatingText>> = _floatingTexts.asStateFlow()

    private val _shakeIntensity = MutableStateFlow(0f)
    val shakeIntensity: StateFlow<Float> = _shakeIntensity.asStateFlow()

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    private val _showOnboarding = MutableStateFlow(false)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private var timerJob: Job? = null
    private var fxJob: Job? = null
    private var toastJob: Job? = null

    init {
        val st = _progress.value.settings
        sound.updateSettings(st.sfxVolume, st.musicVolume, st.isMuted)
        checkDailyLoginReward()
        startFxLoop()
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun shortDateLabel(): String =
        SimpleDateFormat("MMM d", Locale.US).format(Date())

    private fun checkDailyLoginReward() {
        val today = todayKey()
        val p = _progress.value
        if (p.stats.lastLoginDate != today) {
            val updated = p.copy(
                coins = p.coins + 80,
                stats = p.stats.copy(lastLoginDate = today)
            )
            saveProgress(updated)
            showToast("Daily Login Bonus: +80 Coins!")
            sound.play(SfxType.DAILY_REWARD)
        }
    }

    fun navigateTo(target: AppScreen) {
        sound.play(SfxType.CLICK)
        _screen.value = target
        if (target == AppScreen.GAME) {
            sound.startMusicLoop(_session.value.mode)
        } else if (target == AppScreen.HOME || target == AppScreen.SPLASH) {
            sound.stopMusicLoop()
        }
    }

    fun finishSplash() {
        sound.play(SfxType.CLICK)
        _screen.value = AppScreen.HOME
        if (!_progress.value.settings.hasSeenOnboarding) {
            _showOnboarding.value = true
        }
    }

    fun openOnboarding() {
        sound.play(SfxType.CLICK)
        _showOnboarding.value = true
    }

    fun dismissOnboarding() {
        _showOnboarding.value = false
        updateSettings { it.copy(hasSeenOnboarding = true) }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _toastBanner.value = message
        toastJob = viewModelScope.launch {
            delay(2600)
            _toastBanner.value = null
        }
    }

    // ─── Start / Restart Game Modes ───────────────────────────────────────────

    fun startMode(
        mode: GameMode,
        adventureLevel: Int = _progress.value.currentAdventureLevel,
        timeDurationSec: Int = 60,
        battleChallenge: BattleChallenge? = null
    ) {
        sound.play(SfxType.CLICK)
        timerJob?.cancel()
        clearFx()

        val p = _progress.value
        val levelCfg = when (mode) {
            GameMode.ADVENTURE -> ShapeCatalog.generateAdventureLevel(adventureLevel)
            GameMode.DAILY -> ShapeCatalog.generateDailyChallenge(todayKey())
            GameMode.BRAIN -> ShapeCatalog.generateBrainPuzzle(adventureLevel.coerceAtLeast(1))
            else -> null
        }

        val initialBoard = levelCfg?.initialBoard ?: List(BOARD_SIZE) {
            List(BOARD_SIZE) { com.example.game.CellState() }
        }
        val tier = (levelCfg?.levelNumber ?: 1) / 8 + 1
        val (tray, nextUid) = ShapeCatalog.generateFairTray(initialBoard, 1, Random.Default, tier)
        val bestForMode = when (mode) {
            GameMode.CLASSIC -> p.stats.highScoreClassic
            GameMode.TIME_ATTACK -> p.stats.highScoreTimeAttack
            GameMode.DAILY -> p.stats.highScoreDaily
            GameMode.ZEN -> p.stats.highScoreZen
            GameMode.BRAIN -> p.stats.highScoreBrain
            GameMode.BATTLE -> p.stats.highScoreBattle
            GameMode.ADVENTURE -> levelCfg?.targetScore ?: 0
        }

        val welcomeMsg = when (mode) {
            GameMode.CLASSIC -> "Clear lines to fire combos!"
            GameMode.ADVENTURE -> "${levelCfg?.worldName ?: "Adventure"} · Lvl $adventureLevel"
            GameMode.TIME_ATTACK -> "Combos add bonus seconds!"
            GameMode.DAILY -> "Daily Puzzle · Keep your streak!"
            GameMode.ZEN -> "Breathe & enjoy the flow."
            GameMode.BRAIN -> "Plan your limited moves!"
            GameMode.BATTLE -> "Beat ${battleChallenge?.rivalName ?: "Rival"}: ${battleChallenge?.targetScore ?: 1200}!"
        }

        _session.value = GameSessionState(
            mode = mode,
            board = initialBoard,
            tray = tray,
            powerUpCounts = p.powerUpInventory,
            bestScore = bestForMode,
            levelConfig = levelCfg,
            objective = levelCfg?.objective,
            timeAttackDurationSec = timeDurationSec,
            timeRemainingSec = timeDurationSec,
            rivalTargetScore = battleChallenge?.targetScore ?: 1200,
            rivalName = battleChallenge?.rivalName ?: "MiloPop",
            mascotMood = MascotMood.IDLE,
            mascotMessage = welcomeMsg,
            nextUid = nextUid
        )

        _screen.value = AppScreen.GAME
        sound.startMusicLoop(mode)
        if (mode == GameMode.TIME_ATTACK) startTimerLoop()
    }

    fun restartCurrentMode() {
        val cur = _session.value
        val lvl = cur.levelConfig?.levelNumber ?: _progress.value.currentAdventureLevel
        val challenge = if (cur.mode == GameMode.BATTLE) {
            BattleChallenge("retry", cur.rivalName, 0, 0, cur.rivalTargetScore, 220, "Match")
        } else null
        startMode(cur.mode, lvl, cur.timeAttackDurationSec, challenge)
    }

    fun nextAdventureLevel() {
        val curLvl = _session.value.levelConfig?.levelNumber ?: _progress.value.currentAdventureLevel
        startMode(_session.value.mode, adventureLevel = curLvl + 1)
    }

    fun togglePause() {
        sound.play(SfxType.CLICK)
        _session.update { it.copy(isPaused = !it.isPaused) }
    }

    fun exitToHome() {
        timerJob?.cancel()
        sound.stopMusicLoop()
        sound.play(SfxType.CLICK)
        _screen.value = AppScreen.HOME
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val s = _session.value
                if (s.isPaused || s.isGameOver || s.isVictory || _screen.value != AppScreen.GAME) continue
                if (s.freezeRemainingSec > 0) {
                    _session.update { it.copy(freezeRemainingSec = it.freezeRemainingSec - 1) }
                } else {
                    val next = s.timeRemainingSec - 1
                    if (next <= 0) {
                        _session.update { it.copy(timeRemainingSec = 0) }
                        finishRun(victory = false, reason = "Time's up!")
                        break
                    } else {
                        val mood = if (next <= 10) MascotMood.THINKING else s.mascotMood
                        val msg = if (next == 10) "10 seconds left! Go!" else s.mascotMessage
                        _session.update { it.copy(timeRemainingSec = next, mascotMood = mood, mascotMessage = msg) }
                    }
                }
            }
        }
    }

    // ─── Gameplay Actions ─────────────────────────────────────────────────────

    fun selectTrayPiece(index: Int) {
        val s = _session.value
        if (s.isGameOver || s.isVictory || s.isPaused) return
        val piece = s.tray.getOrNull(index) ?: return
        if (piece.used) return
        sound.play(SfxType.PICKUP)
        vibrate(14)
        _session.update {
            it.copy(
                selectedPieceIndex = if (it.selectedPieceIndex == index) null else index,
                activePowerUp = null
            )
        }
    }

    fun handleCellTap(r: Int, c: Int) {
        val s = _session.value
        if (s.isGameOver || s.isVictory || s.isPaused) return

        val power = s.activePowerUp
        if (power != null) {
            executeTargetedPowerUp(power, r, c)
            return
        }

        val selIdx = s.selectedPieceIndex ?: return
        val piece = s.tray.getOrNull(selIdx) ?: return
        if (piece.used) return

        // Center placement slightly around tapped cell for forgiving touch UX
        val anchorR = (r - piece.shape.rows / 2).coerceIn(0, BOARD_SIZE - piece.shape.rows)
        val anchorC = (c - piece.shape.cols / 2).coerceIn(0, BOARD_SIZE - piece.shape.cols)
        val placed = tryPlacePiece(selIdx, anchorR, anchorC)
        if (!placed) {
            tryPlacePiece(selIdx, r.coerceIn(0, BOARD_SIZE - piece.shape.rows), c.coerceIn(0, BOARD_SIZE - piece.shape.cols))
        }
    }

    fun tryPlacePiece(pieceIndex: Int, anchorR: Int, anchorC: Int): Boolean {
        val s = _session.value
        if (s.isGameOver || s.isVictory || s.isPaused) return false
        val piece = s.tray.getOrNull(pieceIndex) ?: return false
        if (piece.used) return false

        val outcome = GameEngine.placePiece(
            board = s.board,
            shape = piece.shape,
            anchorR = anchorR,
            anchorC = anchorC,
            currentCombo = s.combo,
            currentStreakGrace = s.streakGrace
        ) ?: run {
            sound.play(SfxType.INVALID)
            vibrate(28)
            _session.update { it.copy(mascotMood = MascotMood.THINKING, mascotMessage = "Oops, doesn't fit there!") }
            return false
        }

        // Save undo snapshot
        val snapshot = ScoreSnapshot(
            board = s.board,
            tray = s.tray,
            score = s.score,
            combo = s.combo,
            streakGrace = s.streakGrace,
            movesUsed = s.movesUsed,
            objective = s.objective
        )

        var newTray = s.tray.mapIndexed { i, tp -> if (i == pieceIndex) tp.copy(used = true) else tp }
        var nextUid = s.nextUid
        if (newTray.all { it.used }) {
            val tier = (s.levelConfig?.levelNumber ?: 1) / 8 + 1
            val generated = ShapeCatalog.generateFairTray(outcome.newBoard, nextUid, Random.Default, tier)
            newTray = generated.first
            nextUid = generated.second
        }

        val newScore = s.score + outcome.pointsEarned
        val newBestCombo = maxOf(s.bestCombo, outcome.newCombo)
        val newMoves = s.movesUsed + 1
        val timeBonus = if (s.mode == GameMode.TIME_ATTACK && outcome.totalLinesCleared > 0) {
            2 + outcome.totalLinesCleared * 2
        } else 0

        val newObj = s.objective?.let { obj ->
            obj.copy(collectedCount = (obj.collectedCount + outcome.collectedCount).coerceAtMost(obj.targetCount))
        }

        // Trigger SFX & FX
        val theme = themeById(_progress.value.selectedThemeId)
        val blockColor = theme.blockColors[piece.shape.colorIndex % theme.blockColors.size]
        val centerPos = Offset(
            (anchorC + piece.shape.cols / 2f) / BOARD_SIZE,
            (anchorR + piece.shape.rows / 2f) / BOARD_SIZE
        )

        sound.play(SfxType.PLACE)
        vibrate(if (outcome.totalLinesCleared > 0) 40 else 18)

        if (outcome.totalLinesCleared > 0) {
            when (outcome.totalLinesCleared) {
                1 -> sound.play(SfxType.CLEAR_1)
                2 -> sound.play(SfxType.CLEAR_2)
                3 -> sound.play(SfxType.CLEAR_3)
                else -> sound.play(SfxType.CLEAR_MEGA)
            }
            if (outcome.newCombo >= 2) sound.play(SfxType.COMBO_UP)
            if (outcome.collectedCount > 0) {
                sound.play(if (outcome.newCombo % 2 == 0) SfxType.GEM_COLLECT else SfxType.STAR_COLLECT)
            }
            spawnClearEffects(outcome.clearedRows, outcome.clearedCols, outcome.clearedPositions, outcome.newCombo, outcome.pointsEarned, blockColor)
        } else {
            spawnFloatingText("+${outcome.pointsEarned}", centerPos.x, centerPos.y, Color.White, 0.85f)
        }

        val (mood, message) = when {
            outcome.totalLinesCleared >= 3 -> MascotMood.CELEBRATE to "MEGA ${outcome.totalLinesCleared}x CLEAR!!"
            outcome.totalLinesCleared == 2 -> MascotMood.EXCITED to "DOUBLE CLEAR! Awesome!"
            outcome.newCombo >= 3 -> MascotMood.EXCITED to "${outcome.newCombo}x COMBO STREAK!"
            outcome.collectedCount > 0 -> MascotMood.HAPPY to "Collected +${outcome.collectedCount}!"
            outcome.totalLinesCleared == 1 -> MascotMood.HAPPY to "Nice clear! Keep rolling!"
            else -> MascotMood.IDLE to listOf("Smart move!", "Clean stack!", "Build that combo!").random()
        }

        val newHighScoreHit = newScore > s.bestScore && s.mode != GameMode.ADVENTURE && s.mode != GameMode.BRAIN
        _session.update {
            it.copy(
                board = outcome.newBoard,
                tray = newTray,
                selectedPieceIndex = null,
                score = newScore,
                bestScore = if (newHighScoreHit) newScore else it.bestScore,
                isNewHighScore = it.isNewHighScore || newHighScoreHit,
                combo = outcome.newCombo,
                bestCombo = newBestCombo,
                streakGrace = outcome.newStreakGrace,
                blocksPlaced = it.blocksPlaced + outcome.placedCells.size,
                linesCleared = it.linesCleared + outcome.totalLinesCleared,
                movesUsed = newMoves,
                objective = newObj,
                timeRemainingSec = it.timeRemainingSec + timeBonus,
                mascotMood = mood,
                mascotMessage = if (timeBonus > 0) "$message (+${timeBonus}s)" else message,
                undoStack = (it.undoStack + snapshot).takeLast(5),
                nextUid = nextUid
            )
        }

        // Check win / lose conditions
        val updated = _session.value
        val cfg = updated.levelConfig
        val objComplete = updated.objective?.isComplete ?: false
        val scoreGoalMet = cfg != null && updated.score >= cfg.targetScore

        when {
            updated.mode == GameMode.BATTLE && updated.score >= updated.rivalTargetScore -> {
                finishRun(victory = true, reason = "You beat ${updated.rivalName}!")
            }
            cfg != null && objComplete && (updated.mode != GameMode.BRAIN || scoreGoalMet) -> {
                finishRun(victory = true, reason = "Level Cleared!")
            }
            cfg != null && cfg.moveLimit > 0 && updated.movesUsed >= cfg.moveLimit -> {
                finishRun(victory = false, reason = "Out of moves!")
            }
            !GameEngine.hasAnyValidMove(updated.board, updated.tray) -> {
                if (updated.mode == GameMode.ZEN) {
                    // Zen mode generously refreshes the board when completely stuck
                    val fresh = ShapeCatalog.generateFairTray(List(BOARD_SIZE) { List(BOARD_SIZE) { com.example.game.CellState() } }, updated.nextUid)
                    _session.update {
                        it.copy(
                            board = List(BOARD_SIZE) { List(BOARD_SIZE) { com.example.game.CellState() } },
                            tray = fresh.first,
                            nextUid = fresh.second,
                            mascotMood = MascotMood.HAPPY,
                            mascotMessage = "Fresh Zen canvas!"
                        )
                    }
                    showToast("Board refreshed for endless Zen flow")
                } else {
                    finishRun(victory = false, reason = "No moves left!")
                }
            }
        }
        return true
    }

    // ─── Power-Ups ────────────────────────────────────────────────────────────

    fun activatePowerUp(type: PowerUpType) {
        val s = _session.value
        if (s.isGameOver || s.isVictory || s.isPaused) return
        val count = s.powerUpCounts[type] ?: 0
        if (count <= 0) {
            sound.play(SfxType.INVALID)
            showToast("No ${type.label} left — earn more or visit Shop!")
            return
        }

        if (!type.needsTargetCell) {
            when (type) {
                PowerUpType.SHUFFLE -> {
                    val generated = ShapeCatalog.generateFairTray(s.board, s.nextUid)
                    consumePowerUp(type)
                    sound.play(SfxType.POWER_UP)
                    vibrate(32)
                    _session.update {
                        it.copy(
                            tray = generated.first,
                            nextUid = generated.second,
                            selectedPieceIndex = null,
                            activePowerUp = null,
                            mascotMood = MascotMood.HAPPY,
                            mascotMessage = "Fresh pieces shuffled!"
                        )
                    }
                }
                PowerUpType.UNDO -> {
                    val snap = s.undoStack.lastOrNull() ?: run {
                        sound.play(SfxType.INVALID)
                        showToast("Nothing to undo yet!")
                        return
                    }
                    consumePowerUp(type)
                    sound.play(SfxType.POWER_UP)
                    _session.update {
                        it.copy(
                            board = snap.board,
                            tray = snap.tray,
                            score = snap.score,
                            combo = snap.combo,
                            streakGrace = snap.streakGrace,
                            movesUsed = snap.movesUsed,
                            objective = snap.objective,
                            undoStack = it.undoStack.dropLast(1),
                            selectedPieceIndex = null,
                            activePowerUp = null,
                            mascotMood = MascotMood.IDLE,
                            mascotMessage = "Time rewound!"
                        )
                    }
                }
                PowerUpType.FREEZE -> {
                    if (s.mode != GameMode.TIME_ATTACK) {
                        sound.play(SfxType.INVALID)
                        showToast("Freeze works in Time Attack mode!")
                        return
                    }
                    consumePowerUp(type)
                    sound.play(SfxType.POWER_UP)
                    _session.update {
                        it.copy(
                            freezeRemainingSec = it.freezeRemainingSec + 15,
                            mascotMood = MascotMood.EXCITED,
                            mascotMessage = "Timer frozen +15s!"
                        )
                    }
                }
                else -> {}
            }
        } else {
            sound.play(SfxType.CLICK)
            _session.update {
                val toggled = if (it.activePowerUp == type) null else type
                it.copy(
                    activePowerUp = toggled,
                    selectedPieceIndex = null,
                    mascotMessage = if (toggled != null) "Tap a block for ${type.label}!" else "Cancelled power-up"
                )
            }
        }
    }

    private fun executeTargetedPowerUp(type: PowerUpType, r: Int, c: Int) {
        val s = _session.value
        val result = GameEngine.applyTargetedPowerUp(s.board, type, r, c)
        if (!result.success) {
            sound.play(SfxType.INVALID)
            showToast("Tap an occupied block!")
            return
        }
        consumePowerUp(type)
        sound.play(SfxType.POWER_UP)
        vibrate(50)
        val theme = themeById(_progress.value.selectedThemeId)
        spawnClearEffects(
            rows = if (type == PowerUpType.LASER) listOf(r) else emptyList(),
            cols = emptyList(),
            positions = result.clearedPositions,
            combo = maxOf(1, s.combo),
            points = result.pointsEarned,
            color = theme.accent
        )
        val newObj = s.objective?.let { obj ->
            obj.copy(collectedCount = (obj.collectedCount + result.collectedCount).coerceAtMost(obj.targetCount))
        }
        _session.update {
            it.copy(
                board = result.newBoard,
                score = it.score + result.pointsEarned,
                objective = newObj,
                activePowerUp = null,
                mascotMood = MascotMood.EXCITED,
                mascotMessage = "${type.label}! +${result.pointsEarned}"
            )
        }
        val updated = _session.value
        if (updated.objective != null && updated.objective.isComplete && updated.mode != GameMode.BRAIN) {
            finishRun(victory = true, reason = "Level Cleared!")
        }
    }

    private fun consumePowerUp(type: PowerUpType) {
        val updatedMap = _progress.value.powerUpInventory.toMutableMap()
        updatedMap[type] = ((updatedMap[type] ?: 1) - 1).coerceAtLeast(0)
        saveProgress(_progress.value.copy(powerUpInventory = updatedMap))
        _session.update { it.copy(powerUpCounts = updatedMap) }
    }

    // ─── Finish Run & Persistence ─────────────────────────────────────────────

    private fun finishRun(victory: Boolean, reason: String) {
        timerJob?.cancel()
        val s = _session.value
        val movesLeft = ((s.levelConfig?.moveLimit ?: 0) - s.movesUsed).coerceAtLeast(0)
        val stars = if (victory) {
            GameEngine.calculateStars(s.score, s.levelConfig?.targetScore ?: s.score, movesLeft)
        } else 0
        val (coins, gems, xp) = GameEngine.calculateRewards(s.mode, s.score, victory, stars)

        val p = _progress.value
        val st = p.stats
        val today = todayKey()
        val newDailyStreak = if (s.mode == GameMode.DAILY && victory && st.lastDailyDate != today) {
            st.dailyStreak + 1
        } else st.dailyStreak

        val updatedStats = st.copy(
            highScoreClassic = if (s.mode == GameMode.CLASSIC) maxOf(st.highScoreClassic, s.score) else st.highScoreClassic,
            highScoreTimeAttack = if (s.mode == GameMode.TIME_ATTACK) maxOf(st.highScoreTimeAttack, s.score) else st.highScoreTimeAttack,
            highScoreDaily = if (s.mode == GameMode.DAILY) maxOf(st.highScoreDaily, s.score) else st.highScoreDaily,
            highScoreZen = if (s.mode == GameMode.ZEN) maxOf(st.highScoreZen, s.score) else st.highScoreZen,
            highScoreBrain = if (s.mode == GameMode.BRAIN) maxOf(st.highScoreBrain, s.score) else st.highScoreBrain,
            highScoreBattle = if (s.mode == GameMode.BATTLE) maxOf(st.highScoreBattle, s.score) else st.highScoreBattle,
            totalBlocksPlaced = st.totalBlocksPlaced + s.blocksPlaced,
            totalLinesCleared = st.totalLinesCleared + s.linesCleared,
            bestCombo = maxOf(st.bestCombo, s.bestCombo),
            levelsCompleted = if (s.mode == GameMode.ADVENTURE && victory) st.levelsCompleted + 1 else st.levelsCompleted,
            dailyStreak = newDailyStreak,
            lastDailyDate = if (s.mode == GameMode.DAILY && victory) today else st.lastDailyDate,
            gamesPlayed = st.gamesPlayed + 1,
            totalScoreAccumulated = st.totalScoreAccumulated + s.score,
            favoriteMode = s.mode.title,
            battlesWon = if (s.mode == GameMode.BATTLE && victory) st.battlesWon + 1 else st.battlesWon
        )

        val newStarsMap = p.levelStars.toMutableMap()
        if (s.mode == GameMode.ADVENTURE && victory) {
            val lvl = s.levelConfig?.levelNumber ?: p.currentAdventureLevel
            newStarsMap[lvl] = maxOf(newStarsMap[lvl] ?: 0, stars)
        }
        val nextAdvLvl = if (s.mode == GameMode.ADVENTURE && victory) {
            maxOf(p.currentAdventureLevel, (s.levelConfig?.levelNumber ?: 1) + 1)
        } else p.currentAdventureLevel

        val newHistory = (listOf(ScoreHistoryItem(s.mode.title, s.score, s.bestCombo, shortDateLabel())) + p.scoreHistory).take(25)

        var updatedProgress = p.copy(
            coins = p.coins + coins,
            gems = p.gems + gems,
            xp = p.xp + xp,
            currentAdventureLevel = nextAdvLvl,
            stats = updatedStats,
            levelStars = newStarsMap,
            scoreHistory = newHistory
        )

        val newlyUnlocked = GameEngine.checkNewlyUnlockedAchievements(
            updatedProgress,
            s.score,
            s.bestCombo,
            wonBattle = s.mode == GameMode.BATTLE && victory
        )
        if (newlyUnlocked.isNotEmpty()) {
            updatedProgress = applyAchievements(updatedProgress, newlyUnlocked)
        }

        saveProgress(updatedProgress)

        val isHigh = s.isNewHighScore
        when {
            victory -> sound.play(SfxType.LEVEL_COMPLETE)
            isHigh -> sound.play(SfxType.NEW_HIGH_SCORE)
            else -> sound.play(SfxType.GAME_OVER)
        }

        _session.update {
            it.copy(
                isGameOver = !victory,
                isVictory = victory,
                starsEarned = stars,
                rewardCoins = coins,
                rewardGems = gems,
                rewardXp = xp,
                mascotMood = when {
                    victory -> MascotMood.VICTORY
                    isHigh -> MascotMood.CELEBRATE
                    else -> MascotMood.SAD
                },
                mascotMessage = if (isHigh && !victory) "New High Score!" else reason
            )
        }
    }

    fun recordImagePuzzleSolved(gridSize: Int, moves: Int) {
        sound.play(SfxType.VICTORY)
        val p = _progress.value
        val bonusCoins = when (gridSize) {
            3 -> 120
            4 -> 220
            else -> 360
        }
        val bonusGems = if (gridSize >= 4) 4 else 2
        var updated = p.copy(
            coins = p.coins + bonusCoins,
            gems = p.gems + bonusGems,
            xp = p.xp + gridSize * 45,
            stats = p.stats.copy(
                imagePuzzlesSolved = p.stats.imagePuzzlesSolved + 1,
                gamesPlayed = p.stats.gamesPlayed + 1
            ),
            scoreHistory = (listOf(ScoreHistoryItem("Image ${gridSize}x$gridSize", (1000 - moves * 5).coerceAtLeast(100), 1, shortDateLabel())) + p.scoreHistory).take(25)
        )
        val newly = GameEngine.checkNewlyUnlockedAchievements(updated, 0, 0)
        if (newly.isNotEmpty()) updated = applyAchievements(updated, newly)
        saveProgress(updated)
        showToast("Puzzle Solved! +$bonusCoins Coins, +$bonusGems Gems")
    }

    fun recordPlatformerRun(stage: Int, score: Int, coinsFound: Int, cleared: Boolean) {
        val p = _progress.value
        val bonusCoins = coinsFound * 15 + if (cleared) 120 else 25
        val bonusGems = if (cleared) 3 else 0
        val xpGain = (score / 25).coerceIn(20, 200) + if (cleared) 80 else 0
        val updated = p.copy(
            coins = p.coins + bonusCoins,
            gems = p.gems + bonusGems,
            xp = p.xp + xpGain,
            stats = p.stats.copy(
                highScoreClassic = maxOf(p.stats.highScoreClassic, 0),
                gamesPlayed = p.stats.gamesPlayed + 1,
                totalScoreAccumulated = p.stats.totalScoreAccumulated + score
            ),
            scoreHistory = (listOf(ScoreHistoryItem("Sky Run S$stage", score, if (cleared) 3 else 1, shortDateLabel())) + p.scoreHistory).take(25)
        )
        saveProgress(updated)
        showToast(if (cleared) "Stage $stage Clear! +$bonusCoins Coins" else "+$bonusCoins Coins earned")
    }

    private fun applyAchievements(base: PlayerProgress, unlocked: List<AchievementDef>): PlayerProgress {
        var coins = base.coins
        var gems = base.gems
        val ids = base.unlockedAchievements.toMutableSet()
        unlocked.forEach { a ->
            ids.add(a.id)
            coins += a.rewardCoins
            gems += a.rewardGems
        }
        sound.play(SfxType.ACHIEVEMENT)
        showToast("Achievement Unlocked: ${unlocked.first().title}!")
        return base.copy(coins = coins, gems = gems, unlockedAchievements = ids)
    }

    // ─── Shop, Themes, Skins, Avatar, Profile, Settings ──────────────────────

    fun selectOrBuyTheme(themeId: String) {
        val spec = AllVibeThemes.find { it.id == themeId } ?: return
        val p = _progress.value
        if (themeId in p.unlockedThemes) {
            sound.play(SfxType.CLICK)
            saveProgress(p.copy(selectedThemeId = themeId))
            showToast("${spec.displayName} equipped!")
            return
        }
        if (p.coins < spec.coinCost || p.gems < spec.gemCost) {
            sound.play(SfxType.INVALID)
            showToast("Need ${if (spec.gemCost > 0) "${spec.gemCost} Gems" else "${spec.coinCost} Coins"}")
            return
        }
        sound.play(SfxType.ACHIEVEMENT)
        var updated = p.copy(
            coins = p.coins - spec.coinCost,
            gems = p.gems - spec.gemCost,
            unlockedThemes = p.unlockedThemes + themeId,
            selectedThemeId = themeId
        )
        val newly = GameEngine.checkNewlyUnlockedAchievements(updated, 0, 0)
        if (newly.isNotEmpty()) updated = applyAchievements(updated, newly)
        saveProgress(updated)
        showToast("Unlocked ${spec.displayName}!")
    }

    fun selectOrBuySkin(skin: BlockSkin) {
        val p = _progress.value
        if (skin.id in p.unlockedSkins) {
            sound.play(SfxType.CLICK)
            saveProgress(p.copy(selectedSkinId = skin.id))
            showToast("${skin.displayName} equipped!")
            return
        }
        if (p.coins < skin.coinCost || p.gems < skin.gemCost) {
            sound.play(SfxType.INVALID)
            showToast("Need ${if (skin.gemCost > 0) "${skin.gemCost} Gems" else "${skin.coinCost} Coins"}")
            return
        }
        sound.play(SfxType.ACHIEVEMENT)
        var updated = p.copy(
            coins = p.coins - skin.coinCost,
            gems = p.gems - skin.gemCost,
            unlockedSkins = p.unlockedSkins + skin.id,
            selectedSkinId = skin.id
        )
        val newly = GameEngine.checkNewlyUnlockedAchievements(updated, 0, 0)
        if (newly.isNotEmpty()) updated = applyAchievements(updated, newly)
        saveProgress(updated)
        showToast("Unlocked ${skin.displayName}!")
    }

    fun buyPowerUp(type: PowerUpType, coinCost: Int = 120) {
        val p = _progress.value
        if (p.coins < coinCost) {
            sound.play(SfxType.INVALID)
            showToast("Need $coinCost Coins")
            return
        }
        sound.play(SfxType.STAR_COLLECT)
        val inv = p.powerUpInventory.toMutableMap()
        inv[type] = (inv[type] ?: 0) + 1
        saveProgress(p.copy(coins = p.coins - coinCost, powerUpInventory = inv))
        _session.update { it.copy(powerUpCounts = inv) }
        showToast("+1 ${type.label} added!")
    }

    fun buyOrEquipAccessory(index: Int, coinCost: Int = 180) {
        val p = _progress.value
        if (index in p.unlockedAccessories) {
            sound.play(SfxType.CLICK)
            saveProgress(p.copy(avatar = p.avatar.copy(accessoryIndex = index)))
            return
        }
        if (p.coins < coinCost) {
            sound.play(SfxType.INVALID)
            showToast("Need $coinCost Coins")
            return
        }
        sound.play(SfxType.STAR_COLLECT)
        saveProgress(
            p.copy(
                coins = p.coins - coinCost,
                unlockedAccessories = p.unlockedAccessories + index,
                avatar = p.avatar.copy(accessoryIndex = index)
            )
        )
        showToast("Accessory unlocked & equipped!")
    }

    fun updateUsername(name: String) {
        val clean = name.trim().take(16).ifEmpty { "BlockHero" }
        saveProgress(_progress.value.copy(username = clean))
    }

    fun updateAvatar(transform: (AvatarConfig) -> AvatarConfig) {
        sound.play(SfxType.CLICK)
        val p = _progress.value
        saveProgress(p.copy(avatar = transform(p.avatar)))
    }

    fun updateSettings(transform: (SettingsState) -> SettingsState) {
        val p = _progress.value
        val next = transform(p.settings)
        sound.updateSettings(next.sfxVolume, next.musicVolume, next.isMuted)
        saveProgress(p.copy(settings = next))
    }

    fun resetAllProgress() {
        sound.play(SfxType.CLICK)
        val fresh = repository.resetProgress()
        _progress.value = fresh
        sound.updateSettings(fresh.settings.sfxVolume, fresh.settings.musicVolume, fresh.settings.isMuted)
        showToast("Progress reset.")
    }

    fun leaderboard(friendsOnly: Boolean): List<LeaderboardEntry> =
        repository.buildLeaderboard(_progress.value, friendsOnly)

    fun saveProgress(next: PlayerProgress) {
        _progress.value = next
        repository.saveProgress(next)
    }

    // ─── Visual Particle &FX Simulation Loop ──────────────────────────────────

    private fun clearFx() {
        _particles.value = emptyList()
        _shockwaves.value = emptyList()
        _lineSweeps.value = emptyList()
        _floatingTexts.value = emptyList()
        _shakeIntensity.value = 0f
    }

    private fun spawnClearEffects(
        rows: List<Int>,
        cols: List<Int>,
        positions: List<GridPos>,
        combo: Int,
        points: Int,
        color: Color
    ) {
        val reduced = _progress.value.settings.reducedMotionMode
        val quality = _progress.value.settings.graphicsQuality
        val theme = themeById(_progress.value.selectedThemeId)

        if (!reduced) {
            val sweeps = rows.map { LineSweep(it, true, color, 0f) } +
                cols.map { LineSweep(it, false, theme.primary, 0f) }
            _lineSweeps.update { it + sweeps }

            val centerR = positions.map { it.r }.average().toFloat().takeIf { !it.isNaN() } ?: 4.5f
            val centerC = positions.map { it.c }.average().toFloat().takeIf { !it.isNaN() } ?: 4.5f
            val cx = (centerC + 0.5f) / BOARD_SIZE
            val cy = (centerR + 0.5f) / BOARD_SIZE

            _shockwaves.update {
                it + Shockwave(cx, cy, if (combo >= 2) theme.accent else theme.primary, 0f)
            }
            if (rows.size + cols.size >= 2 || combo >= 2) {
                _shakeIntensity.value = (6f + combo * 2.5f).coerceAtMost(18f)
            }

            val perCell = when (quality) {
                GraphicsQuality.LOW -> 1
                GraphicsQuality.MEDIUM -> 2
                GraphicsQuality.HIGH -> 3
            }
            val newParticles = mutableListOf<Particle>()
            positions.take(24).forEach { pos ->
                val px = (pos.c + 0.5f) / BOARD_SIZE
                val py = (pos.r + 0.5f) / BOARD_SIZE
                repeat(perCell) {
                    val angle = Random.nextFloat() * 2f * PI.toFloat()
                    val speed = 0.18f + Random.nextFloat() * 0.42f
                    val pColor = theme.blockColors[Random.nextInt(theme.blockColors.size)]
                    newParticles.add(
                        Particle(
                            x = px,
                            y = py,
                            vx = cos(angle) * speed,
                            vy = sin(angle) * speed - 0.10f,
                            radius = 4f + Random.nextFloat() * 6f,
                            color = pColor,
                            life = 0.55f + Random.nextFloat() * 0.35f,
                            maxLife = 0.8f,
                            isSquare = Random.nextBoolean()
                        )
                    )
                }
            }
            _particles.update { (it + newParticles).takeLast(90) }
        }

        val cx = positions.map { (it.c + 0.5f) / BOARD_SIZE }.average().toFloat().takeIf { !it.isNaN() } ?: 0.5f
        val cy = positions.map { (it.r + 0.5f) / BOARD_SIZE }.average().toFloat().takeIf { !it.isNaN() } ?: 0.5f
        val label = if (combo >= 2) "+$points · ${combo}x!" else "+$points"
        spawnFloatingText(label, cx, cy, if (combo >= 2) theme.accent else Color.White, if (combo >= 2) 1.25f else 1.05f)
    }

    private fun spawnFloatingText(text: String, x: Float, y: Float, color: Color, scale: Float) {
        _floatingTexts.update { (it + FloatingText(text, x, y, color, 0f, scale)).takeLast(6) }
    }

    private fun startFxLoop() {
        fxJob?.cancel()
        fxJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.008f, 0.040f)
                lastNs = nowNs
                if (_particles.value.isNotEmpty()) {
                    _particles.update { list ->
                        list.mapNotNull { p ->
                            val life = p.life - dt
                            if (life <= 0f) null
                            else p.copy(
                                x = p.x + p.vx * dt,
                                y = p.y + p.vy * dt,
                                vy = p.vy + 0.85f * dt,
                                life = life
                            )
                        }
                    }
                }
                if (_shockwaves.value.isNotEmpty()) {
                    _shockwaves.update { list ->
                        list.mapNotNull { s ->
                            val prog = s.progress + dt * 2.1f
                            if (prog >= 1f) null else s.copy(progress = prog)
                        }
                    }
                }
                if (_lineSweeps.value.isNotEmpty()) {
                    _lineSweeps.update { list ->
                        list.mapNotNull { l ->
                            val prog = l.progress + dt * 2.8f
                            if (prog >= 1f) null else l.copy(progress = prog)
                        }
                    }
                }
                if (_floatingTexts.value.isNotEmpty()) {
                    _floatingTexts.update { list ->
                        list.mapNotNull { ft ->
                            val prog = ft.progress + dt * 1.15f
                            if (prog >= 1f) null else ft.copy(progress = prog)
                        }
                    }
                }
                if (_shakeIntensity.value > 0.2f) {
                    _shakeIntensity.update { it * 0.78f }
                } else if (_shakeIntensity.value != 0f) {
                    _shakeIntensity.value = 0f
                }
            }
        }
    }

    private fun vibrate(ms: Long) {
        if (!_progress.value.settings.hapticsEnabled) return
        try {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        fxJob?.cancel()
        sound.release()
    }
}
