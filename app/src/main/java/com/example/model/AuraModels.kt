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
        vibeLabel = "Pulso",
        primaryColor = AuraAmber,
        secondaryColor = AuraCoral,
        glowColor = Color(0xFF7B3E19),
        coverArtRes = R.drawable.img_aura_solaris_1797806979701,
        defaultFrequencyHz = 528
    ),
    BOSQUE(
        displayName = "Bosque",
        vibeLabel = "Natural",
        primaryColor = AuraEmerald,
        secondaryColor = AuraCyan,
        glowColor = Color(0xFF114B3F),
        coverArtRes = R.drawable.img_aura_bosque_1797806982021,
        defaultFrequencyHz = 396
    ),
    AURORA(
        displayName = "Aurora",
        vibeLabel = "Nocturna",
        primaryColor = AuraMagenta,
        secondaryColor = AuraViolet,
        glowColor = Color(0xFF4D1E5B),
        coverArtRes = R.drawable.img_aura_nebula_1797806981023,
        defaultFrequencyHz = 639
    ),
    PULSO(
        displayName = "Pulso",
        vibeLabel = "Grave",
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

/**
 * Iconic place-based acoustic environments ("gemelos sonoros" procedurales) modeled as
 * interwoven dynamics and spatial flows: openness, density, cadence, and directionality.
 */
enum class WorldScene(
    val displayName: String,
    val shortLabel: String,
    val cityLabel: String,
    val flowSummary: String,
    @DrawableRes val coverArtRes: Int?,
    val defaultPalette: AuraPalette,
    val defaultFrequencyHz: Int,
    val defaultBinauralOffsetHz: Float,
    val defaultOrbitSpeed: Float,
    val defaultDistanceMeters: Float,
    val defaultOpenness: Float,
    val defaultDensity: Float,
    val defaultSceneLevel: Float,
    val defaultSceneAzimuthDeg: Float,
    val defaultAsmr: AsmrTexture,
    val defaultPosture: BodyPosture,
    val defaultZone: BodyZone,
    val defaultSpatialMode: SpatialMode,
    val defaultPortalHint: String
) {
    NONE(
        displayName = "Lienzo libre",
        shortLabel = "Libre",
        cityLabel = "Espacio propio",
        flowSummary = "Sin capa de escenario base",
        coverArtRes = null,
        defaultPalette = AuraPalette.NEBULA,
        defaultFrequencyHz = 432,
        defaultBinauralOffsetHz = 6.0f,
        defaultOrbitSpeed = 0.55f,
        defaultDistanceMeters = 2.0f,
        defaultOpenness = 0.55f,
        defaultDensity = 0.45f,
        defaultSceneLevel = 0.0f,
        defaultSceneAzimuthDeg = 0f,
        defaultAsmr = AsmrTexture.BREATH_WIND,
        defaultPosture = BodyPosture.RECLINING,
        defaultZone = BodyZone.HANDS,
        defaultSpatialMode = SpatialMode.ORBIT_8D,
        defaultPortalHint = "Usa auriculares y toca el radar para situar las capas."
    ),
    TOKYO_CROSSING(
        displayName = "Calles de Tokio",
        shortLabel = "Tokio",
        cityLabel = "Shibuya · Noche",
        flowSummary = "Tránsito fluido, lluvia fina y destellos de cruce peatonal",
        coverArtRes = R.drawable.img_scene_tokyo_1797822300823,
        defaultPalette = AuraPalette.AURORA,
        defaultFrequencyHz = 528,
        defaultBinauralOffsetHz = 10.0f,
        defaultOrbitSpeed = 0.85f,
        defaultDistanceMeters = 1.6f,
        defaultOpenness = 0.42f,
        defaultDensity = 0.86f,
        defaultSceneLevel = 0.78f,
        defaultSceneAzimuthDeg = 20f,
        defaultAsmr = AsmrTexture.CLOSE_RAIN,
        defaultPosture = BodyPosture.WALKING,
        defaultZone = BodyZone.BODY_SWEEP,
        defaultSpatialMode = SpatialMode.ORBIT_8D,
        defaultPortalHint = "Caminando o frente a una ventana nocturna · usa auriculares."
    ),
    WALL_STREET(
        displayName = "Wall Street",
        shortLabel = "Wall St",
        cityLabel = "Manhattan · Hora pico",
        flowSummary = "Cañón urbano denso, pulso grave y oleadas de actividad",
        coverArtRes = R.drawable.img_scene_wallstreet_1797822301565,
        defaultPalette = AuraPalette.SOLARIS,
        defaultFrequencyHz = 174,
        defaultBinauralOffsetHz = 14.0f,
        defaultOrbitSpeed = 1.05f,
        defaultDistanceMeters = 1.4f,
        defaultOpenness = 0.22f,
        defaultDensity = 0.90f,
        defaultSceneLevel = 0.82f,
        defaultSceneAzimuthDeg = 335f,
        defaultAsmr = AsmrTexture.QUARTZ_SPARKS,
        defaultPosture = BodyPosture.WALKING,
        defaultZone = BodyZone.FEET,
        defaultSpatialMode = SpatialMode.PENDULUM,
        defaultPortalHint = "Pruébala de pie o caminando en una avenida concurrida."
    ),
    STATUE_LIBERTY(
        displayName = "Estatua de la Libertad",
        shortLabel = "Libertad",
        cityLabel = "Bahía de NY · Atardecer",
        flowSummary = "Horizonte abierto, brisa marina y oleaje suave en la bahía",
        coverArtRes = R.drawable.img_scene_liberty_1797822301804,
        defaultPalette = AuraPalette.NEBULA,
        defaultFrequencyHz = 432,
        defaultBinauralOffsetHz = 5.0f,
        defaultOrbitSpeed = 0.36f,
        defaultDistanceMeters = 4.2f,
        defaultOpenness = 0.92f,
        defaultDensity = 0.38f,
        defaultSceneLevel = 0.76f,
        defaultSceneAzimuthDeg = 0f,
        defaultAsmr = AsmrTexture.BREATH_WIND,
        defaultPosture = BodyPosture.RECLINING,
        defaultZone = BodyZone.CROWN,
        defaultSpatialMode = SpatialMode.PENDULUM,
        defaultPortalHint = "Mira hacia un horizonte abierto o ventana al atardecer."
    ),
    TEOTIHUACAN(
        displayName = "Teotihuacán",
        shortLabel = "Teotihuacán",
        cityLabel = "Calzada de los Muertos · Ocaso",
        flowSummary = "Viento seco entre piedra abierta y pulso grave espaciado",
        coverArtRes = R.drawable.img_scene_teotihuacan_1797822302422,
        defaultPalette = AuraPalette.PULSO,
        defaultFrequencyHz = 396,
        defaultBinauralOffsetHz = 3.5f,
        defaultOrbitSpeed = 0.24f,
        defaultDistanceMeters = 5.8f,
        defaultOpenness = 0.96f,
        defaultDensity = 0.28f,
        defaultSceneLevel = 0.80f,
        defaultSceneAzimuthDeg = 180f,
        defaultAsmr = AsmrTexture.SINGING_BOWL,
        defaultPosture = BodyPosture.LYING_DOWN,
        defaultZone = BodyZone.BODY_SWEEP,
        defaultSpatialMode = SpatialMode.ORBIT_8D,
        defaultPortalHint = "Ideal acostado o en un espacio despejado mirando al frente."
    );

    companion object {
        val playablePlaces: List<WorldScene> = entries.filter { it != NONE }

        fun fromRaw(raw: String?): WorldScene =
            entries.firstOrNull { it.name == raw } ?: NONE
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
    NONE("Sin ASMR", "Pura", AsmrFamily.NONE, "Solo onda armónica y escenario"),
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
    val sceneId: String? = null,
    val sceneLevel: Double = 0.0,
    val sceneOpenness: Double = 0.55,
    val sceneDensity: Double = 0.55,
    val sceneAzimuthDeg: Double = 0.0,
    val portalHint: String? = null,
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
    fun sceneEnum(): WorldScene = WorldScene.fromRaw(sceneId)

    @DrawableRes
    fun resolvedCoverArtRes(): Int = sceneEnum().coverArtRes ?: paletteEnum().coverArtRes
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
    val sceneId: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun paletteEnum(): AuraPalette = AuraPalette.fromRaw(palette)
    fun asmrTextureEnum(): AsmrTexture = AsmrTexture.fromRaw(asmrTexture)
    fun bodyPostureEnum(): BodyPosture = BodyPosture.fromRaw(bodyPosture)
    fun bodyZoneEnum(): BodyZone = BodyZone.fromRaw(bodyZone)
    fun sceneEnum(): WorldScene = WorldScene.fromRaw(sceneId)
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
    val portalHint: String = "",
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
    val asmrTexture: AsmrTexture = AsmrTexture.BREATH_WIND,
    val asmrLevel: Float = 0.52f,
    val asmrCloseness: Float = 0.72f,
    val bodyPosture: BodyPosture = BodyPosture.RECLINING,
    val bodyZone: BodyZone = BodyZone.HANDS,
    val hapticsEnabled: Boolean = true,
    val scene: WorldScene = WorldScene.NONE,
    val sceneLevel: Float = 0.0f,
    val sceneOpenness: Float = 0.55f,
    val sceneDensity: Float = 0.55f,
    val sceneAzimuthDeg: Float = 0f,
    val sceneAnchorX: Float = 0.5f,
    val sceneAnchorY: Float = 0.30f,
    val adaptToAmbientLight: Boolean = false,
    val remixedFromId: String? = null
) {
    fun withScene(next: WorldScene): AuraDraft {
        if (next == WorldScene.NONE) {
            return copy(scene = WorldScene.NONE, sceneLevel = 0f)
        }
        val rad = Math.toRadians(next.defaultSceneAzimuthDeg.toDouble())
        val sx = (0.5f + kotlin.math.sin(rad).toFloat() * 0.28f).coerceIn(0.18f, 0.82f)
        val sy = (0.45f - kotlin.math.cos(rad).toFloat() * 0.22f).coerceIn(0.20f, 0.72f)
        return copy(
            scene = next,
            sceneLevel = next.defaultSceneLevel,
            sceneOpenness = next.defaultOpenness,
            sceneDensity = next.defaultDensity,
            sceneAzimuthDeg = next.defaultSceneAzimuthDeg,
            sceneAnchorX = sx,
            sceneAnchorY = sy,
            palette = next.defaultPalette,
            soundProfile = next.defaultPalette,
            frequencyHz = next.defaultFrequencyHz,
            binauralOffsetHz = next.defaultBinauralOffsetHz,
            orbitSpeed = next.defaultOrbitSpeed,
            distanceMeters = next.defaultDistanceMeters,
            asmrTexture = next.defaultAsmr,
            bodyPosture = next.defaultPosture,
            bodyZone = next.defaultZone,
            anchorY = next.defaultZone.anchorYNorm,
            spatialMode = next.defaultSpatialMode,
            locationLabel = locationLabel.ifBlank { next.cityLabel },
            portalHint = portalHint.ifBlank { next.defaultPortalHint }
        )
    }
}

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
 * Flagship procedural world scenarios ("gemelos sonoros") ready to listen, anchor in physical space,
 * remix in Studio v2, and share via QR portal.
 */
object WorldScenePresets {
    val all: List<AuraWave> = listOf(
        AuraWave(
            id = "scene_tokyo_crossing",
            ownerId = "demo",
            authorName = "Escenario · Aura",
            title = "Calles de Tokio",
            description = "Flujos urbanos nocturnos en Shibuya: lluvia fina sobre asfalto, oleadas de tránsito estéreo y destellos rítmicos.",
            palette = WorldScene.TOKYO_CROSSING.defaultPalette.name,
            soundProfile = WorldScene.TOKYO_CROSSING.defaultPalette.name,
            spatialMode = WorldScene.TOKYO_CROSSING.defaultSpatialMode.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = WorldScene.TOKYO_CROSSING.defaultFrequencyHz.toLong(),
            binauralOffsetHz = WorldScene.TOKYO_CROSSING.defaultBinauralOffsetHz.toDouble(),
            orbitSpeed = WorldScene.TOKYO_CROSSING.defaultOrbitSpeed.toDouble(),
            intensity = 0.84,
            ringCount = 8L,
            distanceMeters = WorldScene.TOKYO_CROSSING.defaultDistanceMeters.toDouble(),
            locationLabel = WorldScene.TOKYO_CROSSING.cityLabel,
            asmrTexture = WorldScene.TOKYO_CROSSING.defaultAsmr.name,
            asmrLevel = 0.48,
            asmrCloseness = 0.78,
            bodyPosture = WorldScene.TOKYO_CROSSING.defaultPosture.name,
            bodyZone = WorldScene.TOKYO_CROSSING.defaultZone.name,
            hapticsEnabled = true,
            sceneId = WorldScene.TOKYO_CROSSING.name,
            sceneLevel = WorldScene.TOKYO_CROSSING.defaultSceneLevel.toDouble(),
            sceneOpenness = WorldScene.TOKYO_CROSSING.defaultOpenness.toDouble(),
            sceneDensity = WorldScene.TOKYO_CROSSING.defaultDensity.toDouble(),
            sceneAzimuthDeg = WorldScene.TOKYO_CROSSING.defaultSceneAzimuthDeg.toDouble(),
            portalHint = WorldScene.TOKYO_CROSSING.defaultPortalHint,
            portalCode = "OA-TOKIO1"
        ),
        AuraWave(
            id = "scene_wall_street",
            ownerId = "demo",
            authorName = "Escenario · Aura",
            title = "Wall Street",
            description = "Cañón urbano de rascacielos en hora pico: rumor grave contenido, cadencia firme y movimiento frontal intenso.",
            palette = WorldScene.WALL_STREET.defaultPalette.name,
            soundProfile = WorldScene.WALL_STREET.defaultPalette.name,
            spatialMode = WorldScene.WALL_STREET.defaultSpatialMode.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = WorldScene.WALL_STREET.defaultFrequencyHz.toLong(),
            binauralOffsetHz = WorldScene.WALL_STREET.defaultBinauralOffsetHz.toDouble(),
            orbitSpeed = WorldScene.WALL_STREET.defaultOrbitSpeed.toDouble(),
            intensity = 0.86,
            ringCount = 7L,
            distanceMeters = WorldScene.WALL_STREET.defaultDistanceMeters.toDouble(),
            locationLabel = WorldScene.WALL_STREET.cityLabel,
            asmrTexture = WorldScene.WALL_STREET.defaultAsmr.name,
            asmrLevel = 0.36,
            asmrCloseness = 0.70,
            bodyPosture = WorldScene.WALL_STREET.defaultPosture.name,
            bodyZone = WorldScene.WALL_STREET.defaultZone.name,
            hapticsEnabled = true,
            sceneId = WorldScene.WALL_STREET.name,
            sceneLevel = WorldScene.WALL_STREET.defaultSceneLevel.toDouble(),
            sceneOpenness = WorldScene.WALL_STREET.defaultOpenness.toDouble(),
            sceneDensity = WorldScene.WALL_STREET.defaultDensity.toDouble(),
            sceneAzimuthDeg = WorldScene.WALL_STREET.defaultSceneAzimuthDeg.toDouble(),
            portalHint = WorldScene.WALL_STREET.defaultPortalHint,
            portalCode = "OA-WALLST"
        ),
        AuraWave(
            id = "scene_statue_liberty",
            ownerId = "demo",
            authorName = "Escenario · Aura",
            title = "Estatua de la Libertad",
            description = "Tarde abierta frente a la bahía: horizonte amplio, brisa marina continua y vaivén suave del agua.",
            palette = WorldScene.STATUE_LIBERTY.defaultPalette.name,
            soundProfile = WorldScene.STATUE_LIBERTY.defaultPalette.name,
            spatialMode = WorldScene.STATUE_LIBERTY.defaultSpatialMode.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = WorldScene.STATUE_LIBERTY.defaultFrequencyHz.toLong(),
            binauralOffsetHz = WorldScene.STATUE_LIBERTY.defaultBinauralOffsetHz.toDouble(),
            orbitSpeed = WorldScene.STATUE_LIBERTY.defaultOrbitSpeed.toDouble(),
            intensity = 0.80,
            ringCount = 6L,
            distanceMeters = WorldScene.STATUE_LIBERTY.defaultDistanceMeters.toDouble(),
            locationLabel = WorldScene.STATUE_LIBERTY.cityLabel,
            asmrTexture = WorldScene.STATUE_LIBERTY.defaultAsmr.name,
            asmrLevel = 0.50,
            asmrCloseness = 0.62,
            bodyPosture = WorldScene.STATUE_LIBERTY.defaultPosture.name,
            bodyZone = WorldScene.STATUE_LIBERTY.defaultZone.name,
            hapticsEnabled = false,
            sceneId = WorldScene.STATUE_LIBERTY.name,
            sceneLevel = WorldScene.STATUE_LIBERTY.defaultSceneLevel.toDouble(),
            sceneOpenness = WorldScene.STATUE_LIBERTY.defaultOpenness.toDouble(),
            sceneDensity = WorldScene.STATUE_LIBERTY.defaultDensity.toDouble(),
            sceneAzimuthDeg = WorldScene.STATUE_LIBERTY.defaultSceneAzimuthDeg.toDouble(),
            portalHint = WorldScene.STATUE_LIBERTY.defaultPortalHint,
            portalCode = "OA-LIBERT"
        ),
        AuraWave(
            id = "scene_teotihuacan",
            ownerId = "demo",
            authorName = "Escenario · Aura",
            title = "Teotihuacán",
            description = "Calzada de los Muertos al ocaso: amplitud monumental, aire seco en piedra y pulsos graves espaciados.",
            palette = WorldScene.TEOTIHUACAN.defaultPalette.name,
            soundProfile = WorldScene.TEOTIHUACAN.defaultPalette.name,
            spatialMode = WorldScene.TEOTIHUACAN.defaultSpatialMode.name,
            visibility = AuraVisibility.PUBLIC.name,
            frequencyHz = WorldScene.TEOTIHUACAN.defaultFrequencyHz.toLong(),
            binauralOffsetHz = WorldScene.TEOTIHUACAN.defaultBinauralOffsetHz.toDouble(),
            orbitSpeed = WorldScene.TEOTIHUACAN.defaultOrbitSpeed.toDouble(),
            intensity = 0.86,
            ringCount = 9L,
            distanceMeters = WorldScene.TEOTIHUACAN.defaultDistanceMeters.toDouble(),
            locationLabel = WorldScene.TEOTIHUACAN.cityLabel,
            asmrTexture = WorldScene.TEOTIHUACAN.defaultAsmr.name,
            asmrLevel = 0.44,
            asmrCloseness = 0.58,
            bodyPosture = WorldScene.TEOTIHUACAN.defaultPosture.name,
            bodyZone = WorldScene.TEOTIHUACAN.defaultZone.name,
            hapticsEnabled = true,
            sceneId = WorldScene.TEOTIHUACAN.name,
            sceneLevel = WorldScene.TEOTIHUACAN.defaultSceneLevel.toDouble(),
            sceneOpenness = WorldScene.TEOTIHUACAN.defaultOpenness.toDouble(),
            sceneDensity = WorldScene.TEOTIHUACAN.defaultDensity.toDouble(),
            sceneAzimuthDeg = WorldScene.TEOTIHUACAN.defaultSceneAzimuthDeg.toDouble(),
            portalHint = WorldScene.TEOTIHUACAN.defaultPortalHint,
            portalCode = "OA-TEOTIH"
        )
    )
}

/**
 * Curated interactive ASMR starter demos covering Organic & Crystalline families.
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
            description = "Resonancia metálica cálida que desciende lentamente hacia los pies.",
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

    val allInteractivePresets: List<AuraWave>
        get() = WorldScenePresets.all + all
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
