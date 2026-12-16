package com.colorflow.watersort.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.ads.AdManager
import com.colorflow.watersort.audio.AudioManager
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.economy.EconomyManager
import com.colorflow.watersort.puzzle.BottleData
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.ui.components.AppTopBar
import com.colorflow.watersort.ui.components.BottleCanvas
import com.colorflow.watersort.ui.components.GlassCard
import com.colorflow.watersort.ui.components.SectionLabel
import com.colorflow.watersort.ui.components.StatusPillBadge
import com.colorflow.watersort.ui.components.ThemedAmbientBackground
import com.colorflow.watersort.ui.theme.AppTokens

@Composable
fun ShopScreen(
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val activity = LocalContext.current as? Activity
    val save by SaveManager.state.collectAsState()
    val theme = GameConfig.THEMES[save.selectedTheme] ?: GameConfig.THEMES.values.first()
    val previewBottle = remember { BottleData(4, listOf(0, 1, 2, 5)) }

    ThemedAmbientBackground(theme = theme, lowEndGraphics = save.settings.lowEndGraphics) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AppTopBar(
                title = "Shop",
                theme = theme,
                onBack = {
                    AudioManager.playSfx("click")
                    onBack()
                },
                trailing = {
                    StatusPillBadge(
                        icon = Icons.Rounded.MonetizationOn,
                        text = "${save.coins}",
                        theme = theme,
                        accent = AppTokens.Gold
                    )
                }
            )

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionLabel("Free Rewards", theme.accent)

                ShopItemCard(
                    title = "+${GameConfig.REWARDED_AD_COINS} Free Coins",
                    subtitle = "Watch a short video",
                    btnText = "Watch Ad",
                    btnColor = AppTokens.Success,
                    btnTextColor = Color(0xFF071222),
                    theme = theme,
                    leading = { ShopIconBox(Icons.Rounded.PlayCircle, AppTokens.Success) }
                ) {
                    AdManager.showRewardedAd(
                        activity = activity,
                        onRewardEarned = {
                            EconomyManager.addCoins(GameConfig.REWARDED_AD_COINS)
                            AudioManager.playSfx("reward")
                            onToast("+${GameConfig.REWARDED_AD_COINS} Coins!")
                        },
                        onUnavailable = { onToast("Ad loading... please try again in a moment.") }
                    )
                }

                ShopItemCard(
                    title = "+1 Free Hint",
                    subtitle = "Full level guided walkthrough",
                    btnText = "Watch Ad",
                    btnColor = AppTokens.Info,
                    btnTextColor = Color.White,
                    theme = theme,
                    leading = { ShopIconBox(Icons.Rounded.Lightbulb, Color(0xFF5CE1E6)) }
                ) {
                    AdManager.showRewardedAd(
                        activity = activity,
                        onRewardEarned = {
                            SaveManager.update { it.copy(hints = it.hints + 1) }
                            AudioManager.playSfx("reward")
                            onToast("+1 Hint!")
                        },
                        onUnavailable = { onToast("Ad loading... please try again in a moment.") }
                    )
                }

                Spacer(Modifier.height(6.dp))
                SectionLabel("Power-Ups", theme.accent)

                ShopItemCard(
                    title = "1 Hint (Owned: ${save.hints})",
                    subtitle = "Guides you through the full puzzle",
                    btnText = "${GameConfig.HINT_COST} Coins",
                    btnColor = AppTokens.Info,
                    btnTextColor = Color.White,
                    theme = theme,
                    leading = { ShopIconBox(Icons.Rounded.Lightbulb, AppTokens.Info) }
                ) {
                    if (EconomyManager.buyHintPack()) {
                        AudioManager.playSfx("reward")
                        onToast("+1 Hint Purchased!")
                    } else {
                        AudioManager.playSfx("invalid")
                        onToast("Not enough coins!")
                    }
                }

                ShopItemCard(
                    title = "1 Extra Tube (Owned: ${save.extraBottles})",
                    subtitle = "Add an empty tube mid-level",
                    btnText = "${GameConfig.EXTRA_BOTTLE_COST} Coins",
                    btnColor = Color(0xFF8B5CF6),
                    btnTextColor = Color.White,
                    theme = theme,
                    leading = { ShopIconBox(Icons.Rounded.Science, Color(0xFF8B5CF6)) }
                ) {
                    if (EconomyManager.buyExtraBottlePack()) {
                        AudioManager.playSfx("reward")
                        onToast("+1 Extra Tube Purchased!")
                    } else {
                        AudioManager.playSfx("invalid")
                        onToast("Not enough coins!")
                    }
                }

                Spacer(Modifier.height(6.dp))
                SectionLabel("Background Themes", theme.accent)

                for (t in GameConfig.THEMES.values) {
                    val unlocked = save.unlockedThemes.contains(t.id)
                    val selected = save.selectedTheme == t.id
                    val btnTxt = when {
                        selected -> "Equipped"
                        unlocked -> "Equip"
                        else -> "${t.cost}c"
                    }
                    ShopItemCard(
                        title = t.name,
                        subtitle = if (selected) "Currently active" else if (unlocked) "Unlocked" else "Tap to unlock",
                        btnText = btnTxt,
                        btnColor = if (selected) AppTokens.Success else Color(0x28FFFFFF),
                        btnTextColor = if (selected) Color(0xFF071222) else AppTokens.TextPrimary,
                        theme = theme,
                        highlighted = selected,
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.verticalGradient(listOf(t.topColor, t.bottomColor)))
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = AppTokens.Success,
                                        modifier = Modifier.align(Alignment.Center).size(22.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        if (EconomyManager.unlockOrSelectTheme(t.id)) {
                            AudioManager.playSfx("reward")
                        } else {
                            AudioManager.playSfx("invalid")
                            onToast("Need ${t.cost} coins!")
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                SectionLabel("Ball & Tube Skins", theme.accent)

                for (skin in GameConfig.BOTTLE_SKINS.values) {
                    val unlocked = save.unlockedSkins.contains(skin.id)
                    val selected = save.selectedSkin == skin.id
                    val btnTxt = when {
                        selected -> "Equipped"
                        unlocked -> "Equip"
                        else -> "${skin.cost}c"
                    }
                    ShopItemCard(
                        title = skin.name,
                        subtitle = if (selected) "Currently active" else if (unlocked) "Unlocked" else "Tap to unlock",
                        btnText = btnTxt,
                        btnColor = if (selected) AppTokens.Success else Color(0x28FFFFFF),
                        btnTextColor = if (selected) Color(0xFF071222) else AppTokens.TextPrimary,
                        theme = theme,
                        highlighted = selected,
                        leading = {
                            BottleCanvas(
                                bottle = previewBottle,
                                bottleIndex = 0,
                                skinShape = skin.shape,
                                isSelected = false,
                                isHintSource = false,
                                isHintTarget = false,
                                hiddenLayersCount = 0,
                                colorblindMode = false,
                                lowEndGraphics = true,
                                width = 34.dp,
                                height = 56.dp,
                                onClick = {}
                            )
                        }
                    ) {
                        if (EconomyManager.unlockOrSelectSkin(skin.id)) {
                            AudioManager.playSfx("reward")
                        } else {
                            AudioManager.playSfx("invalid")
                            onToast("Need ${skin.cost} coins!")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ShopIconBox(icon: ImageVector, tint: Color) {
    Surface(
        color = tint.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ShopItemCard(
    title: String,
    subtitle: String,
    btnText: String,
    btnColor: Color,
    btnTextColor: Color,
    theme: com.colorflow.watersort.core.GameTheme,
    highlighted: Boolean = false,
    leading: @Composable () -> Unit,
    onClick: () -> Unit
) {
    GlassCard(
        theme = theme,
        cornerRadius = AppTokens.RadiusMD,
        borderColor = if (highlighted) theme.accent.copy(alpha = 0.55f) else AppTokens.BorderSubtle,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                leading()
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = title,
                        color = AppTokens.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = AppTokens.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = btnColor),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = btnText,
                    color = btnTextColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}
