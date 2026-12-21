package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.model.AuraPalette
import com.example.model.SpatialMode
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Full-bleed dual-layer spatial radar & aura wave renderer:
 * - Primary body/harmonic aura wave rings + orbiting 8D node
 * - Optional secondary draggable World-Scene flow anchor (diamond node + dashed arc)
 * - Front-calibrated compass ticks and touch-to-place interaction for both layers
 */
@Composable
fun AuraWaveCanvas(
    palette: AuraPalette,
    ringCount: Int,
    intensity: Float,
    spatialMode: SpatialMode,
    isPlaying: Boolean,
    liveAzimuthDeg: Float,
    liveAmplitude: Float,
    distanceMeters: Float,
    modifier: Modifier = Modifier,
    anchorX: Float = 0.5f,
    anchorY: Float = 0.45f,
    interactivePlacement: Boolean = false,
    showCompassGrid: Boolean = true,
    isNearField: Boolean = false,
    showSceneNode: Boolean = false,
    sceneAnchorX: Float = 0.5f,
    sceneAnchorY: Float = 0.28f,
    liveSceneAzimuthDeg: Float = 0f,
    onPlaceAnchor: ((normX: Float, normY: Float, azimuthDeg: Float) -> Unit)? = null,
    onPlaceSceneAnchor: ((normX: Float, normY: Float, azimuthDeg: Float) -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aura_wave_phase")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )

    var rippleProgress by remember { mutableFloatStateOf(0f) }
    var lastTouch by remember { mutableStateOf<Offset?>(null) }
    var draggingScene by remember { mutableStateOf(false) }

    val placementModifier = if (interactivePlacement && (onPlaceAnchor != null || onPlaceSceneAnchor != null)) {
        Modifier
            .pointerInput(showSceneNode, sceneAnchorX, sceneAnchorY, onPlaceAnchor, onPlaceSceneAnchor) {
                detectTapGestures { pos ->
                    lastTouch = pos
                    rippleProgress = 1f
                    val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                    val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0.18f, 0.78f)
                    val az = pointToAzimuth(nx, ny)
                    val distToScene = hypot(nx - sceneAnchorX, ny - sceneAnchorY)
                    if (showSceneNode && onPlaceSceneAnchor != null && distToScene < 0.12f) {
                        onPlaceSceneAnchor(nx, ny, az)
                    } else {
                        onPlaceAnchor?.invoke(nx, ny, az)
                    }
                }
            }
            .pointerInput(showSceneNode, sceneAnchorX, sceneAnchorY, onPlaceAnchor, onPlaceSceneAnchor) {
                detectDragGestures(
                    onDragStart = { start ->
                        val nx = (start.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (start.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val distToScene = hypot(nx - sceneAnchorX, ny - sceneAnchorY)
                        draggingScene = showSceneNode && onPlaceSceneAnchor != null && distToScene < 0.14f
                    },
                    onDragEnd = { draggingScene = false },
                    onDragCancel = { draggingScene = false }
                ) { change, _ ->
                    change.consume()
                    val pos = change.position
                    val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                    val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0.18f, 0.78f)
                    val az = pointToAzimuth(nx, ny)
                    if (draggingScene && onPlaceSceneAnchor != null) {
                        onPlaceSceneAnchor(nx, ny, az)
                    } else {
                        onPlaceAnchor?.invoke(nx, ny, az)
                    }
                }
            }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.fillMaxSize().then(placementModifier)) {
        val center = Offset(size.width * anchorX, size.height * anchorY)
        val stageCenter = Offset(size.width * 0.5f, size.height * 0.45f)
        val minDim = min(size.width, size.height)
        val distanceScale = (1.16f - (distanceMeters - 0.5f) * 0.045f).coerceIn(0.62f, 1.16f)
        val nearBoost = if (isNearField) 1.14f else 1.0f
        val ampBoost = if (isPlaying) 1f + liveAmplitude * 0.24f else 0.88f
        val breath = 1f + 0.045f * sin(pulsePhase)
        val baseRadius = minDim * 0.36f * distanceScale * ampBoost * breath * nearBoost

        if (showCompassGrid) {
            drawSpatialCompassGrid(stageCenter, minDim * 0.37f, palette.primaryColor)
        }

        // Volumetric soft aura glow
        val outerGlowRadius = baseRadius * (if (isNearField) 1.72f else 1.55f)
        val glowAlphaScale = if (isNearField) 1.25f else 1.0f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primaryColor.copy(alpha = (0.26f * intensity * glowAlphaScale).coerceAtMost(0.55f)),
                    palette.secondaryColor.copy(alpha = (0.14f * intensity * glowAlphaScale).coerceAtMost(0.35f)),
                    palette.glowColor.copy(alpha = 0.05f * intensity),
                    Color.Transparent
                ),
                center = center,
                radius = outerGlowRadius
            ),
            radius = outerGlowRadius,
            center = center
        )

        // Concentric undulating organic aura wave rings
        val count = ringCount.coerceIn(3, 10)
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val radius = baseRadius * (0.34f + t * 0.92f)
            val harmonicFreq = 3 + (i % 4)
            val harmonicAmp = radius * (0.042f + 0.025f * intensity) * (if (isPlaying) 1.18f else 0.7f)
            val phaseShift = wavePhase * (if (i % 2 == 0) 1f else -1f) + i * 0.82f

            val ringColor = lerpColor(palette.primaryColor, palette.secondaryColor, t)
            val alpha = ((0.78f - t * 0.50f) * intensity).coerceIn(0.10f, 0.85f)
            val strokeWidth = (3.4f - t * 1.9f).dp.toPx()

            val path = buildOrganicRingPath(
                center = center,
                baseRadius = radius,
                amplitude = harmonicAmp,
                harmonics = harmonicFreq,
                phase = phaseShift,
                secondaryPhase = pulsePhase + i * 0.45f
            )

            drawPath(
                path = path,
                color = ringColor.copy(alpha = alpha * 0.34f),
                style = Stroke(width = strokeWidth * 3.4f, cap = StrokeCap.Round),
                blendMode = BlendMode.Plus
            )
            drawPath(
                path = path,
                color = ringColor.copy(alpha = alpha),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        // Expanding core ambient node
        val coreRadius = (minDim * 0.068f * breath * (if (isPlaying) 1.1f else 0.95f))
            .coerceIn(18.dp.toPx(), 42.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f * intensity),
                    palette.primaryColor.copy(alpha = 0.75f * intensity),
                    palette.secondaryColor.copy(alpha = 0.15f),
                    Color.Transparent
                ),
                center = center,
                radius = coreRadius * 1.9f
            ),
            radius = coreRadius * 1.9f,
            center = center
        )
        drawCircle(
            color = palette.primaryColor.copy(alpha = 0.95f),
            radius = coreRadius * 0.46f,
            center = center
        )

        // Orbiting 8D spatial sound source indicator
        val orbitRadius = baseRadius * 0.96f
        val azAngle = if (isPlaying) {
            Math.toRadians((liveAzimuthDeg - 90f).toDouble())
        } else {
            Math.toRadians((Math.toDegrees(wavePhase.toDouble()) - 90.0))
        }

        val trailSteps = 14
        for (s in trailSteps downTo 1) {
            val trailAngle = azAngle - s * 0.07 * (if (spatialMode == SpatialMode.PENDULUM) 0.5 else 1.0)
            val tx = center.x + (cos(trailAngle) * orbitRadius).toFloat()
            val ty = center.y + (sin(trailAngle) * orbitRadius * 0.88).toFloat()
            val trailAlpha = ((1f - s.toFloat() / trailSteps) * 0.42f * intensity)
            drawCircle(
                color = palette.primaryColor.copy(alpha = trailAlpha),
                radius = (8f - s * 0.35f).dp.toPx(),
                center = Offset(tx, ty),
                blendMode = BlendMode.Plus
            )
        }

        val orbPos = Offset(
            x = center.x + (cos(azAngle) * orbitRadius).toFloat(),
            y = center.y + (sin(azAngle) * orbitRadius * 0.88).toFloat()
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, palette.primaryColor, Color.Transparent),
                center = orbPos,
                radius = 18.dp.toPx()
            ),
            radius = 18.dp.toPx(),
            center = orbPos
        )
        drawCircle(
            color = Color.White,
            radius = 4.5.dp.toPx(),
            center = orbPos
        )

        // Secondary draggable World-Scene spatial node
        if (showSceneNode) {
            val scenePos = if (isPlaying && !interactivePlacement) {
                val scRad = Math.toRadians((liveSceneAzimuthDeg - 90f).toDouble())
                Offset(
                    x = stageCenter.x + (cos(scRad) * minDim * 0.31f).toFloat(),
                    y = stageCenter.y + (sin(scRad) * minDim * 0.25f).toFloat()
                )
            } else {
                Offset(size.width * sceneAnchorX, size.height * sceneAnchorY)
            }

            // Dashed flow tether connecting listener center to world-scene anchor
            drawLine(
                color = palette.secondaryColor.copy(alpha = 0.55f),
                start = stageCenter,
                end = scenePos,
                strokeWidth = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phase = -pulsePhase * 6f)
            )

            // Outer pulsing halo around scene anchor
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondaryColor.copy(alpha = 0.52f),
                        palette.secondaryColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = scenePos,
                    radius = (26f + 4f * sin(pulsePhase)).dp.toPx()
                ),
                radius = (26f + 4f * sin(pulsePhase)).dp.toPx(),
                center = scenePos
            )

            // Crisp diamond marker distinguishing the world-scene flow node from the body orb
            val dSize = 9.dp.toPx()
            val diamond = Path().apply {
                moveTo(scenePos.x, scenePos.y - dSize)
                lineTo(scenePos.x + dSize, scenePos.y)
                lineTo(scenePos.x, scenePos.y + dSize)
                lineTo(scenePos.x - dSize, scenePos.y)
                close()
            }
            drawPath(path = diamond, color = palette.secondaryColor)
            drawPath(path = diamond, color = Color.White, style = Stroke(width = 1.8.dp.toPx()))
        }

        // Subtle tap-placement ripple hint
        lastTouch?.let { touchPos ->
            if (rippleProgress > 0.01f) {
                drawCircle(
                    color = palette.primaryColor.copy(alpha = 0.25f * rippleProgress),
                    radius = (42.dp.toPx()) * (1.2f - rippleProgress * 0.4f),
                    center = touchPos,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    }
}

private fun pointToAzimuth(nx: Float, ny: Float): Float {
    val dx = nx - 0.5f
    val dy = 0.45f - ny
    return ((Math.toDegrees(atan2(dx.toDouble(), dy.toDouble())) + 360.0) % 360.0).toFloat()
}

/**
 * Compact static/animated aura wave badge used inside community and profile cards.
 */
@Composable
fun AuraWaveThumbnailBadge(
    palette: AuraPalette,
    ringCount: Int,
    modifier: Modifier = Modifier,
    animate: Boolean = false
) {
    val phase = if (animate) {
        val t = rememberInfiniteTransition(label = "mini_aura")
        t.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
            label = "mini_phase"
        ).value
    } else 0.7f

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = min(size.width, size.height) * 0.46f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primaryColor.copy(alpha = 0.30f),
                    palette.secondaryColor.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = center,
                radius = maxR * 1.1f
            ),
            radius = maxR * 1.1f,
            center = center
        )

        val rings = ringCount.coerceIn(3, 6)
        for (i in 0 until rings) {
            val frac = i.toFloat() / (rings - 1).coerceAtLeast(1)
            val r = maxR * (0.35f + frac * 0.62f)
            val path = buildOrganicRingPath(
                center = center,
                baseRadius = r,
                amplitude = r * 0.08f,
                harmonics = 3 + (i % 2),
                phase = phase + i * 0.9f,
                secondaryPhase = phase * 0.5f,
                steps = 48
            )
            drawPath(
                path = path,
                color = lerpColor(palette.primaryColor, palette.secondaryColor, frac)
                    .copy(alpha = 0.90f - frac * 0.40f),
                style = Stroke(width = (2.0f - frac * 0.7f).dp.toPx(), cap = StrokeCap.Round)
            )
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = maxR * 0.13f,
            center = center
        )
    }
}

private fun DrawScope.drawSpatialCompassGrid(
    center: Offset,
    radius: Float,
    accent: Color
) {
    val gridColor = accent.copy(alpha = 0.12f)
    drawCircle(
        color = gridColor,
        radius = radius,
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
    drawCircle(
        color = gridColor.copy(alpha = 0.07f),
        radius = radius * 0.62f,
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
    // Cardinal tick marks with highlighted Front (0°) chevron
    for (i in 0 until 12) {
        val deg = i * 30.0 - 90.0
        val rad = Math.toRadians(deg)
        val inner = if (i % 3 == 0) radius * 0.90f else radius * 0.96f
        val start = Offset(
            center.x + (cos(rad) * inner).toFloat(),
            center.y + (sin(rad) * inner).toFloat()
        )
        val end = Offset(
            center.x + (cos(rad) * (radius * 1.03f)).toFloat(),
            center.y + (sin(rad) * (radius * 1.03f)).toFloat()
        )
        drawLine(
            color = accent.copy(alpha = when {
                i == 0 -> 0.72f
                i % 3 == 0 -> 0.30f
                else -> 0.12f
            }),
            start = start,
            end = end,
            strokeWidth = if (i == 0) 2.5.dp.toPx() else if (i % 3 == 0) 1.5.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    // Small front (0°) indicator dot at top of compass ring
    drawCircle(
        color = accent.copy(alpha = 0.85f),
        radius = 3.dp.toPx(),
        center = Offset(center.x, center.y - radius * 1.08f)
    )
}

private fun buildOrganicRingPath(
    center: Offset,
    baseRadius: Float,
    amplitude: Float,
    harmonics: Int,
    phase: Float,
    secondaryPhase: Float,
    steps: Int = 84
): Path {
    val path = Path()
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps) * (2f * PI).toFloat()
        val wave = sin(theta * harmonics + phase) * 0.68f +
            cos(theta * (harmonics - 1).coerceAtLeast(2) - secondaryPhase) * 0.32f
        val r = baseRadius + wave * amplitude
        val x = center.x + cos(theta) * r
        val y = center.y + sin(theta) * r * 0.88f
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * t,
        green = start.green + (end.green - start.green) * t,
        blue = start.blue + (end.blue - start.blue) * t,
        alpha = start.alpha + (end.alpha - start.alpha) * t
    )
}
