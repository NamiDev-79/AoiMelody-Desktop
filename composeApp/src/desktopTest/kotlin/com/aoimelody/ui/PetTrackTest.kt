package com.aoimelody.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.IntOffset
import com.aoimelody.core.PetAccessories
import com.aoimelody.ui.components.PetTrack
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Los accesorios siguen a la cabeza o al cuerpo de las mascotas incluidas (fotogramas: ver su mascota.json). */
class PetTrackTest {
    private val sheets = listOf("kohaku/cachorro", "kohaku/tres_colas", "kohaku/nueve_colas", "neiro/cria", "neiro/aprendiz", "neiro/arcana")
    private val crown = 0.4f
    private val medal = 0.82f

    private fun sheet(name: String): ImageBitmap =
        org.jetbrains.skia.Image.makeFromEncoded(javaClass.getResourceAsStream("/pets/$name.png")!!.readBytes()).toComposeImageBitmap()

    @Test fun `la cabeza baila, salta y se tumba, y los accesorios con ella`() = sheets.forEach { name ->
        val t = PetTrack(sheet(name), 0)
        assertEquals(IntOffset.Zero, t.shift(0, crown), name)
        // Baile: se balancea a un lado y al otro
        assertTrue(t.shift(8, crown).x > 0 && t.shift(12, crown).x < 0, "$name ${t.shift(8, crown)} ${t.shift(12, crown)}")
        // Celebración: salta, cabeza y cuerpo a la vez
        assertTrue(t.shift(20, crown).y < -4 && t.shift(20, medal).y < -4, "$name ${t.shift(20, crown)} ${t.shift(20, medal)}")
        // Dormida: la cabeza baja (la cría, que es bajita, solo un poco)
        assertTrue(t.shift(14, crown).y >= 4, "$name ${t.shift(14, crown)}")
    }

    @Test fun `ningún fotograma da un salto que saque el accesorio de sitio`() = sheets.forEach { name ->
        val t = PetTrack(sheet(name), 0)
        for (f in 0 until 35) for (y in listOf(crown, medal)) {
            val s = t.shift(f, y)
            assertTrue(abs(s.x) <= 10 && s.y in -12..26, "$name fotograma $f: $s")
        }
        assertEquals(IntOffset.Zero, t.shift(999, crown))
    }

    @Test fun `una hoja vacía no mueve nada`() {
        val t = PetTrack(ImageBitmap(96 * 8, 96), 0)
        assertEquals(IntOffset.Zero, t.shift(3, crown))
    }

    @Test fun `el decorado viene fijo, lo demás sigue a la mascota y se puede cambiar`() {
        val by = PetAccessories.builtIn.associateBy { it.id }
        assertTrue(PetAccessories.place(by.getValue("torii")).isPinned(by.getValue("torii")))
        val d = by.getValue("crown")
        val p = PetAccessories.place(d)
        assertFalse(p.isPinned(d))
        assertTrue(p.copy(pinned = true).isPinned(d))
        assertFalse(PetAccessories.place(by.getValue("torii")).copy(pinned = false).isPinned(by.getValue("torii")))
    }
}
