package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ShareHelper
import com.example.model.AsmrTexture
import com.example.model.AuraWave
import com.example.model.BodyPosture
import com.example.model.BodyZone
import com.example.ui.components.AuraWaveCanvas
import com.example.ui.components.SpatialBackdrop
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid
import kotlin.math.roundToInt

@Composable
fun AuraPlayerScreen(
    aura: AuraWave,
    isPlaying: Boolean,
    isResonated: Boolean,
    isSaved: Boolean,
    liveAzimuthDeg: Float,
    liveElevation: Float,
    liveAmplitude: Float,
    deviceHeadingDeg: Float,
    motionEnergy: Float,
    isNearField: Boolean,
    isSensorEnabled: Boolean,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleSensor: () -> Unit,
    onToggleResonance: () -> Unit,
    onToggleSaved: () -> Unit,
    onOpenQr: () -> Unit,
    onRemixInStudio: () -> Unit,
    onUpdateSpatialTuning: (
        distanceMeters: Float?,
        orbitSpeed: Float?,
        azimuthDeg: Float?,
        bodyZone: BodyZone?,
        bodyPosture: BodyPosture?,
        hapticsEnabled: Boolean?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val palette = aura.paletteEnum()
    val asmr = aura.asmrTextureEnum()
    val zone = aura.bodyZoneEnum()
    val posture = aura.bodyPostureEnum()

    var useCamera by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        useCamera = granted
    }

    val dynamicAnchorY = (0.46f - liveElevation * 0.18f).coerceIn(0.24f, 0.70f)

    Box(modifier = modifier.fillMaxSize().background(ObsidianVoid)) {
        SpatialBackdrop(
            useCamera = useCamera,
            hasCameraPermission = hasCameraPermission,
            palette = palette,
            modifier = Modifier.fillMaxSize()
        )

        AuraWaveCanvas(
            palette = palette,
            ringCount = aura.ringCount.toInt(),
            intensity = aura.intensity.toFloat(),
            spatialMode = aura.spatialModeEnum(),
            isPlaying = isPlaying,
            liveAzimuthDeg = liveAzimuthDeg,
            liveAmplitude = liveAmplitude,
            distanceMeters = aura.distanceMeters.toFloat(),
            anchorY = dynamicAnchorY,
            interactivePlacement = true,
            isNearField = isNearField,
            onPlaceAnchor = { _, _, az ->
                onUpdateSpatialTuning(null, null, az, null, null, null)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Foreground HUD
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = ObsidianVoid.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, GlassBorderSubtle),
                    modifier = Modifier.size(48.dp).testTag("player_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar reproductor",
                            tint = LuminousWhite
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianVoid.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${liveAzimuthDeg.roundToInt()}° · ${zone.shortLabel} · ${aura.frequencyHz} Hz",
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onToggleSensor,
                        shape = CircleShape,
                        color = if (isSensorEnabled) palette.primaryColor.copy(alpha = 0.25f) else ObsidianVoid.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (isSensorEnabled) palette.primaryColor else GlassBorderSubtle),
                        modifier = Modifier.size(48.dp).testTag("player_sensor_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Explore,
                                contentDescription = "Sensor de orientación",
                                tint = if (isSensorEnabled) palette.primaryColor else MistSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            if (useCamera) {
                                useCamera = false
                            } else if (hasCameraPermission) {
                                useCamera = true
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        shape = CircleShape,
                        color = if (useCamera) palette.primaryColor.copy(alpha = 0.25f) else ObsidianVoid.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (useCamera) palette.primaryColor else GlassBorderSubtle),
                        modifier = Modifier.size(48.dp).testTag("player_camera_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (useCamera) Icons.Filled.CameraAlt else Icons.Filled.VideocamOff,
                                contentDescription = "Cámara AR",
                                tint = if (useCamera) palette.primaryColor else MistSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Bottom translucent player card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = GlassCardSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, GlassBorderSubtle.copy(alpha = 0.8f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = aura.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = LuminousWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val asmrPart = if (asmr != AsmrTexture.NONE) " · ASMR ${asmr.shortLabel}" else ""
                            Text(
                                text = "${aura.authorName} · ${posture.displayName}$asmrPart",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = palette.primaryColor,
                            modifier = Modifier.size(54.dp).testTag("player_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                    tint = ObsidianVoid,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Quick Body Zone switcher
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BodyZone.entries) { item ->
                            val selected = item == zone
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateSpatialTuning(null, null, null, item, null, null) },
                                label = { Text(item.shortLabel, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.primaryColor.copy(alpha = 0.22f),
                                    selectedLabelColor = palette.primaryColor,
                                    containerColor = ObsidianVoid.copy(alpha = 0.5f),
                                    labelColor = MistSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassBorderSubtle,
                                    selectedBorderColor = palette.primaryColor.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.testTag("player_zone_${item.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (isSensorEnabled && motionEnergy > 0.04f) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Energía de movimiento", style = MaterialTheme.typography.labelSmall, color = MistSecondary)
                            LinearProgressIndicator(
                                progress = { motionEnergy.coerceIn(0f, 1f) },
                                color = palette.primaryColor,
                                trackColor = GlassBorderSubtle,
                                modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }

                    // Distance tuning
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Distancia espacial", style = MaterialTheme.typography.bodySmall, color = MistSecondary)
                        Text("${"%.1f".format(aura.distanceMeters)} m · Rumbo ${deviceHeadingDeg.roundToInt()}°", style = MaterialTheme.typography.labelSmall, color = palette.primaryColor)
                    }
                    Slider(
                        value = aura.distanceMeters.toFloat(),
                        onValueChange = { onUpdateSpatialTuning(it, null, null, null, null, null) },
                        valueRange = 0.5f..10.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.primaryColor,
                            activeTrackColor = palette.primaryColor,
                            inactiveTrackColor = GlassBorderSubtle
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Velocidad 8D", style = MaterialTheme.typography.bodySmall, color = MistSecondary)
                        Text("${"%.2f".format(aura.orbitSpeed)}x", style = MaterialTheme.typography.labelSmall, color = palette.secondaryColor)
                    }
                    Slider(
                        value = aura.orbitSpeed.toFloat(),
                        onValueChange = { onUpdateSpatialTuning(null, it, null, null, null, null) },
                        valueRange = 0.1f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.secondaryColor,
                            activeTrackColor = palette.secondaryColor,
                            inactiveTrackColor = GlassBorderSubtle
                        )
                    )

                    // Actions row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onToggleResonance) {
                                Icon(
                                    imageVector = if (isResonated) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Resonar",
                                    tint = if (isResonated) palette.secondaryColor else MistSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    onUpdateSpatialTuning(null, null, null, null, null, !aura.hapticsEnabled)
                                },
                                modifier = Modifier.testTag("player_haptics_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Vibration,
                                    contentDescription = "Activar háptica en palmas",
                                    tint = if (aura.hapticsEnabled) palette.primaryColor else MistSecondary
                                )
                            }
                            IconButton(
                                onClick = onOpenQr,
                                modifier = Modifier.testTag("player_qr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = "Mostrar portal QR",
                                    tint = palette.primaryColor
                                )
                            }
                            IconButton(onClick = onToggleSaved) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Guardar",
                                    tint = if (isSaved) palette.primaryColor else MistSecondary
                                )
                            }
                            IconButton(onClick = { ShareHelper.shareAura(context, aura) }) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Compartir",
                                    tint = MistSecondary
                                )
                            }
                        }

                        Surface(
                            onClick = onRemixInStudio,
                            shape = RoundedCornerShape(50),
                            color = palette.primaryColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.5f)),
                            modifier = Modifier.height(48.dp).testTag("player_remix_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = palette.primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Remezclar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primaryColor
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Headphones,
                            contentDescription = null,
                            tint = MistSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.player_headphones_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSecondary.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}
