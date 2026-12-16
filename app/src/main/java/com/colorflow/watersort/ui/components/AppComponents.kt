package com.colorflow.watersort.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.core.GameTheme
import com.colorflow.watersort.ui.theme.AppTokens

@Composable
fun ThemedAmbientBackground(
    theme: GameTheme,
    lowEndGraphics: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(theme.topColor, theme.bottomColor)))
    ) {
        if (!lowEndGraphics) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(theme.accent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.22f),
                        radius = size.width * 0.72f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = size.width * 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1A3B82F6), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.85f),
                        radius = size.width * 0.55f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.85f),
                    radius = size.width * 0.55f
                )
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    theme: GameTheme,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppTokens.RadiusMD,
    borderColor: Color = AppTokens.BorderSubtle,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        color = AppTokens.cardSurface(theme),
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
        Column(content = content)
    }
}

@Composable
fun AppTopBar(
    title: String,
    theme: GameTheme,
    onBack: () -> Unit,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = AppTokens.cardSurface(theme),
            shape = CircleShape,
            border = BorderStroke(1.dp, AppTokens.BorderSubtle),
            modifier = Modifier.size(44.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = AppTokens.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Text(
            text = title,
            color = AppTokens.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        } else {
            Spacer(Modifier.size(44.dp))
        }
    }
}

@Composable
fun StatusPillBadge(
    icon: ImageVector,
    text: String,
    theme: GameTheme,
    accent: Color,
    onClick: (() -> Unit)? = null
) {
    Surface(
        color = AppTokens.cardSurface(theme),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, AppTokens.BorderSubtle),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            Text(
                text = text,
                color = AppTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PrimaryPillButton(
    text: String,
    containerColor: Color,
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.35f),
            disabledContentColor = contentColor.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(28.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
        modifier = modifier.defaultMinSize(minHeight = 54.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionLabel(title: String, accent: Color) {
    Text(
        text = title.uppercase(),
        color = accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp
    )
}

@Composable
fun BrandLogoEmblem(
    size: Dp = 76.dp,
    accent: Color = AppTokens.Success
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Left glass tube (Emerald)
        val lLeft = w * 0.20f
        val lRight = w * 0.44f
        val topY = h * 0.30f
        val botY = h * 0.86f
        val rad = (lRight - lLeft) * 0.5f

        val leftTube = Path().apply {
            moveTo(lLeft, topY)
            lineTo(lLeft, botY - rad)
            arcTo(Rect(lLeft, botY - rad * 2f, lRight, botY), 180f, -180f, false)
            lineTo(lRight, topY)
        }
        drawPath(leftTube, Color(0x18FFFFFF))
        drawPath(leftTube, Color(0xFFD6E6FF), style = Stroke(width = w * 0.032f, cap = StrokeCap.Round))

        // Right glass tube (Coral)
        val rLeft = w * 0.56f
        val rRight = w * 0.80f
        val rightTube = Path().apply {
            moveTo(rLeft, topY)
            lineTo(rLeft, botY - rad)
            arcTo(Rect(rLeft, botY - rad * 2f, rRight, botY), 180f, -180f, false)
            lineTo(rRight, topY)
        }
        drawPath(rightTube, Color(0x18FFFFFF))
        drawPath(rightTube, AppTokens.Gold, style = Stroke(width = w * 0.034f, cap = StrokeCap.Round))

        val ballR = (lRight - lLeft) * 0.36f
        val lCx = (lLeft + lRight) * 0.5f
        val rCx = (rLeft + rRight) * 0.5f
        for (i in 0..2) {
            val cy = botY - rad * 0.55f - ballR - i * (ballR * 2.15f)
            drawCircle(accent, radius = ballR, center = Offset(lCx, cy))
            drawCircle(Color(0x99FFFFFF), radius = ballR * 0.24f, center = Offset(lCx - ballR * 0.3f, cy - ballR * 0.3f))
            drawCircle(Color(0xFFFF3D5A), radius = ballR, center = Offset(rCx, cy))
            drawCircle(Color(0x99FFFFFF), radius = ballR * 0.24f, center = Offset(rCx - ballR * 0.3f, cy - ballR * 0.3f))
        }

        // Mid-drop coral ball above right tube
        val flyCy = h * 0.17f
        drawCircle(Color(0xFFFF3D5A), radius = ballR * 1.04f, center = Offset(rCx, flyCy))
        drawCircle(Color(0xCCFFFFFF), radius = ballR * 0.26f, center = Offset(rCx - ballR * 0.3f, flyCy - ballR * 0.3f))
    }
}

@Composable
fun PremiumAlertDialog(
    theme: GameTheme,
    title: String,
    onDismiss: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTokens.elevatedSurface(theme),
        shape = RoundedCornerShape(AppTokens.RadiusLG),
        title = {
            Text(
                text = title,
                color = AppTokens.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = content,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}
