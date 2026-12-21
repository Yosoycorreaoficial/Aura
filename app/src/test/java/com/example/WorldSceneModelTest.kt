package com.example

import com.example.model.AuraDemoPresets
import com.example.model.AuraDraft
import com.example.model.AuraPalette
import com.example.model.AuraWave
import com.example.model.PortalCodeGenerator
import com.example.model.WorldScene
import com.example.model.WorldScenePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldSceneModelTest {

    @Test
    fun `world scene presets define four unique iconic places with valid bounds and portal codes`() {
        val presets = WorldScenePresets.all
        assertEquals(4, presets.size)

        val ids = presets.map { it.id }.toSet()
        val portalCodes = presets.mapNotNull { it.portalCode }.toSet()
        val sceneIds = presets.map { it.sceneEnum() }.toSet()

        assertEquals(4, ids.size)
        assertEquals(4, portalCodes.size)
        assertEquals(
            setOf(
                WorldScene.TOKYO_CROSSING,
                WorldScene.WALL_STREET,
                WorldScene.STATUE_LIBERTY,
                WorldScene.TEOTIHUACAN
            ),
            sceneIds
        )

        presets.forEach { preset ->
            assertNotNull("Expected coverArtRes for ${preset.id}", preset.sceneEnum().coverArtRes)
            assertEquals(preset.sceneEnum().coverArtRes, preset.resolvedCoverArtRes())
            assertTrue("sceneLevel out of range for ${preset.id}", preset.sceneLevel in 0.0..1.0)
            assertTrue("sceneOpenness out of range for ${preset.id}", preset.sceneOpenness in 0.0..1.0)
            assertTrue("sceneDensity out of range for ${preset.id}", preset.sceneDensity in 0.0..1.0)
            assertTrue("sceneAzimuthDeg out of range for ${preset.id}", preset.sceneAzimuthDeg in 0.0..360.0)
            assertTrue("portalHint blank for ${preset.id}", !preset.portalHint.isNullOrBlank())

            val code = preset.portalCode!!
            assertTrue("portalCode should start with OA-: $code", code.startsWith("OA-"))
            val deepLink = PortalCodeGenerator.toDeepLink(code)
            assertEquals(code, PortalCodeGenerator.extractCode(deepLink))
        }
    }

    @Test
    fun `world scene fromRaw falls back safely to NONE`() {
        assertEquals(WorldScene.NONE, WorldScene.fromRaw(null))
        assertEquals(WorldScene.NONE, WorldScene.fromRaw(""))
        assertEquals(WorldScene.NONE, WorldScene.fromRaw("UNKNOWN_PLACE"))
        assertEquals(WorldScene.TEOTIHUACAN, WorldScene.fromRaw("TEOTIHUACAN"))
    }

    @Test
    fun `draft withScene applies place acoustics and resets level on NONE`() {
        val tokyoDraft = AuraDraft().withScene(WorldScene.TOKYO_CROSSING)
        assertEquals(WorldScene.TOKYO_CROSSING, tokyoDraft.scene)
        assertEquals(WorldScene.TOKYO_CROSSING.defaultPalette, tokyoDraft.palette)
        assertEquals(WorldScene.TOKYO_CROSSING.defaultOpenness, tokyoDraft.sceneOpenness, 0.001f)
        assertEquals(WorldScene.TOKYO_CROSSING.defaultDensity, tokyoDraft.sceneDensity, 0.001f)
        assertEquals(WorldScene.TOKYO_CROSSING.defaultSceneLevel, tokyoDraft.sceneLevel, 0.001f)
        assertEquals(WorldScene.TOKYO_CROSSING.defaultSceneAzimuthDeg, tokyoDraft.sceneAzimuthDeg, 0.001f)
        assertEquals(WorldScene.TOKYO_CROSSING.cityLabel, tokyoDraft.locationLabel)
        assertEquals(WorldScene.TOKYO_CROSSING.defaultPortalHint, tokyoDraft.portalHint)

        val clearedDraft = tokyoDraft.withScene(WorldScene.NONE)
        assertEquals(WorldScene.NONE, clearedDraft.scene)
        assertEquals(0f, clearedDraft.sceneLevel, 0.001f)
    }

    @Test
    fun `resolvedCoverArtRes falls back to palette art when scene is NONE`() {
        val wave = AuraWave(
            id = "plain_wave",
            palette = AuraPalette.BOSQUE.name,
            sceneId = null
        )
        assertEquals(AuraPalette.BOSQUE.coverArtRes, wave.resolvedCoverArtRes())

        val libertyWave = AuraWave(
            id = "liberty_wave",
            palette = AuraPalette.BOSQUE.name,
            sceneId = WorldScene.STATUE_LIBERTY.name
        )
        assertEquals(WorldScene.STATUE_LIBERTY.coverArtRes, libertyWave.resolvedCoverArtRes())
        assertNotEquals(AuraPalette.BOSQUE.coverArtRes, libertyWave.resolvedCoverArtRes())
    }

    @Test
    fun `allInteractivePresets includes world scenes before ASMR demos`() {
        val combined = AuraDemoPresets.allInteractivePresets
        assertEquals(WorldScenePresets.all.size + AuraDemoPresets.all.size, combined.size)
        assertEquals(WorldScenePresets.all.first().id, combined.first().id)
    }

    @Test
    fun `portal code generator extracts uppercase code from deep link with query params`() {
        val link = "ondaaura://aura/oa-teotih?source=qr"
        assertEquals("OA-TEOTIH", PortalCodeGenerator.extractCode(link))

        val generated = PortalCodeGenerator.generate()
        assertTrue(generated.matches(Regex("^OA-[A-Z0-9]{6}$")))
        assertEquals(generated, PortalCodeGenerator.extractCode(PortalCodeGenerator.toDeepLink(generated)))
    }
}
