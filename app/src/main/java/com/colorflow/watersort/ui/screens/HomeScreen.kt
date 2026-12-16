package com.colorflow.watersort.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.audio.AudioManager
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.economy.EconomyManager
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.ui.components.BrandLogoEmblem
import com.colorflow.watersort.ui.components.GlassCard
import com.colorflow.watersort.ui.components.PremiumAlertDialog
import com.colorflow.watersort.ui.components.PrimaryPillButton
import com.colorflow.watersort.ui.components.StatusPillBadge
import com.colorflow.watersort.ui.components.ThemedAmbientBackground
import com.colorflow.watersort.ui.theme.AppTokens

@Composable
fun HomeScreen(
    onPlayLevel: (Int) -> Unit,
    onPlayDailyChallenge: () -> Unit,
    onPlayBlitz: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSanctuary: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val save by SaveManager.state.collectAsState()
    val theme = GameConfig.THEMES[save.selectedTheme] ?: GameConfig.THEMES.values.first()
    var showDailyDialog by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val completedCount = save.completedLevels.size
    val targetLevel = save.activePuzzle?.levelId ?: save.currentLevel
    val tier = GameConfig.getTierForLevel(targetLevel)
    val canClaimDaily = EconomyManager.canClaimDailyReward()
    val dailyPuzzleUnlocked = save.highestUnlockedLevel > GameConfig.DAILY_CHALLENGE_UNLOCK_LEVEL
    val dailyDoneToday = SaveManager.isDailyChallengeCompletedToday()

    val heroTransition = rememberInfiniteTransition(label = "crownFloat")
    val floatY by heroTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY"
    )

    ThemedAmbientBackground(theme = theme, lowEndGraphics = save.settings.lowEndGraphics) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPillBadge(
                        icon = Icons.Rounded.MonetizationOn,
                        text = "${save.coins}",
                        theme = theme,
                        accent = AppTokens.Gold,
                        onClick = {
                            AudioManager.playSfx("click")
                            onOpenShop()
                        }
                    )
                    StatusPillBadge(
                        icon = Icons.Rounded.LocalFireDepartment,
                        text = "${save.winStreak}",
                        theme = theme,
                        accent = Color(0xFFFFA930)
                    )
                    StatusPillBadge(
                        icon = Icons.Rounded.Diamond,
                        text = "${save.gems}",
                        theme = theme,
                        accent = Color(0xFFA855F7),
                        onClick = {
                            AudioManager.playSfx("click")
                            onOpenSanctuary()
                        }
                    )
                }

                Surface(
                    color = AppTokens.cardSurface(theme),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, AppTokens.BorderSubtle),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = {
                        AudioManager.playSfx("click")
                        onOpenSettings()
                    }) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = AppTokens.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Hero Centerpiece
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                // Brand Emblem + Wordmark
                BrandLogoEmblem(size = 64.dp, accent = theme.accent)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "COLOR FLOW",
                    fontSize = 34.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = AppTokens.TextPrimary,
                    letterSpacing = 2.5.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = theme.accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "BALL SORT PUZZLE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                        letterSpacing = 2.4.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Spacer(Modifier.height(26.dp))

                // Floating Level Crest
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        if (!save.settings.lowEndGraphics) translationY = floatY
                    }
                ) {
                    Canvas(modifier = Modifier.size(56.dp, 40.dp)) {
                        val w = size.width
                        val h = size.height
                        val crown = Path().apply {
                            moveTo(w * 0.1f, h * 0.85f)
                            lineTo(w * 0.05f, h * 0.25f)
                            lineTo(w * 0.32f, h * 0.52f)
                            lineTo(w * 0.5f, h * 0.12f)
                            lineTo(w * 0.68f, h * 0.52f)
                            lineTo(w * 0.95f, h * 0.25f)
                            lineTo(w * 0.9f, h * 0.85f)
                            close()
                        }
                        drawPath(
                            path = crown,
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFE566), Color(0xFFD98A12)))
                        )
                        drawCircle(Color(0xFFEE2222), radius = 4f, center = Offset(w * 0.5f, h * 0.6f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "LEVEL $targetLevel",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AppTokens.Gold,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${tier.label} Tier  •  $completedCount/${GameConfig.TOTAL_LEVELS} Solved",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppTokens.TextSecondary
                    )
                }

                Spacer(Modifier.height(26.dp))

                // Primary Play CTA
                PrimaryPillButton(
                    text = if (save.activePuzzle != null) "Resume Level $targetLevel" else "Play Level $targetLevel",
                    containerColor = theme.accent,
                    contentColor = Color(0xFF06150E),
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(60.dp)
                ) {
                    AudioManager.playSfx("click")
                    onPlayLevel(targetLevel)
                }

                // 60s Blitz Survival Card
                Spacer(Modifier.height(12.dp))
                GlassCard(
                    theme = theme,
                    cornerRadius = AppTokens.RadiusMD,
                    borderColor = AppTokens.Warning.copy(alpha = 0.48f),
                    modifier = Modifier.fillMaxWidth(0.84f),
                    onClick = {
                        AudioManager.playSfx("click")
                        onPlayBlitz()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = AppTokens.Warning.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = AppTokens.Warning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "60s Blitz Mode",
                                    color = AppTokens.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val blitzSub = if (save.bestBlitzScore > 0) {
                                    "Best: ${save.bestBlitzScore} boards  •  +Gems ◆"
                                } else {
                                    "Beat the clock  •  +5s per tube"
                                }
                                Text(
                                    text = blitzSub,
                                    color = AppTokens.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play Blitz",
                            tint = AppTokens.Warning,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Daily Challenge Card
                if (dailyPuzzleUnlocked) {
                    Spacer(Modifier.height(14.dp))
                    GlassCard(
                        theme = theme,
                        cornerRadius = AppTokens.RadiusMD,
                        borderColor = if (dailyDoneToday) AppTokens.Success.copy(alpha = 0.45f) else AppTokens.Info.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(0.84f),
                        onClick = {
                            AudioManager.playSfx("click")
                            onPlayDailyChallenge()
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = (if (dailyDoneToday) AppTokens.Success else AppTokens.Info).copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (dailyDoneToday) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = if (dailyDoneToday) AppTokens.Success else Color(0xFF60A5FA),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = if (dailyDoneToday) "Daily Puzzle Completed" else "Daily Puzzle",
                                        color = AppTokens.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        append(if (dailyDoneToday) "Replay anytime" else "+${GameConfig.DAILY_CHALLENGE_REWARD} Coins")
                                        if (save.dailyChallengeStreak > 0) append("  •  ${save.dailyChallengeStreak}d streak")
                                    }
                                    Text(
                                        text = sub,
                                        color = AppTokens.TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Play Daily",
                                tint = AppTokens.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Navigation Dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
            ) {
                GlassCard(
                    theme = theme,
                    cornerRadius = AppTokens.RadiusLG,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DockActionTile(
                            icon = Icons.Rounded.GridView,
                            label = "Levels",
                            accent = AppTokens.TextPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            AudioManager.playSfx("click")
                            onOpenLevels()
                        }
                        DockActionTile(
                            icon = Icons.Rounded.CardGiftcard,
                            label = if (canClaimDaily) "Bonus!" else "Daily",
                            accent = if (canClaimDaily) AppTokens.Success else AppTokens.TextPrimary,
                            showDot = canClaimDaily,
                            modifier = Modifier.weight(1f)
                        ) {
                            AudioManager.playSfx("click")
                            showDailyDialog = true
                        }
                        DockActionTile(
                            icon = Icons.Rounded.ShoppingBag,
                            label = "Shop",
                            accent = AppTokens.TextPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            AudioManager.playSfx("click")
                            onOpenShop()
                        }
                        DockActionTile(
                            icon = Icons.Rounded.BarChart,
                            label = "Stats",
                            accent = AppTokens.TextPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            AudioManager.playSfx("click")
                            showStatsDialog = true
                        }
                    }
                }

                TextButton(onClick = { showPrivacyDialog = true }) {
                    Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = AppTokens.TextMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Privacy & Ads Info", color = AppTokens.TextMuted, fontSize = 12.sp)
                }
            }
        }
    }

    if (showDailyDialog) {
        val currentDay = save.dailyRewardDay % GameConfig.DAILY_REWARDS.size
        PremiumAlertDialog(
            theme = theme,
            title = "Daily Rewards",
            onDismiss = { showDailyDialog = false },
            confirmButton = {
                Button(
                    enabled = canClaimDaily,
                    onClick = {
                        val reward = EconomyManager.claimDailyReward()
                        if (reward > 0) {
                            AudioManager.playSfx("reward")
                            onToast("+$reward Coins Claimed!")
                        }
                        showDailyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppTokens.Success),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (canClaimDaily) "Claim Today" else "Claimed Today",
                        color = Color(0xFF06150E),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDailyDialog = false }) {
                    Text("Close", color = AppTokens.TextSecondary)
                }
            }
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(148.dp)
            ) {
                items(GameConfig.DAILY_REWARDS.size) { idx ->
                    val isToday = idx == currentDay
                    Surface(
                        color = if (isToday && canClaimDaily) AppTokens.Success.copy(alpha = 0.22f) else Color(0x16FFFFFF),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isToday) AppTokens.Success else AppTokens.BorderSubtle
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Day ${idx + 1}", fontSize = 11.sp, color = AppTokens.TextSecondary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "+${GameConfig.DAILY_REWARDS[idx]}",
                                fontSize = 13.sp,
                                color = AppTokens.Gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStatsDialog) {
        PremiumAlertDialog(
            theme = theme,
            title = "Player Statistics",
            onDismiss = { showStatsDialog = false },
            confirmButton = {
                TextButton(onClick = { showStatsDialog = false }) {
                    Text("Close", color = theme.accent, fontWeight = FontWeight.Bold)
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatRow("Levels Completed", "$completedCount / ${GameConfig.TOTAL_LEVELS}")
                StatRow("Current Streak", "${save.winStreak}")
                StatRow("Best Streak", "${save.bestStreak}")
                StatRow("Daily Puzzles Solved", "${save.dailyChallengeCompletedDates.size}")
                StatRow("Best Blitz Run", "${save.bestBlitzScore} Boards")
                StatRow("Sanctuary Gems", "${save.gems} ◆ (${save.unlockedArtifacts.size}/${GameConfig.SANCTUARY_ARTIFACTS.size} Relics)")
                StatRow("Total Moves", "${save.totalMoves}")
                StatRow("Hints Used", "${save.totalHintsUsed}")
            }
        }
    }

    if (showPrivacyDialog) {
        PremiumAlertDialog(
            theme = theme,
            title = "Privacy & Ads",
            onDismiss = { showPrivacyDialog = false },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("OK", color = theme.accent, fontWeight = FontWeight.Bold)
                }
            }
        ) {
            Text(
                "Color Flow: Ball Sort saves all progress locally on your device. Ads are served via Google AdMob. You can toggle Personalized Ads anytime in Settings.",
                color = AppTokens.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun DockActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    showDot: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0x0DFFFFFF),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(62.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(7.dp)
                        .background(AppTokens.Success, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x10FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = AppTokens.TextSecondary, fontSize = 13.sp)
        Text(value, color = AppTokens.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
