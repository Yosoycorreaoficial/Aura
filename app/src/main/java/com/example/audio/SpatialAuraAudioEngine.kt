package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AsmrTexture
import com.example.model.AuraPalette
import com.example.model.BodyPosture
import com.example.model.BodyZone
import com.example.model.SpatialMode
import com.example.model.WorldScene
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time parameters for the dual-layer Aura spatial synthesizer:
 * 1) Body layer: harmonic drone + optional ASMR texture directed by posture/zone
 * 2) World-scene layer: procedural place dynamics (openness, density, flow azimuth)
 *
 * Technical limit (stated clearly in UI):
 * Uses approximate stereo panning + Haas ITD (~0.63 ms) + low-pass occlusion/elevation cues.
 * It is NOT real HRTF head-tracking or recorded field audio.
 */
data class SpatialAudioParams(
    val soundProfile: AuraPalette = AuraPalette.NEBULA,
    val frequencyHz: Int = 432,
    val binauralOffsetHz: Float = 6.0f,
    val spatialMode: SpatialMode = SpatialMode.ORBIT_8D,
    val orbitSpeed: Float = 0.55f,
    val intensity: Float = 0.8f,
    val anchorAzimuthDeg: Float = 0f,
    val distanceMeters: Float = 2.0f,
    val deviceHeadingDeg: Float = 0f,
    val devicePitchDeg: Float = 0f,
    val motionEnergy: Float = 0f,
    val isNearField: Boolean = false,
    val asmrTexture: AsmrTexture = AsmrTexture.NONE,
    val asmrLevel: Float = 0.55f,
    val asmrCloseness: Float = 0.72f,
    val bodyPosture: BodyPosture = BodyPosture.RECLINING,
    val bodyZone: BodyZone = BodyZone.CROWN,
    val hapticsEnabled: Boolean = false,
    val scene: WorldScene = WorldScene.NONE,
    val sceneLevel: Float = 0.0f,
    val sceneOpenness: Float = 0.55f,
    val sceneDensity: Float = 0.55f,
    val sceneAzimuthDeg: Float = 0f,
    val adaptToAmbientLight: Boolean = false,
    val ambientLightNorm: Float = 0.55f
)

class SpatialAuraAudioEngine {

    private val sampleRate = 44100
    private val bufferFrames = 1024
    private val maxItdSamples = 28

    @Volatile
    private var params = SpatialAudioParams()

    @Volatile
    private var running = false

    private var audioThread: Thread? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _liveAzimuthDeg = MutableStateFlow(0f)
    val liveAzimuthDeg: StateFlow<Float> = _liveAzimuthDeg.asStateFlow()

    private val _liveSceneAzimuthDeg = MutableStateFlow(0f)
    val liveSceneAzimuthDeg: StateFlow<Float> = _liveSceneAzimuthDeg.asStateFlow()

    private val _liveElevation = MutableStateFlow(0f)
    val liveElevation: StateFlow<Float> = _liveElevation.asStateFlow()

    private val _liveAmplitude = MutableStateFlow(0f)
    val liveAmplitude: StateFlow<Float> = _liveAmplitude.asStateFlow()

    private val _liveHapticPulse = MutableStateFlow(0)
    val liveHapticPulse: StateFlow<Int> = _liveHapticPulse.asStateFlow()

    fun updateParams(newParams: SpatialAudioParams) {
        params = newParams.copy(
            frequencyHz = newParams.frequencyHz.coerceIn(100, 963),
            binauralOffsetHz = newParams.binauralOffsetHz.coerceIn(0f, 40f),
            orbitSpeed = newParams.orbitSpeed.coerceIn(0.1f, 2.0f),
            intensity = newParams.intensity.coerceIn(0.2f, 1.0f),
            distanceMeters = newParams.distanceMeters.coerceIn(0.5f, 12.0f),
            asmrLevel = newParams.asmrLevel.coerceIn(0f, 1f),
            asmrCloseness = newParams.asmrCloseness.coerceIn(0f, 1f),
            motionEnergy = newParams.motionEnergy.coerceIn(0f, 1f),
            sceneLevel = newParams.sceneLevel.coerceIn(0f, 1f),
            sceneOpenness = newParams.sceneOpenness.coerceIn(0f, 1f),
            sceneDensity = newParams.sceneDensity.coerceIn(0f, 1f),
            ambientLightNorm = newParams.ambientLightNorm.coerceIn(0f, 1f)
        )
    }

    fun start(initialParams: SpatialAudioParams = params) {
        updateParams(initialParams)
        if (running) return
        running = true
        _isPlaying.value = true

        audioThread = Thread({
            runSynthesisLoop()
        }, "SpatialAuraAudioEngine").apply {
            priority = Thread.MAX_PRIORITY - 1
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        _isPlaying.value = false
        _liveAmplitude.value = 0f
        audioThread?.let { thread ->
            try {
                thread.join(350L)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        audioThread = null
    }

    private fun runSynthesisLoop() {
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferFrames * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running = false
            _isPlaying.value = false
            return
        }

        val pcmBuffer = ShortArray(bufferFrames * 2)
        val delayLeft = FloatArray(maxItdSamples + 1)
        val delayRight = FloatArray(maxItdSamples + 1)
        var delayIdx = 0

        // Harmonic & motion phases
        var phaseBase = 0.0
        var phaseFifth = 0.0
        var phaseOctave = 0.0
        var phaseBinaural = 0.0
        var phaseLfo = 0.0
        var orbitPhase = 0.0
        var sweepPhase = 0.0
        var brushPhase = 0.0
        var bowlPhase = 0.0
        var masterGain = 0.0

        // World scene synthesis phases & filters
        var sceneDriftPhase = 0.0
        var sceneWavePhase = 0.0
        var sceneRumblePhase = 0.0
        var scenePulseEnv = 0.0
        var scenePulsePhase = 0.0
        var scenePulseFreq = 58.0
        var sceneChimeEnv = 0.0
        var sceneChimePhase = 0.0
        var sceneChimeFreq = 880.0
        var sceneChimePan = 0.5
        var scenePassEnv = 0.0
        var scenePassPan = 0.0
        var scenePassDir = 1.0
        var sceneLpL = 0.0
        var sceneLpR = 0.0
        var sceneSubLp = 0.0
        var sceneEchoBufL = FloatArray(6615) // ~150 ms open-space delay
        var sceneEchoBufR = FloatArray(7938) // ~180 ms open-space delay
        var echoIdxL = 0
        var echoIdxR = 0

        // Noise & body filter states
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        var hpPrevL = 0.0
        var lpAsmrL = 0.0
        var lpAsmrR = 0.0
        var rearLpLeft = 0.0
        var rearLpRight = 0.0

        // Micro-event grain state (ASMR)
        var grainEnv = 0.0
        var grainPhase = 0.0
        var grainFreq = 2400.0
        var grainSlide = 0.0
        var grainPan = 0.5
        var grainDecay = 0.996

        val rng = Random(42)
        var lastHapticSign = 0
        val twoPi = 2.0 * PI

        try {
            track.play()
        } catch (_: Throwable) {
            track.release()
            running = false
            _isPlaying.value = false
            return
        }

        var frameCounter = 0

        while (running) {
            val p = params
            val baseFreq = p.frequencyHz.toDouble()
            val binaural = p.binauralOffsetHz.toDouble()
            val closenessBoost = if (p.isNearField) 1.0 else p.asmrCloseness.toDouble()
            val motionBoost = if (p.bodyPosture == BodyPosture.WALKING) {
                p.motionEnergy.toDouble() * 0.45
            } else {
                p.motionEnergy.toDouble() * 0.18
            }

            // Optional ambient light adaptation softens level & brightness gently in dim rooms
            val lightScale = if (p.adaptToAmbientLight) {
                (0.68 + p.ambientLightNorm.toDouble() * 0.36).coerceIn(0.65, 1.05)
            } else {
                1.0
            }
            val lightBrightness = if (p.adaptToAmbientLight) {
                (0.76 + p.ambientLightNorm.toDouble() * 0.28).coerceIn(0.72, 1.04)
            } else {
                1.0
            }

            val hasScene = p.scene != WorldScene.NONE && p.sceneLevel > 0.01f
            val droneScale = when {
                p.isNearField -> 0.48
                hasScene -> (0.64 - p.sceneLevel.toDouble() * 0.18).coerceAtLeast(0.32)
                else -> 0.95 - p.asmrLevel.toDouble() * 0.28
            }
            val targetGain = p.intensity.toDouble() * 0.46 * lightScale

            val (ratio2, ratio3, noiseAmt, shimmerAmt) = when (p.soundProfile) {
                AuraPalette.NEBULA -> ProfileSpec(1.498, 2.0, 0.06, 0.15)
                AuraPalette.SOLARIS -> ProfileSpec(1.2599, 1.498, 0.04, 0.18)
                AuraPalette.BOSQUE -> ProfileSpec(1.3348, 2.0, 0.14, 0.06)
                AuraPalette.AURORA -> ProfileSpec(1.1892, 1.498, 0.09, 0.22)
                AuraPalette.PULSO -> ProfileSpec(1.003, 0.5, 0.04, 0.09)
            }

            val distAtten = if (p.isNearField) {
                1.04
            } else {
                1.0 / (1.0 + (p.distanceMeters.toDouble() - 0.5) * 0.10)
            }

            var peakSample = 0.0
            var latestAzimuthDeg = 0f
            var latestSceneAzDeg = 0f
            var latestElevation = 0f
            var hapticTriggered = false
            val speedMult = 1.0 + motionBoost * 0.85

            val openness = p.sceneOpenness.toDouble()
            val density = p.sceneDensity.toDouble()
            val sceneGain = p.sceneLevel.toDouble() * 0.72 * (1.0 + motionBoost * 0.25)

            // Relative scene azimuth anchored in user's calibrated orientation frame
            val relSceneDeg = (((p.sceneAzimuthDeg - p.deviceHeadingDeg) % 360f) + 360f) % 360f
            val sceneRadBase = Math.toRadians(relSceneDeg.toDouble())

            for (i in 0 until bufferFrames) {
                masterGain += (targetGain - masterGain) * 0.0025

                // Body-zone vertical elevation (-1 feet .. +1 crown) coupled with device pitch
                sweepPhase += (0.14 * speedMult * twoPi) / sampleRate
                if (sweepPhase > twoPi) sweepPhase -= twoPi

                val baseElevation = when (p.bodyZone) {
                    BodyZone.CROWN -> 0.85
                    BodyZone.HANDS -> 0.15
                    BodyZone.FEET -> -0.85
                    BodyZone.BODY_SWEEP -> sin(sweepPhase) * 0.92
                }
                val pitchInfluence = (-p.devicePitchDeg / 90.0).coerceIn(-0.45, 0.45) * 0.35
                val elevation = (baseElevation + pitchInfluence).coerceIn(-1.0, 1.0)
                latestElevation = elevation.toFloat()

                // Azimuth 8D orbit for the body/harmonic layer
                val azRad = when (p.spatialMode) {
                    SpatialMode.ORBIT_8D -> {
                        orbitPhase += (p.orbitSpeed.toDouble() * 0.34 * speedMult * twoPi) / sampleRate
                        if (orbitPhase > twoPi) orbitPhase -= twoPi
                        orbitPhase
                    }
                    SpatialMode.PENDULUM -> {
                        orbitPhase += (p.orbitSpeed.toDouble() * 0.27 * speedMult * twoPi) / sampleRate
                        if (orbitPhase > twoPi) orbitPhase -= twoPi
                        sin(orbitPhase) * (PI * 0.48)
                    }
                    SpatialMode.ANCHORED -> {
                        val relDeg = ((p.anchorAzimuthDeg - p.deviceHeadingDeg) % 360f + 360f) % 360f
                        Math.toRadians(relDeg.toDouble())
                    }
                }
                latestAzimuthDeg = ((((Math.toDegrees(azRad) % 360.0) + 360.0) % 360.0)).toFloat()

                val sinAz = sin(azRad)
                val cosAz = cos(azRad)

                val currentSign = if (sinAz >= 0.0) 1 else -1
                if (p.hapticsEnabled && lastHapticSign != 0 && currentSign != lastHapticSign) {
                    hapticTriggered = true
                }
                lastHapticSign = currentSign

                val panSpread = 0.78 + closenessBoost * 0.22
                val panAngle = (sinAz * panSpread + 1.0) * 0.25 * PI
                val panL = cos(panAngle)
                val panR = sin(panAngle)

                val itdSamples = (sinAz * maxItdSamples * (0.65 + closenessBoost * 0.35)).toInt()
                val delaySamplesL = if (itdSamples > 0) itdSamples else 0
                val delaySamplesR = if (itdSamples < 0) -itdSamples else 0

                val rearFactor = ((1.0 - cosAz) * 0.5).coerceIn(0.0, 1.0)
                val elevAlpha = when {
                    elevation < 0.0 -> 0.22 + elevation * 0.14
                    else -> 0.22 + elevation * 0.28
                }
                val lpAlpha = ((elevAlpha - rearFactor * 0.14) * lightBrightness).coerceIn(0.06, 0.64)
                val feetWarmth = ((-elevation).coerceAtLeast(0.0)) * 0.20

                val lfoRate = if (p.bodyPosture == BodyPosture.LYING_DOWN) 0.16 else 0.22 * speedMult
                phaseLfo += (lfoRate * twoPi) / sampleRate
                if (phaseLfo > twoPi) phaseLfo -= twoPi
                val breath = 0.70 + 0.30 * sin(phaseLfo)

                phaseBase += (baseFreq * twoPi) / sampleRate
                phaseFifth += (baseFreq * ratio2 * twoPi) / sampleRate
                phaseOctave += (baseFreq * ratio3 * twoPi) / sampleRate
                phaseBinaural += ((baseFreq + binaural) * twoPi) / sampleRate
                if (phaseBase > twoPi) phaseBase -= twoPi
                if (phaseFifth > twoPi) phaseFifth -= twoPi
                if (phaseOctave > twoPi) phaseOctave -= twoPi
                if (phaseBinaural > twoPi) phaseBinaural -= twoPi

                val white = rng.nextDouble() * 2.0 - 1.0
                b0 = 0.997 * b0 + white * 0.029
                b1 = 0.985 * b1 + white * 0.032
                b2 = 0.950 * b2 + white * 0.048
                val pink = (b0 + b1 + b2) * 0.35
                val hpWhite = white - hpPrevL
                hpPrevL = white * 0.85

                val padCore = (
                    sin(phaseBase) * (0.50 + feetWarmth) +
                        sin(phaseFifth) * 0.26 +
                        sin(phaseOctave) * shimmerAmt * (0.55 + 0.45 * sin(phaseLfo * 1.7))
                    ) * droneScale

                // --- 1) BODY ASMR TEXTURE ---
                var asmrL = 0.0
                var asmrR = 0.0
                val asmrGain = p.asmrLevel.toDouble() * (0.65 + closenessBoost * 0.45) * (1.0 + motionBoost * 0.45)

                if (p.asmrTexture != AsmrTexture.NONE && asmrGain > 0.01) {
                    when (p.asmrTexture) {
                        AsmrTexture.SAND_BRUSH -> {
                            brushPhase += (0.36 * speedMult * twoPi) / sampleRate
                            if (brushPhase > twoPi) brushPhase -= twoPi
                            val stroke = (sin(brushPhase) * 0.5 + 0.5)
                            val brushEnv = stroke * stroke
                            val brushSnd = (pink * 0.9 + hpWhite * 0.22) * brushEnv * 0.95
                            asmrL = brushSnd * (0.55 + 0.45 * cos(brushPhase))
                            asmrR = brushSnd * (0.55 + 0.45 * sin(brushPhase))
                        }

                        AsmrTexture.CLOSE_RAIN -> {
                            val rainBed = (pink * 0.65 + hpWhite * 0.16) * 0.68
                            if (grainEnv < 0.002 && rng.nextDouble() < 0.00055 * (1.0 + motionBoost)) {
                                grainEnv = 0.35 + rng.nextDouble() * 0.45
                                grainFreq = 900.0 + rng.nextDouble() * 1900.0
                                grainSlide = 1.00018
                                grainPan = rng.nextDouble()
                                grainDecay = 0.9965
                            }
                            grainEnv *= grainDecay
                            grainPhase += (grainFreq * twoPi) / sampleRate
                            grainFreq = (grainFreq * grainSlide).coerceAtMost(4200.0)
                            val drop = sin(grainPhase) * grainEnv * 0.42
                            asmrL = rainBed + drop * (1.0 - grainPan)
                            asmrR = rainBed + drop * grainPan
                        }

                        AsmrTexture.BREATH_WIND -> {
                            brushPhase += (0.16 * twoPi) / sampleRate
                            if (brushPhase > twoPi) brushPhase -= twoPi
                            val inhale = (sin(brushPhase) * 0.5 + 0.5)
                            val airy = (pink * 0.95 + hpWhite * 0.08) * (0.20 + inhale * 0.85)
                            lpAsmrL += 0.10 * (airy - lpAsmrL)
                            asmrL = lpAsmrL * 0.92
                            asmrR = lpAsmrL * 0.88 + hpWhite * inhale * 0.05
                        }

                        AsmrTexture.DRY_LEAVES -> {
                            if (grainEnv < 0.002 && rng.nextDouble() < 0.00095 * (1.0 + motionBoost * 1.4)) {
                                grainEnv = 0.30 + rng.nextDouble() * 0.55
                                grainPan = rng.nextDouble()
                                grainDecay = 0.992 + rng.nextDouble() * 0.004
                            }
                            grainEnv *= grainDecay
                            val crackle = hpWhite * grainEnv * 0.65
                            asmrL = crackle * (1.0 - grainPan) + pink * 0.18
                            asmrR = crackle * grainPan + pink * 0.18
                        }

                        AsmrTexture.QUARTZ_SPARKS -> {
                            if (grainEnv < 0.002 && rng.nextDouble() < 0.00042 * (1.0 + motionBoost)) {
                                grainEnv = 0.25 + rng.nextDouble() * 0.35
                                grainFreq = 2600.0 + rng.nextDouble() * 3400.0
                                grainSlide = 0.99994
                                grainPan = rng.nextDouble()
                                grainDecay = 0.9986
                            }
                            grainEnv *= grainDecay
                            grainPhase += (grainFreq * twoPi) / sampleRate
                            grainFreq = (grainFreq * grainSlide).coerceAtLeast(1800.0)
                            val spark = (sin(grainPhase) + 0.35 * sin(grainPhase * 1.5)) * grainEnv * 0.26
                            asmrL = spark * (1.0 - grainPan)
                            asmrR = spark * grainPan
                        }

                        AsmrTexture.GLASS_DROPS -> {
                            if (grainEnv < 0.002 && rng.nextDouble() < 0.00038 * (1.0 + motionBoost)) {
                                grainEnv = 0.42 + rng.nextDouble() * 0.38
                                grainFreq = 780.0 + rng.nextDouble() * 1400.0
                                grainSlide = 1.00009
                                grainPan = rng.nextDouble()
                                grainDecay = 0.9988
                            }
                            grainEnv *= grainDecay
                            grainPhase += (grainFreq * twoPi) / sampleRate
                            grainFreq = (grainFreq * grainSlide).coerceAtMost(3200.0)
                            val glass = sin(grainPhase) * grainEnv * 0.30
                            asmrL = glass * (1.0 - grainPan)
                            asmrR = glass * grainPan
                        }

                        AsmrTexture.SINGING_BOWL -> {
                            bowlPhase += (baseFreq * 2.756 * twoPi) / sampleRate
                            if (bowlPhase > twoPi) bowlPhase -= twoPi
                            brushPhase += (0.28 * twoPi) / sampleRate
                            if (brushPhase > twoPi) brushPhase -= twoPi
                            val swell = 0.45 + 0.55 * sin(brushPhase)
                            val bowl = (sin(bowlPhase) * 0.24 + sin(phaseBase * 2.0) * 0.22) * swell
                            asmrL = bowl * 0.95
                            asmrR = bowl * 0.85 + sin(bowlPhase * 1.004) * 0.08 * swell
                        }

                        AsmrTexture.NONE -> Unit
                    }

                    lpAsmrL += (0.48 + elevation * 0.14).coerceIn(0.22, 0.72) * (asmrL - lpAsmrL)
                    lpAsmrR += (0.48 + elevation * 0.14).coerceIn(0.22, 0.72) * (asmrR - lpAsmrR)
                    asmrL = lpAsmrL * asmrGain
                    asmrR = lpAsmrR * asmrGain
                }

                // Body layer stereo mix through ITD + elevation filter
                val rawBodyL = (padCore * 0.72 + sin(phaseBase) * 0.14 * droneScale + pink * noiseAmt * droneScale) * breath + asmrL
                val rawBodyR = (padCore * 0.72 + sin(phaseBinaural) * 0.14 * droneScale + pink * noiseAmt * droneScale) * breath + asmrR

                delayLeft[delayIdx] = rawBodyL.toFloat()
                delayRight[delayIdx] = rawBodyR.toFloat()
                val readIdxL = (delayIdx - delaySamplesL + delayLeft.size) % delayLeft.size
                val readIdxR = (delayIdx - delaySamplesR + delayRight.size) % delayRight.size
                delayIdx = (delayIdx + 1) % delayLeft.size

                var bodyOutL = delayLeft[readIdxL].toDouble() * panL * distAtten
                var bodyOutR = delayRight[readIdxR].toDouble() * panR * distAtten
                rearLpLeft += lpAlpha * (bodyOutL - rearLpLeft)
                rearLpRight += lpAlpha * (bodyOutR - rearLpRight)
                bodyOutL = rearLpLeft
                bodyOutR = rearLpRight

                // --- 2) PROCEDURAL WORLD-SCENE LAYER (flows, openness, density) ---
                var scL = 0.0
                var scR = 0.0
                if (hasScene) {
                    sceneDriftPhase += ((0.06 + density * 0.09) * twoPi) / sampleRate
                    sceneWavePhase += ((0.11 + (1.0 - openness) * 0.12) * twoPi) / sampleRate
                    if (sceneDriftPhase > twoPi) sceneDriftPhase -= twoPi
                    if (sceneWavePhase > twoPi) sceneWavePhase -= twoPi

                    val liveSceneRad = sceneRadBase + sin(sceneDriftPhase) * (0.18 + openness * 0.25)
                    latestSceneAzDeg = ((((Math.toDegrees(liveSceneRad) % 360.0) + 360.0) % 360.0)).toFloat()
                    val scSin = sin(liveSceneRad)
                    val scPanAngle = (scSin * (0.55 + openness * 0.42) + 1.0) * 0.25 * PI
                    val scPanL = cos(scPanAngle)
                    val scPanR = sin(scPanAngle)

                    // Smooth passing traffic / wind gust envelope
                    if (scenePassEnv < 0.004 && rng.nextDouble() < (0.000018 + density * 0.00008)) {
                        scenePassEnv = 0.72 + rng.nextDouble() * 0.35
                        scenePassDir = if (rng.nextBoolean()) 1.0 else -1.0
                        scenePassPan = -scenePassDir
                    }
                    scenePassEnv *= 0.99982
                    scenePassPan = (scenePassPan + scenePassDir * (0.000022 + density * 0.000028)).coerceIn(-1.0, 1.0)
                    val passAngle = (scenePassPan + 1.0) * 0.25 * PI

                    sceneSubLp += 0.028 * (pink - sceneSubLp)

                    when (p.scene) {
                        WorldScene.TOKYO_CROSSING -> {
                            // Wet street rain bed + sweeping night traffic + gentle crosswalk chimes
                            val streetWash = pink * (0.38 + density * 0.30) + hpWhite * (0.07 + openness * 0.06)
                            val carSweep = (pink * 0.75 + sceneSubLp * 0.85) * scenePassEnv * (0.55 + density * 0.45)

                            if (sceneChimeEnv < 0.002 && rng.nextDouble() < 0.00006 + density * 0.00016) {
                                sceneChimeEnv = 0.24 + rng.nextDouble() * 0.20
                                sceneChimeFreq = when (rng.nextInt(4)) {
                                    0 -> 784.0
                                    1 -> 987.7
                                    2 -> 1174.7
                                    else -> 1318.5
                                }
                                sceneChimePan = rng.nextDouble()
                            }
                            sceneChimeEnv *= 0.99945
                            sceneChimePhase += (sceneChimeFreq * twoPi) / sampleRate
                            if (sceneChimePhase > twoPi) sceneChimePhase -= twoPi
                            val chime = sin(sceneChimePhase) * sceneChimeEnv * 0.22

                            scL = streetWash * scPanL * 0.9 + carSweep * cos(passAngle) + chime * (1.0 - sceneChimePan)
                            scR = streetWash * scPanR * 0.9 + carSweep * sin(passAngle) + chime * sceneChimePan
                        }

                        WorldScene.WALL_STREET -> {
                            // Dense architectural canyon hum + rapid subtle city pulse + passing flow
                            sceneRumblePhase += (64.0 * twoPi) / sampleRate
                            if (sceneRumblePhase > twoPi) sceneRumblePhase -= twoPi
                            val canyonBed = (sceneSubLp * (1.15 - openness * 0.4) + sin(sceneRumblePhase) * 0.16) * (0.7 + density * 0.35)
                            val passFlow = (pink * 0.82 + hpWhite * 0.06) * scenePassEnv * (0.6 + density * 0.5)

                            if (scenePulseEnv < 0.003 && rng.nextDouble() < 0.00008 + density * 0.00022) {
                                scenePulseEnv = 0.26 + rng.nextDouble() * 0.22
                                scenePulseFreq = 82.0 + rng.nextDouble() * 38.0
                            }
                            scenePulseEnv *= 0.9989
                            scenePulsePhase += (scenePulseFreq * twoPi) / sampleRate
                            if (scenePulsePhase > twoPi) scenePulsePhase -= twoPi
                            val cityPulse = sin(scenePulsePhase) * scenePulseEnv * 0.25

                            scL = canyonBed * (0.65 + 0.35 * scPanL) + passFlow * cos(passAngle) + cityPulse * scPanL
                            scR = canyonBed * (0.65 + 0.35 * scPanR) + passFlow * sin(passAngle) + cityPulse * scPanR
                        }

                        WorldScene.STATUE_LIBERTY -> {
                            // Wide harbor water lapping + expansive sea breeze + soft distant ferry fifth
                            val harborWave = (sin(sceneWavePhase) * 0.5 + 0.5)
                            val waterLap = (pink * 0.72 + sceneSubLp * 0.55) * (0.34 + harborWave * 0.62)
                            val seaBreeze = (pink * 0.32 + hpWhite * (0.09 + openness * 0.07)) * (0.45 + 0.55 * sin(sceneDriftPhase * 1.4))

                            sceneRumblePhase += (110.0 * twoPi) / sampleRate
                            if (sceneRumblePhase > twoPi) sceneRumblePhase -= twoPi
                            val distantHorn = (sin(sceneRumblePhase) * 0.7 + sin(sceneRumblePhase * 1.5) * 0.3) *
                                (0.04 + 0.07 * maxOf(0.0, sin(sceneDriftPhase - 1.2))) * (0.4 + density * 0.6)

                            scL = (waterLap * 0.7 + seaBreeze * scPanL) + distantHorn * scPanL
                            scR = (waterLap * 0.72 + seaBreeze * scPanR) + distantHorn * scPanR
                        }

                        WorldScene.TEOTIHUACAN -> {
                            // Monumental open-air wind + deep spaced ceremonial stone drum resonance
                            val windSwell = 0.35 + 0.65 * (sin(sceneWavePhase * 0.65) * 0.5 + 0.5)
                            val stoneWind = (pink * 0.68 + hpWhite * (0.06 + openness * 0.08)) * windSwell

                            if (scenePulseEnv < 0.002 && rng.nextDouble() < 0.000018 + density * 0.000045) {
                                scenePulseEnv = 0.52 + rng.nextDouble() * 0.25
                                scenePulseFreq = 52.0 + rng.nextDouble() * 14.0
                            }
                            scenePulseEnv *= 0.99962
                            scenePulsePhase += (scenePulseFreq * twoPi) / sampleRate
                            if (scenePulsePhase > twoPi) scenePulsePhase -= twoPi
                            val drum = sin(scenePulsePhase) * scenePulseEnv * 0.42

                            scL = stoneWind * (0.55 + 0.45 * scPanL) + drum * 0.85
                            scR = stoneWind * (0.55 + 0.45 * scPanR) + drum * 0.82
                        }

                        WorldScene.NONE -> Unit
                    }

                    // Openness filter & open-air stereo echo reflection
                    val sceneCutoff = (0.09 + openness * 0.46) * lightBrightness
                    sceneLpL += sceneCutoff.coerceIn(0.07, 0.68) * (scL - sceneLpL)
                    sceneLpR += sceneCutoff.coerceIn(0.07, 0.68) * (scR - sceneLpR)

                    val echoFb = (0.14 + openness * 0.42).coerceIn(0.12, 0.56)
                    val echoWet = (0.08 + openness * 0.34).coerceIn(0.06, 0.44)
                    val delayedL = sceneEchoBufL[echoIdxL].toDouble()
                    val delayedR = sceneEchoBufR[echoIdxR].toDouble()
                    sceneEchoBufL[echoIdxL] = (sceneLpL + delayedR * echoFb).toFloat().coerceIn(-1f, 1f)
                    sceneEchoBufR[echoIdxR] = (sceneLpR + delayedL * echoFb).toFloat().coerceIn(-1f, 1f)
                    echoIdxL = (echoIdxL + 1) % sceneEchoBufL.size
                    echoIdxR = (echoIdxR + 1) % sceneEchoBufR.size

                    scL = (sceneLpL + delayedL * echoWet) * sceneGain
                    scR = (sceneLpR + delayedR * echoWet) * sceneGain
                } else {
                    latestSceneAzDeg = p.sceneAzimuthDeg
                }

                val mixL = (bodyOutL + scL) * masterGain
                val mixR = (bodyOutR + scR) * masterGain
                val sampleL = (mixL.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                val sampleR = (mixR.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                pcmBuffer[i * 2] = sampleL
                pcmBuffer[i * 2 + 1] = sampleR

                val amp = maxOf(abs(mixL), abs(mixR))
                if (amp > peakSample) peakSample = amp
            }

            try {
                track.write(pcmBuffer, 0, pcmBuffer.size)
            } catch (_: Throwable) {
                break
            }

            if (hapticTriggered) {
                _liveHapticPulse.value = _liveHapticPulse.value + 1
            }

            frameCounter++
            if (frameCounter % 2 == 0) {
                _liveAzimuthDeg.value = latestAzimuthDeg
                _liveSceneAzimuthDeg.value = latestSceneAzDeg
                _liveElevation.value = latestElevation
                _liveAmplitude.value = (peakSample * 2.8).coerceIn(0.0, 1.0).toFloat()
            }
        }

        try {
            track.stop()
        } catch (_: Throwable) {
            // Safe ignore
        }
        track.release()
        _isPlaying.value = false
        _liveAmplitude.value = 0f
    }

    private data class ProfileSpec(
        val ratio2: Double,
        val ratio3: Double,
        val noiseAmt: Double,
        val shimmerAmt: Double
    )
}
