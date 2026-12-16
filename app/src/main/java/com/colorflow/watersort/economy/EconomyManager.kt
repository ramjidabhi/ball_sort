package com.colorflow.watersort.economy

import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.save.SaveManager

object EconomyManager {
    fun addCoins(amount: Int) {
        if (amount <= 0) return
        SaveManager.update { it.copy(coins = it.coins + amount) }
    }

    fun spendCoins(amount: Int): Boolean {
        if (amount <= 0) return true
        if (SaveManager.current.coins < amount) return false
        SaveManager.update { it.copy(coins = it.coins - amount) }
        return true
    }

    fun calculateLevelReward(stars: Int): Int {
        val streak = SaveManager.current.winStreak
        val streakBonus = minOf(GameConfig.MAX_STREAK_BONUS, streak * GameConfig.STREAK_BONUS_PER_LEVEL)
        return GameConfig.BASE_LEVEL_REWARD + (stars - 1) * 5 + streakBonus
    }

    fun consumeHint(): Boolean {
        val s = SaveManager.current
        if (s.hints > 0) {
            SaveManager.update { it.copy(hints = it.hints - 1) }
            return true
        }
        return spendCoins(GameConfig.HINT_COST)
    }

    fun consumeExtraBottle(): Boolean {
        val s = SaveManager.current
        if (s.extraBottles > 0) {
            SaveManager.update { it.copy(extraBottles = it.extraBottles - 1) }
            return true
        }
        return spendCoins(GameConfig.EXTRA_BOTTLE_COST)
    }

    fun canClaimDailyReward(): Boolean =
        SaveManager.current.lastDailyClaimDate != SaveManager.getTodayDateKey()

    fun claimDailyReward(): Int {
        if (!canClaimDailyReward()) return 0
        val day = SaveManager.current.dailyRewardDay % GameConfig.DAILY_REWARDS.size
        val reward = GameConfig.DAILY_REWARDS[day]
        SaveManager.update { s ->
            s.copy(
                coins = s.coins + reward,
                dailyRewardDay = (day + 1) % GameConfig.DAILY_REWARDS.size,
                lastDailyClaimDate = SaveManager.getTodayDateKey()
            )
        }
        return reward
    }

    fun unlockOrSelectTheme(themeId: String): Boolean {
        val theme = GameConfig.THEMES[themeId] ?: return false
        val s = SaveManager.current
        if (s.unlockedThemes.contains(themeId)) {
            SaveManager.update { it.copy(selectedTheme = themeId) }
            return true
        }
        if (s.coins < theme.cost) return false
        SaveManager.update {
            it.copy(
                coins = it.coins - theme.cost,
                unlockedThemes = it.unlockedThemes + themeId,
                selectedTheme = themeId
            )
        }
        return true
    }

    fun unlockOrSelectSkin(skinId: String): Boolean {
        val skin = GameConfig.BOTTLE_SKINS[skinId] ?: return false
        val s = SaveManager.current
        if (s.unlockedSkins.contains(skinId)) {
            SaveManager.update { it.copy(selectedSkin = skinId) }
            return true
        }
        if (s.coins < skin.cost) return false
        SaveManager.update {
            it.copy(
                coins = it.coins - skin.cost,
                unlockedSkins = it.unlockedSkins + skinId,
                selectedSkin = skinId
            )
        }
        return true
    }

    fun buyHintPack(): Boolean {
        if (!spendCoins(GameConfig.HINT_COST)) return false
        SaveManager.update { it.copy(hints = it.hints + 1) }
        return true
    }

    fun buyExtraBottlePack(): Boolean {
        if (!spendCoins(GameConfig.EXTRA_BOTTLE_COST)) return false
        SaveManager.update { it.copy(extraBottles = it.extraBottles + 1) }
        return true
    }
}
