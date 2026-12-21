package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BodyZone
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid
import kotlin.math.PI
import kotlin.math.sin

/**
 * Interactive body-scale spatial selector showing a serene stylized human figure
 * with pulsing energy rings on Crown (head), Hands (palms), Feet (base), or Body Sweep.
 */
@Composable
fun BodyZoneSelector(
    selectedZone: BodyZone,
    accent: Color,
    secondaryAccent: Color,
    onSelectZone: (BodyZone) -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "body_zone_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Stylized body energy diagram
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ObsidianVoid.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier
                .width(106.dp)
                .height(176.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val cx = size.width / 2f
                val h = size.height
                val silColor = Color.White.copy(alpha = 0.24f)

                val headY = h * 0.17f
                val shouldersY = h * 0.30f
                val torsoBottomY = h * 0.56f
                val handsY = h * 0.52f
                val feetY = h * 0.90f

                // Head
                drawCircle(
                    color = silColor,
                    radius = size.width * 0.13f,
                    center = Offset(cx, headY),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Spine & shoulders
                drawLine(silColor, Offset(cx, headY + size.width * 0.13f), Offset(cx, torsoBottomY), 2.dp.toPx(), StrokeCap.Round)
                drawLine(silColor, Offset(cx - size.width * 0.28f, shouldersY), Offset(cx + size.width * 0.28f, shouldersY), 2.dp.toPx(), StrokeCap.Round)
                // Arms out to palms
                drawLine(silColor, Offset(cx - size.width * 0.28f, shouldersY), Offset(cx - size.width * 0.34f, handsY), 2.dp.toPx(), StrokeCap.Round)
                drawLine(silColor, Offset(cx + size.width * 0.28f, shouldersY), Offset(cx + size.width * 0.34f, handsY), 2.dp.toPx(), StrokeCap.Round)
                // Legs to feet
                drawLine(silColor, Offset(cx, torsoBottomY), Offset(cx - size.width * 0.16f, feetY), 2.dp.toPx(), StrokeCap.Round)
                drawLine(silColor, Offset(cx, torsoBottomY), Offset(cx + size.width * 0.16f, feetY), 2.dp.toPx(), StrokeCap.Round)

                val breath = 1f + 0.18f * sin(pulse)

                fun drawEnergyNode(center: Offset, baseR: Float, color: Color) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = 0.7f), color.copy(alpha = 0.08f), Color.Transparent),
                            center = center,
                            radius = baseR * 1.9f * breath
                        ),
                        radius = baseR * 1.9f * breath,
                        center = center
                    )
                    drawCircle(
                        color = color,
                        radius = baseR * 0.95f * breath,
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = center)
                }

                when (selectedZone) {
                    BodyZone.CROWN -> drawEnergyNode(Offset(cx, headY), 16.dp.toPx(), accent)
                    BodyZone.HANDS -> {
                        drawEnergyNode(Offset(cx - size.width * 0.34f, handsY), 11.dp.toPx(), accent)
                        drawEnergyNode(Offset(cx + size.width * 0.34f, handsY), 11.dp.toPx(), secondaryAccent)
                    }
                    BodyZone.FEET -> drawEnergyNode(Offset(cx, feetY - 2.dp.toPx()), 15.dp.toPx(), accent)
                    BodyZone.BODY_SWEEP -> {
                        val sweepY = headY + (feetY - headY) * (sin(pulse) * 0.5f + 0.5f)
                        drawEnergyNode(Offset(cx, sweepY), 18.dp.toPx(), accent)
                    }
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        // Selectable zone chips
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BodyZone.entries.forEach { zone ->
                val isSelected = selectedZone == zone
                Surface(
                    onClick = { onSelectZone(zone) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) accent.copy(alpha = 0.18f) else GlassCardElevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else GlassBorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("body_zone_${zone.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = zone.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) LuminousWhite else MistSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
