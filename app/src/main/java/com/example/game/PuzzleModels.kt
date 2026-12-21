package com.example.game

import androidx.compose.ui.graphics.Color

enum class AppScreen {
    SPLASH,
    HOME,
    GAME,
    PLATFORMER,
    IMAGE_PUZZLE,
    LEADERBOARD,
    PROFILE,
    SHOP,
    SETTINGS
}

enum class GameMode(
    val title: String,
    val badge: String,
    val description: String,
    val isTimed: Boolean = false
) {
    CLASSIC("Classic", "ENDLESS", "High scores & mega combos"),
    ADVENTURE("Adventure", "1000+ LVLS", "Worlds, gems & move limits"),
    TIME_ATTACK("Time Attack", "60s / 120s", "Beat the clock with combos", isTimed = true),
    DAILY("Daily", "STREAK", "Today's shared puzzle seed"),
    ZEN("Zen", "CHILL", "Relaxed, zero-pressure flow"),
    BRAIN("Brain Train", "STRATEGY", "Tactical limited-move clears"),
    BATTLE("Battle", "FRIENDLY", "Beat local rival scores")
}

enum class BlockSkin(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val coinCost: Int = 0,
    val gemCost: Int = 0,
    val isSecret: Boolean = false
) {
    GLOSSY("glossy", "Glossy Plastic", "Classic toy shine", 0),
    CRYSTAL("crystal", "Crystal Prism", "Faceted jewel glow", 250),
    NEON_GLASS("neon_glass", "Neon Glass", "Hollow glowing rim", 400),
    METALLIC("metallic", "Metallic Alloy", "Brushed steel sheen", 500),
    RAINBOW("rainbow", "Rainbow Pulse", "Vivid prism gradient", 700),
    LIQUID("liquid", "Liquid Flow", "Smooth wave shimmer", gemCost = 15),
    HOLOGRAPHIC("holographic", "Holographic", "Secret iridescent foil", gemCost = 30, isSecret = true);

    companion object {
        fun fromId(id: String): BlockSkin = entries.find { it.id == id } ?: GLOSSY
    }
}

enum class PowerUpType(
    val id: String,
    val label: String,
    val shortDesc: String,
    val needsTargetCell: Boolean
) {
    HAMMER("hammer", "Hammer", "Smash 1 block", true),
    BOMB("bomb", "Bomb", "Blast 3x3 area", true),
    RAINBOW("rainbow", "Rainbow", "Clear matching color", true),
    LASER("laser", "Laser", "Zap full row", true),
    SHUFFLE("shuffle", "Shuffle", "Fresh tray pieces", false),
    UNDO("undo", "Undo", "Reverse last move", false),
    FREEZE("freeze", "Freeze", "Pause timer 15s", false)
}

enum class CollectibleType(val label: String, val symbol: String) {
    STAR("Stars", "★"),
    GEM("Gems", "◆"),
    FRUIT("Berries", "●"),
    CRYSTAL("Crystals", "▲"),
    ORB("Orbs", "◎")
}

enum class MascotMood {
    IDLE,
    HAPPY,
    EXCITED,
    THINKING,
    CELEBRATE,
    SAD,
    VICTORY
}

data class GridPos(val r: Int, val c: Int)

data class BlockShape(
    val id: String,
    val name: String,
    val cells: List<GridPos>,
    val colorIndex: Int,
    val difficulty: Int = 1 // 1 = easy, 2 = medium, 3 = tricky
) {
    val rows: Int = (cells.maxOfOrNull { it.r } ?: 0) + 1
    val cols: Int = (cells.maxOfOrNull { it.c } ?: 0) + 1
}

data class CellState(
    val occupied: Boolean = false,
    val colorIndex: Int = 0,
    val collectible: CollectibleType? = null
)

data class TrayPiece(
    val uid: Int,
    val shape: BlockShape,
    val used: Boolean = false
)

data class AdventureObjective(
    val type: CollectibleType?, // null means pure score/line goal
    val targetCount: Int,
    val collectedCount: Int = 0,
    val targetScore: Int = 0
) {
    val isComplete: Boolean
        get() = if (type != null) collectedCount >= targetCount else true
}

data class LevelConfig(
    val levelNumber: Int,
    val tierName: String,
    val worldName: String,
    val moveLimit: Int, // 0 = unlimited
    val targetScore: Int,
    val objective: AdventureObjective?,
    val initialBoard: List<List<CellState>>,
    val seed: Long
)

data class ScoreSnapshot(
    val board: List<List<CellState>>,
    val tray: List<TrayPiece>,
    val score: Int,
    val combo: Int,
    val streakGrace: Int,
    val movesUsed: Int,
    val objective: AdventureObjective?
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val isSquare: Boolean = true
)

data class Shockwave(
    val cx: Float,
    val cy: Float,
    val color: Color,
    val progress: Float // 0..1
)

data class LineSweep(
    val index: Int,
    val isRow: Boolean,
    val color: Color,
    val progress: Float // 0..1
)

data class FloatingText(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val progress: Float, // 0..1
    val scale: Float = 1f
)

data class GameSessionState(
    val mode: GameMode = GameMode.CLASSIC,
    val board: List<List<CellState>> = emptyBoard(),
    val tray: List<TrayPiece> = emptyList(),
    val selectedPieceIndex: Int? = null,
    val activePowerUp: PowerUpType? = null,
    val powerUpCounts: Map<PowerUpType, Int> = defaultPowerUps(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val streakGrace: Int = 0,
    val blocksPlaced: Int = 0,
    val linesCleared: Int = 0,
    val movesUsed: Int = 0,
    val levelConfig: LevelConfig? = null,
    val objective: AdventureObjective? = null,
    val timeAttackDurationSec: Int = 60,
    val timeRemainingSec: Int = 60,
    val freezeRemainingSec: Int = 0,
    val rivalTargetScore: Int = 0,
    val rivalName: String = "",
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val isVictory: Boolean = false,
    val isNewHighScore: Boolean = false,
    val starsEarned: Int = 0,
    val rewardCoins: Int = 0,
    val rewardGems: Int = 0,
    val rewardXp: Int = 0,
    val mascotMood: MascotMood = MascotMood.IDLE,
    val mascotMessage: String = "Let's stack some combos!",
    val undoStack: List<ScoreSnapshot> = emptyList(),
    val nextUid: Int = 100
)

fun emptyBoard(size: Int = BOARD_SIZE): List<List<CellState>> =
    List(size) { List(size) { CellState() } }

fun defaultPowerUps(): Map<PowerUpType, Int> = mapOf(
    PowerUpType.HAMMER to 3,
    PowerUpType.BOMB to 2,
    PowerUpType.RAINBOW to 1,
    PowerUpType.LASER to 2,
    PowerUpType.SHUFFLE to 3,
    PowerUpType.UNDO to 3,
    PowerUpType.FREEZE to 2
)

const val BOARD_SIZE = 10

// Progression, Profile, Avatar, Achievements, Leaderboard, Settings

data class AvatarConfig(
    val bodyColorIndex: Int = 0,
    val expressionIndex: Int = 0, // 0=Happy, 1=Wink, 2=Cool, 3=Excited, 4=Zen
    val accessoryIndex: Int = 0,  // 0=None, 1=Crown, 2=Headphones, 3=Shades, 4=Halo, 5=Sprout
    val frameIndex: Int = 0       // 0=Cyan, 1=Gold, 2=Magenta, 3=Rainbow
)

data class PlayerStats(
    val highScoreClassic: Int = 0,
    val highScoreTimeAttack: Int = 0,
    val highScoreDaily: Int = 0,
    val highScoreZen: Int = 0,
    val highScoreBrain: Int = 0,
    val highScoreBattle: Int = 0,
    val totalBlocksPlaced: Int = 0,
    val totalLinesCleared: Int = 0,
    val bestCombo: Int = 0,
    val levelsCompleted: Int = 0,
    val dailyStreak: Int = 0,
    val lastDailyDate: String = "",
    val lastLoginDate: String = "",
    val gamesPlayed: Int = 0,
    val totalScoreAccumulated: Long = 0L,
    val favoriteMode: String = "Classic",
    val imagePuzzlesSolved: Int = 0,
    val battlesWon: Int = 0
) {
    val averageScore: Int
        get() = if (gamesPlayed == 0) 0 else (totalScoreAccumulated / gamesPlayed).toInt()
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val rewardGems: Int,
    val isSecret: Boolean = false
)

val AllAchievements: List<AchievementDef> = listOf(
    AchievementDef("first_clear", "Line Spark", "Clear your very first line", 100, 2),
    AchievementDef("combo_3", "Combo Rider", "Reach a 3x combo streak", 150, 3),
    AchievementDef("combo_5", "Neon Surge", "Reach a 5x combo streak", 300, 8),
    AchievementDef("score_1000", "Rising Star", "Score 1,000 in a single run", 200, 4),
    AchievementDef("score_5000", "Block Master", "Score 5,000 in a single run", 500, 12),
    AchievementDef("adv_5", "Island Hopper", "Complete 5 Adventure levels", 250, 5),
    AchievementDef("adv_15", "Crystal Explorer", "Complete 15 Adventure levels", 450, 10),
    AchievementDef("daily_3", "Streak Keeper", "Keep a 3-day Daily streak", 300, 6),
    AchievementDef("lines_100", "Grid Sweeper", "Clear 100 total lines", 350, 8),
    AchievementDef("image_1", "Art Restorer", "Solve an Image Puzzle", 200, 5),
    AchievementDef("secret_theme", "Chrome Seeker", "Unlock Liquid Chrome or Holographic", 400, 10, isSecret = true),
    AchievementDef("battle_1", "Friendly Victor", "Win a Battle challenge", 250, 5)
)

data class ScoreHistoryItem(
    val mode: String,
    val score: Int,
    val combo: Int,
    val dateLabel: String
)

data class LeaderboardEntry(
    val id: String,
    val name: String,
    val score: Int,
    val level: Int,
    val avatarColorIndex: Int,
    val avatarAccessoryIndex: Int,
    val isPlayer: Boolean = false,
    val isSampleRival: Boolean = false,
    val isFriend: Boolean = false
)

enum class GraphicsQuality(val label: String) {
    LOW("Low"), MEDIUM("Medium"), HIGH("High")
}

data class SettingsState(
    val sfxVolume: Float = 0.8f,
    val musicVolume: Float = 0.45f,
    val isMuted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val colorblindMode: Boolean = false,
    val highContrastMode: Boolean = false,
    val reducedMotionMode: Boolean = false,
    val languageLabel: String = "English",
    val hasSeenOnboarding: Boolean = false
)

data class PlayerProgress(
    val username: String = "BlockHero",
    val coins: Int = 500,
    val gems: Int = 15,
    val xp: Int = 0,
    val currentAdventureLevel: Int = 1,
    val selectedThemeId: String = "neon_arcade",
    val unlockedThemes: Set<String> = setOf("neon_arcade"),
    val selectedSkinId: String = "glossy",
    val unlockedSkins: Set<String> = setOf("glossy"),
    val unlockedAccessories: Set<Int> = setOf(0, 1),
    val avatar: AvatarConfig = AvatarConfig(),
    val stats: PlayerStats = PlayerStats(),
    val unlockedAchievements: Set<String> = emptySet(),
    val scoreHistory: List<ScoreHistoryItem> = emptyList(),
    val levelStars: Map<Int, Int> = emptyMap(),
    val powerUpInventory: Map<PowerUpType, Int> = defaultPowerUps(),
    val settings: SettingsState = SettingsState(),
    val weeklyRewardClaimedDate: String = ""
) {
    val playerLevel: Int get() = 1 + (xp / 300)
    val xpInCurrentLevel: Int get() = xp % 300
    val xpNeededForNext: Int get() = 300
}

// Local sample rivals — explicitly labeled as sample/offline challengers
val SampleRivals: List<LeaderboardEntry> = listOf(
    LeaderboardEntry("r1", "NovaCube (Sample)", 6840, 14, 1, 1, isSampleRival = true, isFriend = false),
    LeaderboardEntry("r2", "PixelKai (Sample)", 5420, 11, 0, 2, isSampleRival = true, isFriend = true),
    LeaderboardEntry("r3", "LunaMint (Sample)", 4190, 9, 3, 4, isSampleRival = true, isFriend = true),
    LeaderboardEntry("r4", "OrbitZ (Sample)", 3250, 7, 4, 3, isSampleRival = true, isFriend = false),
    LeaderboardEntry("r5", "EchoJae (Sample)", 2480, 6, 5, 0, isSampleRival = true, isFriend = true),
    LeaderboardEntry("r6", "MiloPop (Sample)", 1620, 4, 2, 5, isSampleRival = true, isFriend = false),
    LeaderboardEntry("r7", "VibeRex (Sample)", 940, 2, 6, 0, isSampleRival = true, isFriend = false)
)

data class BattleChallenge(
    val id: String,
    val rivalName: String,
    val rivalColorIndex: Int,
    val rivalAccessoryIndex: Int,
    val targetScore: Int,
    val rewardCoins: Int,
    val tierLabel: String
)

val BattleChallenges: List<BattleChallenge> = listOf(
    BattleChallenge("b1", "MiloPop", 2, 5, 650, 150, "Warm-Up"),
    BattleChallenge("b2", "EchoJae", 5, 0, 1400, 260, "Rival Match"),
    BattleChallenge("b3", "LunaMint", 3, 4, 2400, 400, "Weekly Cup"),
    BattleChallenge("b4", "PixelKai", 0, 2, 3600, 580, "Pro Bracket"),
    BattleChallenge("b5", "NovaCube", 1, 1, 5200, 850, "Champion")
)
