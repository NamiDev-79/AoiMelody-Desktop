package com.aoimelody.platform

import com.aoimelody.core.PetAnims
import com.aoimelody.core.PetBrain
import com.aoimelody.core.PetState
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageTypeSpecifier
import javax.imageio.metadata.IIOMetadataNode
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pruebas del formato de mascotas con imágenes sintéticas (cuadrados de colores, no mascotas).
 */
class PetImporterTest {
    private val root = createTempDirectory("aoi-pets-test").toFile()
    private val installDir = File(root, "pets")
    private val importer = PetImporter(installDir)

    @AfterTest fun cleanup() { root.deleteRecursively() }

    /** Hoja de [cols]×[rows] celdas de [cell] px; cada frame es un cuadrado de color distinto. */
    private fun sheet(cols: Int, rows: Int, cell: Int = 96, alpha: Int = 255): BufferedImage {
        val img = BufferedImage(cols * cell, rows * cell, BufferedImage.TYPE_INT_ARGB)
        for (i in 0 until cols * rows) {
            val x0 = (i % cols) * cell; val y0 = (i / cols) * cell
            val rgb = (alpha shl 24) or (((40 + i * 20) and 0xFF) shl 16) or (0x60 shl 8) or 0xC0
            for (y in y0 + 20 until y0 + cell - 8) for (x in x0 + 20 until x0 + cell - 20) img.setRGB(x, y, rgb)
        }
        return img
    }

    private fun petFolder(name: String, json: String, vararg images: Pair<String, BufferedImage>): File {
        val dir = File(root, name).apply { mkdirs() }
        File(dir, "mascota.json").writeText(json, Charsets.UTF_8)
        images.forEach { (file, img) -> ImageIO.write(img, "png", File(dir, file)) }
        return dir
    }

    private fun json(stages: String) =
        """{"formato":1,"id":"prueba","nombre":"Prueba","autor":"Test","licencia":"CC0","frame":96,"fps":8,"etapas":[$stages]}"""

    @Test fun bundledPetsImportCleanly() {
        for ((id, sheets) in listOf(
            "neiro" to listOf("cria.png", "aprendiz.png", "arcana.png"),
            "kohaku" to listOf("cachorro.png", "tres_colas.png", "nueve_colas.png"),
        )) {
            val dir = File(root, "$id-src").apply { mkdirs() }
            for (name in listOf("mascota.json") + sheets) {
                val res = assertNotNull(javaClass.getResourceAsStream("/pets/$id/$name"), "falta $id/$name en los recursos")
                res.use { input -> File(dir, name).outputStream().use { input.copyTo(it) } }
            }
            val r = importer.import(dir.absolutePath)
            assertNull(r.error, id)
            assertEquals(emptyList(), r.warnings, id)
            val pack = assertNotNull(r.pet).pack
            assertEquals(id, pack.id)
            assertEquals(listOf(1, 10, 25), pack.stages.map { it.level })
            val all = listOf(PetAnims.IDLE, PetAnims.BLINK, PetAnims.DANCE, PetAnims.SLEEP, PetAnims.CELEBRATE, PetAnims.SAD, PetAnims.REUNION)
            pack.stages.forEach { st -> all.forEach { a -> assertTrue(st.animations[a]?.frames?.isNotEmpty() == true, "$id/${st.id} sin $a") } }
        }
    }

    @Test fun validFolderIsNormalized() {
        val dir = petFolder(
            "ok",
            json(
                """{"id":"bebe","nombre":"Bebé","nivel":1,"hoja":"bebe.png","animaciones":{"reposo":{"frames":[0,0,1,1],"bucle":true},"baile":{"frames":[2,3],"bucle":true}}},
                   {"id":"joven","nombre":"Joven","nivel":10,"hoja":"joven.png","animaciones":{"reposo":{"frames":[0],"bucle":true}}}""",
            ),
            "bebe.png" to sheet(4, 1), "joven.png" to sheet(1, 1),
        )
        val r = importer.import(dir.absolutePath)
        assertNull(r.error, r.error)
        val pet = assertNotNull(r.pet)
        assertEquals(2, pet.pack.stages.size)
        val out = ImageIO.read(File(pet.dir, pet.pack.stages[0].sheet))
        assertEquals(768, out.width) // siempre 8 columnas
        assertEquals(96, out.height)
        assertEquals(1, importer.list().size)
    }

    @Test fun framesLargerThan96AreRejected() {
        val gif = File(root, "grande.gif")
        writeGif(gif, listOf(sheet(1, 1, cell = 128) to 125))
        val e = importer.import(gif.absolutePath).error!!
        assertTrue(e.contains("Este mide 128×128"), e)
    }

    @Test fun stageLevelsMustIncrease() {
        val dir = petFolder(
            "levels",
            json(
                """{"id":"a","nombre":"A","nivel":1,"hoja":"a.png","animaciones":{"reposo":{"frames":[0]}}},
                   {"id":"b","nombre":"B","nivel":1,"hoja":"a.png","animaciones":{"reposo":{"frames":[0]}}}""",
            ),
            "a.png" to sheet(1, 1),
        )
        val e = importer.import(dir.absolutePath).error!!
        assertTrue(e.contains("deben crecer"), e)
    }

    @Test fun reposoIsRequired() {
        val dir = petFolder("noidle", json("""{"id":"a","nombre":"A","nivel":1,"hoja":"a.png","animaciones":{"baile":{"frames":[0]}}}"""), "a.png" to sheet(1, 1))
        assertTrue(importer.import(dir.absolutePath).error!!.contains("reposo"))
    }

    @Test fun frameIndexOutsideSheetIsRejected() {
        val dir = petFolder("oob", json("""{"id":"a","nombre":"A","nivel":1,"hoja":"a.png","animaciones":{"reposo":{"frames":[0,5]}}}"""), "a.png" to sheet(2, 1))
        val e = importer.import(dir.absolutePath).error!!
        assertTrue(e.contains("frame 5"), e)
    }

    @Test fun signatureIsCheckedNotExtension() {
        val dir = petFolder("fake", json("""{"id":"a","nombre":"A","nivel":1,"hoja":"a.png","animaciones":{"reposo":{"frames":[0]}}}"""))
        File(dir, "a.png").writeText("esto no es una imagen")
        val e = importer.import(dir.absolutePath).error!!
        assertTrue(e.contains("no es una imagen"), e)
    }

    @Test fun pathTraversalIsBlocked() {
        val dir = petFolder("trav", json("""{"id":"a","nombre":"A","nivel":1,"hoja":"../fuera.png","animaciones":{"reposo":{"frames":[0]}}}"""))
        ImageIO.write(sheet(1, 1), "png", File(root, "fuera.png"))
        val e = importer.import(dir.absolutePath).error!!
        assertTrue(e.contains("No se encontró"), e)
    }

    @Test fun semitransparentPixelsWarn() {
        val dir = petFolder("semi", json("""{"id":"a","nombre":"A","nivel":1,"hoja":"a.png","animaciones":{"reposo":{"frames":[0]}}}"""), "a.png" to sheet(1, 1, alpha = 128))
        val r = importer.import(dir.absolutePath)
        assertNull(r.error, r.error)
        assertTrue(r.warnings.any { it.contains("semitransparentes") }, r.warnings.toString())
    }

    @Test fun animatedGifBecomesSheetWithRoundedDelays() {
        val gif = File(root, "saltito.gif")
        writeGif(gif, listOf(sheet(1, 1, cell = 64) to 250, sheet(1, 1, cell = 64) to 100, sheet(1, 1, cell = 64) to 380))
        val r = importer.import(gif.absolutePath)
        assertNull(r.error, r.error)
        val idle = r.pet!!.pack.stages[0].animations[PetAnims.IDLE]!!
        // 250 ms → 2 ticks, 100 ms → 1 tick, 380 ms → 3 ticks
        assertEquals(listOf(0, 0, 1, 2, 2, 2), idle.frames)
    }

    @Test fun brainDancesSleepsAndCelebratesOnce() {
        val b = PetBrain().apply { lengthOf = { 4 } }
        var now = 1_000_000L
        b.start(now, lastListenMs = now - 60_000, missesYou = true)
        b.onTick(now, playing = true); assertEquals(PetState.DANCE, b.state)
        b.onTick(now, playing = false); assertEquals(PetState.IDLE, b.state)
        now += 121_000
        b.onTick(now, playing = false); assertEquals(PetState.SLEEP, b.state)
        b.celebrate(); b.celebrate(); b.celebrate() // eventos acumulados: una sola celebración
        assertEquals(PetState.CELEBRATE, b.state)
        repeat(6) { b.onTick(now, playing = false) }
        assertEquals(PetState.SLEEP, b.state)
    }

    @Test fun brainIsSadAfterThreeDaysAndReunitesWithMusic() {
        val b = PetBrain().apply { lengthOf = { 2 } }
        val now = 10 * 86_400_000L
        b.start(now, lastListenMs = now - 8 * 86_400_000L, missesYou = true)
        assertTrue(b.sad && b.missedLong)
        b.onTick(now, playing = false); assertEquals(PetState.SAD, b.state)
        b.onTick(now, playing = true); assertEquals(PetState.REUNION, b.state)
        repeat(4) { b.onTick(now, playing = true) }
        assertEquals(PetState.DANCE, b.state)
    }

    private fun writeGif(file: File, frames: List<Pair<BufferedImage, Int>>) {
        val writer = ImageIO.getImageWritersByFormatName("gif").next()
        ImageIO.createImageOutputStream(file).use { out ->
            writer.output = out
            writer.prepareWriteSequence(null)
            frames.forEach { (img, ms) ->
                val type = ImageTypeSpecifier.createFromRenderedImage(img)
                val meta = writer.getDefaultImageMetadata(type, null)
                val fmt = meta.nativeMetadataFormatName
                val tree = meta.getAsTree(fmt) as IIOMetadataNode
                val gce = (0 until tree.length).map { tree.item(it) as IIOMetadataNode }.firstOrNull { it.nodeName == "GraphicControlExtension" }
                    ?: IIOMetadataNode("GraphicControlExtension").also { tree.appendChild(it) }
                gce.setAttribute("disposalMethod", "restoreToBackgroundColor")
                gce.setAttribute("userInputFlag", "FALSE")
                gce.setAttribute("transparentColorFlag", "FALSE")
                gce.setAttribute("delayTime", (ms / 10).toString())
                gce.setAttribute("transparentColorIndex", "0")
                meta.setFromTree(fmt, tree)
                writer.writeToSequence(IIOImage(img, null, meta), null)
            }
            writer.endWriteSequence()
        }
    }

    // ───────────── Accesorios ─────────────

    private val accImporter by lazy { AccessoryImporter(File(root, "accessories")) }

    private fun accImage(w: Int = 32, h: Int = 32, transparent: Boolean = true): BufferedImage {
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until h) for (x in 0 until w) {
            val inside = x in w / 4 until w * 3 / 4 && y in h / 4 until h * 3 / 4
            img.setRGB(x, y, if (inside) 0xFFE0465A.toInt() else if (transparent) 0 else 0xFFFFFFFF.toInt())
        }
        return img
    }

    @Test fun accessoryFolderImportsAndNormalizes() {
        val dir = File(root, "gorro-src").apply { mkdirs() }
        ImageIO.write(accImage(), "png", File(dir, "gorro.png"))
        File(dir, "accesorio.json").writeText(
            """{"formato":1,"id":"Gorro Rana","nombre":"Gorro de rana","autor":"Test","imagen":"gorro.png","capa":"detrás",
               "posicion":{"x":0.5,"y":0.2,"escala":1.2,"giro":10},"desbloqueo":{"nivel":5}}""",
            Charsets.UTF_8,
        )
        val r = accImporter.import(dir.absolutePath)
        val a = assertNotNull(r.accessory, r.error)
        assertEquals("gorro-rana", a.pack.id)
        assertEquals("accesorio.png", a.pack.image)
        assertEquals("detras", a.pack.layer)
        assertTrue(File(a.imagePath).isFile)
        assertEquals(listOf("gorro-rana"), accImporter.list().map { it.pack.id })

        val def = com.aoimelody.core.PetAccessories.fromInstalled(a)
        assertEquals("custom:gorro-rana", def.id)
        assertTrue(def.behind)
        assertEquals(com.aoimelody.core.AccessoryUnlock.Level(5), def.unlock)
        assertTrue(!com.aoimelody.core.PetAccessories.isUnlocked(def, 4, emptySet()))
        assertTrue(com.aoimelody.core.PetAccessories.isUnlocked(def, 5, emptySet()))

        accImporter.delete("gorro-rana")
        assertTrue(accImporter.list().isEmpty())
    }

    @Test fun accessoryLoosePngAndValidation() {
        val png = File(root, "estrella_fugaz.png")
        ImageIO.write(accImage(transparent = false), "png", png)
        val r = accImporter.import(png.absolutePath)
        val a = assertNotNull(r.accessory, r.error)
        assertEquals("estrella fugaz", a.pack.name)
        assertTrue(r.warnings.any { "transparente" in it }, "debería avisar del fondo opaco")

        val big = File(root, "grande.png")
        ImageIO.write(accImage(200, 200), "png", big)
        assertTrue(accImporter.import(big.absolutePath).error!!.contains("128"))

        val dir = File(root, "mal").apply { mkdirs() }
        ImageIO.write(accImage(), "png", File(dir, "a.png"))
        File(dir, "accesorio.json").writeText("""{"formato":1,"imagen":"a.png","capa":"arriba"}""")
        assertTrue(accImporter.import(dir.absolutePath).error!!.contains("capa"))
    }

    @Test fun accessoryUnlockNotifications() {
        val all = com.aoimelody.core.PetAccessories.builtIn
        val ids = all.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "ids de accesorios repetidos")
        val known = com.aoimelody.core.Achievements.all.map { it.id }.toSet()
        all.forEach { d -> (d.unlock as? com.aoimelody.core.AccessoryUnlock.Achievement)?.let { assertTrue(it.id in known, "logro desconocido ${it.id}") } }
        val news = com.aoimelody.core.PetAccessories.newlyUnlocked(all, 4, 5, emptySet(), setOf("night_owl"))
        assertEquals(setOf("star", "moon"), news.map { it.id }.toSet())
    }
}
