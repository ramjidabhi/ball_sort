package com.colorflow.watersort.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.colorflow.watersort.core.GameTheme

/**
 * Centralized visual tokens for Color Flow: Ball Sort.
 * Adapts to the player's selected [GameTheme] while keeping contrast, spacing,
 * radii, and semantic colors consistent across every screen.
 */
object AppTokens {
    // Spacing scale
    val SpaceXS = 4.dp
    val SpaceSM = 8.dp
    val SpaceMD = 14.dp
    val SpaceLG = 20.dp
    val SpaceXL = 28.dp

    // Corner radii
    val RadiusSM = 12.dp
    val RadiusMD = 16.dp
    val RadiusLG = 22.dp
    val RadiusXL = 28.dp

    // Semantic palette
    val TextPrimary = Color(0xFFF4F7FC)
    val TextSecondary = Color(0xFFA7B4CC)
    val TextMuted = Color(0xFF728099)

    val Gold = Color(0xFFF6C945)
    val Success = Color(0xFF1ED778)
    val Danger = Color(0xFFE84865)
    val Info = Color(0xFF3B82F6)
    val Warning = Color(0xFFF59E0B)

    val BorderSubtle = Color(0x22FFFFFF)
    val BorderStrong = Color(0x3DFFFFFF)
    val GlassFill = Color(0x14FFFFFF)

    fun cardSurface(theme: GameTheme): Color = theme.cardBg.copy(alpha = 0.88f)
    fun elevatedSurface(theme: GameTheme): Color = theme.cardBg.copy(alpha = 0.96f)
}
