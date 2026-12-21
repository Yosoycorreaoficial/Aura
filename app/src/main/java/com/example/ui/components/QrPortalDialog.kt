package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.QrPortalUtils
import com.example.model.AuraWave
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.LuminousWhite
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.ObsidianVoid

@Composable
fun QrPortalDialog(
    aura: AuraWave,
    onDismiss: () -> Unit,
    onCopied: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = aura.paletteEnum()
    val portalCode = aura.portalCode?.takeIf { it.isNotBlank() } ?: aura.id.take(10).uppercase()
    val cardBitmap = remember(aura.id, portalCode) {
        QrPortalUtils.renderPortalCardBitmap(aura).asImageBitmap()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = GlassCardSurface,
            border = BorderStroke(1.dp, palette.primaryColor.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = palette.primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Portal QR híbrido",
                            style = MaterialTheme.typography.titleLarge,
                            color = LuminousWhite
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("qr_dialog_close")) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = MistSecondary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Image(
                    bitmap = cardBitmap,
                    contentDescription = "Tarjeta QR de ${aura.title}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(900f / 1220f)
                        .clip(RoundedCornerShape(20.dp))
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Muéstralo para compartir de persona a persona o imprímelo para dejar esta onda en un lugar real.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("Código Portal Onda Aura", portalCode))
                            onCopied("Código copiado: $portalCode")
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GlassBorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("qr_copy_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = LuminousWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = "Copiar", color = LuminousWhite, style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = { QrPortalUtils.shareQrCardImage(context, aura) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryColor,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("qr_share_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = "Compartir QR", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
