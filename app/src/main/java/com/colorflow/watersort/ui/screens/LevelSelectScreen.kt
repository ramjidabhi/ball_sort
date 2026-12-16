package com.colorflow.watersort.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.audio.AudioManager
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.ui.components.AppTopBar
import com.colorflow.watersort.ui.components.ThemedAmbientBackground
import com.colorflow.watersort.ui.theme.AppTokens

@Composable
fun LevelSelectScreen(
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit
) {
    val save by SaveManager.state.collectAsState()
    val theme = GameConfig.THEMES[save.selectedTheme] ?: GameConfig.THEMES.values.first()
    var selectedTier by remember {
        mutableStateOf(GameConfig.getTierForLevel(save.currentLevel))
    }
    val gridState = rememberLazyGridState()

    LaunchedEffect(selectedTier) {
        if (save.currentLevel in selectedTier.minLevel..selectedTier.maxLevel) {
            val offset = (save.currentLevel - selectedTier.minLevel).coerceAtLeast(0)
            gridState.scrollToItem(offset)
        } else {
            gridState.scrollToItem(0)
        }
    }

    ThemedAmbientBackground(theme = theme, lowEndGraphics = save.settings.lowEndGraphics) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AppTopBar(
                title = "Select Level",
                theme = theme,
                onBack = {
                    AudioManager.playSfx("click")
                    onBack()
                },
                trailing = {
                    Surface(
                        color = theme.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${save.completedLevels.size}/${GameConfig.TOTAL_LEVELS}",
                            color = theme.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )

            Spacer(Modifier.height(14.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameConfig.DIFFICULTY_TIERS) { tier ->
                    val active = tier.id == selectedTier.id
                    Surface(
                        color = if (active) tier.accent else AppTokens.cardSurface(theme),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (active) tier.accent else AppTokens.BorderSubtle),
                        modifier = Modifier.clickable {
                            AudioManager.playSfx("click")
                            selectedTier = tier
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!active) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(tier.accent, CircleShape)
                                )
                            }
                            Text(
                                text = "${tier.label} (${tier.minLevel}-${tier.maxLevel})",
                                color = if (active) Color(0xFF071222) else AppTokens.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val count = selectedTier.maxLevel - selectedTier.minLevel + 1
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 72.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(count) { offset ->
                    val lvlId = selectedTier.minLevel + offset
                    val unlocked = lvlId <= save.highestUnlockedLevel
                    val comp = save.completedLevels[lvlId]
                    val isCurrent = lvlId == save.currentLevel
                    val bg = when {
                        isCurrent -> theme.accent
                        comp != null -> theme.accent.copy(alpha = 0.16f)
                        unlocked -> AppTokens.cardSurface(theme)
                        else -> Color(0x400E1322)
                    }
                    val borderCol = when {
                        isCurrent -> theme.accent
                        comp != null -> theme.accent.copy(alpha = 0.4f)
                        unlocked -> AppTokens.BorderSubtle
                        else -> Color(0x14FFFFFF)
                    }

                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(AppTokens.RadiusMD),
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clickable(enabled = unlocked) {
                                AudioManager.playSfx("click")
                                onSelectLevel(lvlId)
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (unlocked) {
                                Text(
                                    text = "$lvlId",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) Color(0xFF071222) else AppTokens.TextPrimary
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = Color(0x55FFFFFF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (comp != null) {
                                Spacer(Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (s in 1..3) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = if (s <= comp.stars) AppTokens.Gold else Color(0x33FFFFFF),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
