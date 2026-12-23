package com.aoimelody

import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GamingPlaceTest {
    private val screen = Rectangle(0, 0, 1536, 864)
    private val left = Rectangle(-1920, 0, 1920, 1080)

    @Test fun `la barra crece hacia dentro, sin moverse de su esquina`() {
        assertEquals(Rectangle(1188, 12, 336, 168), gamingPlace(Rectangle(1292, 12, 232, 40), 336, 168, screen))
        assertEquals(Rectangle(12, 12, 336, 168), gamingPlace(Rectangle(12, 12, 232, 40), 336, 168, screen))
        assertEquals(Rectangle(12, 684, 336, 168), gamingPlace(Rectangle(12, 812, 232, 40), 336, 168, screen))
    }

    @Test fun `abierta siempre cubre a la barra, y al cerrarse vuelve al mismo sitio`() {
        for (s in listOf(screen, left)) for (x in s.x..s.x + s.width - 232 step 61) for (y in s.y..s.y + s.height - 40 step 53) {
            val bar = Rectangle(x, y, 232, 40)
            for (h in listOf(168, 366)) {
                val open = gamingPlace(bar, 336, h, s)
                assertTrue(s.contains(open) && open.contains(bar), "$bar $open")
            }
        }
    }

    @Test fun `arrastrada abierta, la barra queda dentro de donde se soltó`() {
        for (x in 0..1200 step 97) for (y in 0..696 step 71) {
            val open = Rectangle(x, y, 336, 168)
            val bar = gamingBarAt(open, 232, 40, screen)
            assertTrue(open.contains(bar))
            assertEquals(open, gamingPlace(bar, 336, 168, screen))
        }
        // Soltada medio fuera, vuelve a entrar
        assertTrue(screen.contains(gamingBarAt(Rectangle(1400, -30, 336, 168), 232, 40, screen)))
    }
}
