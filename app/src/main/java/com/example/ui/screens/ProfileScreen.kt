package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ShareHelper
import com.example.model.AsmrTexture
import com.example.model.AuraVisibility
import com.example.model.AuraWave
import com.example.model.ReceivedAura
import com.example.model.SavedAura
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AuraWaveThumbnailBadge
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid

@Composable
fun ProfileScreen(
    userDisplayName: String,
    userPhotoUrl: String?,
    userProfile: UserProfile?,
    myAurasState: UiState<List<AuraWave>>,
    savedAurasState: UiState<List<SavedAura>>,
    receivedAurasState: UiState<List<ReceivedAura>>,
    onOpenPlayer: (AuraWave) -> Unit,
    onOpenSavedAura: (String) -> Unit,
    onQrClick: (AuraWave) -> Unit,
    onToggleVisibility: (AuraWave) -> Unit,
    onDeleteAura: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Mis auras, 1 = Guardadas, 2 = Recibidas
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val myAurasList = (myAurasState as? UiState.Success)?.data.orEmpty()
    val savedList = (savedAurasState as? UiState.Success)?.data.orEmpty()
    val receivedList = (receivedAurasState as? UiState.Success)?.data.orEmpty()

    val displayName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: userDisplayName
    val photoUrl = userProfile?.photoUrl ?: userPhotoUrl

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = GlassCardElevated,
            titleContentColor = LuminousWhite,
            textContentColor = MistSecondary,
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId?.let(onDeleteAura)
                        pendingDeleteId = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorRose)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(stringResource(R.string.action_cancel), color = MistSecondary)
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1028), ObsidianVoid, ObsidianVoid)
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 110.dp, start = 20.dp, end = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.profile_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = LuminousWhite
                    )
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.profile_sign_out),
                            tint = MistSecondary
                        )
                    }
                }
            }

            // Profile card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = GlassCardSurface,
                    border = BorderStroke(1.dp, GlassBorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = AuraViolet.copy(alpha = 0.25f),
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountCircle,
                                            contentDescription = null,
                                            tint = AuraCyan,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = LuminousWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userProfile?.bio ?: "Explorando ondas ASMR y portales QR híbridos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileStatChip("Creadas", myAurasList.size.toString(), AuraCyan, Modifier.weight(1f))
                            ProfileStatChip("Guardadas", savedList.size.toString(), AuraViolet, Modifier.weight(1f))
                            ProfileStatChip("Recibidas", receivedList.size.toString(), LuminousWhite, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Segmented Tabs (3 tabs: Mis auras, Guardadas, Recibidas)
            item {
                val tabs = listOf(
                    stringResource(R.string.profile_tab_mine) to "profile_tab_mine",
                    stringResource(R.string.profile_tab_saved) to "profile_tab_saved",
                    stringResource(R.string.profile_tab_received) to "profile_tab_received"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(GlassCardSurface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, (label, tag) ->
                        val selected = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(50),
                            color = if (selected) AuraCyan.copy(alpha = 0.22f) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(tag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) AuraCyan else MistSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> when (myAurasState) {
                    is UiState.Loading -> item { LoadingRow() }
                    is UiState.Error -> item { ErrorRow(myAurasState.message) }
                    is UiState.Success -> {
                        if (myAurasState.data.isEmpty()) {
                            item { EmptyRow(stringResource(R.string.profile_empty_mine)) }
                        } else {
                            items(myAurasState.data, key = { it.id }) { aura ->
                                MyAuraRow(
                                    aura = aura,
                                    onPlay = { onOpenPlayer(aura) },
                                    onQrClick = { onQrClick(aura) },
                                    onToggleVisibility = { onToggleVisibility(aura) },
                                    onShare = { ShareHelper.shareAura(context, aura) },
                                    onDelete = { pendingDeleteId = aura.id }
                                )
                            }
                        }
                    }
                }

                1 -> when (savedAurasState) {
                    is UiState.Loading -> item { LoadingRow() }
                    is UiState.Error -> item { ErrorRow(savedAurasState.message) }
                    is UiState.Success -> {
                        if (savedAurasState.data.isEmpty()) {
                            item { EmptyRow(stringResource(R.string.profile_empty_saved)) }
                        } else {
                            items(savedAurasState.data, key = { it.id }) { saved ->
                                SavedAuraRow(
                                    saved = saved,
                                    onOpen = { onOpenSavedAura(saved.auraId) }
                                )
                            }
                        }
                    }
                }

                else -> when (receivedAurasState) {
                    is UiState.Loading -> item { LoadingRow() }
                    is UiState.Error -> item { ErrorRow(receivedAurasState.message) }
                    is UiState.Success -> {
                        if (receivedAurasState.data.isEmpty()) {
                            item { EmptyRow(stringResource(R.string.profile_empty_received)) }
                        } else {
                            items(receivedAurasState.data, key = { it.id }) { received ->
                                ReceivedAuraRow(
                                    received = received,
                                    onOpen = { onOpenSavedAura(received.auraId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatChip(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianVoid.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, GlassBorderSubtle.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = valueColor)
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MistSecondary)
        }
    }
}

@Composable
private fun MyAuraRow(
    aura: AuraWave,
    onPlay: () -> Unit,
    onQrClick: () -> Unit,
    onToggleVisibility: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = aura.paletteEnum()
    val isPublic = aura.visibilityEnum() == AuraVisibility.PUBLIC

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(20.dp),
        color = GlassCardSurface,
        border = BorderStroke(1.dp, GlassBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AuraWaveThumbnailBadge(
                    palette = palette,
                    ringCount = aura.ringCount.toInt(),
                    modifier = Modifier.size(50.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = aura.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = LuminousWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val zoneLabel = aura.bodyZoneEnum().shortLabel
                    val asmr = aura.asmrTextureEnum()
                    val asmrSuffix = if (asmr != AsmrTexture.NONE) " · ${asmr.shortLabel}" else ""
                    Text(
                        text = "${aura.frequencyHz} Hz · $zoneLabel$asmrSuffix · ${if (isPublic) "Pública" else "Privada"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!aura.portalCode.isNullOrBlank()) {
                    Text(
                        text = aura.portalCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MistSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                    )
                }
                IconButton(
                    onClick = onQrClick,
                    modifier = Modifier.testTag("my_aura_qr_${aura.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = "Ver QR del portal",
                        tint = palette.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        imageVector = if (isPublic) Icons.Filled.Public else Icons.Filled.Lock,
                        contentDescription = "Cambiar visibilidad",
                        tint = if (isPublic) palette.primaryColor else MistSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Compartir",
                        tint = MistSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Eliminar",
                        tint = ErrorRose.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedAuraRow(
    saved: SavedAura,
    onOpen: () -> Unit
) {
    val palette = saved.paletteEnum()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = GlassCardSurface,
        border = BorderStroke(1.dp, GlassBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuraWaveThumbnailBadge(
                palette = palette,
                ringCount = 5,
                modifier = Modifier.size(50.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = saved.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${saved.authorName} · ${saved.frequencyHz} Hz · ${saved.spatialModeEnum().shortLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSecondary
                )
            }
            Surface(
                onClick = onOpen,
                shape = CircleShape,
                color = palette.primaryColor.copy(alpha = 0.2f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Escuchar ${saved.title}",
                        tint = palette.primaryColor
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceivedAuraRow(
    received: ReceivedAura,
    onOpen: () -> Unit
) {
    val palette = received.paletteEnum()
    val asmr = received.asmrTextureEnum()
    val posture = received.bodyPostureEnum()
    val zone = received.bodyZoneEnum()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("received_aura_${received.id}"),
        shape = RoundedCornerShape(20.dp),
        color = GlassCardSurface,
        border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuraWaveThumbnailBadge(
                palette = palette,
                ringCount = 5,
                modifier = Modifier.size(50.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = received.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val asmrPart = if (asmr != AsmrTexture.NONE) " · ${asmr.shortLabel}" else ""
                Text(
                    text = "De ${received.authorName} · ${posture.displayName} · ${zone.shortLabel}$asmrPart",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                received.note?.takeIf { it.isNotBlank() }?.let { note ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onOpen,
                shape = CircleShape,
                color = palette.primaryColor.copy(alpha = 0.2f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Abrir portal ${received.title}",
                        tint = palette.primaryColor
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingRow() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = AuraCyan)
    }
}

@Composable
private fun ErrorRow(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = ErrorRose,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(20.dp)
    )
}

@Composable
private fun EmptyRow(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = GlassCardSurface.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, GlassBorderSubtle)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MistSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp)
        )
    }
}
