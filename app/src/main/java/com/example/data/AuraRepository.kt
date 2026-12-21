package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AuraDraft
import com.example.model.AuraResonance
import com.example.model.AuraVisibility
import com.example.model.AuraWave
import com.example.model.PortalCodeGenerator
import com.example.model.ReceivedAura
import com.example.model.SavedAura
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AuraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de usar Firestore.")
    }

    fun observePublicAuras(currentUserId: String): Flow<List<AuraWave>> =
        db.collection("auras")
            .whereEqualTo("visibility", AuraVisibility.PUBLIC.name)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AuraWave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfStillSignedIn(error, currentUserId, OperationType.LIST, "auras")
                throw error
            }

    fun observeMyAuras(currentUserId: String): Flow<List<AuraWave>> =
        db.collection("auras")
            .whereEqualTo("ownerId", currentUserId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AuraWave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfStillSignedIn(error, currentUserId, OperationType.LIST, "auras")
                throw error
            }

    fun observeSavedAuras(currentUserId: String): Flow<List<SavedAura>> =
        db.collection("users").document(currentUserId).collection("saved_auras")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SavedAura::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfStillSignedIn(
                    error,
                    currentUserId,
                    OperationType.LIST,
                    "users/$currentUserId/saved_auras"
                )
                throw error
            }

    fun observeReceivedAuras(currentUserId: String): Flow<List<ReceivedAura>> =
        db.collection("users").document(currentUserId).collection("received_auras")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReceivedAura::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logIfStillSignedIn(
                    error,
                    currentUserId,
                    OperationType.LIST,
                    "users/$currentUserId/received_auras"
                )
                throw error
            }

    fun observeResonatedIds(currentUserId: String): Flow<Set<String>> =
        db.collection("users").document(currentUserId).collection("resonances")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AuraResonance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.auraId.ifBlank { it.id } }
                    .filter { it.isNotBlank() }
                    .toSet()
            }
            .catch { error ->
                logIfStillSignedIn(
                    error,
                    currentUserId,
                    OperationType.LIST,
                    "users/$currentUserId/resonances"
                )
                throw error
            }

    fun observeUserProfile(currentUserId: String): Flow<UserProfile?> = flow {
        val path = "users/$currentUserId"
        emitAll(
            db.collection("users").document(currentUserId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logIfStillSignedIn(error, currentUserId, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Usuario no autenticado"))
            val uid = user.uid
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snapshot = ref.get().await()
            val safeName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Explorador")
                .take(60)
            val safePhoto = user.photoUrl?.toString()?.take(600)

            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "bio" to "Explorando ondas ASMR y portales híbridos QR",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishAura(draft: AuraDraft): Result<AuraWave> {
        var docPath = "auras"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Inicia sesión con Google para publicar."))
            val uid = user.uid
            val title = draft.title.trim().take(60)
            if (title.length < 2) {
                return Result.failure(IllegalArgumentException("Escribe un nombre de al menos 2 caracteres."))
            }
            val description = draft.description.trim().take(280)
            val authorName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Creador").take(60)
            val authorPhoto = user.photoUrl?.toString()?.take(600)
            val location = draft.locationLabel.trim().take(60).takeIf { it.isNotEmpty() }
            val portalCode = PortalCodeGenerator.generate()

            val docRef = db.collection("auras").document()
            docPath = docRef.path

            val portalHint = draft.portalHint.trim().take(120).takeIf { it.isNotEmpty() }
            val payload = mapOf(
                "ownerId" to uid,
                "authorName" to authorName,
                "authorPhotoUrl" to authorPhoto,
                "title" to title,
                "description" to description,
                "palette" to draft.palette.name,
                "soundProfile" to draft.soundProfile.name,
                "spatialMode" to draft.spatialMode.name,
                "visibility" to draft.visibility.name,
                "frequencyHz" to draft.frequencyHz.coerceIn(100, 963).toLong(),
                "binauralOffsetHz" to draft.binauralOffsetHz.toDouble().coerceIn(0.0, 40.0),
                "orbitSpeed" to draft.orbitSpeed.toDouble().coerceIn(0.1, 2.0),
                "intensity" to draft.intensity.toDouble().coerceIn(0.2, 1.0),
                "ringCount" to draft.ringCount.coerceIn(3, 10).toLong(),
                "azimuthDeg" to ((draft.azimuthDeg.toDouble() % 360.0) + 360.0) % 360.0,
                "distanceMeters" to draft.distanceMeters.toDouble().coerceIn(0.5, 12.0),
                "locationLabel" to location,
                "asmrTexture" to draft.asmrTexture.name,
                "asmrLevel" to draft.asmrLevel.toDouble().coerceIn(0.0, 1.0),
                "asmrCloseness" to draft.asmrCloseness.toDouble().coerceIn(0.0, 1.0),
                "bodyPosture" to draft.bodyPosture.name,
                "bodyZone" to draft.bodyZone.name,
                "hapticsEnabled" to draft.hapticsEnabled,
                "sceneId" to draft.scene.name,
                "sceneLevel" to draft.sceneLevel.toDouble().coerceIn(0.0, 1.0),
                "sceneOpenness" to draft.sceneOpenness.toDouble().coerceIn(0.0, 1.0),
                "sceneDensity" to draft.sceneDensity.toDouble().coerceIn(0.0, 1.0),
                "sceneAzimuthDeg" to ((draft.sceneAzimuthDeg.toDouble() % 360.0) + 360.0) % 360.0,
                "portalHint" to portalHint,
                "portalCode" to portalCode,
                "remixedFromId" to draft.remixedFromId?.takeIf { it.isNotBlank() },
                "resonanceCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            val created = AuraWave(
                id = docRef.id,
                ownerId = uid,
                authorName = authorName,
                authorPhotoUrl = authorPhoto,
                title = title,
                description = description,
                palette = draft.palette.name,
                soundProfile = draft.soundProfile.name,
                spatialMode = draft.spatialMode.name,
                visibility = draft.visibility.name,
                frequencyHz = draft.frequencyHz.coerceIn(100, 963).toLong(),
                binauralOffsetHz = draft.binauralOffsetHz.toDouble().coerceIn(0.0, 40.0),
                orbitSpeed = draft.orbitSpeed.toDouble().coerceIn(0.1, 2.0),
                intensity = draft.intensity.toDouble().coerceIn(0.2, 1.0),
                ringCount = draft.ringCount.coerceIn(3, 10).toLong(),
                azimuthDeg = ((draft.azimuthDeg.toDouble() % 360.0) + 360.0) % 360.0,
                distanceMeters = draft.distanceMeters.toDouble().coerceIn(0.5, 12.0),
                locationLabel = location,
                asmrTexture = draft.asmrTexture.name,
                asmrLevel = draft.asmrLevel.toDouble().coerceIn(0.0, 1.0),
                asmrCloseness = draft.asmrCloseness.toDouble().coerceIn(0.0, 1.0),
                bodyPosture = draft.bodyPosture.name,
                bodyZone = draft.bodyZone.name,
                hapticsEnabled = draft.hapticsEnabled,
                sceneId = draft.scene.name,
                sceneLevel = draft.sceneLevel.toDouble().coerceIn(0.0, 1.0),
                sceneOpenness = draft.sceneOpenness.toDouble().coerceIn(0.0, 1.0),
                sceneDensity = draft.sceneDensity.toDouble().coerceIn(0.0, 1.0),
                sceneAzimuthDeg = ((draft.sceneAzimuthDeg.toDouble() % 360.0) + 360.0) % 360.0,
                portalHint = portalHint,
                portalCode = portalCode,
                remixedFromId = draft.remixedFromId
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun findPublicAuraByPortalCode(rawCode: String): Result<AuraWave?> {
        val code = PortalCodeGenerator.extractCode(rawCode)
            ?: return Result.failure(IllegalArgumentException("Código de portal inválido."))
        return try {
            requireUserId()
            // Query aligned with allow list: visibility == PUBLIC
            val snap = db.collection("auras")
                .whereEqualTo("visibility", AuraVisibility.PUBLIC.name)
                .whereEqualTo("portalCode", code)
                .limit(1)
                .get()
                .await()
            val aura = snap.documents.firstOrNull()?.toObject(
                AuraWave::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(aura)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "auras")
            Result.failure(e)
        }
    }

    suspend fun recordReceivedAura(aura: AuraWave, note: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid
        var docPath = "users/${uid ?: "unauthenticated"}/received_auras/${aura.id}"
        return try {
            val authedUid = requireUserId()
            if (aura.id.isBlank() || aura.ownerId == "demo") return Result.success(Unit)
            val ref = db.collection("users").document(authedUid)
                .collection("received_auras").document(aura.id)
            docPath = ref.path
            val payload = mapOf(
                "auraId" to aura.id,
                "portalCode" to aura.portalCode?.takeIf { it.isNotBlank() },
                "title" to aura.title.take(60).ifBlank { "Portal de aura" },
                "authorName" to aura.authorName.take(60).ifBlank { "Creador" },
                "palette" to aura.paletteEnum().name,
                "frequencyHz" to aura.frequencyHz.coerceIn(100L, 963L),
                "asmrTexture" to aura.asmrTextureEnum().name,
                "bodyPosture" to aura.bodyPostureEnum().name,
                "bodyZone" to aura.bodyZoneEnum().name,
                "sceneId" to aura.sceneEnum().name,
                "note" to note?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleVisibility(aura: AuraWave): Result<Unit> {
        var docPath = "auras/${aura.id}"
        return try {
            val uid = requireUserId()
            check(aura.ownerId == uid) { "Solo el creador puede cambiar la visibilidad." }
            require(aura.id.isNotBlank()) { "ID de aura inválido." }
            val next = if (aura.visibilityEnum() == AuraVisibility.PUBLIC) {
                AuraVisibility.PRIVATE.name
            } else {
                AuraVisibility.PUBLIC.name
            }
            val ref = db.collection("auras").document(aura.id)
            docPath = ref.path
            ref.update(
                mapOf(
                    "visibility" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAura(auraId: String): Result<Unit> {
        var docPath = "auras/$auraId"
        return try {
            requireUserId()
            require(auraId.isNotBlank()) { "ID de aura inválido." }
            val ref = db.collection("auras").document(auraId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleResonance(aura: AuraWave, currentlyResonated: Boolean): Result<Unit> {
        var docPath = "auras/${aura.id}"
        return try {
            val uid = requireUserId()
            if (aura.ownerId == "demo") return Result.success(Unit)
            require(aura.id.isNotBlank()) { "ID de aura inválido." }
            if (aura.visibilityEnum() != AuraVisibility.PUBLIC) {
                return Result.failure(IllegalStateException("Solo puedes resonar con auras públicas."))
            }

            val auraRef = db.collection("auras").document(aura.id)
            val markerRef = db.collection("users").document(uid).collection("resonances").document(aura.id)
            docPath = auraRef.path

            val delta = if (currentlyResonated) {
                if (aura.resonanceCount <= 0L) 0L else -1L
            } else {
                1L
            }

            val batch = db.batch()
            if (currentlyResonated) {
                batch.delete(markerRef)
            } else {
                batch.set(
                    markerRef,
                    mapOf(
                        "auraId" to aura.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (delta != 0L) {
                batch.update(
                    auraRef,
                    mapOf(
                        "resonanceCount" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSaved(aura: AuraWave, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        var docPath = "users/${uid ?: "unauthenticated"}/saved_auras/${aura.id}"
        return try {
            val authedUid = requireUserId()
            if (aura.ownerId == "demo") return Result.success(Unit)
            require(aura.id.isNotBlank()) { "ID de aura inválido." }
            val ref = db.collection("users").document(authedUid)
                .collection("saved_auras").document(aura.id)
            docPath = ref.path
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "auraId" to aura.id,
                        "title" to aura.title.take(60).ifBlank { "Onda de aura" },
                        "authorName" to aura.authorName.take(60).ifBlank { "Creador" },
                        "palette" to aura.paletteEnum().name,
                        "frequencyHz" to aura.frequencyHz.coerceIn(100L, 963L),
                        "spatialMode" to aura.spatialModeEnum().name,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun getAuraById(auraId: String): Result<AuraWave?> {
        var docPath = "auras/$auraId"
        return try {
            requireUserId()
            require(auraId.isNotBlank())
            val ref = db.collection("auras").document(auraId)
            docPath = ref.path
            val snap = ref.get().await()
            val aura = if (snap.exists()) {
                snap.toObject(AuraWave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(aura)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    private fun logIfStillSignedIn(
        error: Throwable,
        expectedUid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: (error as? Exception)
        if (rootError != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(rootError, operationType, path)
        }
    }
}
