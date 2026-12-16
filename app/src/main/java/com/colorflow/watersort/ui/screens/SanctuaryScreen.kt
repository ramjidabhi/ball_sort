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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.audio.AudioManager
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.core.SanctuaryArtifact
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.ui.components.AppTopBar
import com.colorflow.watersort.ui.components.GlassCard
import com.colorflow.watersort.ui.components.StatusPillBadge
import com.colorflow.watersort.ui.components.ThemedAmbientBackground
import com.colorflow.watersort.ui.theme.AppTokens

@Composable
fun SanctuaryScreen(
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val save by SaveManager.state.collectAsState()
    val theme = GameConfig.THEMES[save.selectedTheme] ?: GameConfig.THEMES.values.first()
    val unlockedCount = save.unlockedArtifacts.size
    val totalCount = GameConfig.SANCTUARY_ARTIFACTS.size

    ThemedAmbientBackground(theme = theme, lowEndGraphics = save.settings.lowEndGraphics) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AppTopBar(
                title = "Crystal Sanctuary",
                theme = theme,
                onBack = {
                    AudioManager.playSfx("click")
                    onBack()
                },
                trailing = {
                    StatusPillBadge(
                        icon = Icons.Rounded.Diamond,
                        text = "${save.gems}",
                        theme = theme,
                        accent = Color(0xFFA855F7)
                    )
                }
            )

            Spacer(Modifier.height(14.dp))

            GlassCard(
                theme = theme,
                borderColor = Color(0x44A855F7),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Collection Progress: $unlockedCount / $totalCount",
                            color = AppTokens.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Earn Gems ◆ from 3-star clears, Daily Puzzles, and Blitz Mode.",
                            color = AppTokens.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFC084FC),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 154.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(GameConfig.SANCTUARY_ARTIFACTS) { artifact ->
                    val unlocked = save.unlockedArtifacts.contains(artifact.id)
                    ArtifactCard(
                        artifact = artifact,
                        unlocked = unlocked,
                        canAfford = save.gems >= artifact.gemCost,
                        theme = theme
                    ) {
                        if (unlocked) {
                            AudioManager.playSfx("click")
                            onToast("${artifact.name} is displayed in your Sanctuary!")
                        } else if (SaveManager.unlockSanctuaryArtifact(artifact.id)) {
                            AudioManager.playSfx("victory")
                            onToast("Unlocked ${artifact.name}!")
                        } else {
                            AudioManager.playSfx("invalid")
                            onToast("Need ${artifact.gemCost} Gems (you have ${save.gems}).")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtifactCard(
    artifact: SanctuaryArtifact,
    unlocked: Boolean,
    canAfford: Boolean,
    theme: com.colorflow.watersort.core.GameTheme,
    onClick: () -> Unit
) {
    GlassCard(
        theme = theme,
        cornerRadius = AppTokens.RadiusMD,
        borderColor = if (unlocked) artifact.color.copy(alpha = 0.6f) else AppTokens.BorderSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                artifact.color.copy(alpha = if (unlocked) 0.42f else 0.14f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = artifact.color.copy(alpha = if (unlocked) 0.24f else 0.08f),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, artifact.color.copy(alpha = if (unlocked) 0.85f else 0.25f)),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = artifact.symbol,
                            fontSize = 22.sp,
                            color = if (unlocked) artifact.color else AppTokens.TextMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = artifact.name,
                color = AppTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = artifact.description,
                color = AppTokens.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            if (unlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AppTokens.Success, modifier = Modifier.size(15.dp))
                    Text("Collected", color = AppTokens.Success, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) Color(0xFFA855F7) else Color(0x22FFFFFF)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "${artifact.gemCost} ◆ Unlock",
                        color = if (canAfford) Color.White else AppTokens.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
