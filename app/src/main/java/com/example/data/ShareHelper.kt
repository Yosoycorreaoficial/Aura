package com.example.data

import android.content.Context
import android.content.Intent
import com.example.R
import com.example.model.AuraWave

object ShareHelper {
    fun shareAura(context: Context, aura: AuraWave) {
        val palette = aura.paletteEnum()
        val mode = aura.spatialModeEnum()
        val asmr = aura.asmrTextureEnum()
        val posture = aura.bodyPostureEnum()
        val zone = aura.bodyZoneEnum()
        val codeLine = aura.portalCode?.takeIf { it.isNotBlank() }?.let { "\nCódigo portal QR: $it" } ?: ""
        val placePart = aura.locationLabel?.takeIf { it.isNotBlank() }?.let { "\nLugar físico: $it" } ?: ""
        val message = buildString {
            append("Onda Aura · Portal espacial \"${aura.title}\"\n")
            append("Atmósfera: ${palette.displayName} · ${aura.frequencyHz} Hz · ${mode.displayName}")
            append("\nASMR: ${asmr.displayName} · Postura: ${posture.displayName} · Zona: ${zone.displayName}")
            append(codeLine)
            append(placePart)
            if (aura.description.isNotBlank()) {
                append("\n\n${aura.description}")
            }
            append("\n\nCreada por ${aura.authorName} · Usa auriculares para la experiencia hipersensorial 8D.")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, aura.title)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title))
        context.startActivity(chooser)
    }
}
