package com.aoimelody.core

import com.aoimelody.model.Track
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiscordTest {
    private val track = Track("C:/privado/x.mp3", "Chase", "batta", "Álbum", durationMs = 200_000)
    private fun activity(p: DiscordPresence?) = Discord.command(p, 7, "n")["args"]!!.jsonObject["activity"]!!

    @Test
    fun laBarraSigueLaPosicionYLaVelocidad() {
        val p = Discord.presence(track, 50_000, 200_000, 2f, 1_000_000, null, false)
        assertEquals(975_000, p.startMs)
        assertEquals(1_075_000, p.endMs)
        assertNull(Discord.presence(track, 0, 0, 1f, 0, null, false).endMs)
    }

    @Test
    fun portadaYBotonesSoloConEnlaceSeguro() {
        val yt = Share.fromComment("https://youtu.be/abcdefghijk")!!
        val a = activity(Discord.presence(track, 0, 200_000, 1f, 0, yt, true)).jsonObject
        assertEquals("2", a["type"]!!.jsonPrimitive.content)
        assertEquals("https://i.ytimg.com/vi/abcdefghijk/mqdefault.jpg", a["assets"]!!.jsonObject["large_image"]!!.jsonPrimitive.content)
        assertEquals(listOf("https://youtu.be/abcdefghijk", Discord.DOWNLOAD_URL), a["buttons"]!!.jsonArray.map { it.jsonObject["url"]!!.jsonPrimitive.content })

        val none = activity(Discord.presence(track, 0, 200_000, 1f, 0, Share.search(track), true)).jsonObject
        assertFalse("assets" in none)
        assertEquals(1, none["buttons"]!!.jsonArray.size)
        assertFalse("buttons" in activity(Discord.presence(track, 0, 200_000, 1f, 0, yt, false)).jsonObject)
        assertFalse("privado" in a.toString())
    }

    @Test
    fun enPausaSeBorraLaActividad() = assertEquals(JsonNull, activity(null))

    @Test
    fun textosDentroDeLosLimites() {
        assertNull(Discord.text("  "))
        assertEquals(2, Discord.text("X")!!.length)
        assertEquals(128, Discord.text("a".repeat(300))!!.length)
        assertTrue(Discord.text("a".repeat(126) + "🎵".repeat(5))!!.none { it.isSurrogate() })
    }
}
