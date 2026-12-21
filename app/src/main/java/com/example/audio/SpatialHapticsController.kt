package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Generates ultra-delicate tactile palm micro-pulses synchronized with spatial aura wave crests.
 */
class SpatialHapticsController(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun pulseWaveCrest(intensity: Float = 0.5f) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = (28 + (intensity.coerceIn(0f, 1f) * 58)).toInt().coerceIn(1, 255)
                val durationMs = (14 + (intensity.coerceIn(0f, 1f) * 18)).toLong()
                v.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(18L)
            }
        } catch (_: Throwable) {
            // Safe ignore on headless/virtual devices
        }
    }
}
