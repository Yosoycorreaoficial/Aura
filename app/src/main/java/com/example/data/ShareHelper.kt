package com.example.data

import android.content.Context
import android.content.Intent
import com.example.R
import com.example.model.AuraWave
import com.example.model.WorldScene

object ShareHelper {
    fun shareAura(context: Context, aura: AuraWave) {
        val scene = aura.sceneEnum()
        val mode = aura.spatialModeEnum()
        val asmr = aura.asmrTextureEnum()
        val posture = aura.bodyPostureEnum()
        val zone = aura.bodyZoneEnum()
        val codeLine = aura.portalCode?.takeIf { it.isNotBlank() }?.let { "\nCódigo portal QR: $it" } ?: ""
        val placePart = aura.locationLabel?.takeIf { it.isNotBlank() }?.let { "\nLugar: $it" } ?: ""
        val sceneLine = if (scene != WorldScene.NONE) "\nEscenario: ${scene.displayName}" else ""
        val hintLine = aura.portalHint?.takeIf { it.isNotBlank() }?.let { "\nIndicaciones: $it" } ?: ""
        val message = buildString {
            append("Aura · Portal espacial \"${aura.title}\"")
            append(sceneLine)
            append("\n${aura.frequencyHz} Hz · ${mode.displayName} · ${asmr.displayName}")
            append("\nPostura: ${posture.displayName} · Zona: ${zone.displayName}")
            append(codeLine)
            append(placePart)
            append(hintLine)
            if (aura.description.isNotBlank()) {
                append("\n\n${aura.description}")
            }
            append("\n\nCreada por ${aura.authorName} · Usa auriculares para la experiencia estéreo.")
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
