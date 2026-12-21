package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.model.AuraWave
import com.example.model.PortalCodeGenerator
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object QrPortalUtils {

    fun generateQrBitmap(content: String, sizePx: Int = 560, darkColor: Int = 0xFF060812.toInt()): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                pixels[y * sizePx + x] = if (matrix.get(x, y)) darkColor else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    /**
     * Renders a print-ready, shareable branded Portal QR card PNG so users can send it
     * A -> B or leave it in a physical location (cafe, bench, studio, bedroom).
     */
    fun renderPortalCardBitmap(aura: AuraWave): Bitmap {
        val width = 900
        val height = 1220
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val palette = aura.paletteEnum()
        val primaryArgb = palette.primaryColor.toArgb()
        val secondaryArgb = palette.secondaryColor.toArgb()
        val portalCode = aura.portalCode?.takeIf { it.isNotBlank() } ?: aura.id.take(10).uppercase()
        val deepLink = PortalCodeGenerator.toDeepLink(portalCode)

        // Obsidian background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF060812.toInt(), 0xFF0F1630.toInt(), 0xFF060812.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 64f, 64f, bgPaint)

        // Glowing accent border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), primaryArgb, secondaryArgb, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(24f, 24f, width - 24f, height - 24f), 50f, 50f, borderPaint)

        // Decorative concentric halo rings
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = primaryArgb
            alpha = 42
        }
        canvas.drawCircle(width / 2f, 550f, 380f, ringPaint)
        canvas.drawCircle(width / 2f, 550f, 440f, ringPaint)

        // Header eyebrow
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("AURA · PORTAL ESPACIAL", width / 2f, 118f, eyebrowPaint)

        // Aura Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3F6FF.toInt()
            textSize = 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(aura.title.take(26), width / 2f, 200f, titlePaint)

        // Subtitle metadata
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA9B4D4.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val scene = aura.sceneEnum()
        val scenePart = if (scene != com.example.model.WorldScene.NONE) "${scene.shortLabel} · " else ""
        val asmrLabel = aura.asmrTextureEnum().shortLabel
        canvas.drawText(
            "$scenePart${aura.frequencyHz} Hz · ${aura.bodyZoneEnum().shortLabel} · $asmrLabel",
            width / 2f,
            252f,
            metaPaint
        )

        // High-contrast white QR container
        val qrContainer = RectF(175f, 310f, 725f, 860f)
        val containerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(qrContainer, 44f, 44f, containerPaint)

        val qrBmp = generateQrBitmap(deepLink, 480)
        canvas.drawBitmap(qrBmp, 210f, 345f, null)

        // Short portal code pill
        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb
            textSize = 46f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText(portalCode, width / 2f, 960f, codePaint)

        // Posture / author footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3F6FF.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val customHint = aura.portalHint?.takeIf { it.isNotBlank() }
        val postureHint = customHint?.take(48) ?: "Postura sugerida: ${aura.bodyPostureEnum().displayName}"
        canvas.drawText(postureHint, width / 2f, 1025f, footerPaint)

        val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7D8BB5.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "Escanea con Aura y usa auriculares · por ${aura.authorName.take(24)}",
            width / 2f,
            1085f,
            tipPaint
        )
        val place = aura.locationLabel?.takeIf { it.isNotBlank() }
        if (place != null) {
            canvas.drawText("Lugar: $place", width / 2f, 1134f, tipPaint)
        }

        return bmp
    }

    fun shareQrCardImage(context: Context, aura: AuraWave) {
        val cardBitmap = renderPortalCardBitmap(aura)
        val dir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
        val file = File(dir, "onda_portal_${aura.portalCode ?: aura.id.take(8)}.png")
        FileOutputStream(file).use { out ->
            cardBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val portalCode = aura.portalCode ?: aura.id
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "Escanea este portal QR en Aura para entrar a \"${aura.title}\" (${aura.frequencyHz} Hz · ${aura.asmrTextureEnum().displayName}). Código: $portalCode"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir portal QR"))
    }
}
