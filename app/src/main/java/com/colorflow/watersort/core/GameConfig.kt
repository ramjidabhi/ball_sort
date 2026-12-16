package com.colorflow.watersort.core

import androidx.compose.ui.graphics.Color

data class LiquidColorInfo(
    val id: Int,
    val name: String,
    val color: Color,
    val highlight: Color,
    val symbol: String
)

data class DifficultyTier(
    val id: String,
    val label: String,
    val minLevel: Int,
    val maxLevel: Int,
    val accent: Color
)

data class GameTheme(
    val id: String,
    val name: String,
    val topColor: Color,
    val bottomColor: Color,
    val accent: Color,
    val cardBg: Color,
    val cost: Int
)

data class BottleSkin(
    val id: String,
    val name: String,
    val shape: String,
    val cost: Int
)

data class SanctuaryArtifact(
    val id: String,
    val name: String,
    val description: String,
    val gemCost: Int,
    val color: Color,
    val symbol: String
)

object GameConfig {
    const val GAME_TITLE = "Color Flow: Ball Sort"
    const val GAME_SUBTITLE = "Relaxing Color Ball Sort"
    const val PLAY_STORE_PACKAGE = "com.ballsort.colorpuzzle"
    const val TOTAL_LEVELS = 1000
    const val DEFAULT_BOTTLE_CAPACITY = 4

    const val STARTING_COINS = 150
    const val STARTING_HINTS = 3
    const val STARTING_EXTRA_BOTTLES = 2
    const val BASE_LEVEL_REWARD = 20
    const val STREAK_BONUS_PER_LEVEL = 5
    const val MAX_STREAK_BONUS = 50
    const val HINT_COST = 50
    const val EXTRA_BOTTLE_COST = 100
    const val REWARDED_AD_COINS = 60
    val DAILY_REWARDS = listOf(50, 75, 100, 125, 150, 200, 350)

    const val INTERSTITIAL_FREQUENCY_LEVELS = 5
    const val INTERSTITIAL_GRACE_LEVELS = 10
    const val DAILY_CHALLENGE_UNLOCK_LEVEL = 5
    const val DAILY_CHALLENGE_REWARD = 100
    const val IN_APP_REVIEW_TRIGGER_LEVEL = 7
    const val MYSTERY_START_LEVEL = 12
    const val MYSTERY_INTERVAL_LEVELS = 5

    const val BLITZ_START_SECONDS = 60
    const val BLITZ_TUBE_BONUS_SECONDS = 5
    const val BLITZ_BOARD_BONUS_SECONDS = 15
    const val BLITZ_BOARD_REWARD_COINS = 25

    val LIQUID_COLORS = listOf(
        LiquidColorInfo(0, "Red", Color(0xFFEE2222), Color(0xFFFF8888), "●"),
        LiquidColorInfo(1, "Blue", Color(0xFF1976F5), Color(0xFF7CB8FF), "▲"),
        LiquidColorInfo(2, "Green", Color(0xFF1BD422), Color(0xFF8CFF90), "■"),
        LiquidColorInfo(3, "Yellow", Color(0xFFF4C815), Color(0xFFFFEE88), "◆"),
        LiquidColorInfo(4, "Purple", Color(0xFF8A2BE2), Color(0xFFC88FFF), "★"),
        LiquidColorInfo(5, "Cyan", Color(0xFF00D0B8), Color(0xFF7CFFF0), "✚"),
        LiquidColorInfo(6, "Orange", Color(0xFFF27D16), Color(0xFFFFBA7A), "▼"),
        LiquidColorInfo(7, "Pink", Color(0xFFFF66B2), Color(0xFFFFB8DC), "◉"),
        LiquidColorInfo(8, "Lime", Color(0xFF9BE028), Color(0xFFC8F27E), "✦"),
        LiquidColorInfo(9, "Indigo", Color(0xFF4B48E6), Color(0xFF9694FF), "◈"),
        LiquidColorInfo(10, "Teal", Color(0xFF14A89E), Color(0xFF64D9D0), "⬟"),
        LiquidColorInfo(11, "Gold", Color(0xFFE5C72E), Color(0xFFF5E27C), "☀"),
        LiquidColorInfo(12, "Crimson", Color(0xFFC42442), Color(0xFFEA6B82), "✖"),
        LiquidColorInfo(13, "Sky", Color(0xFF68C5FF), Color(0xFFAEDFFF), "☁"),
        LiquidColorInfo(14, "Mint", Color(0xFF5EF2B8), Color(0xFFA9FADD), "✿"),
        LiquidColorInfo(15, "Magenta", Color(0xFFE024A8), Color(0xFFFF8AD8), "⬢")
    )

    val DIFFICULTY_TIERS = listOf(
        DifficultyTier("beginner", "Beginner", 1, 100, Color(0xFF2ED573)),
        DifficultyTier("easy", "Easy", 101, 250, Color(0xFF1E90FF)),
        DifficultyTier("normal", "Normal", 251, 450, Color(0xFF00D2E6)),
        DifficultyTier("medium", "Medium", 451, 650, Color(0xFFFFB82E)),
        DifficultyTier("hard", "Hard", 651, 800, Color(0xFFFF7847)),
        DifficultyTier("expert", "Expert", 801, 950, Color(0xFFFF4769)),
        DifficultyTier("master", "Master", 951, 1000, Color(0xFF9B51E0))
    )

    val THEMES = linkedMapOf(
        "midnight_aurora" to GameTheme("midnight_aurora", "Classic Dark Grid", Color(0xFF111317), Color(0xFF161920), Color(0xFF14B866), Color(0xFF1E222B), 0),
        "deep_ocean" to GameTheme("deep_ocean", "Deep Ocean", Color(0xFF071C2C), Color(0xFF0E3C56), Color(0xFF38BDF8), Color(0xFF0D2C42), 250),
        "sunset_dusk" to GameTheme("sunset_dusk", "Sunset Dusk", Color(0xFF221232), Color(0xFF4A1E44), Color(0xFFFF7847), Color(0xFF32183E), 350),
        "emerald_grove" to GameTheme("emerald_grove", "Emerald Grove", Color(0xFF0B201C), Color(0xFF143D34), Color(0xFF2ED573), Color(0xFF102E27), 450)
    )

    val BOTTLE_SKINS = linkedMapOf(
        "classic_vial" to BottleSkin("classic_vial", "Classic Gloss", "vial", 0),
        "crystal_flask" to BottleSkin("crystal_flask", "Neon Ring", "flask", 300),
        "rounded_amphora" to BottleSkin("rounded_amphora", "Crystal Gem", "amphora", 400),
        "hex_prism" to BottleSkin("hex_prism", "Cube Prism", "prism", 550)
    )

    val SANCTUARY_ARTIFACTS = listOf(
        SanctuaryArtifact("ruby_ember", "Ruby Ember", "Forged from your first 3-star victories.", 3, Color(0xFFFF4D6D), "◆"),
        SanctuaryArtifact("sapphire_tide", "Sapphire Tide", "Calm ocean crystal of steady focus.", 6, Color(0xFF38BDF8), "💧"),
        SanctuaryArtifact("emerald_sprout", "Emerald Sprout", "Living botanical gem of growth.", 10, Color(0xFF2ED573), "✿"),
        SanctuaryArtifact("sunstone_core", "Sunstone Core", "Radiant shard charged by Blitz runs.", 15, Color(0xFFF6C945), "☀"),
        SanctuaryArtifact("amethyst_prism", "Amethyst Prism", "Refracts pure color harmony.", 22, Color(0xFFA855F7), "★"),
        SanctuaryArtifact("moonpearl_drop", "Moonpearl Drop", "Rare pearl earned from daily mastery.", 30, Color(0xFF9DE8FF), "◉"),
        SanctuaryArtifact("aurora_shard", "Aurora Shard", "Northern light crystallized in glass.", 40, Color(0xFF00D0B8), "✦"),
        SanctuaryArtifact("celestial_crown", "Celestial Crown", "The ultimate emblem of Color Flow.", 55, Color(0xFFFFA930), "♛")
    )

    fun getLiquidColorInfo(colorId: Int): LiquidColorInfo =
        LIQUID_COLORS.getOrElse(colorId) { LIQUID_COLORS[0] }

    fun getTierForLevel(levelId: Int): DifficultyTier =
        DIFFICULTY_TIERS.firstOrNull { levelId in it.minLevel..it.maxLevel } ?: DIFFICULTY_TIERS.last()
}
