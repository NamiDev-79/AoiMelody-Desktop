package com.aoimelody.core

import com.aoimelody.model.Look
import com.aoimelody.model.Settings
import com.aoimelody.model.Track
import com.aoimelody.model.look
import com.aoimelody.model.saveLookProfile
import com.aoimelody.model.withLook
import com.aoimelody.ui.components.Hsv
import com.aoimelody.ui.theme.Themes
import com.aoimelody.ui.theme.contrast
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LookShareTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    /** Un campo nuevo que se olvide en `look` o `withLook` se perdería al guardar o aplicar un perfil. */
    @Test
    fun perfilConservaTodosLosCampos() {
        val base = json.encodeToJsonElement(Look.serializer(), Look()).jsonObject
        val changed = base.mapValues { (_, v) ->
            val p = v as JsonPrimitive
            when {
                p.isString -> JsonPrimitive(p.content + "x")
                p.content == "true" -> JsonPrimitive(false)
                p.content == "false" -> JsonPrimitive(true)
                '.' in p.content -> JsonPrimitive(p.content.toFloat() + 0.5f)
                else -> JsonPrimitive(p.content.toInt() + 1)
            }
        }
        val look = json.decodeFromJsonElement(Look.serializer(), kotlinx.serialization.json.JsonObject(changed))
        assertEquals(look, Settings().withLook(look).look)
        assertEquals(Look(), Settings().look)
    }

    @Test
    fun guardarConElMismoNombreActualiza() {
        val a = Settings().saveLookProfile(" Noche ")
        val b = a.copy(spacing = 2).saveLookProfile("noche")
        assertEquals(listOf("Noche"), b.lookProfiles.map { it.name })
        assertEquals(2, b.lookProfiles.single().look.spacing)
        assertEquals(b, json.decodeFromString(Settings.serializer(), json.encodeToString(Settings.serializer(), b)))
    }

    @Test
    fun cualquierAcentoSeLee() {
        for (t in Themes.all) for (h in 0..350 step 25) for (s in listOf(0f, 0.5f, 1f)) for (v in listOf(0f, 0.4f, 1f)) {
            val a = t.withAccent(h.toFloat(), s, v)
            assertTrue(contrast(a.aoiInk, a.surfaceBase) >= 4.4f, "${t.id} $h $s $v texto")
            assertTrue(contrast(a.onAoi, a.aoi) >= 4f, "${t.id} $h $s $v encima: ${contrast(a.onAoi, a.aoi)}")
        }
    }

    @Test
    fun hexIdaYVuelta() {
        for (x in listOf("#03A9F4", "#FF7EB6", "#000000", "#FFFFFF", "#123456")) assertEquals(x, Hsv.parse(x)!!.hex)
        assertEquals(null, Hsv.parse("#12"))
        assertTrue(abs(Hsv.parse("00FF00")!!.h - 120f) < 0.1f)
    }

    private fun readQr(full: java.awt.image.BufferedImage, k: Double): String? {
        val img = java.awt.image.BufferedImage((full.width * k).toInt(), (full.height * k).toInt(), java.awt.image.BufferedImage.TYPE_INT_RGB)
        img.createGraphics().apply {
            setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            drawImage(full, 0, 0, img.width, img.height, null); dispose()
        }
        val source = com.google.zxing.RGBLuminanceSource(img.width, img.height, img.getRGB(0, 0, img.width, img.height, null, 0, img.width))
        return runCatching {
            com.google.zxing.qrcode.QRCodeReader().decode(
                com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source)),
                mapOf(com.google.zxing.DecodeHintType.TRY_HARDER to true),
            ).text
        }.getOrNull()
    }

    /** La imagen que se comparte tiene que poder leerse con la cámara; los chats a veces la encogen. */
    @Test
    fun elQrDeCadaPlantillaSeLee() {
        val platform = com.aoimelody.platform.DesktopPlatform()
        val t = Track(id = "a", title = "夜を越えて (Official Music Video)", artist = "Tsudio Studio, indigo la End", album = "Soft Focus", durationMs = 215_000)
        val user = com.aoimelody.model.TrackUser(favorite = true, rating = 4, playCount = 34)
        val links = listOf(Share.fromComment("https://www.youtube.com/watch?v=dQw4w9WgXcQ")!!, Share.search(t))
        for (template in com.aoimelody.ui.ShareTemplate.entries) for (link in links) {
            val colors = com.aoimelody.ui.CoverColors.of(null, Themes.aoi.aoi)
            val data = com.aoimelody.ui.ShareCardData(Share.title(t), t.artist, t.album, t.durationMs, user, link, platform.qrCode(link.url), null, null, colors)
            val png = platform.renderImage(template.width, template.height, com.aoimelody.ui.ShareTemplate.SCALE) {
                com.aoimelody.ui.theme.AoiMelodyTheme(Themes.aoi, platform.fonts) { com.aoimelody.ui.ShareCard(template, data) }
            }
            java.io.File("build/share").apply { mkdirs() }.resolve("${template.name}_${link.exact}.png").writeBytes(png)
            val full = javax.imageio.ImageIO.read(png.inputStream())
            assertEquals((template.width.value * 3).toInt() to (template.height.value * 3).toInt(), full.width to full.height)
            assertEquals(link.url, readQr(full, 1.0), "$template $link")
            // Al reducirla, ZXing falla en alguna escala suelta según dónde caiga cada píxel; una cámara prueba muchas
            val ok = (5..9).count { readQr(full, it / 10.0) == link.url }
            assertTrue(ok >= 3, "$template exacto=${link.exact}: legible en $ok de 5 tamaños")
        }
    }

    @Test
    fun enlaceDeOrigenYTitulo() {
        val exact = "https://youtu.be/BLgqyQMjd5s"
        for (c in listOf("https://www.youtube.com/watch?v=BLgqyQMjd5s", "https://www.youtube.com/watch?list=PL1&v=BLgqyQMjd5s", exact)) assertEquals(exact, Share.fromComment(c)?.url)
        assertEquals("youtu.be/BLgqyQMjd5s", Share.fromComment(exact)!!.label)
        for (c in listOf("", "Ripped by http://spam.example", "https://www.youtube.com/@canal")) assertEquals(null, Share.fromComment(c))
        fun title(s: String) = Share.title(Track(id = "x", title = s))
        assertEquals("天使さん", title("天使さん（Official Music Video）"))
        assertEquals("Eu (Ao Vivo)", title("Eu (Ao Vivo)"))
        assertEquals("(Official Audio)", title("(Official Audio)"))
        fun by(artist: String, s: String) = Share.title(Track(id = "x", title = s, artist = artist))
        assertEquals("Lo Hice - Parte 2", by("Daniel, Me Estás Matando", "Daniel, Me Estás Matando - Lo Hice - Parte 2"))
        assertEquals("夜は仄か", by("Eve", "夜は仄か - Eve MV"))
        assertEquals("Eve - Otra", by("Ado", "Eve - Otra"))
    }

    @Test
    fun catalogoSoloSiCoincide() {
        val t = Track(id = "x", title = "chase", artist = "batta, Tatsu Hoshino", durationMs = 202_000)
        val good = CatalogSong(2, "Chase", "batta", 203_000)
        val found = listOf(CatalogSong(1, "Chase (Instrumental)", "batta", 202_000), CatalogSong(3, "chase", "Otro", 202_000), CatalogSong(4, "chase", "batta", 240_000), good)
        assertEquals(good, Share.match(t, found))
        assertEquals("https://song.link/i/2", Share.fromCatalog(good).url)
        assertEquals(null, Share.match(t.copy(artist = ""), found))
    }

    @Test
    fun compartirNoRevelaRutas() {
        val t = Track(id = "C:\\Users\\yo\\Música\\a.m4a", title = "夜風 & café", artist = "indigo la End")
        val text = Share.text(t, Share.search(t))
        assertFalse("Users" in text)
        assertTrue(text.endsWith("?search_query=%E5%A4%9C%E9%A2%A8%20%26%20caf%C3%A9%20indigo%20la%20End"), text)
        assertFalse("desconocido" in Share.text(t.copy(artist = ""), Share.search(t)))
    }
}
