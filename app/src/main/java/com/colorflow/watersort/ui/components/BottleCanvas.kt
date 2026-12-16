package com.colorflow.watersort.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.puzzle.BottleData
import kotlin.math.min
import kotlin.math.sin

@Composable
fun BottleCanvas(
    bottle: BottleData,
    bottleIndex: Int,
    skinShape: String,
    isSelected: Boolean,
    isHintSource: Boolean,
    isHintTarget: Boolean,
    isValidTarget: Boolean = false,
    tiltAngle: Float = 0f,
    receiveSplashTick: Int = 0,
    animatedTopCount: Int = 0,
    animatedTopRatio: Float = 1f,
    hiddenLayersCount: Int,
    colorblindMode: Boolean,
    lowEndGraphics: Boolean,
    width: Dp = 66.dp,
    height: Dp = 176.dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // In Ball Sort, selecting a tube pops the top ball above the tube rim
    val topLiftProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
        label = "ballLift"
    )

    val pulsePhase = if (!lowEndGraphics && (isHintSource || isHintTarget)) {
        val transition = rememberInfiniteTransition(label = "hintPulse")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1300, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulsePhase"
        )
        phase
    } else 0f

    val interactionSource = remember { MutableInteractionSource() }
    val isHintHighlighted = isHintSource || isHintTarget
    val a11yDescription = remember(bottle.layers.toList(), isSelected, hiddenLayersCount) {
        buildString {
            append("Tube ${bottleIndex + 1}, ")
            when {
                bottle.isEmpty() -> append("empty")
                bottle.isCompleted() -> append("completed ${GameConfig.getLiquidColorInfo(bottle.topColor()).name}")
                else -> {
                    val topName = if (hiddenLayersCount >= bottle.layers.size) "mystery" else GameConfig.getLiquidColorInfo(bottle.topColor()).name
                    append("${bottle.layers.size} of ${bottle.capacity} balls, top is $topName")
                }
            }
            if (isSelected) append(", selected")
        }
    }

    Box(
        modifier = modifier
            .size(width, height)
            .semantics { contentDescription = a11yDescription }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val padX = w * 0.16f
            val topPad = h * 0.22f
            val botPad = h * 0.05f
            val tubeW = w - padX * 2f
            val tubeH = h - topPad - botPad
            val slotH = (tubeH - 6f) / bottle.capacity.coerceAtLeast(1)
            val ballR = min(tubeW * 0.43f, slotH * 0.46f)
            val uRadius = tubeW * 0.5f

            // Subtle hint halo behind tube
            if (isHintHighlighted) {
                val alpha = 0.22f + 0.16f * (0.5f + 0.5f * sin(pulsePhase))
                val auraCol = if (isHintSource) Color(0xFF2D7BE8) else Color(0xFF14B866)
                drawRoundRect(
                    color = auraCol.copy(alpha = alpha),
                    topLeft = Offset(padX - 6f, topPad - 6f),
                    size = Size(tubeW + 12f, tubeH + 12f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(uRadius, uRadius)
                )
            }

            // Glass tube interior tint
            val tubePath = Path().apply {
                moveTo(padX, topPad)
                lineTo(padX, h - botPad - uRadius)
                arcTo(
                    Rect(padX, h - botPad - uRadius * 2f, padX + tubeW, h - botPad),
                    180f, -180f, false
                )
                lineTo(padX + tubeW, topPad)
            }
            drawPath(tubePath, Color(0x0EFFFFFF))

            // Draw glossy 3D balls (bottom to top)
            val topRun = if (isSelected) 1 else 0
            val liftStartIdx = (bottle.layers.size - topRun).coerceAtLeast(0)

            for (i in bottle.layers.indices) {
                // Hide incoming ball(s) inside destination tube while flying ball is in mid-air
                if (animatedTopCount > 0 && i >= bottle.layers.size - animatedTopCount && animatedTopRatio < 0.85f) {
                    continue
                }
                val cid = bottle.layers[i]
                val isHidden = i < hiddenLayersCount
                val isPopped = isSelected && i >= liftStartIdx
                val baseCy = h - botPad - 4f - ballR - i * slotH

                val poppedCy = topPad - ballR * 0.72f
                val cy = if (isPopped) {
                    baseCy + (poppedCy - baseCy) * topLiftProgress
                } else {
                    baseCy
                }
                val cx = w * 0.5f

                // Glowing motion trail behind lifted ball (never overflows above tube)
                if (isPopped && topLiftProgress > 0.1f && !isHidden) {
                    val info = GameConfig.getLiquidColorInfo(cid)
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(info.color.copy(alpha = 0.0f), info.color.copy(alpha = 0.42f * topLiftProgress))
                        ),
                        topLeft = Offset(cx - ballR * 0.7f, cy),
                        size = Size(ballR * 1.4f, (baseCy - cy).coerceAtLeast(0f))
                    )
                }

                drawGlossyBall(
                    cx = cx,
                    cy = cy,
                    radius = ballR,
                    colorId = cid,
                    isHidden = isHidden,
                    colorblindMode = colorblindMode,
                    skinShape = skinShape
                )
            }

            // Tube glass outline (U-bottom + subtle flared top lip)
            val showCompleted = bottle.isCompleted() && (animatedTopCount == 0 || animatedTopRatio >= 0.85f)
            val outlineColor = when {
                isSelected -> Color(0xFFF5CC1B)
                isHintSource -> Color(0xFF4CA3FF)
                isHintTarget -> Color(0xFF14B866)
                isValidTarget -> Color(0x9938BDF8)
                showCompleted -> Color(0xFF7CF5D0)
                else -> Color(0xB8CED8E8)
            }
            val strokeW = if (isSelected || isHintHighlighted || isValidTarget) 3.6f else 2.6f
            drawPath(
                path = tubePath,
                color = outlineColor,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            // Subtle top rim flare ticks (matching screenshots)
            drawLine(
                color = outlineColor,
                start = Offset(padX - 5f, topPad),
                end = Offset(padX + 2f, topPad),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = outlineColor,
                start = Offset(padX + tubeW - 2f, topPad),
                end = Offset(padX + tubeW + 5f, topPad),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )

            // Hint tag ("PICK" / "DROP") or Completed Tube checkmark
            if (isHintHighlighted) {
                val badgeTxt = if (isHintSource) "PICK" else "DROP"
                val badgePaint = android.graphics.Paint().apply {
                    color = if (isHintSource) android.graphics.Color.rgb(76, 163, 255) else android.graphics.Color.rgb(20, 184, 102)
                    textSize = 20f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                drawContext.canvas.nativeCanvas.drawText(badgeTxt, w * 0.5f, topPad - 12f, badgePaint)
            } else if (showCompleted) {
                val donePaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.rgb(124, 245, 208)
                    textSize = 22f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                drawContext.canvas.nativeCanvas.drawText("✓", w * 0.5f, topPad - 10f, donePaint)
            } else if (isSelected && bottle.topRunLength() > 1 && topLiftProgress > 0.4f) {
                val runPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb((255 * topLiftProgress).toInt().coerceIn(0, 255), 255, 255, 255)
                    textSize = (ballR * 0.88f).coerceIn(16f, 24f)
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                    setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(190, 0, 0, 0))
                }
                drawContext.canvas.nativeCanvas.drawText(
                    "×${bottle.topRunLength()}",
                    w * 0.5f + ballR * 0.95f,
                    topPad - ballR * 0.95f,
                    runPaint
                )
            }
        }
    }
}

private fun DrawScope.drawGlossyBall(
    cx: Float,
    cy: Float,
    radius: Float,
    colorId: Int,
    isHidden: Boolean,
    colorblindMode: Boolean,
    skinShape: String
) {
    val info = GameConfig.getLiquidColorInfo(colorId)
    val base = if (isHidden) Color(0xFF7D8592) else info.color
    val hi = if (isHidden) Color(0xFFD5DCE6) else info.highlight
    val deep = Color(base.red * 0.42f, base.green * 0.42f, base.blue * 0.42f, 1f)

    val center = Offset(cx, cy)
    val hiCenter = Offset(cx - radius * 0.34f, cy - radius * 0.34f)

    // Soft drop shadow beneath ball
    drawCircle(
        color = Color(0x45000000),
        radius = radius * 0.98f,
        center = Offset(cx, cy + radius * 0.14f)
    )

    // 3D Sphere / Skin Rendering
    val sphereBrush = Brush.radialGradient(
        0.0f to Color.White.copy(alpha = 0.85f),
        0.22f to hi,
        0.65f to base,
        1.0f to deep,
        center = hiCenter,
        radius = radius * 1.45f
    )
    when (skinShape) {
        "prism" -> {
            drawRoundRect(
                brush = sphereBrush,
                topLeft = Offset(cx - radius * 0.88f, cy - radius * 0.88f),
                size = Size(radius * 1.76f, radius * 1.76f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * 0.42f, radius * 0.42f)
            )
        }
        "flask" -> {
            drawCircle(brush = sphereBrush, radius = radius, center = center)
            drawCircle(color = hi.copy(alpha = 0.9f), radius = radius * 0.92f, center = center, style = Stroke(width = 2.6f))
        }
        "amphora" -> {
            val diamond = Path().apply {
                moveTo(cx, cy - radius)
                lineTo(cx + radius, cy)
                lineTo(cx, cy + radius)
                lineTo(cx - radius, cy)
                close()
            }
            drawPath(path = diamond, brush = sphereBrush)
        }
        else -> {
            drawCircle(brush = sphereBrush, radius = radius, center = center)
        }
    }

    // Crisp top-left glossy specular dot
    drawCircle(
        color = Color(0xBBFFFFFF),
        radius = radius * 0.22f,
        center = Offset(cx - radius * 0.34f, cy - radius * 0.34f)
    )

    // Mystery '?' or Colorblind symbol
    if (isHidden || colorblindMode) {
        val label = if (isHidden) "?" else info.symbol
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = radius * 1.15f
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            isAntiAlias = true
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(180, 0, 0, 0))
        }
        drawContext.canvas.nativeCanvas.drawText(label, cx, cy + radius * 0.40f, paint)
    }
}
