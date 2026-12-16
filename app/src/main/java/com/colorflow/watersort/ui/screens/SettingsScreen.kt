package com.colorflow.watersort.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.audio.AudioManager
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.ui.components.AppTopBar
import com.colorflow.watersort.ui.components.GlassCard
import com.colorflow.watersort.ui.components.PremiumAlertDialog
import com.colorflow.watersort.ui.components.SectionLabel
import com.colorflow.watersort.ui.components.ThemedAmbientBackground
import com.colorflow.watersort.ui.theme.AppTokens
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val save by SaveManager.state.collectAsState()
    val st = save.settings
    val theme = GameConfig.THEMES[save.selectedTheme] ?: GameConfig.THEMES.values.first()
    var confirmReset by remember { mutableStateOf(false) }

    ThemedAmbientBackground(theme = theme, lowEndGraphics = st.lowEndGraphics) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AppTopBar(
                title = "Settings",
                theme = theme,
                onBack = {
                    AudioManager.playSfx("click")
                    onBack()
                }
            )

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionLabel("Audio", theme.accent)

                GlassCard(theme = theme, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = theme.accent, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Music Volume", color = AppTokens.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Text("${(st.musicVolume * 100).roundToInt()}%", color = AppTokens.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = st.musicVolume,
                            onValueChange = { v ->
                                SaveManager.update { it.copy(settings = it.settings.copy(musicVolume = v)) }
                                AudioManager.syncMusicState()
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = theme.accent,
                                activeTrackColor = theme.accent,
                                inactiveTrackColor = Color(0x28FFFFFF)
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = theme.accent, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("SFX Volume", color = AppTokens.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Text("${(st.sfxVolume * 100).roundToInt()}%", color = AppTokens.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = st.sfxVolume,
                            onValueChange = { v ->
                                SaveManager.update { it.copy(settings = it.settings.copy(sfxVolume = v)) }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = theme.accent,
                                activeTrackColor = theme.accent,
                                inactiveTrackColor = Color(0x28FFFFFF)
                            )
                        )

                        HorizontalDivider(color = AppTokens.BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                        SettingsToggleItem(
                            icon = if (st.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            label = "Mute All Audio",
                            subtitle = "Silence music and sound effects",
                            checked = st.muted,
                            accent = theme.accent
                        ) { v ->
                            SaveManager.update { it.copy(settings = it.settings.copy(muted = v)) }
                            AudioManager.syncMusicState()
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionLabel("Gameplay & Accessibility", theme.accent)

                GlassCard(theme = theme, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        SettingsToggleItem(
                            icon = Icons.Rounded.Vibration,
                            label = "Haptic Vibration",
                            subtitle = "Tactile feedback on pours and wins",
                            checked = st.haptics,
                            accent = theme.accent
                        ) { v ->
                            SaveManager.update { it.copy(settings = it.settings.copy(haptics = v)) }
                        }
                        HorizontalDivider(color = AppTokens.BorderSubtle)
                        SettingsToggleItem(
                            icon = Icons.Rounded.Visibility,
                            label = "Colorblind Symbols",
                            subtitle = "Show distinct symbols on every ball",
                            checked = st.colorblindMode,
                            accent = theme.accent
                        ) { v ->
                            SaveManager.update { it.copy(settings = it.settings.copy(colorblindMode = v)) }
                        }
                        HorizontalDivider(color = AppTokens.BorderSubtle)
                        SettingsToggleItem(
                            icon = Icons.Rounded.Bolt,
                            label = "Fast Moves",
                            subtitle = "Skip ball flight animation for instant sorting",
                            checked = st.reducedAnimation,
                            accent = theme.accent
                        ) { v ->
                            SaveManager.update { it.copy(settings = it.settings.copy(reducedAnimation = v)) }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionLabel("Performance & Privacy", theme.accent)

                GlassCard(theme = theme, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        SettingsToggleItem(
                            icon = Icons.Rounded.BatterySaver,
                            label = "Low-End Battery Saver",
                            subtitle = "Reduce ambient glow and confetti particles",
                            checked = st.lowEndGraphics,
                            accent = theme.accent
                        ) { v ->
                            SaveManager.update { it.copy(settings = it.settings.copy(lowEndGraphics = v)) }
                        }
                        HorizontalDivider(color = AppTokens.BorderSubtle)
                        SettingsToggleItem(
                            icon = Icons.Rounded.PrivacyTip,
                            label = "Personalized Ads Consent",
                            subtitle = "Allow tailored ads via Google AdMob",
                            checked = st.personalizedAdsConsent,
                            accent = theme.accent
                        ) { v ->
                            SaveManager.update { it.copy(settings = it.settings.copy(personalizedAdsConsent = v)) }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppTokens.Danger),
                    shape = RoundedCornerShape(AppTokens.RadiusMD)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Reset All Progress", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (confirmReset) {
        PremiumAlertDialog(
            theme = theme,
            title = "Reset Progress?",
            onDismiss = { confirmReset = false },
            confirmButton = {
                Button(
                    onClick = {
                        SaveManager.resetProgress()
                        confirmReset = false
                        onToast("Progress Reset")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppTokens.Danger),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Reset", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", color = AppTokens.TextSecondary)
                }
            }
        ) {
            Text(
                "This will erase your level progress, coins, and unlocked themes/skins.",
                color = AppTokens.TextSecondary,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun SettingsToggleItem(
    icon: ImageVector,
    label: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, color = AppTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = AppTokens.TextSecondary, fontSize = 11.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF071222),
                checkedTrackColor = accent,
                uncheckedThumbColor = AppTokens.TextSecondary,
                uncheckedTrackColor = Color(0x28FFFFFF),
                uncheckedBorderColor = AppTokens.BorderSubtle
            )
        )
    }
}
