package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCoral
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraMagenta
import com.example.ui.theme.AuraViolet
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.random.Random

enum class AuraPalette(
    val displayName: String,
    val vibeLabel: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    @DrawableRes val coverArtRes: Int,
    val defaultFrequencyHz: Int
) {
    NEBULA(
        displayName = "Nébula",
        vibeLabel = "Calma",
        primaryColor = AuraCyan,
        secondaryColor = AuraViolet,
        glowColor = Color(0xFF1D4E89),
        coverArtRes = R.drawable.img_aura_nebula_1797806981023,
        defaultFrequencyHz = 432
    ),
    SOLARIS(
        displayName = "Solaris",
        vibeLabel = "Foco",
        primaryColor = AuraAmber,
        secondaryColor = AuraCoral,
        glowColor = Color(0xFF7B3E19),
        coverArtRes = R.drawable.img_aura_solaris_1797806979701,
        defaultFrequencyHz = 528
    ),
    BOSQUE(
        displayName = "Bosque",
        vibeLabel = "Bosque",
        primaryColor = AuraEmerald,
        secondaryColor = AuraCyan,
        glowColor = Color(0xFF114B3F),
        coverArtRes = R.drawable.img_aura_bosque_1797806982021,
        defaultFrequencyHz = 396
    ),
    AURORA(
        displayName = "Aurora",
        vibeLabel = "Sueño",
        primaryColor = AuraMagenta,
        secondaryColor = AuraViolet,
        glowColor = Color(0xFF4D1E5B),
        coverArtRes = R.drawable.img_aura_nebula_1797806981023,
        defaultFrequencyHz = 639
    ),
    PULSO(
        displayName = "Pulso",
        vibeLabel = "Pulso",
        primaryColor = AuraViolet,
        secondaryColor = AuraMagenta,
        glowColor = Color(0xFF2B1C5C),
        coverArtRes = R.drawable.img_aura_solaris_1797806979701,
        defaultFrequencyHz = 174
    );

    companion object {
        fun fromRaw(raw: String?): AuraPalette =
            entries.firstOrNull { it.name == raw } ?: NEBULA
    }
}

enum class AsmrFamily(val displayName: String) {
    NONE("Sin capa"),
    ORGANIC("Orgánica"),
    CRYSTALLINE("Cristalina")
}

enum class AsmrTexture(
    val displayName: String,
    val shortLabel: String,
    val family: AsmrFamily,
    val description: String
) {
    NONE("Sin ASMR", "Pura", AsmrFamily.NONE, "Solo onda armónica 8D"),
    SAND_BRUSH("Arena suave", "Arena", AsmrFamily.ORGANIC, "Roce rítmico y cálido cerca de las palmas"),
    CLOSE_RAIN("Lluvia cercana", "Lluvia", AsmrFamily.ORGANIC, "Cortina fina y gotas suaves al oído"),
    BREATH_WIND("Brisa / aire", "Brisa", AsmrFamily.ORGANIC, "Inhalación lenta y aire envolvente"),
    DRY_LEAVES("Hojas secas", "Hojas", AsmrFamily.ORGANIC, "Crujido delicado disperso en 360°"),
    QUARTZ_SPARKS("Chispas de cuarzo", "Cuarzo", AsmrFamily.CRYSTALLINE, "Destellos agudos y etéreos alrededor"),
    GLASS_DROPS("Gotas de cristal", "Cristal", AsmrFamily.CRYSTALLINE, "Microgotas resonantes en estéreo"),
    SINGING_BOWL("Cuenco etéreo", "Cuenco", AsmrFamily.CRYSTALLINE, "Armónicos metálicos lentos y envolventes");

    companion object {
        val organicEntries: List<AsmrTexture> = entries.filter { it.family == AsmrFamily.ORGANIC }
        val crystallineEntries: List<AsmrTexture> = entries.filter { it.family == AsmrFamily.CRYSTALLINE }

        fun fromRaw(raw: String?): AsmrTexture =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class BodyPosture(
    val displayName: String,
    val hint: String,
    val defaultZone: BodyZone
) {
    LYING_DOWN("Acostado", "Cama o suelo", BodyZone.CROWN),
    RECLINING("Recostado", "Sillón o sofá", BodyZone.HANDS),
    WALKING("Caminando", "En movimiento", BodyZone.BODY_SWEEP);

    companion object {
        fun fromRaw(raw: String?): BodyPosture =
            entries.firstOrNull { it.name == raw } ?: RECLINING
    }
}

enum class BodyZone(
    val displayName: String,
    val shortLabel: String,
    val targetElevation: Float,
    val anchorYNorm: Float,
    val effectHint: String
) {
    CROWN("Corona / Cabeza", "Cabeza", 0.85f, 0.28f, "Aire brillante rodeando la cabeza"),
    HANDS("Palmas / Manos", "Manos", 0.15f, 0.48f, "ASMR íntimo y pulso táctil cercano"),
    FEET("Pies / Base", "Pies", -0.85f, 0.68f, "Calidez grave descendiendo hacia los pies"),
    BODY_SWEEP("Barrido corporal", "Barrido", 0.0f, 0.46f, "Recorre de pies a cabeza en oleadas");

    companion object {
        fun fromRaw(raw: String?): BodyZone =
            entries.firstOrNull { it.name == raw } ?: CROWN
    }
}

enum class SpatialMode(val displayName: String, val shortLabel: String) {
    ORBIT_8D("Órbita 8D", "8D 360°"),
    PENDULUM("Péndulo", "Péndulo"),
    ANCHORED("Anclada en espacio", "Anclada");

    companion object {
        fun fromRaw(raw: String?): SpatialMode =
            entries.firstOrNull { it.name == raw } ?: ORBIT_8D
    }
}

enum class AuraVisibility(val displayName: String) {
    PUBLIC("Pública"),
    PRIVATE("Privada");

    companion object {
        fun fromRaw(raw: String?): AuraVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val bio: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuraWave(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val title: String = "",
    val description: String = "",
    val palette: String = AuraPalette.NEBULA.name,
    val soundProfile: String = AuraPalette.NEBULA.name,
    val spatialMode: String = SpatialMode.ORBIT_8D.name,
    val visibility: String = AuraVisibility.PUBLIC.name,
    val frequencyHz: Long = 432L,
    val binauralOffsetHz: Double = 6.0,
    val orbitSpeed: Double = 0.55,
    val intensity: Double = 0.80,
    val ringCount: Long = 6L,
    val azimuthDeg: Double = 0.0,
    val distanceMeters: Double = 2.4,
    val locationLabel: String? = null,
    val asmrTexture: String = AsmrTexture.NONE.name,
    val asmrLevel: Double = 0.0,
    val asmrCloseness: Double = 0.65,
    val bodyPosture: String = BodyPosture.RECLINING.name,
    val bodyZone: String = BodyZone.CROWN.name,
    val hapticsEnabled: Boolean = false,
    val portalCode: String? = null,
    val remixedFromId: String? = null,
    val resonanceCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun paletteEnum(): AuraPalette = AuraPalette.fromRaw(palette)
    fun soundProfileEnum(): AuraPalette = AuraPalette.fromRaw(soundProfile)
    fun spatialModeEnum(): SpatialMode = SpatialMode.fromRaw(spatialMode)
    fun visibilityEnum(): AuraVisibility = AuraVisibility.fromRaw(visibility)
    fun asmrTextureEnum(): AsmrTexture = AsmrTexture.fromRaw(asmrTexture)
    fun bodyPostureEnum(): BodyPosture = BodyPosture.fromRaw(bodyPosture)
    fun bodyZoneEnum(): BodyZone = BodyZone.fromRaw(bodyZone)
}

@Keep
@IgnoreExtraProperties
data class SavedAura(
    @DocumentId val id: String = "",
    val auraId: String = "",
    val title: String = "",
    val authorName: String = "",
    val palette: String = AuraPalette.NEBULA.name,
    val frequencyHz: Long = 432L,
    val spatialMode: String = SpatialMode.ORBIT_8D.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun paletteEnum(): AuraPalette = AuraPalette.fromRaw(palette)
    fun spatialModeEnum(): SpatialMode = SpatialMode.fromRaw(spatialMode)
}

@Keep
@IgnoreExtraProperties
data class ReceivedAura(
    @DocumentId val id: String = "",
    val auraId: String = "",
    val portalCode: String? = null,
    val title: String = "",
    val authorName: String = "",
    val palette: String = AuraPalette.NEBULA.name,
    val frequencyHz: Long = 432L,
    val asmrTexture: String? = null,
    val bodyPosture: String? = null,
    val bodyZone: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun paletteEnum(): AuraPalette = AuraPalette.fromRaw(palette)
    fun asmrTextureEnum(): AsmrTexture = AsmrTexture.fromRaw(asmrTexture)
    fun bodyPostureEnum(): BodyPosture = BodyPosture.fromRaw(bodyPosture)
    fun bodyZoneEnum(): BodyZone = BodyZone.fromRaw(bodyZone)
}

@Keep
@IgnoreExtraProperties
data class AuraResonance(
    @DocumentId val id: String = "",
    val auraId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AuraDraft(
    val title: String = "",
    val description: String = "",
    val locationLabel: String = "",
    val palette: AuraPalette = AuraPalette.NEBULA,
    val soundProfile: AuraPalette = AuraPalette.NEBULA,
    val spatialMode: SpatialMode = SpatialMode.ORBIT_8D,
    val visibility: AuraVisibility = AuraVisibility.PUBLIC,
    val frequencyHz: Int = 432,
    val binauralOffsetHz: Float = 6.0f,
    val orbitSpeed: Float = 0.55f,
    val intensity: Float = 0.80f,
    val ringCount: Int = 6,
    val azimuthDeg: Float = 0f,
    val distanceMeters: Float = 2.0f,
    val anchorX: Float = 0.5f,
    val anchorY: Float = 0.44f,
    val asmrTexture: AsmrTexture = AsmrTexture.SAND_BRUSH,
    val asmrLevel: Float = 0.58f,
    val asmrCloseness: Float = 0.72f,
    val bodyPosture: BodyPosture = BodyPosture.RECLINING,
    val bodyZone: BodyZone = BodyZone.HANDS,
    val hapticsEnabled: Boolean = true,
    val remixedFromId: String? = null
)

object PortalCodeGenerator {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(): String {
        val body = buildString {
            repeat(6) {
                append(ALPHABET[Random.nextInt(ALPHABET.length)])
            }
        }
        return "OA-$body"
    }

    fun extractCode(raw: String): String? {
        val trimmed = raw.trim().uppercase()
        val fromUri = if (trimmed.contains("ONDAAURA://AURA/")) {
            trimmed.substringAfter("ONDAAURA://AURA/").substringBefore("?").substringBefore("/")
        } else {
            trimmed
        }
        val clean = fromUri.filter { it.isLetterOrDigit() || it == '-' }
        return clean.takeIf { it.length in 4..16 }
    }

    fun toDeepLink(portalCode: String): String = "ondaaura://aura/${portalCode.uppercase()}"
}

/**
 * Curated interactive ASMR + hypersensory starter demos covering BOTH Organic & Crystalline families.
 * Always clearly labeled as editable demos so users can feel posture, elevation, and ASMR immediately.
 */
object AuraDemoPresets {
    val all: List<AuraWave> = listOf(
        AuraWave(
            id = "demo_sand_hands",
            ownerId = "demo",
            authorName = "Demo · Orgánica",
            title = "Seda de Arena en Palmas",
            description = "Roce táctil cercano para sentir el pulso en las manos mientras te recuestas en un sillón.",
            palette = AuraPalette.SOLARIS.name,
            soundProfile = AuraPalette.SOLARIS.name,
            spatialMode = SpatialMode.PENDULUM.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = 432L,
            binauralOffsetHz = 5.5,
            orbitSpeed = 0.45,
            intensity = 0.85,
            ringCount = 6L,
            distanceMeters = 1.1,
            asmrTexture = AsmrTexture.SAND_BRUSH.name,
            asmrLevel = 0.72,
            asmrCloseness = 0.90,
            bodyPosture = BodyPosture.RECLINING.name,
            bodyZone = BodyZone.HANDS.name,
            hapticsEnabled = true,
            portalCode = "OA-ARENA1"
        ),
        AuraWave(
            id = "demo_rain_crown",
            ownerId = "demo",
            authorName = "Demo · Orgánica",
            title = "Lluvia sobre la Corona",
            description = "Gotas íntimas rodeando suavemente la cabeza en posición acostada para descansar.",
            palette = AuraPalette.BOSQUE.name,
            soundProfile = AuraPalette.BOSQUE.name,
            spatialMode = SpatialMode.ORBIT_8D.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = 396L,
            binauralOffsetHz = 4.0,
            orbitSpeed = 0.35,
            intensity = 0.78,
            ringCount = 7L,
            distanceMeters = 1.4,
            asmrTexture = AsmrTexture.CLOSE_RAIN.name,
            asmrLevel = 0.76,
            asmrCloseness = 0.86,
            bodyPosture = BodyPosture.LYING_DOWN.name,
            bodyZone = BodyZone.CROWN.name,
            hapticsEnabled = false,
            portalCode = "OA-LLUVIA"
        ),
        AuraWave(
            id = "demo_quartz_walk",
            ownerId = "demo",
            authorName = "Demo · Cristalina",
            title = "Chispas de Cuarzo 360°",
            description = "Destellos cristalinos en barrido corporal que responden al ritmo de tu caminata.",
            palette = AuraPalette.NEBULA.name,
            soundProfile = AuraPalette.NEBULA.name,
            spatialMode = SpatialMode.ORBIT_8D.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = 528L,
            binauralOffsetHz = 10.0,
            orbitSpeed = 0.78,
            intensity = 0.82,
            ringCount = 8L,
            distanceMeters = 1.8,
            asmrTexture = AsmrTexture.QUARTZ_SPARKS.name,
            asmrLevel = 0.68,
            asmrCloseness = 0.74,
            bodyPosture = BodyPosture.WALKING.name,
            bodyZone = BodyZone.BODY_SWEEP.name,
            hapticsEnabled = true,
            portalCode = "OA-CUARZO"
        ),
        AuraWave(
            id = "demo_bowl_feet",
            ownerId = "demo",
            authorName = "Demo · Cristalina",
            title = "Cuenco hacia los Pies",
            description = "Resonancia metálica cálida que desciende lentamente hacia los pies para enraizar el cuerpo.",
            palette = AuraPalette.PULSO.name,
            soundProfile = AuraPalette.PULSO.name,
            spatialMode = SpatialMode.PENDULUM.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = 174L,
            binauralOffsetHz = 3.5,
            orbitSpeed = 0.28,
            intensity = 0.86,
            ringCount = 5L,
            distanceMeters = 2.6,
            asmrTexture = AsmrTexture.SINGING_BOWL.name,
            asmrLevel = 0.65,
            asmrCloseness = 0.68,
            bodyPosture = BodyPosture.LYING_DOWN.name,
            bodyZone = BodyZone.FEET.name,
            hapticsEnabled = true,
            portalCode = "OA-CUENCO"
        )
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
