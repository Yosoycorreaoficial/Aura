package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SpatialAudioParams
import com.example.audio.SpatialAuraAudioEngine
import com.example.audio.SpatialHapticsController
import com.example.audio.SpatialOrientationTracker
import com.example.data.AuraRepository
import com.example.model.AsmrTexture
import com.example.model.AuraDemoPresets
import com.example.model.AuraDraft
import com.example.model.AuraPalette
import com.example.model.AuraWave
import com.example.model.BodyPosture
import com.example.model.BodyZone
import com.example.model.ReceivedAura
import com.example.model.SavedAura
import com.example.model.SpatialMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorldScene
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class AuraViewModel(
    private val repository: AuraRepository,
    val currentUserId: String,
    private val audioEngine: SpatialAuraAudioEngine,
    private val orientationTracker: SpatialOrientationTracker,
    private val hapticsController: SpatialHapticsController
) : ViewModel() {

    val publicAurasState: StateFlow<UiState<List<AuraWave>>> =
        repository.observePublicAuras(currentUserId)
            .map<List<AuraWave>, UiState<List<AuraWave>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToError(error, "No se pudieron cargar las auras de la comunidad.")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val myAurasState: StateFlow<UiState<List<AuraWave>>> =
        repository.observeMyAuras(currentUserId)
            .map<List<AuraWave>, UiState<List<AuraWave>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToError(error, "No se pudieron cargar tus auras.")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val savedAurasState: StateFlow<UiState<List<SavedAura>>> =
        repository.observeSavedAuras(currentUserId)
            .map<List<SavedAura>, UiState<List<SavedAura>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToError(error, "No se pudieron cargar tus guardadas.")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val receivedAurasState: StateFlow<UiState<List<ReceivedAura>>> =
        repository.observeReceivedAuras(currentUserId)
            .map<List<ReceivedAura>, UiState<List<ReceivedAura>>> { UiState.Success(it) }
            .catch { error -> emit(unwrapToError(error, "No se pudieron cargar tus portales recibidos.")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val resonatedIds: StateFlow<Set<String>> =
        repository.observeResonatedIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    val userProfile: StateFlow<UserProfile?> =
        repository.observeUserProfile(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )

    private val _selectedVibeFilter = MutableStateFlow<AuraPalette?>(null)
    val selectedVibeFilter: StateFlow<AuraPalette?> = _selectedVibeFilter.asStateFlow()

    private val _draft = MutableStateFlow(AuraDraft())
    val draft: StateFlow<AuraDraft> = _draft.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _activePlayerAura = MutableStateFlow<AuraWave?>(null)
    val activePlayerAura: StateFlow<AuraWave?> = _activePlayerAura.asStateFlow()

    private val _qrDialogAura = MutableStateFlow<AuraWave?>(null)
    val qrDialogAura: StateFlow<AuraWave?> = _qrDialogAura.asStateFlow()

    private val _isScannerOpen = MutableStateFlow(false)
    val isScannerOpen: StateFlow<Boolean> = _isScannerOpen.asStateFlow()

    private val _isResolvingPortal = MutableStateFlow(false)
    val isResolvingPortal: StateFlow<Boolean> = _isResolvingPortal.asStateFlow()

    private val _isStudioPreviewing = MutableStateFlow(false)
    val isStudioPreviewing: StateFlow<Boolean> = _isStudioPreviewing.asStateFlow()

    private val _isSensorEnabled = MutableStateFlow(orientationTracker.isSensorAvailable)
    val isSensorEnabled: StateFlow<Boolean> = _isSensorEnabled.asStateFlow()

    val isAudioPlaying: StateFlow<Boolean> = audioEngine.isPlaying
    val liveAzimuthDeg: StateFlow<Float> = audioEngine.liveAzimuthDeg
    val liveSceneAzimuthDeg: StateFlow<Float> = audioEngine.liveSceneAzimuthDeg
    val liveElevation: StateFlow<Float> = audioEngine.liveElevation
    val liveAmplitude: StateFlow<Float> = audioEngine.liveAmplitude
    val deviceHeadingDeg: StateFlow<Float> = orientationTracker.headingDeg
    val devicePitchDeg: StateFlow<Float> = orientationTracker.pitchDeg
    val motionEnergy: StateFlow<Float> = orientationTracker.motionEnergy
    val isNearField: StateFlow<Boolean> = orientationTracker.isNearField
    val ambientLightLux: StateFlow<Float> = orientationTracker.ambientLightLux
    val suggestedPosture: StateFlow<BodyPosture> = orientationTracker.suggestedPosture

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    val isSensorAvailable: Boolean
        get() = orientationTracker.isSensorAvailable

    val hasLightSensor: Boolean
        get() = orientationTracker.hasLightSensor

    init {
        viewModelScope.launch { repository.ensureUserProfile() }
        if (orientationTracker.isSensorAvailable) {
            orientationTracker.start()
        }
        viewModelScope.launch {
            orientationTracker.headingDeg.collect { if (_isSensorEnabled.value) pushActiveAudioParams() }
        }
        viewModelScope.launch {
            orientationTracker.pitchDeg.collect { if (_isSensorEnabled.value) pushActiveAudioParams() }
        }
        viewModelScope.launch {
            orientationTracker.motionEnergy.collect { if (_isSensorEnabled.value) pushActiveAudioParams() }
        }
        viewModelScope.launch {
            orientationTracker.isNearField.collect { if (_isSensorEnabled.value) pushActiveAudioParams() }
        }
        viewModelScope.launch {
            orientationTracker.ambientLightNorm.collect { if (_draft.value.adaptToAmbientLight) pushActiveAudioParams() }
        }
        viewModelScope.launch {
            var lastSeen = 0
            audioEngine.liveHapticPulse.collect { count ->
                if (count > lastSeen && audioEngine.isPlaying.value) {
                    lastSeen = count
                    val active = _activePlayerAura.value
                    val hapticsOn = active?.hapticsEnabled ?: _draft.value.hapticsEnabled
                    val intensity = active?.intensity?.toFloat() ?: _draft.value.intensity
                    if (hapticsOn) {
                        hapticsController.pulseWaveCrest(intensity)
                    }
                }
            }
        }
    }

    fun selectVibeFilter(palette: AuraPalette?) {
        _selectedVibeFilter.value = palette
    }

    fun updateDraft(transform: (AuraDraft) -> AuraDraft) {
        _draft.update(transform)
        if (_isStudioPreviewing.value && _activePlayerAura.value == null) {
            pushActiveAudioParams()
        }
    }

    fun selectSceneInStudio(scene: WorldScene) {
        updateDraft { it.withScene(scene) }
    }

    fun exploreRandomFlow() {
        val scene = WorldScene.playablePlaces[Random.nextInt(WorldScene.playablePlaces.size)]
        val textures = AsmrTexture.entries.filter { it != AsmrTexture.NONE }
        val asmr = textures[Random.nextInt(textures.size)]
        val zone = BodyZone.entries[Random.nextInt(BodyZone.entries.size)]
        val az = Random.nextInt(0, 360).toFloat()
        val rad = Math.toRadians(az.toDouble())
        updateDraft { current ->
            current.withScene(scene).copy(
                asmrTexture = asmr,
                asmrLevel = (0.35f + Random.nextFloat() * 0.45f),
                sceneOpenness = (0.25f + Random.nextFloat() * 0.70f),
                sceneDensity = (0.25f + Random.nextFloat() * 0.70f),
                sceneAzimuthDeg = az,
                sceneAnchorX = (0.5f + sin(rad).toFloat() * 0.28f).coerceIn(0.18f, 0.82f),
                sceneAnchorY = (0.45f - cos(rad).toFloat() * 0.22f).coerceIn(0.20f, 0.72f),
                bodyZone = zone,
                anchorY = zone.anchorYNorm,
                spatialMode = SpatialMode.entries[Random.nextInt(SpatialMode.entries.size)]
            )
        }
        _feedback.tryEmit("Flujo exploratorio: ${scene.shortLabel} + ${asmr.shortLabel}")
    }

    fun calibrateFrontHere() {
        if (!orientationTracker.isSensorAvailable) {
            _feedback.tryEmit("Tu dispositivo no incluye sensores de orientación.")
            return
        }
        orientationTracker.calibrateFrontHere()
        _isSensorEnabled.value = true
        pushActiveAudioParams()
        _feedback.tryEmit("Frente calibrado hacia donde miras ahora.")
    }

    fun toggleStudioPreview() {
        if (_isStudioPreviewing.value && _activePlayerAura.value == null) {
            _isStudioPreviewing.value = false
            audioEngine.stop()
        } else {
            _activePlayerAura.value = null
            _isStudioPreviewing.value = true
            audioEngine.start(buildParamsFromDraft())
        }
    }

    fun stopAudio() {
        _isStudioPreviewing.value = false
        audioEngine.stop()
    }

    fun openPlayer(aura: AuraWave) {
        _isStudioPreviewing.value = false
        _isScannerOpen.value = false
        _activePlayerAura.value = aura
        audioEngine.start(buildParamsFromAura(aura))
    }

    fun openSavedAura(auraId: String) {
        val preset = AuraDemoPresets.allInteractivePresets.firstOrNull { it.id == auraId }
        if (preset != null) {
            openPlayer(preset)
            return
        }
        viewModelScope.launch {
            repository.getAuraById(auraId)
                .onSuccess { aura ->
                    if (aura != null) openPlayer(aura)
                    else _feedback.emit("Esta atmósfera ya no está disponible.")
                }
                .onFailure { _feedback.emit("No pudimos abrir el aura seleccionada.") }
        }
    }

    fun openQrDialog(aura: AuraWave) {
        _qrDialogAura.value = aura
    }

    fun closeQrDialog() {
        _qrDialogAura.value = null
    }

    fun openQrScanner() {
        _isScannerOpen.value = true
    }

    fun closeQrScanner() {
        _isScannerOpen.value = false
    }

    fun resolvePortalCode(rawValue: String) {
        if (_isResolvingPortal.value) return
        val clean = rawValue.trim().uppercase()
        if (clean.isBlank()) return

        val presetMatch = AuraDemoPresets.allInteractivePresets.firstOrNull {
            val code = it.portalCode.orEmpty()
            code.isNotBlank() && clean.contains(code)
        }
        if (presetMatch != null) {
            _isScannerOpen.value = false
            openPlayer(presetMatch)
            _feedback.tryEmit("Escenario cargado: ${presetMatch.title}")
            return
        }

        _isResolvingPortal.value = true
        viewModelScope.launch {
            repository.findPublicAuraByPortalCode(rawValue)
                .onSuccess { aura ->
                    if (aura != null) {
                        repository.recordReceivedAura(aura, "Recibida mediante portal QR")
                        _isScannerOpen.value = false
                        openPlayer(aura)
                        _feedback.emit("Portal desbloqueado: ${aura.title}")
                    } else {
                        _feedback.emit("No encontramos ningún portal público con ese código.")
                    }
                }
                .onFailure {
                    _feedback.emit("Código inválido o sin conexión.")
                }
            _isResolvingPortal.value = false
        }
    }

    fun closePlayer() {
        _activePlayerAura.value = null
        audioEngine.stop()
    }

    fun togglePlayerPlayback() {
        val aura = _activePlayerAura.value ?: return
        if (audioEngine.isPlaying.value) {
            audioEngine.stop()
        } else {
            audioEngine.start(buildParamsFromAura(aura))
        }
    }

    fun updatePlayerSpatialTuning(
        distanceMeters: Float? = null,
        orbitSpeed: Float? = null,
        spatialMode: SpatialMode? = null,
        azimuthDeg: Float? = null,
        bodyZone: BodyZone? = null,
        bodyPosture: BodyPosture? = null,
        asmrLevel: Float? = null,
        hapticsEnabled: Boolean? = null,
        sceneLevel: Float? = null,
        sceneOpenness: Float? = null,
        sceneDensity: Float? = null,
        sceneAzimuthDeg: Float? = null
    ) {
        val current = _activePlayerAura.value ?: return
        val updated = current.copy(
            distanceMeters = (distanceMeters ?: current.distanceMeters.toFloat()).toDouble().coerceIn(0.5, 12.0),
            orbitSpeed = (orbitSpeed ?: current.orbitSpeed.toFloat()).toDouble().coerceIn(0.1, 2.0),
            spatialMode = (spatialMode ?: current.spatialModeEnum()).name,
            azimuthDeg = ((azimuthDeg ?: current.azimuthDeg.toFloat()).toDouble() % 360.0 + 360.0) % 360.0,
            bodyZone = (bodyZone ?: current.bodyZoneEnum()).name,
            bodyPosture = (bodyPosture ?: current.bodyPostureEnum()).name,
            asmrLevel = (asmrLevel ?: current.asmrLevel.toFloat()).toDouble().coerceIn(0.0, 1.0),
            hapticsEnabled = hapticsEnabled ?: current.hapticsEnabled,
            sceneLevel = (sceneLevel ?: current.sceneLevel.toFloat()).toDouble().coerceIn(0.0, 1.0),
            sceneOpenness = (sceneOpenness ?: current.sceneOpenness.toFloat()).toDouble().coerceIn(0.0, 1.0),
            sceneDensity = (sceneDensity ?: current.sceneDensity.toFloat()).toDouble().coerceIn(0.0, 1.0),
            sceneAzimuthDeg = ((sceneAzimuthDeg ?: current.sceneAzimuthDeg.toFloat()).toDouble() % 360.0 + 360.0) % 360.0
        )
        _activePlayerAura.value = updated
        if (audioEngine.isPlaying.value) {
            audioEngine.updateParams(buildParamsFromAura(updated))
        }
    }

    fun toggleSensorTracking() {
        if (!orientationTracker.isSensorAvailable) {
            _feedback.tryEmit("Tu dispositivo no incluye sensores de orientación.")
            return
        }
        val next = !_isSensorEnabled.value
        _isSensorEnabled.value = next
        if (next) orientationTracker.start() else orientationTracker.stop()
        pushActiveAudioParams()
    }

    fun publishDraft(onPublished: () -> Unit) {
        val currentDraft = _draft.value
        if (currentDraft.title.trim().length < 2) {
            _feedback.tryEmit("Pon un título de al menos 2 caracteres a tu portal.")
            return
        }
        if (_isPublishing.value) return
        _isPublishing.value = true
        viewModelScope.launch {
            repository.publishAura(currentDraft)
                .onSuccess { createdAura ->
                    _draft.update {
                        it.copy(title = "", description = "", locationLabel = "", portalHint = "", remixedFromId = null)
                    }
                    _feedback.emit(
                        if (currentDraft.visibility.name == "PUBLIC") {
                            "Portal QR creado: ${createdAura.portalCode}"
                        } else {
                            "Aura guardada en tu espacio privado"
                        }
                    )
                    if (currentDraft.visibility.name == "PUBLIC") {
                        _qrDialogAura.value = createdAura
                    }
                    onPublished()
                }
                .onFailure { error ->
                    _feedback.emit(error.localizedMessage ?: "No pudimos publicar tu aura.")
                }
            _isPublishing.value = false
        }
    }

    fun toggleResonance(aura: AuraWave) {
        if (aura.ownerId == "demo") {
            _feedback.tryEmit("Este es un escenario base. Remézclalo para publicarlo.")
            return
        }
        val currentlyResonated = resonatedIds.value.contains(aura.id)
        viewModelScope.launch {
            repository.toggleResonance(aura, currentlyResonated)
                .onSuccess {
                    if (_activePlayerAura.value?.id == aura.id) {
                        val nextCount = if (currentlyResonated) {
                            (aura.resonanceCount - 1L).coerceAtLeast(0L)
                        } else {
                            aura.resonanceCount + 1L
                        }
                        _activePlayerAura.update { it?.copy(resonanceCount = nextCount) }
                    }
                }
                .onFailure { _feedback.emit("No pudimos actualizar la resonancia.") }
        }
    }

    fun toggleSaved(aura: AuraWave, currentlySaved: Boolean) {
        if (aura.ownerId == "demo") {
            loadAuraIntoStudio(aura)
            _feedback.tryEmit("Escenario cargado en el Estudio para personalizarlo.")
            return
        }
        viewModelScope.launch {
            repository.toggleSaved(aura, currentlySaved)
                .onSuccess {
                    _feedback.emit(if (currentlySaved) "Quitada de guardadas" else "Guardada en tu espacio")
                }
                .onFailure { _feedback.emit("No pudimos actualizar tus guardadas.") }
        }
    }

    fun toggleVisibility(aura: AuraWave) {
        viewModelScope.launch {
            repository.toggleVisibility(aura)
                .onSuccess { _feedback.emit("Visibilidad actualizada") }
                .onFailure { _feedback.emit("No se pudo cambiar la visibilidad.") }
        }
    }

    fun deleteAura(auraId: String) {
        viewModelScope.launch {
            repository.deleteAura(auraId)
                .onSuccess {
                    if (_activePlayerAura.value?.id == auraId) closePlayer()
                    _feedback.emit("Aura eliminada")
                }
                .onFailure { _feedback.emit("No se pudo eliminar el aura.") }
        }
    }

    fun loadAuraIntoStudio(aura: AuraWave) {
        _activePlayerAura.value = null
        val zone = aura.bodyZoneEnum()
        val scene = aura.sceneEnum()
        val rad = Math.toRadians(aura.sceneAzimuthDeg)
        _draft.value = AuraDraft(
            title = "",
            description = aura.description,
            locationLabel = aura.locationLabel.orEmpty(),
            portalHint = aura.portalHint.orEmpty(),
            palette = aura.paletteEnum(),
            soundProfile = aura.soundProfileEnum(),
            spatialMode = aura.spatialModeEnum(),
            visibility = aura.visibilityEnum(),
            frequencyHz = aura.frequencyHz.toInt(),
            binauralOffsetHz = aura.binauralOffsetHz.toFloat(),
            orbitSpeed = aura.orbitSpeed.toFloat(),
            intensity = aura.intensity.toFloat(),
            ringCount = aura.ringCount.toInt(),
            azimuthDeg = aura.azimuthDeg.toFloat(),
            distanceMeters = aura.distanceMeters.toFloat(),
            anchorY = zone.anchorYNorm,
            asmrTexture = aura.asmrTextureEnum(),
            asmrLevel = aura.asmrLevel.toFloat().let { if (it <= 0f) 0.50f else it },
            asmrCloseness = aura.asmrCloseness.toFloat().let { if (it <= 0f) 0.72f else it },
            bodyPosture = aura.bodyPostureEnum(),
            bodyZone = zone,
            hapticsEnabled = aura.hapticsEnabled,
            scene = scene,
            sceneLevel = aura.sceneLevel.toFloat(),
            sceneOpenness = aura.sceneOpenness.toFloat(),
            sceneDensity = aura.sceneDensity.toFloat(),
            sceneAzimuthDeg = aura.sceneAzimuthDeg.toFloat(),
            sceneAnchorX = (0.5f + sin(rad).toFloat() * 0.28f).coerceIn(0.18f, 0.82f),
            sceneAnchorY = (0.45f - cos(rad).toFloat() * 0.22f).coerceIn(0.20f, 0.72f),
            remixedFromId = aura.id.takeIf { aura.ownerId != "demo" && it.isNotBlank() }
        )
        _isStudioPreviewing.value = true
        audioEngine.start(buildParamsFromDraft())
    }

    fun prepareSignOut() {
        audioEngine.stop()
        orientationTracker.stop()
    }

    private fun pushActiveAudioParams() {
        val activeAura = _activePlayerAura.value
        if (activeAura != null) {
            audioEngine.updateParams(buildParamsFromAura(activeAura))
        } else if (_isStudioPreviewing.value) {
            audioEngine.updateParams(buildParamsFromDraft())
        }
    }

    private fun buildParamsFromDraft(): SpatialAudioParams {
        val d = _draft.value
        val useSensors = _isSensorEnabled.value
        return SpatialAudioParams(
            soundProfile = d.soundProfile,
            frequencyHz = d.frequencyHz,
            binauralOffsetHz = d.binauralOffsetHz,
            spatialMode = d.spatialMode,
            orbitSpeed = d.orbitSpeed,
            intensity = d.intensity,
            anchorAzimuthDeg = d.azimuthDeg,
            distanceMeters = d.distanceMeters,
            deviceHeadingDeg = if (useSensors) orientationTracker.headingDeg.value else 0f,
            devicePitchDeg = if (useSensors) orientationTracker.pitchDeg.value else 0f,
            motionEnergy = if (useSensors) orientationTracker.motionEnergy.value else 0f,
            isNearField = useSensors && orientationTracker.isNearField.value,
            asmrTexture = d.asmrTexture,
            asmrLevel = d.asmrLevel,
            asmrCloseness = d.asmrCloseness,
            bodyPosture = d.bodyPosture,
            bodyZone = d.bodyZone,
            hapticsEnabled = d.hapticsEnabled,
            scene = d.scene,
            sceneLevel = d.sceneLevel,
            sceneOpenness = d.sceneOpenness,
            sceneDensity = d.sceneDensity,
            sceneAzimuthDeg = d.sceneAzimuthDeg,
            adaptToAmbientLight = d.adaptToAmbientLight,
            ambientLightNorm = orientationTracker.ambientLightNorm.value
        )
    }

    private fun buildParamsFromAura(aura: AuraWave): SpatialAudioParams {
        val useSensors = _isSensorEnabled.value
        return SpatialAudioParams(
            soundProfile = aura.soundProfileEnum(),
            frequencyHz = aura.frequencyHz.toInt(),
            binauralOffsetHz = aura.binauralOffsetHz.toFloat(),
            spatialMode = aura.spatialModeEnum(),
            orbitSpeed = aura.orbitSpeed.toFloat(),
            intensity = aura.intensity.toFloat(),
            anchorAzimuthDeg = aura.azimuthDeg.toFloat(),
            distanceMeters = aura.distanceMeters.toFloat(),
            deviceHeadingDeg = if (useSensors) orientationTracker.headingDeg.value else 0f,
            devicePitchDeg = if (useSensors) orientationTracker.pitchDeg.value else 0f,
            motionEnergy = if (useSensors) orientationTracker.motionEnergy.value else 0f,
            isNearField = useSensors && orientationTracker.isNearField.value,
            asmrTexture = aura.asmrTextureEnum(),
            asmrLevel = aura.asmrLevel.toFloat(),
            asmrCloseness = aura.asmrCloseness.toFloat(),
            bodyPosture = aura.bodyPostureEnum(),
            bodyZone = aura.bodyZoneEnum(),
            hapticsEnabled = aura.hapticsEnabled,
            scene = aura.sceneEnum(),
            sceneLevel = aura.sceneLevel.toFloat(),
            sceneOpenness = aura.sceneOpenness.toFloat(),
            sceneDensity = aura.sceneDensity.toFloat(),
            sceneAzimuthDeg = aura.sceneAzimuthDeg.toFloat()
        )
    }

    private fun unwrapToError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error", rootError)
        return UiState.Error(rootError.message ?: fallback)
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
        orientationTracker.stop()
    }

    private companion object {
        const val TAG = "AuraVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
