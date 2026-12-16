package com.colorflow.watersort.save

import android.content.Context
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.puzzle.BottleData
import com.colorflow.watersort.puzzle.PuzzleState
import com.colorflow.watersort.puzzle.UndoEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LevelCompletion(val stars: Int, val bestMoves: Int)

data class ActivePuzzleSave(
    val levelId: Int,
    val capacity: Int,
    val moveCount: Int,
    val extraBottlesAdded: Int,
    val bottles: List<List<Int>>,
    val undoHistory: List<UndoEntry>
)

data class GameSettings(
    val musicVolume: Float = 0.75f,
    val sfxVolume: Float = 0.9f,
    val muted: Boolean = false,
    val haptics: Boolean = true,
    val colorblindMode: Boolean = false,
    val lowEndGraphics: Boolean = false,
    val reducedAnimation: Boolean = false,
    val personalizedAdsConsent: Boolean = false
)

data class SaveData(
    val currentLevel: Int = 1,
    val highestUnlockedLevel: Int = 1,
    val completedLevels: Map<Int, LevelCompletion> = emptyMap(),
    val coins: Int = GameConfig.STARTING_COINS,
    val hints: Int = GameConfig.STARTING_HINTS,
    val extraBottles: Int = GameConfig.STARTING_EXTRA_BOTTLES,
    val winStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalMoves: Int = 0,
    val totalHintsUsed: Int = 0,
    val totalUndosUsed: Int = 0,
    val totalExtraBottlesUsed: Int = 0,
    val unlockedThemes: Set<String> = setOf("midnight_aurora"),
    val selectedTheme: String = "midnight_aurora",
    val unlockedSkins: Set<String> = setOf("classic_vial"),
    val selectedSkin: String = "classic_vial",
    val removeAds: Boolean = false,
    val dailyRewardDay: Int = 0,
    val lastDailyClaimDate: String = "",
    val dailyChallengeCompletedDates: Set<String> = emptySet(),
    val dailyChallengeStreak: Int = 0,
    val gems: Int = 0,
    val bestBlitzScore: Int = 0,
    val unlockedArtifacts: Set<String> = emptySet(),
    val inAppReviewPrompted: Boolean = false,
    val settings: GameSettings = GameSettings(),
    val activePuzzle: ActivePuzzleSave? = null
)

object SaveManager {
    private const val SAVE_VERSION = 1
    private const val SAVE_FILE = "color_flow_save.json"
    private const val BACKUP_FILE = "color_flow_save.bak.json"
    private const val TEMP_FILE = "color_flow_save.tmp.json"

    private lateinit var filesDir: File
    private val _state = MutableStateFlow(SaveData())
    val state: StateFlow<SaveData> = _state.asStateFlow()

    val current: SaveData get() = _state.value

    fun init(context: Context) {
        initWithDir(context.filesDir)
    }

    internal fun initWithDir(dir: File) {
        filesDir = dir
        loadSave()
    }

    fun getTodayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun getYesterdayDateKey(): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun loadSave() {
        val primary = File(filesDir, SAVE_FILE)
        val backup = File(filesDir, BACKUP_FILE)
        val loaded = tryReadVerified(primary) ?: tryReadVerified(backup)
        if (loaded != null) {
            _state.value = loaded
        } else {
            _state.value = SaveData()
            saveGame()
        }
    }

    fun update(transform: (SaveData) -> SaveData) {
        _state.value = transform(_state.value)
        saveGame()
    }

    fun saveGame() {
        if (!::filesDir.isInitialized) return
        val payloadJson = serializeSave(_state.value)
        val envelope = JSONObject().apply {
            put("checksum", sha256(payloadJson))
            put("payload_json", payloadJson)
        }
        val content = envelope.toString()

        try {
            val tmp = File(filesDir, TEMP_FILE)
            val primary = File(filesDir, SAVE_FILE)
            val backup = File(filesDir, BACKUP_FILE)
            tmp.writeText(content)
            if (primary.exists()) {
                primary.copyTo(backup, overwrite = true)
            }
            if (!tmp.renameTo(primary)) {
                primary.writeText(content)
            }
        } catch (_: Exception) {
        }
    }

    fun resetProgress() {
        _state.value = SaveData(settings = _state.value.settings, removeAds = _state.value.removeAds)
        saveGame()
    }

    fun saveActivePuzzle(levelId: Int, puzzleState: PuzzleState, undoEntries: List<UndoEntry>) {
        val active = ActivePuzzleSave(
            levelId = levelId,
            capacity = puzzleState.capacity,
            moveCount = puzzleState.moveCount,
            extraBottlesAdded = puzzleState.extraBottlesAdded,
            bottles = puzzleState.bottles.map { it.layers.toList() },
            undoHistory = undoEntries
        )
        update { it.copy(activePuzzle = active) }
    }

    fun clearActivePuzzle() {
        update { it.copy(activePuzzle = null) }
    }

    fun recordLevelCompletion(levelId: Int, moves: Int, stars: Int) {
        update { s ->
            val prev = s.completedLevels[levelId]
            val isFirstCompletion = prev == null
            val bestStars = maxOf(stars, prev?.stars ?: 0)
            val bestMoves = minOf(moves, prev?.bestMoves ?: Int.MAX_VALUE)
            val nextCompleted = s.completedLevels.toMutableMap()
            nextCompleted[levelId] = LevelCompletion(bestStars, bestMoves)
            val nextLevel = minOf(GameConfig.TOTAL_LEVELS, levelId + 1)
            val nextHighest = maxOf(s.highestUnlockedLevel, nextLevel)
            val nextCurrent = maxOf(s.currentLevel, nextLevel).coerceAtMost(nextHighest)
            val nextStreak = if (isFirstCompletion) s.winStreak + 1 else s.winStreak
            s.copy(
                completedLevels = nextCompleted,
                currentLevel = nextCurrent,
                highestUnlockedLevel = nextHighest,
                winStreak = nextStreak,
                bestStreak = maxOf(s.bestStreak, nextStreak),
                activePuzzle = null
            )
        }
    }

    fun isDailyChallengeCompletedToday(): Boolean =
        current.dailyChallengeCompletedDates.contains(getTodayDateKey())

    fun getDailyChallengeMonthCount(): Int {
        val prefix = getTodayDateKey().substring(0, 7)
        return current.dailyChallengeCompletedDates.count { it.startsWith(prefix) }
    }

    fun recordDailyChallengeCompletion(): Int {
        val today = getTodayDateKey()
        val yesterday = getYesterdayDateKey()
        if (!current.dailyChallengeCompletedDates.contains(today)) {
            update { s ->
                val continued = s.dailyChallengeCompletedDates.contains(yesterday)
                val nextStreak = if (continued) s.dailyChallengeStreak + 1 else 1
                s.copy(
                    dailyChallengeCompletedDates = s.dailyChallengeCompletedDates + today,
                    dailyChallengeStreak = nextStreak
                )
            }
        }
        return current.dailyChallengeStreak
    }

    fun addGems(amount: Int) {
        if (amount <= 0) return
        update { it.copy(gems = it.gems + amount) }
    }

    fun recordBlitzRun(boardsCleared: Int) {
        if (boardsCleared <= 0) return
        update { s ->
            s.copy(
                bestBlitzScore = maxOf(s.bestBlitzScore, boardsCleared),
                gems = s.gems + boardsCleared
            )
        }
    }

    fun unlockSanctuaryArtifact(artifactId: String): Boolean {
        val artifact = GameConfig.SANCTUARY_ARTIFACTS.firstOrNull { it.id == artifactId } ?: return false
        val s = current
        if (s.unlockedArtifacts.contains(artifactId)) return true
        if (s.gems < artifact.gemCost) return false
        update {
            it.copy(
                gems = it.gems - artifact.gemCost,
                unlockedArtifacts = it.unlockedArtifacts + artifactId
            )
        }
        return true
    }

    private fun tryReadVerified(file: File): SaveData? {
        if (!file.exists()) return null
        return try {
            val env = JSONObject(file.readText())
            val checksum = env.getString("checksum")
            val payloadJson = env.getString("payload_json")
            if (sha256(payloadJson) != checksum) return null
            deserializeSave(payloadJson)
        } catch (_: Exception) {
            null
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun serializeSave(s: SaveData): String {
        val root = JSONObject()
        root.put("version", SAVE_VERSION)
        root.put("current_level", s.currentLevel)
        root.put("highest_unlocked_level", s.highestUnlockedLevel)
        root.put("coins", s.coins)
        root.put("hints", s.hints)
        root.put("extra_bottles", s.extraBottles)
        root.put("win_streak", s.winStreak)
        root.put("best_streak", s.bestStreak)
        root.put("total_moves", s.totalMoves)
        root.put("total_hints_used", s.totalHintsUsed)
        root.put("total_undos_used", s.totalUndosUsed)
        root.put("total_extra_bottles_used", s.totalExtraBottlesUsed)
        root.put("unlocked_themes", JSONArray(s.unlockedThemes.toList()))
        root.put("selected_theme", s.selectedTheme)
        root.put("unlocked_skins", JSONArray(s.unlockedSkins.toList()))
        root.put("selected_skin", s.selectedSkin)
        root.put("remove_ads", s.removeAds)
        root.put("daily_reward_day", s.dailyRewardDay)
        root.put("last_daily_claim_date", s.lastDailyClaimDate)
        root.put("daily_challenge_completed_dates", JSONArray(s.dailyChallengeCompletedDates.toList()))
        root.put("daily_challenge_streak", s.dailyChallengeStreak)
        root.put("gems", s.gems)
        root.put("best_blitz_score", s.bestBlitzScore)
        root.put("unlocked_artifacts", JSONArray(s.unlockedArtifacts.toList()))
        root.put("in_app_review_prompted", s.inAppReviewPrompted)

        val compObj = JSONObject()
        for ((k, v) in s.completedLevels) {
            compObj.put(k.toString(), JSONObject().apply {
                put("stars", v.stars)
                put("best_moves", v.bestMoves)
            })
        }
        root.put("completed_levels", compObj)

        val st = JSONObject().apply {
            put("music_volume", s.settings.musicVolume.toDouble())
            put("sfx_volume", s.settings.sfxVolume.toDouble())
            put("muted", s.settings.muted)
            put("haptics", s.settings.haptics)
            put("colorblind_mode", s.settings.colorblindMode)
            put("low_end_graphics", s.settings.lowEndGraphics)
            put("reduced_animation", s.settings.reducedAnimation)
            put("personalized_ads_consent", s.settings.personalizedAdsConsent)
        }
        root.put("settings", st)

        if (s.activePuzzle != null) {
            val ap = s.activePuzzle
            val apObj = JSONObject().apply {
                put("level_id", ap.levelId)
                put("capacity", ap.capacity)
                put("move_count", ap.moveCount)
                put("extra_bottles_added", ap.extraBottlesAdded)
                put("bottles", JSONArray(ap.bottles.map { JSONArray(it) }))
                put("undo_history", JSONArray(ap.undoHistory.map {
                    JSONObject().apply {
                        put("from", it.fromIdx)
                        put("to", it.toIdx)
                        put("color", it.colorId)
                        put("amount", it.amount)
                    }
                }))
            }
            root.put("active_puzzle", apObj)
        }
        return root.toString()
    }

    private fun deserializeSave(jsonText: String): SaveData {
        val root = JSONObject(jsonText)
        val completed = mutableMapOf<Int, LevelCompletion>()
        val compObj = root.optJSONObject("completed_levels")
        if (compObj != null) {
            for (k in compObj.keys()) {
                val entry = compObj.getJSONObject(k)
                completed[k.toInt()] = LevelCompletion(entry.getInt("stars"), entry.getInt("best_moves"))
            }
        }

        val stObj = root.optJSONObject("settings") ?: JSONObject()
        val settings = GameSettings(
            musicVolume = stObj.optDouble("music_volume", 0.75).toFloat(),
            sfxVolume = stObj.optDouble("sfx_volume", 0.9).toFloat(),
            muted = stObj.optBoolean("muted", false),
            haptics = stObj.optBoolean("haptics", true),
            colorblindMode = stObj.optBoolean("colorblind_mode", false),
            lowEndGraphics = stObj.optBoolean("low_end_graphics", false),
            reducedAnimation = stObj.optBoolean("reduced_animation", false),
            personalizedAdsConsent = stObj.optBoolean("personalized_ads_consent", false)
        )

        var active: ActivePuzzleSave? = null
        val apObj = root.optJSONObject("active_puzzle")
        if (apObj != null) {
            val bArr = apObj.getJSONArray("bottles")
            val bottles = (0 until bArr.length()).map { i ->
                val lArr = bArr.getJSONArray(i)
                (0 until lArr.length()).map { j -> lArr.getInt(j) }
            }
            val uArr = apObj.optJSONArray("undo_history") ?: JSONArray()
            val undoList = (0 until uArr.length()).map { i ->
                val u = uArr.getJSONObject(i)
                UndoEntry(u.getInt("from"), u.getInt("to"), u.getInt("color"), u.getInt("amount"))
            }
            active = ActivePuzzleSave(
                levelId = apObj.getInt("level_id"),
                capacity = apObj.optInt("capacity", 4),
                moveCount = apObj.optInt("move_count", 0),
                extraBottlesAdded = apObj.optInt("extra_bottles_added", 0),
                bottles = bottles,
                undoHistory = undoList
            )
        }

        fun readStringSet(key: String, defaultSet: Set<String>): Set<String> {
            val arr = root.optJSONArray(key) ?: return defaultSet
            return (0 until arr.length()).map { arr.getString(it) }.toSet()
        }

        return SaveData(
            currentLevel = root.optInt("current_level", 1),
            highestUnlockedLevel = root.optInt("highest_unlocked_level", 1),
            completedLevels = completed,
            coins = root.optInt("coins", GameConfig.STARTING_COINS),
            hints = root.optInt("hints", GameConfig.STARTING_HINTS),
            extraBottles = root.optInt("extra_bottles", GameConfig.STARTING_EXTRA_BOTTLES),
            winStreak = root.optInt("win_streak", 0),
            bestStreak = root.optInt("best_streak", 0),
            totalMoves = root.optInt("total_moves", 0),
            totalHintsUsed = root.optInt("total_hints_used", 0),
            totalUndosUsed = root.optInt("total_undos_used", 0),
            totalExtraBottlesUsed = root.optInt("total_extra_bottles_used", 0),
            unlockedThemes = readStringSet("unlocked_themes", setOf("midnight_aurora")),
            selectedTheme = root.optString("selected_theme", "midnight_aurora"),
            unlockedSkins = readStringSet("unlocked_skins", setOf("classic_vial")),
            selectedSkin = root.optString("selected_skin", "classic_vial"),
            removeAds = root.optBoolean("remove_ads", false),
            dailyRewardDay = root.optInt("daily_reward_day", 0),
            lastDailyClaimDate = root.optString("last_daily_claim_date", ""),
            dailyChallengeCompletedDates = readStringSet("daily_challenge_completed_dates", emptySet()),
            dailyChallengeStreak = root.optInt("daily_challenge_streak", 0),
            gems = root.optInt("gems", 0),
            bestBlitzScore = root.optInt("best_blitz_score", 0),
            unlockedArtifacts = readStringSet("unlocked_artifacts", emptySet()),
            inAppReviewPrompted = root.optBoolean("in_app_review_prompted", false),
            settings = settings,
            activePuzzle = active
        )
    }
}
