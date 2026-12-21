package com.example.ui.components

import android.content.Context
import android.util.Log
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.AuraPalette
import com.example.ui.theme.ObsidianVoid

/**
 * Renders either a live CameraX preview (for placing aura waves over physical space)
 * or an atmospheric obsidian spatial sanctuary backdrop with subtle depth lines.
 */
@Composable
fun SpatialBackdrop(
    useCamera: Boolean,
    hasCameraPermission: Boolean,
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    if (useCamera && hasCameraPermission) {
        Box(modifier = modifier.fillMaxSize().background(ObsidianVoid)) {
            CameraArPreview(modifier = Modifier.fillMaxSize())
            // Gentle vignette so luminous aura waves pop crisply over physical surroundings
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.42f),
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = 0.25f),
                                ObsidianVoid.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }
    } else {
        SanctuaryAtmosphericBackdrop(palette = palette, modifier = modifier)
    }
}

@Composable
private fun CameraArPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview
                )
            } catch (e: Exception) {
                Log.w("CameraAR", "Camera preview unavailable: ${e.message}")
            }
        }, executor)

        onDispose {
            try {
                boundProvider?.unbindAll()
            } catch (_: Exception) {
                // Safe ignore
            }
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
fun SanctuaryAtmosphericBackdrop(
    palette: AuraPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianVoid,
                        palette.glowColor.copy(alpha = 0.28f),
                        Color(0xFF0A0D1D),
                        ObsidianVoid
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val horizonY = size.height * 0.68f
            val lineColor = palette.primaryColor.copy(alpha = 0.08f)
            // Subtle architectural spatial perspective lines representing physical space floor
            val centerTopX = size.width * 0.5f
            for (i in -5..5) {
                val bottomX = centerTopX + i * (size.width * 0.22f)
                drawLine(
                    color = lineColor,
                    start = Offset(centerTopX + i * 24f, horizonY),
                    end = Offset(bottomX, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            for (r in 0..4) {
                val t = r / 4f
                val y = horizonY + (size.height - horizonY) * (t * t)
                drawLine(
                    color = lineColor.copy(alpha = 0.04f + t * 0.06f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
    }
}
