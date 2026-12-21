package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AsmrTexture
import com.example.model.AuraDraft
import com.example.model.AuraPalette
import com.example.model.AuraVisibility
import com.example.model.BodyPosture
import com.example.model.SpatialMode
import com.example.model.WorldScene
import com.example.ui.components.AuraWaveCanvas
import com.example.ui.components.BodyZoneSelector
import com.example.ui.components.SpatialBackdrop
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid
import kotlin.math.roundToInt

private val SOLFEGGIO_FREQS = listOf(174, 396, 432, 528, 639)

@Composable
fun StudioScreen(
    draft: AuraDraft,
    isPlaying: Boolean,
    isSensorEnabled: Boolean,
    isSensorAvailable: Boolean,
    hasLightSensor: Boolean,
    liveAzimuthDeg: Float,
    liveSceneAzimuthDeg: Float,
    liveElevation: Float,
    liveAmplitude: Float,
    suggestedPosture: BodyPosture,
    motionEnergy: Float,
    ambientLightLux: Float,
    isNearField: Boolean,
    isPublishing: Boolean,
    onUpdateDraft: ((AuraDraft) -> AuraDraft) -> Unit,
    onSelectScene: (WorldScene) -> Unit,
    onExploreRandomFlow: () -> Unit,
    onCalibrateFront: () -> Unit,
    onTogglePreview: () -> Unit,
    onToggleSensor: () -> Unit,
    onPublish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var useCamera by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraNotice by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Lugar, 1 = Cuerpo, 2 = Capas, 3 = Portal

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            useCamera = true
            cameraNotice = null
        } else {
            useCamera = false
            cameraNotice = context.getString(R.string.camera_permission_denied)
        }
    }

    val palette = draft.palette
    val displayAnchorY = if (isPlaying) {
        (0.46f - liveElevation * 0.20f).coerceIn(0.24f, 0.70f)
    } else {
        draft.anchorY
    }

    Column(modifier = modifier.fillMaxSize().background(ObsidianVoid)) {
        // Upper dual-layer spatial radar viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.88f)
        ) {
            SpatialBackdrop(
                useCamera = useCamera,
                hasCameraPermission = hasCameraPermission,
                palette = palette,
                modifier = Modifier.fillMaxSize()
            )

            AuraWaveCanvas(
                palette = palette,
                ringCount = draft.ringCount,
                intensity = draft.intensity,
                spatialMode = draft.spatialMode,
                isPlaying = isPlaying,
                liveAzimuthDeg = if (isPlaying) liveAzimuthDeg else draft.azimuthDeg,
                liveAmplitude = liveAmplitude,
                distanceMeters = draft.distanceMeters,
                anchorX = draft.anchorX,
                anchorY = displayAnchorY,
                interactivePlacement = true,
                showCompassGrid = true,
                isNearField = isNearField,
                showSceneNode = draft.scene != WorldScene.NONE,
                sceneAnchorX = draft.sceneAnchorX,
                sceneAnchorY = draft.sceneAnchorY,
                liveSceneAzimuthDeg = liveSceneAzimuthDeg,
                onPlaceAnchor = { nx, ny, az ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdateDraft {
                        it.copy(anchorX = nx, anchorY = ny, azimuthDeg = az)
                    }
                },
                onPlaceSceneAnchor = { nx, ny, az ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdateDraft {
                        it.copy(sceneAnchorX = nx, sceneAnchorY = ny, sceneAzimuthDeg = az)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Top floating telemetry & hardware controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianVoid.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.45f))
                    ) {
                        val scenePart = if (draft.scene != WorldScene.NONE) "${draft.scene.shortLabel} · " else ""
                        val asmrPart = if (draft.asmrTexture != AsmrTexture.NONE) " · ${draft.asmrTexture.shortLabel}" else ""
                        Text(
                            text = "$scenePart${draft.bodyZone.shortLabel}$asmrPart",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primaryColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    if (isNearField) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.secondaryColor.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, palette.secondaryColor)
                        ) {
                            Text(
                                text = stringResource(R.string.player_near_field_whisper),
                                style = MaterialTheme.typography.labelSmall,
                                color = LuminousWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isSensorAvailable) {
                        Surface(
                            onClick = onCalibrateFront,
                            shape = CircleShape,
                            color = ObsidianVoid.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, palette.secondaryColor.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("studio_calibrate_front_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = stringResource(R.string.studio_calibrate_front),
                                    tint = palette.secondaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onToggleSensor,
                            shape = CircleShape,
                            color = if (isSensorEnabled) palette.primaryColor.copy(alpha = 0.25f) else ObsidianVoid.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (isSensorEnabled) palette.primaryColor else GlassBorderSubtle),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("studio_sensor_toggle")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Explore,
                                    contentDescription = if (isSensorEnabled) "Desactivar sensores" else "Activar sensores",
                                    tint = if (isSensorEnabled) palette.primaryColor else MistSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (useCamera) {
                                useCamera = false
                            } else if (hasCameraPermission) {
                                useCamera = true
                                cameraNotice = null
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        shape = CircleShape,
                        color = if (useCamera) palette.primaryColor.copy(alpha = 0.25f) else ObsidianVoid.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (useCamera) palette.primaryColor else GlassBorderSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("studio_camera_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (useCamera) Icons.Filled.CameraAlt else Icons.Filled.VideocamOff,
                                contentDescription = if (useCamera) "Desactivar cámara AR" else "Activar cámara AR",
                                tint = if (useCamera) palette.primaryColor else MistSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Bottom row inside viewport: legend/hint + motion meter + play orb
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.88f))
                        )
                    )
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = cameraNotice ?: if (draft.scene != WorldScene.NONE) {
                            "◇ Lugar (${draft.sceneAzimuthDeg.roundToInt()}°) · ● Cuerpo (${draft.azimuthDeg.roundToInt()}°)"
                        } else {
                            stringResource(R.string.studio_touch_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSecondary
                    )
                    if (isSensorEnabled && motionEnergy > 0.04f) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pulso", style = MaterialTheme.typography.labelSmall, color = palette.primaryColor)
                            LinearProgressIndicator(
                                progress = { motionEnergy.coerceIn(0f, 1f) },
                                color = palette.primaryColor,
                                trackColor = GlassBorderSubtle,
                                modifier = Modifier
                                    .width(84.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    onClick = onTogglePreview,
                    shape = CircleShape,
                    color = palette.primaryColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("studio_play_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar vista previa" else "Escuchar mezcla",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Lower sleek control panel
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.12f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = GlassCardSurface,
            border = BorderStroke(1.dp, GlassBorderSubtle.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianVoid.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StudioTabPill(
                        label = "Lugar",
                        icon = Icons.Filled.Terrain,
                        selected = selectedTab == 0,
                        accent = palette.primaryColor,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f).testTag("studio_tab_scene")
                    )
                    StudioTabPill(
                        label = "Cuerpo",
                        icon = Icons.Filled.AccessibilityNew,
                        selected = selectedTab == 1,
                        accent = palette.primaryColor,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f).testTag("studio_tab_body")
                    )
                    StudioTabPill(
                        label = "Capas",
                        icon = Icons.Filled.GraphicEq,
                        selected = selectedTab == 2,
                        accent = palette.primaryColor,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.weight(1f).testTag("studio_tab_asmr")
                    )
                    StudioTabPill(
                        label = "Portal",
                        icon = Icons.Filled.Send,
                        selected = selectedTab == 3,
                        accent = palette.primaryColor,
                        onClick = { selectedTab = 3 },
                        modifier = Modifier.weight(1f).testTag("studio_tab_publish")
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> StudioSceneControls(
                            draft = draft,
                            ambientLightLux = ambientLightLux,
                            hasLightSensor = hasLightSensor,
                            onSelectScene = onSelectScene,
                            onExploreRandom = onExploreRandomFlow,
                            onCalibrateFront = onCalibrateFront,
                            onUpdateDraft = onUpdateDraft
                        )
                        1 -> StudioBodyControls(
                            draft = draft,
                            suggestedPosture = suggestedPosture,
                            isSensorEnabled = isSensorEnabled,
                            onUpdateDraft = onUpdateDraft
                        )
                        2 -> StudioLayersAndVisualControls(
                            draft = draft,
                            onUpdateDraft = onUpdateDraft
                        )
                        else -> StudioPublishControls(
                            draft = draft,
                            isPublishing = isPublishing,
                            onUpdateDraft = onUpdateDraft,
                            onPublish = onPublish
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
        modifier = modifier.height(48.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MistSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MistSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudioBodyControls(
    draft: AuraDraft,
    suggestedPosture: BodyPosture,
    isSensorEnabled: Boolean,
    onUpdateDraft: ((AuraDraft) -> AuraDraft) -> Unit
) {
    val accent = draft.palette.primaryColor
    val secondary = draft.palette.secondaryColor

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Postura actual (Escala 1)", style = MaterialTheme.typography.titleSmall, color = LuminousWhite)
        if (isSensorEnabled && suggestedPosture != draft.bodyPosture) {
            Surface(
                onClick = {
                    onUpdateDraft {
                        it.copy(
                            bodyPosture = suggestedPosture,
                            bodyZone = suggestedPosture.defaultZone,
                            anchorY = suggestedPosture.defaultZone.anchorYNorm
                        )
                    }
                },
                shape = RoundedCornerShape(50),
                color = accent.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("studio_apply_suggested_posture")
            ) {
                Text(
                    text = "Sensor: ${suggestedPosture.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BodyPosture.entries.forEach { posture ->
            val selected = draft.bodyPosture == posture
            FilterChip(
                selected = selected,
                onClick = {
                    onUpdateDraft {
                        it.copy(
                            bodyPosture = posture,
                            bodyZone = posture.defaultZone,
                            anchorY = posture.defaultZone.anchorYNorm
                        )
                    }
                },
                label = { Text(posture.displayName, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent.copy(alpha = 0.20f),
                    selectedLabelColor = accent,
                    containerColor = GlassCardElevated,
                    labelColor = MistSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = GlassBorderSubtle,
                    selectedBorderColor = accent.copy(alpha = 0.7f)
                ),
                modifier = Modifier.weight(1f).testTag("posture_${posture.name.lowercase()}")
            )
        }
    }

    Text(
        text = "Hacia dónde dirigir la capa corporal",
        style = MaterialTheme.typography.titleSmall,
        color = LuminousWhite
    )
    BodyZoneSelector(
        selectedZone = draft.bodyZone,
        accent = accent,
        secondaryAccent = secondary,
        onSelectZone = { zone ->
            onUpdateDraft { it.copy(bodyZone = zone, anchorY = zone.anchorYNorm) }
        }
    )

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
                    imageVector = Icons.Filled.Vibration,
                    contentDescription = null,
                    tint = if (draft.hapticsEnabled) accent else MistSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Háptica en palmas", style = MaterialTheme.typography.titleSmall, color = LuminousWhite)
                    Text("Micropulsos suaves al compás de la onda", style = MaterialTheme.typography.bodySmall, color = MistSecondary)
                }
            }
            Switch(
                checked = draft.hapticsEnabled,
                onCheckedChange = { enabled -> onUpdateDraft { it.copy(hapticsEnabled = enabled) } },
                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = accent),
                modifier = Modifier.testTag("studio_haptics_switch")
            )
        }
    }
}

@Composable
private fun StudioLayersAndVisualControls(
    draft: AuraDraft,
    onUpdateDraft: ((AuraDraft) -> AuraDraft) -> Unit
) {
    val accent = draft.palette.primaryColor

    Text("Capa íntima · Orgánica", style = MaterialTheme.typography.titleSmall, color = LuminousWhite)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            AsmrChip(
                texture = AsmrTexture.NONE,
                selected = draft.asmrTexture == AsmrTexture.NONE,
                accent = accent,
                onClick = { onUpdateDraft { it.copy(asmrTexture = AsmrTexture.NONE, asmrLevel = 0f) } }
            )
        }
        items(AsmrTexture.organicEntries) { texture ->
            AsmrChip(
                texture = texture,
                selected = draft.asmrTexture == texture,
                accent = accent,
                onClick = {
                    onUpdateDraft {
                        it.copy(
                            asmrTexture = texture,
                            asmrLevel = if (it.asmrLevel < 0.2f) 0.56f else it.asmrLevel
                        )
                    }
                }
            )
        }
    }

    Text("Capa íntima · Cristalina", style = MaterialTheme.typography.titleSmall, color = LuminousWhite)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(AsmrTexture.crystallineEntries) { texture ->
            AsmrChip(
                texture = texture,
                selected = draft.asmrTexture == texture,
                accent = draft.palette.secondaryColor,
                onClick = {
                    onUpdateDraft {
                        it.copy(
                            asmrTexture = texture,
                            asmrLevel = if (it.asmrLevel < 0.2f) 0.56f else it.asmrLevel
                        )
                    }
                }
            )
        }
    }

    if (draft.asmrTexture != AsmrTexture.NONE) {
        StudioLabeledSlider(
            label = "Nivel ASMR (${draft.asmrTexture.shortLabel})",
            valueText = "${(draft.asmrLevel * 100).roundToInt()}%",
            value = draft.asmrLevel,
            valueRange = 0f..1f,
            accent = accent,
            onValueChange = { v -> onUpdateDraft { it.copy(asmrLevel = v) } }
        )
        StudioLabeledSlider(
            label = "Cercanía estéreo al oído",
            valueText = "${(draft.asmrCloseness * 100).roundToInt()}%",
            value = draft.asmrCloseness,
            valueRange = 0.2f..1f,
            accent = draft.palette.secondaryColor,
            onValueChange = { v -> onUpdateDraft { it.copy(asmrCloseness = v) } }
        )
    }

    Text("Movimiento espacial", style = MaterialTheme.typography.titleSmall, color = LuminousWhite)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SpatialMode.entries.forEach { mode ->
            val selected = draft.spatialMode == mode
            FilterChip(
                selected = selected,
                onClick = { onUpdateDraft { it.copy(spatialMode = mode) } },
                label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelLarge) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent.copy(alpha = 0.20f),
                    selectedLabelColor = accent,
                    containerColor = GlassCardElevated,
                    labelColor = MistSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = GlassBorderSubtle,
                    selectedBorderColor = accent.copy(alpha = 0.7f)
                ),
                modifier = Modifier.weight(1f).testTag("spatial_mode_${mode.name.lowercase()}")
            )
        }
    }

    Text("Frecuencia armónica y paleta", style = MaterialTheme.typography.titleSmall, color = LuminousWhite)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SOLFEGGIO_FREQS) { freq ->
            val selected = draft.frequencyHz == freq
            FilterChip(
                selected = selected,
                onClick = { onUpdateDraft { it.copy(frequencyHz = freq) } },
                label = { Text("$freq Hz", style = MaterialTheme.typography.labelSmall) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent.copy(alpha = 0.20f),
                    selectedLabelColor = accent,
                    containerColor = GlassCardElevated,
                    labelColor = MistSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = GlassBorderSubtle,
                    selectedBorderColor = accent.copy(alpha = 0.7f)
                )
            )
        }
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(AuraPalette.entries) { item ->
            val selected = draft.palette == item
            Surface(
                onClick = {
                    onUpdateDraft {
                        it.copy(palette = item, soundProfile = item, frequencyHz = item.defaultFrequencyHz)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) item.primaryColor.copy(alpha = 0.18f) else GlassCardElevated,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) item.primaryColor else GlassBorderSubtle
                ),
                modifier = Modifier.height(48.dp).testTag("palette_option_${item.name.lowercase()}")
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(item.primaryColor, item.secondaryColor)))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) LuminousWhite else MistSecondary
                    )
                }
            }
        }
    }

    StudioLabeledSlider(
        label = "Velocidad de órbita",
        valueText = "${"%.2f".format(draft.orbitSpeed)}x",
        value = draft.orbitSpeed,
        valueRange = 0.1f..2.0f,
        accent = accent,
        onValueChange = { v -> onUpdateDraft { it.copy(orbitSpeed = v) } }
    )
    StudioLabeledSlider(
        label = "Distancia percibida",
        valueText = "${"%.1f".format(draft.distanceMeters)} m",
        value = draft.distanceMeters,
        valueRange = 0.5f..10.0f,
        accent = accent,
        onValueChange = { v -> onUpdateDraft { it.copy(distanceMeters = v) } }
    )
    StudioLabeledSlider(
        label = "Desfase binaural",
        valueText = "${"%.1f".format(draft.binauralOffsetHz)} Hz",
        value = draft.binauralOffsetHz,
        valueRange = 0f..24f,
        accent = accent,
        onValueChange = { v -> onUpdateDraft { it.copy(binauralOffsetHz = v) } }
    )
}

@Composable
private fun AsmrChip(
    texture: AsmrTexture,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(texture.shortLabel, style = MaterialTheme.typography.labelLarge) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.copy(alpha = 0.20f),
            selectedLabelColor = accent,
            containerColor = GlassCardElevated,
            labelColor = MistSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassBorderSubtle,
            selectedBorderColor = accent.copy(alpha = 0.7f)
        ),
        modifier = Modifier.testTag("asmr_chip_${texture.name.lowercase()}")
    )
}

@Composable
private fun StudioPublishControls(
    draft: AuraDraft,
    isPublishing: Boolean,
    onUpdateDraft: ((AuraDraft) -> AuraDraft) -> Unit,
    onPublish: () -> Unit
) {
    val accent = draft.palette.primaryColor
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accent,
        unfocusedBorderColor = GlassBorderSubtle,
        focusedTextColor = LuminousWhite,
        unfocusedTextColor = LuminousWhite,
        focusedLabelColor = accent,
        unfocusedLabelColor = MistSecondary,
        cursorColor = accent
    )

    if (draft.remixedFromId != null) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.studio_remix_badge),
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }

    // Live hybrid-portal recipe summary before publishing
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassCardElevated,
        border = BorderStroke(1.dp, GlassBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Resumen de tu portal", style = MaterialTheme.typography.labelMedium, color = accent)
            val sceneTxt = if (draft.scene != WorldScene.NONE) {
                "${draft.scene.displayName} (Apertura ${(draft.sceneOpenness * 100).roundToInt()}% · Densidad ${(draft.sceneDensity * 100).roundToInt()}%)"
            } else {
                "Lienzo libre (sin escenario base)"
            }
            Text(sceneTxt, style = MaterialTheme.typography.bodySmall, color = LuminousWhite)
            Text(
                text = "${draft.asmrTexture.displayName} · ${draft.bodyPosture.displayName} · ${draft.bodyZone.shortLabel} · ${draft.frequencyHz} Hz",
                style = MaterialTheme.typography.labelSmall,
                color = MistSecondary
            )
        }
    }

    OutlinedTextField(
        value = draft.title,
        onValueChange = { text -> onUpdateDraft { it.copy(title = text.take(60)) } },
        label = { Text("Nombre del portal") },
        placeholder = { Text("Ej. Tokio bajo lluvia desde mi balcón") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().testTag("studio_title_input")
    )

    OutlinedTextField(
        value = draft.description,
        onValueChange = { text -> onUpdateDraft { it.copy(description = text.take(280)) } },
        label = { Text("Atmósfera o descripción") },
        placeholder = { Text("Describe cómo percibir los flujos de este espacio…") },
        minLines = 2,
        maxLines = 3,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().testTag("studio_description_input")
    )

    OutlinedTextField(
        value = draft.locationLabel,
        onValueChange = { text -> onUpdateDraft { it.copy(locationLabel = text.take(60)) } },
        label = { Text("Lugar físico sugerido (opcional)") },
        placeholder = { Text("Ej. Terraza, Parque, Ventana norte") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().testTag("studio_location_input")
    )

    OutlinedTextField(
        value = draft.portalHint,
        onValueChange = { text -> onUpdateDraft { it.copy(portalHint = text.take(120)) } },
        label = { Text("Nota para la tarjeta QR (opcional)") },
        placeholder = { Text("Ej. Ponte audífonos y mira hacia la avenida") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().testTag("studio_portal_hint_input")
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AuraVisibility.entries.forEach { vis ->
            val selected = draft.visibility == vis
            Surface(
                onClick = { onUpdateDraft { it.copy(visibility = vis) } },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accent.copy(alpha = 0.18f) else GlassCardElevated,
                border = BorderStroke(1.dp, if (selected) accent else GlassBorderSubtle),
                modifier = Modifier.weight(1f).height(48.dp).testTag("visibility_${vis.name.lowercase()}")
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (vis == AuraVisibility.PUBLIC) Icons.Filled.Public else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (selected) accent else MistSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = vis.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) accent else MistSecondary
                    )
                }
            }
        }
    }

    if (draft.visibility == AuraVisibility.PUBLIC) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.studio_publish_qr_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MistSecondary
            )
        }
    }

    Button(
        onClick = onPublish,
        enabled = !isPublishing && draft.title.trim().length >= 2,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianVoid),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("studio_publish_button")
    ) {
        if (isPublishing) {
            CircularProgressIndicator(color = ObsidianVoid, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        } else {
            Icon(imageVector = Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (draft.visibility == AuraVisibility.PUBLIC) {
                    stringResource(R.string.studio_publish_button)
                } else {
                    stringResource(R.string.studio_save_private)
                },
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}
