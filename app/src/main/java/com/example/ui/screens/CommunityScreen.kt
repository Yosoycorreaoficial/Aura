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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ShareHelper
import com.example.model.AsmrFamily
import com.example.model.AuraDemoPresets
import com.example.model.AuraPalette
import com.example.model.AuraWave
import com.example.model.UiState
import com.example.model.WorldScenePresets
import com.example.ui.components.AuraCommunityCard
import com.example.ui.components.AuraWaveThumbnailBadge
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid
import kotlin.math.roundToInt

@Composable
fun CommunityScreen(
    publicAurasState: UiState<List<AuraWave>>,
    resonatedIds: Set<String>,
    savedIds: Set<String>,
    selectedVibeFilter: AuraPalette?,
    onSelectVibeFilter: (AuraPalette?) -> Unit,
    onOpenPlayer: (AuraWave) -> Unit,
    onRemixInStudio: (AuraWave) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onQrClick: (AuraWave) -> Unit,
    onToggleResonance: (AuraWave) -> Unit,
    onToggleSaved: (AuraWave, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B1126), ObsidianVoid, ObsidianVoid)
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header with QR scanner action
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.community_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = LuminousWhite
                        )
                        Text(
                            text = stringResource(R.string.community_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onOpenQrScanner,
                            shape = CircleShape,
                            color = AuraCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AuraCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("community_qr_scanner_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = stringResource(R.string.community_scan_qr),
                                    tint = AuraCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GlassCardSurface,
                            border = BorderStroke(1.dp, GlassBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Headphones,
                                    contentDescription = null,
                                    tint = AuraCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Estéreo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuraCyan
                                )
                            }
                        }
                    }
                }
            }

            // Flagship World Scenarios carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = stringResource(R.string.community_scenes_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = LuminousWhite
                        )
                        Text(
                            text = stringResource(R.string.community_scenes_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSecondary
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(WorldScenePresets.all, key = { it.id }) { sceneAura ->
                            WorldSceneCard(
                                aura = sceneAura,
                                onPlayClick = { onOpenPlayer(sceneAura) },
                                onRemixClick = { onRemixInStudio(sceneAura) },
                                onQrClick = { onQrClick(sceneAura) }
                            )
                        }
                    }
                }
            }

            // Studio v2 Hero Launcher Banner
            item {
                StudioHeroBanner(
                    onClick = onOpenStudio,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // Secondary ASMR starter demos
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = stringResource(R.string.community_demos_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = LuminousWhite
                        )
                        Text(
                            text = stringResource(R.string.community_demos_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSecondary
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(AuraDemoPresets.all, key = { it.id }) { demo ->
                            DemoAuraCard(
                                aura = demo,
                                onPlayClick = { onOpenPlayer(demo) },
                                onQrClick = { onQrClick(demo) }
                            )
                        }
                    }
                }
            }

            // Vibe Filter Chips for shared community feed
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedVibeFilter == null,
                            onClick = { onSelectVibeFilter(null) },
                            label = { Text("Todas", style = MaterialTheme.typography.labelLarge) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AuraCyan.copy(alpha = 0.20f),
                                selectedLabelColor = AuraCyan,
                                containerColor = GlassCardSurface,
                                labelColor = MistSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedVibeFilter == null,
                                borderColor = GlassBorderSubtle,
                                selectedBorderColor = AuraCyan.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.testTag("filter_chip_all")
                        )
                    }
                    items(AuraPalette.entries) { palette ->
                        val isSelected = selectedVibeFilter == palette
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectVibeFilter(if (isSelected) null else palette) },
                            label = { Text(palette.vibeLabel, style = MaterialTheme.typography.labelLarge) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primaryColor.copy(alpha = 0.20f),
                                selectedLabelColor = palette.primaryColor,
                                containerColor = GlassCardSurface,
                                labelColor = MistSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = GlassBorderSubtle,
                                selectedBorderColor = palette.primaryColor.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.testTag("filter_chip_${palette.name.lowercase()}")
                        )
                    }
                }
            }

            when (publicAurasState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AuraCyan)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ErrorRose.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = publicAurasState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LuminousWhite,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val filtered = if (selectedVibeFilter == null) {
                        publicAurasState.data
                    } else {
                        publicAurasState.data.filter { it.paletteEnum() == selectedVibeFilter }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            CommunityEmptyState(
                                hasFilter = selectedVibeFilter != null,
                                onCreateClick = onOpenStudio,
                                onClearFilter = { onSelectVibeFilter(null) },
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { aura ->
                            val isResonated = resonatedIds.contains(aura.id)
                            val isSaved = savedIds.contains(aura.id)
                            AuraCommunityCard(
                                aura = aura,
                                isResonated = isResonated,
                                isSaved = isSaved,
                                onPlayClick = { onOpenPlayer(aura) },
                                onResonateClick = { onToggleResonance(aura) },
                                onSaveClick = { onToggleSaved(aura, isSaved) },
                                onQrClick = { onQrClick(aura) },
                                onShareClick = { ShareHelper.shareAura(context, aura) },
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldSceneCard(
    aura: AuraWave,
    onPlayClick: () -> Unit,
    onRemixClick: () -> Unit,
    onQrClick: () -> Unit
) {
    val palette = aura.paletteEnum()
    val scene = aura.sceneEnum()

    Surface(
        modifier = Modifier
            .width(276.dp)
            .height(226.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onPlayClick)
            .testTag("world_scene_card_${aura.id}"),
        shape = RoundedCornerShape(26.dp),
        color = GlassCardSurface,
        border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.42f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                                ObsidianVoid.copy(alpha = 0.22f),
                                ObsidianVoid.copy(alpha = 0.56f),
                                ObsidianVoid.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            // Top badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = scene.cityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianVoid.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "Ap. ${(aura.sceneOpenness * 100).roundToInt()}% · Flujo ${(aura.sceneDensity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminousWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            // Bottom content & actions
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = aura.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = LuminousWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = scene.flowSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = onQrClick,
                            shape = CircleShape,
                            color = ObsidianVoid.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, GlassBorderSubtle),
                            modifier = Modifier.size(48.dp).testTag("scene_qr_${aura.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = "Ver QR de ${aura.title}",
                                    tint = palette.primaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onRemixClick,
                            shape = CircleShape,
                            color = ObsidianVoid.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, palette.secondaryColor.copy(alpha = 0.55f)),
                            modifier = Modifier.size(48.dp).testTag("scene_remix_${aura.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Editar ${aura.title} en el Estudio",
                                    tint = palette.secondaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onPlayClick,
                        shape = RoundedCornerShape(50),
                        color = palette.primaryColor,
                        modifier = Modifier.height(48.dp).testTag("scene_play_${aura.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Entrar a ${aura.title}",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Entrar",
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianVoid
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoAuraCard(
    aura: AuraWave,
    onPlayClick: () -> Unit,
    onQrClick: () -> Unit
) {
    val palette = aura.paletteEnum()
    val asmr = aura.asmrTextureEnum()
    val zone = aura.bodyZoneEnum()
    val posture = aura.bodyPostureEnum()
    val familyBadge = when (asmr.family) {
        AsmrFamily.ORGANIC -> "Orgánica"
        AsmrFamily.CRYSTALLINE -> "Cristalina"
        AsmrFamily.NONE -> "8D"
    }

    Surface(
        modifier = Modifier
            .width(228.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlayClick)
            .testTag("demo_card_${aura.id}"),
        shape = RoundedCornerShape(22.dp),
        color = GlassCardSurface,
        border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(50), color = palette.primaryColor.copy(alpha = 0.16f)) {
                    Text(
                        text = familyBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                AuraWaveThumbnailBadge(
                    palette = palette,
                    ringCount = 4,
                    animate = false,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = aura.title,
                style = MaterialTheme.typography.titleMedium,
                color = LuminousWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${posture.displayName} · ${zone.shortLabel} · ${asmr.shortLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MistSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onQrClick,
                    shape = CircleShape,
                    color = ObsidianVoid.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, GlassBorderSubtle),
                    modifier = Modifier.size(48.dp).testTag("demo_qr_${aura.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = "Ver portal QR de ${aura.title}",
                            tint = palette.primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(50),
                    color = palette.primaryColor,
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Probar ${aura.title}",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Probar", style = MaterialTheme.typography.labelLarge, color = ObsidianVoid)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioHeroBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("community_studio_banner"),
        shape = RoundedCornerShape(26.dp),
        color = GlassCardSurface,
        border = BorderStroke(1.dp, AuraCyan.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_aura_solaris_1797806979701),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.92f),
                                ObsidianVoid.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = AuraCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ESTUDIO HÍBRIDO · 2 CAPAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuraCyan
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Mezcla un lugar con tu espacio",
                        style = MaterialTheme.typography.titleLarge,
                        color = LuminousWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Ajusta apertura, densidad, frente y genera un portal QR",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Surface(shape = CircleShape, color = AuraCyan, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Abrir Estudio",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityEmptyState(
    hasFilter: Boolean,
    onCreateClick: () -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = GlassCardSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, GlassBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuraWaveThumbnailBadge(
                palette = AuraPalette.NEBULA,
                ringCount = 5,
                animate = true,
                modifier = Modifier.size(88.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (hasFilter) "Sin auras en esta atmósfera" else stringResource(R.string.community_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = LuminousWhite,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (hasFilter) {
                    "Prueba otra categoría o crea la primera mezcla con este estilo."
                } else {
                    stringResource(R.string.community_empty_body)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MistSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = if (hasFilter) onClearFilter else onCreateClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = AuraCyan, contentColor = ObsidianVoid),
                modifier = Modifier.height(50.dp).testTag("empty_state_cta_button")
            ) {
                Icon(
                    imageVector = if (hasFilter) Icons.Outlined.Waves else Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (hasFilter) "Ver todas las auras" else stringResource(R.string.community_create_first),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
