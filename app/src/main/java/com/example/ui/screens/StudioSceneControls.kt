package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AuraDraft
import com.example.model.WorldScene
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid
import kotlin.math.roundToInt

@Composable
internal fun StudioSceneControls(
    draft: AuraDraft,
    ambientLightLux: Float,
    hasLightSensor: Boolean,
    onSelectScene: (WorldScene) -> Unit,
    onExploreRandom: () -> Unit,
    onCalibrateFront: () -> Unit,
    onUpdateDraft: ((AuraDraft) -> AuraDraft) -> Unit
) {
    val accent = draft.palette.primaryColor
    val secondary = draft.palette.secondaryColor

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Partir de un lugar",
            style = MaterialTheme.typography.titleSmall,
            color = LuminousWhite
        )
        Surface(
            onClick = onExploreRandom,
            shape = RoundedCornerShape(50),
            color = secondary.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, secondary.copy(alpha = 0.55f)),
            modifier = Modifier
                .height(48.dp)
                .testTag("studio_explore_random_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.studio_explore_random),
                    style = MaterialTheme.typography.labelLarge,
                    color = secondary
                )
            }
        }
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(WorldScene.entries, key = { it.name }) { scene ->
            val selected = draft.scene == scene
            val coverRes = scene.coverArtRes
            Surface(
                modifier = Modifier
                    .width(134.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectScene(scene) }
                    .testTag("studio_scene_${scene.name.lowercase()}"),
                shape = RoundedCornerShape(18.dp),
                color = if (selected) scene.defaultPalette.primaryColor.copy(alpha = 0.20f) else GlassCardElevated,
                border = BorderStroke(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) scene.defaultPalette.primaryColor else GlassBorderSubtle
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (coverRes != null) {
                        Image(
                            painter = painterResource(id = coverRes),
                            contentDescription = scene.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianVoid.copy(alpha = 0.16f),
                                            ObsidianVoid.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            tint = MistSecondary.copy(alpha = 0.45f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = scene.shortLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) scene.defaultPalette.primaryColor else LuminousWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = scene.cityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (draft.scene != WorldScene.NONE) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassCardElevated,
            border = BorderStroke(1.dp, secondary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = draft.scene.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = secondary
                )
                Text(
                    text = draft.scene.flowSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSecondary
                )
            }
        }

        StudioLabeledSlider(
            label = "Presencia del lugar",
            valueText = "${(draft.sceneLevel * 100).roundToInt()}%",
            value = draft.sceneLevel,
            valueRange = 0f..1f,
            accent = secondary,
            onValueChange = { v -> onUpdateDraft { it.copy(sceneLevel = v) } }
        )

        StudioLabeledSlider(
            label = "Apertura del espacio (cerrado ↔ abierto)",
            valueText = "${(draft.sceneOpenness * 100).roundToInt()}%",
            value = draft.sceneOpenness,
            valueRange = 0f..1f,
            accent = accent,
            onValueChange = { v -> onUpdateDraft { it.copy(sceneOpenness = v) } }
        )

        StudioLabeledSlider(
            label = "Densidad y flujos (calma ↔ intenso)",
            valueText = "${(draft.sceneDensity * 100).roundToInt()}%",
            value = draft.sceneDensity,
            valueRange = 0f..1f,
            accent = accent,
            onValueChange = { v -> onUpdateDraft { it.copy(sceneDensity = v) } }
        )

        StudioLabeledSlider(
            label = "Dirección de la capa del lugar",
            valueText = "${draft.sceneAzimuthDeg.roundToInt()}°",
            value = draft.sceneAzimuthDeg,
            valueRange = 0f..359f,
            accent = secondary,
            onValueChange = { az ->
                val rad = Math.toRadians(az.toDouble())
                val sx = (0.5f + kotlin.math.sin(rad).toFloat() * 0.28f).coerceIn(0.18f, 0.82f)
                val sy = (0.45f - kotlin.math.cos(rad).toFloat() * 0.22f).coerceIn(0.20f, 0.72f)
                onUpdateDraft {
                    it.copy(sceneAzimuthDeg = az, sceneAnchorX = sx, sceneAnchorY = sy)
                }
            }
        )
    }

    // Physical–digital calibration action
    Surface(
        onClick = onCalibrateFront,
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_calibrate_front_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.MyLocation,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.studio_calibrate_front),
                    style = MaterialTheme.typography.titleSmall,
                    color = LuminousWhite
                )
                Text(
                    text = "Alinea el frente (0°) del radar hacia el muro, calle o horizonte que miras ahora.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSecondary
                )
            }
        }
    }

    // Optional ambient light sensor adaptation
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCardElevated,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.LightMode,
                    contentDescription = null,
                    tint = if (draft.adaptToAmbientLight) accent else MistSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.studio_ambient_light_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = LuminousWhite
                    )
                    Text(
                        text = if (hasLightSensor) {
                            "${stringResource(R.string.studio_ambient_light_body)} · ${ambientLightLux.roundToInt()} lx"
                        } else {
                            "Tu dispositivo no reporta sensor de luz ambiental."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSecondary
                    )
                }
            }
            Switch(
                checked = draft.adaptToAmbientLight,
                enabled = hasLightSensor,
                onCheckedChange = { enabled -> onUpdateDraft { it.copy(adaptToAmbientLight = enabled) } },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianVoid,
                    checkedTrackColor = accent
                ),
                modifier = Modifier.testTag("studio_ambient_light_switch")
            )
        }
    }
}

@Composable
internal fun StudioLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MistSecondary)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = GlassBorderSubtle
            )
        )
    }
}
