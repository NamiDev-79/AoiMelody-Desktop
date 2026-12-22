package com.aoimelody.core

import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Cada logro, rango y accesorio incluido tiene su dibujo, con el formato que espera la interfaz. */
class PixelArtTest {
    private fun art(key: String): BufferedImage =
        assertNotNull(javaClass.getResourceAsStream("/pixelart/$key.png"), "falta pixelart/$key.png").use { ImageIO.read(it) }

    private fun check(key: String, side: Int) {
        val img = art(key)
        assertEquals(side to side, img.width to img.height, key)
        var painted = 0
        for (y in 0 until side) for (x in 0 until side) {
            val a = img.getRGB(x, y) ushr 24
            assertTrue(a == 0 || a == 255, "$key: transparencia a medias en $x,$y")
            if (a == 255) painted++
        }
        assertTrue(painted > side * side / 8, "$key está casi vacío")
    }

    @Test
    fun everyAchievementAndRankHasArt() {
        Achievements.all.forEach { check("achievement/${it.id}", 32) }
        Levels.titles.forEach { check("rank/${it.minLevel}", 32) }
    }

    @Test
    fun accessoriesMatchThePetPixelScale() = PetAccessories.builtIn.forEach {
        check("icon/${it.id}", 32)
        // A escala inicial, un píxel del accesorio mide lo mismo que uno de la mascota
        check("accessory/${it.id}", (it.default.scale * PET_FRAME / 3).let(Math::round))
        assertTrue(it.default.scale in 0.3f..3f && it.default.x in 0f..1f && it.default.y in 0f..1f, it.id)
    }
}
