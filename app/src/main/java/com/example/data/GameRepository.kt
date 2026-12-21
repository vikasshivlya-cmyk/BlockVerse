package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.game.AvatarConfig
import com.example.game.GraphicsQuality
import com.example.game.LeaderboardEntry
import com.example.game.PlayerProgress
import com.example.game.PlayerStats
import com.example.game.PowerUpType
import com.example.game.SampleRivals
import com.example.game.ScoreHistoryItem
import com.example.game.SettingsState
import com.example.game.defaultPowerUps
import org.json.JSONArray
import org.json.JSONObject

/**
 * Decoupled repository interface so a real cloud leaderboard/sync backend
 * can later replace LocalGameRepository without altering gameplay or UI layers.
 */
interface GameRepository {
    fun loadProgress(): PlayerProgress
    fun saveProgress(progress: PlayerProgress)
    fun resetProgress(): PlayerProgress
    fun buildLeaderboard(progress: PlayerProgress, filterFriendsOnly: Boolean): List<LeaderboardEntry>
}

class LocalGameRepository(context: Context) : GameRepository {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("blockverse_save_v1", Context.MODE_PRIVATE)

    override fun loadProgress(): PlayerProgress {
        val raw = prefs.getString(KEY_PROGRESS, null) ?: return PlayerProgress()
        return runCatching { decode(JSONObject(raw)) }.getOrDefault(PlayerProgress())
    }

    override fun saveProgress(progress: PlayerProgress) {
        prefs.edit().putString(KEY_PROGRESS, encode(progress).toString()).apply()
    }

    override fun resetProgress(): PlayerProgress {
        prefs.edit().remove(KEY_PROGRESS).apply()
        return PlayerProgress()
    }

    override fun buildLeaderboard(
        progress: PlayerProgress,
        filterFriendsOnly: Boolean
    ): List<LeaderboardEntry> {
        val bestOverall = maxOf(
            progress.stats.highScoreClassic,
            progress.stats.highScoreTimeAttack,
            progress.stats.highScoreDaily,
            progress.stats.highScoreBattle
        )
        val playerEntry = LeaderboardEntry(
            id = "player_self",
            name = "${progress.username} (You)",
            score = bestOverall,
            level = progress.playerLevel,
            avatarColorIndex = progress.avatar.bodyColorIndex,
            avatarAccessoryIndex = progress.avatar.accessoryIndex,
            isPlayer = true,
            isSampleRival = false,
            isFriend = true
        )
        val base = if (filterFriendsOnly) SampleRivals.filter { it.isFriend } else SampleRivals
        return (base + playerEntry).sortedByDescending { it.score }
    }

    private fun encode(p: PlayerProgress): JSONObject = JSONObject().apply {
        put("username", p.username)
        put("coins", p.coins)
        put("gems", p.gems)
        put("xp", p.xp)
        put("currentAdventureLevel", p.currentAdventureLevel)
        put("selectedThemeId", p.selectedThemeId)
        put("unlockedThemes", JSONArray(p.unlockedThemes.toList()))
        put("selectedSkinId", p.selectedSkinId)
        put("unlockedSkins", JSONArray(p.unlockedSkins.toList()))
        put("unlockedAccessories", JSONArray(p.unlockedAccessories.toList()))
        put("weeklyRewardClaimedDate", p.weeklyRewardClaimedDate)

        put("avatar", JSONObject().apply {
            put("bodyColorIndex", p.avatar.bodyColorIndex)
            put("expressionIndex", p.avatar.expressionIndex)
            put("accessoryIndex", p.avatar.accessoryIndex)
            put("frameIndex", p.avatar.frameIndex)
        })

        put("stats", JSONObject().apply {
            val s = p.stats
            put("highScoreClassic", s.highScoreClassic)
            put("highScoreTimeAttack", s.highScoreTimeAttack)
            put("highScoreDaily", s.highScoreDaily)
            put("highScoreZen", s.highScoreZen)
            put("highScoreBrain", s.highScoreBrain)
            put("highScoreBattle", s.highScoreBattle)
            put("totalBlocksPlaced", s.totalBlocksPlaced)
            put("totalLinesCleared", s.totalLinesCleared)
            put("bestCombo", s.bestCombo)
            put("levelsCompleted", s.levelsCompleted)
            put("dailyStreak", s.dailyStreak)
            put("lastDailyDate", s.lastDailyDate)
            put("lastLoginDate", s.lastLoginDate)
            put("gamesPlayed", s.gamesPlayed)
            put("totalScoreAccumulated", s.totalScoreAccumulated)
            put("favoriteMode", s.favoriteMode)
            put("imagePuzzlesSolved", s.imagePuzzlesSolved)
            put("battlesWon", s.battlesWon)
        })

        put("unlockedAchievements", JSONArray(p.unlockedAchievements.toList()))

        put("scoreHistory", JSONArray().apply {
            p.scoreHistory.take(25).forEach { h ->
                put(JSONObject().apply {
                    put("mode", h.mode)
                    put("score", h.score)
                    put("combo", h.combo)
                    put("dateLabel", h.dateLabel)
                })
            }
        })

        put("levelStars", JSONObject().apply {
            p.levelStars.forEach { (lvl, stars) -> put(lvl.toString(), stars) }
        })

        put("powerUps", JSONObject().apply {
            p.powerUpInventory.forEach { (type, count) -> put(type.id, count) }
        })

        put("settings", JSONObject().apply {
            val st = p.settings
            put("sfxVolume", st.sfxVolume.toDouble())
            put("musicVolume", st.musicVolume.toDouble())
            put("isMuted", st.isMuted)
            put("hapticsEnabled", st.hapticsEnabled)
            put("graphicsQuality", st.graphicsQuality.name)
            put("colorblindMode", st.colorblindMode)
            put("highContrastMode", st.highContrastMode)
            put("reducedMotionMode", st.reducedMotionMode)
            put("languageLabel", st.languageLabel)
            put("hasSeenOnboarding", st.hasSeenOnboarding)
        })
    }

    private fun decode(j: JSONObject): PlayerProgress {
        val unlockedThemes = j.optJSONArray("unlockedThemes")?.toStringSet() ?: setOf("neon_arcade")
        val unlockedSkins = j.optJSONArray("unlockedSkins")?.toStringSet() ?: setOf("glossy")
        val unlockedAccessories = j.optJSONArray("unlockedAccessories")?.toIntSet() ?: setOf(0, 1)
        val unlockedAchievements = j.optJSONArray("unlockedAchievements")?.toStringSet() ?: emptySet()

        val av = j.optJSONObject("avatar")
        val avatar = AvatarConfig(
            bodyColorIndex = av?.optInt("bodyColorIndex", 0) ?: 0,
            expressionIndex = av?.optInt("expressionIndex", 0) ?: 0,
            accessoryIndex = av?.optInt("accessoryIndex", 0) ?: 0,
            frameIndex = av?.optInt("frameIndex", 0) ?: 0
        )

        val st = j.optJSONObject("stats")
        val stats = PlayerStats(
            highScoreClassic = st?.optInt("highScoreClassic", 0) ?: 0,
            highScoreTimeAttack = st?.optInt("highScoreTimeAttack", 0) ?: 0,
            highScoreDaily = st?.optInt("highScoreDaily", 0) ?: 0,
            highScoreZen = st?.optInt("highScoreZen", 0) ?: 0,
            highScoreBrain = st?.optInt("highScoreBrain", 0) ?: 0,
            highScoreBattle = st?.optInt("highScoreBattle", 0) ?: 0,
            totalBlocksPlaced = st?.optInt("totalBlocksPlaced", 0) ?: 0,
            totalLinesCleared = st?.optInt("totalLinesCleared", 0) ?: 0,
            bestCombo = st?.optInt("bestCombo", 0) ?: 0,
            levelsCompleted = st?.optInt("levelsCompleted", 0) ?: 0,
            dailyStreak = st?.optInt("dailyStreak", 0) ?: 0,
            lastDailyDate = st?.optString("lastDailyDate", "") ?: "",
            lastLoginDate = st?.optString("lastLoginDate", "") ?: "",
            gamesPlayed = st?.optInt("gamesPlayed", 0) ?: 0,
            totalScoreAccumulated = st?.optLong("totalScoreAccumulated", 0L) ?: 0L,
            favoriteMode = st?.optString("favoriteMode", "Classic") ?: "Classic",
            imagePuzzlesSolved = st?.optInt("imagePuzzlesSolved", 0) ?: 0,
            battlesWon = st?.optInt("battlesWon", 0) ?: 0
        )

        val history = mutableListOf<ScoreHistoryItem>()
        j.optJSONArray("scoreHistory")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                history.add(
                    ScoreHistoryItem(
                        mode = obj.optString("mode", "Classic"),
                        score = obj.optInt("score", 0),
                        combo = obj.optInt("combo", 0),
                        dateLabel = obj.optString("dateLabel", "")
                    )
                )
            }
        }

        val levelStars = mutableMapOf<Int, Int>()
        j.optJSONObject("levelStars")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                k.toIntOrNull()?.let { levelStars[it] = obj.optInt(k, 1) }
            }
        }

        val powerUps = defaultPowerUps().toMutableMap()
        j.optJSONObject("powerUps")?.let { obj ->
            PowerUpType.entries.forEach { t ->
                if (obj.has(t.id)) powerUps[t] = obj.optInt(t.id, 0)
            }
        }

        val sj = j.optJSONObject("settings")
        val settings = SettingsState(
            sfxVolume = sj?.optDouble("sfxVolume", 0.8)?.toFloat() ?: 0.8f,
            musicVolume = sj?.optDouble("musicVolume", 0.45)?.toFloat() ?: 0.45f,
            isMuted = sj?.optBoolean("isMuted", false) ?: false,
            hapticsEnabled = sj?.optBoolean("hapticsEnabled", true) ?: true,
            graphicsQuality = runCatching {
                GraphicsQuality.valueOf(sj?.optString("graphicsQuality", "HIGH") ?: "HIGH")
            }.getOrDefault(GraphicsQuality.HIGH),
            colorblindMode = sj?.optBoolean("colorblindMode", false) ?: false,
            highContrastMode = sj?.optBoolean("highContrastMode", false) ?: false,
            reducedMotionMode = sj?.optBoolean("reducedMotionMode", false) ?: false,
            languageLabel = sj?.optString("languageLabel", "English") ?: "English",
            hasSeenOnboarding = sj?.optBoolean("hasSeenOnboarding", false) ?: false
        )

        return PlayerProgress(
            username = j.optString("username", "BlockHero"),
            coins = j.optInt("coins", 500),
            gems = j.optInt("gems", 15),
            xp = j.optInt("xp", 0),
            currentAdventureLevel = j.optInt("currentAdventureLevel", 1),
            selectedThemeId = j.optString("selectedThemeId", "neon_arcade"),
            unlockedThemes = unlockedThemes + "neon_arcade",
            selectedSkinId = j.optString("selectedSkinId", "glossy"),
            unlockedSkins = unlockedSkins + "glossy",
            unlockedAccessories = unlockedAccessories + 0,
            avatar = avatar,
            stats = stats,
            unlockedAchievements = unlockedAchievements,
            scoreHistory = history,
            levelStars = levelStars,
            powerUpInventory = powerUps,
            settings = settings,
            weeklyRewardClaimedDate = j.optString("weeklyRewardClaimedDate", "")
        )
    }

    private fun JSONArray.toStringSet(): Set<String> =
        (0 until length()).mapNotNull { optString(it).takeIf(String::isNotEmpty) }.toSet()

    private fun JSONArray.toIntSet(): Set<Int> =
        (0 until length()).map { optInt(it) }.toSet()

    companion object {
        private const val KEY_PROGRESS = "player_progress_json"
    }
}
