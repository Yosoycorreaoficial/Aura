package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AsmrTexture
import com.example.model.AuraWave
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid

@Composable
fun AuraCommunityCard(
    aura: AuraWave,
    isResonated: Boolean,
    isSaved: Boolean,
    onPlayClick: () -> Unit,
    onResonateClick: () -> Unit,
    onSaveClick: () -> Unit,
    onQrClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = aura.paletteEnum()
    val mode = aura.spatialModeEnum()
    val asmr = aura.asmrTextureEnum()
    val zone = aura.bodyZoneEnum()
    val posture = aura.bodyPostureEnum()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("aura_card_${aura.id}")
            .clickable(onClick = onPlayClick),
        shape = RoundedCornerShape(24.dp),
        color = GlassCardSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GlassBorderSubtle.copy(alpha = 0.7f)),
        tonalElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                Image(
                    painter = painterResource(id = aura.resolvedCoverArtRes()),
                    contentDescription = aura.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.18f),
                                    ObsidianVoid.copy(alpha = 0.45f),
                                    GlassCardSurface.copy(alpha = 0.96f)
                                )
                            )
                        )
                )

                // Telemetry chip top-left
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    val scene = aura.sceneEnum()
                    val scenePrefix = if (scene != com.example.model.WorldScene.NONE) "${scene.shortLabel} · " else ""
                    val asmrSuffix = if (asmr != AsmrTexture.NONE) " · ${asmr.shortLabel}" else ""
                    Text(
                        text = "$scenePrefix${aura.frequencyHz} Hz · ${mode.shortLabel}$asmrSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Body posture + zone badge top-right
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianVoid.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, GlassBorderSubtle),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${posture.displayName} · ${zone.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminousWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Play orb bottom-right
                Surface(
                    onClick = onPlayClick,
                    shape = CircleShape,
                    color = palette.primaryColor,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 10.dp)
                        .size(48.dp)
                        .testTag("play_aura_button_${aura.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Reproducir ${aura.title}",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                AuraWaveThumbnailBadge(
                    palette = palette,
                    ringCount = aura.ringCount.toInt(),
                    animate = false,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 6.dp)
                        .size(54.dp)
                )
            }

            Column(
                modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 8.dp)
            ) {
                Text(
                    text = aura.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = LuminousWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (aura.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = aura.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = aura.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = LuminousWhite.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val location = aura.locationLabel?.takeIf { it.isNotBlank() }
                        if (location != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = palette.primaryColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onResonateClick,
                            modifier = Modifier.testTag("resonate_button_${aura.id}")
                        ) {
                            Icon(
                                imageVector = if (isResonated) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Resonar",
                                tint = if (isResonated) palette.secondaryColor else MistSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = aura.resonanceCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isResonated) LuminousWhite else MistSecondary
                        )
                        IconButton(
                            onClick = onQrClick,
                            modifier = Modifier.testTag("qr_button_${aura.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = "Ver QR del portal",
                                tint = palette.primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onSaveClick,
                            modifier = Modifier.testTag("save_button_${aura.id}")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Guardar",
                                tint = if (isSaved) palette.primaryColor else MistSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.testTag("share_button_${aura.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Compartir",
                                tint = MistSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
