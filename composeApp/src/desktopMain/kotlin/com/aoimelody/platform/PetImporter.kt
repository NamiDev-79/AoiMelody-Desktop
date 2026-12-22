package com.aoimelody.platform

import com.aoimelody.core.ACCESSORY_MAX_SIDE
import com.aoimelody.core.AccessoryImportResult
import com.aoimelody.core.InstalledAccessory
import com.aoimelody.core.AccessoryPack
import com.aoimelody.core.InstalledPet
import com.aoimelody.core.PET_COLUMNS
import com.aoimelody.core.PET_FRAME
import com.aoimelody.core.PET_MAX_FRAMES
import com.aoimelody.core.PET_MAX_SHEET_BYTES
import com.aoimelody.core.PET_TICK_MS
import com.aoimelody.core.PetAnim
import com.aoimelody.core.PetAnims
import com.aoimelody.core.PetImportResult
import com.aoimelody.core.PetPack
import com.aoimelody.core.PetStage
import com.aoimelody.core.structureError
import kotlinx.serialization.json.Json
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Codec
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import java.io.File
import kotlin.math.roundToInt

/**
 * Importa, valida y normaliza mascotas (sistema-de-mascotas.md, secciones 2 y 6).
 *
 * Acepta una carpeta con `mascota.json` + hojas PNG (o GIF/WebP animados en «hoja» o en
 * «archivo» de cada animación), o un único archivo animado (una etapa con «reposo»).
 * Todo se guarda normalizado: hojas PNG de 8 columnas con celdas de 96×96, alfa 0/255 y
 * listas de frames a 8 fps.
 */
class PetImporter(private val petsDir: File) {
    // Puede usarse antes de que Compose abra la primera ventana, cuando la librería nativa de Skia aún no está cargada.
    init { org.jetbrains.skia.impl.Library.staticLoad() }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    private class PetError(message: String) : Exception(message)
    private fun fail(msg: String): Nothing = throw PetError(msg)

    /** Frame RGBA sin premultiplicar. */
    private class Frame(val w: Int, val h: Int, val rgba: ByteArray)

    private enum class Kind { PNG, APNG, GIF, WEBP }

    init { petsDir.mkdirs() }

    fun list(): List<InstalledPet> = petsDir.listFiles().orEmpty().filter { it.isDirectory && !it.name.startsWith(".") }.mapNotNull { d ->
        runCatching {
            val p = json.decodeFromString<PetPack>(File(d, "mascota.json").readText(Charsets.UTF_8))
            if (p.structureError() == null && p.stages.all { File(d, it.sheet).isFile }) InstalledPet(p, d.absolutePath) else null
        }.getOrNull()
    }.sortedBy { it.pack.name.lowercase() }

    fun delete(id: String) {
        val dir = File(petsDir, slug(id))
        if (slug(id).isNotBlank() && dir.parentFile == petsDir) dir.deleteRecursively()
    }

    fun import(path: String): PetImportResult = try {
        val src = File(path)
        val warnings = mutableListOf<String>()
        val pet = when {
            src.isDirectory -> importFolder(src, warnings)
            src.isFile && src.name.equals("mascota.json", ignoreCase = true) -> importFolder(src.parentFile, warnings)
            src.isFile -> importSingleFile(src, warnings)
            else -> fail("No se encontró «${src.name}».")
        }
        PetImportResult(pet = pet, warnings = warnings)
    } catch (e: PetError) {
        PetImportResult(error = e.message)
    } catch (e: Exception) {
        PetImportResult(error = "No se pudo importar la mascota: ${e.message ?: e::class.simpleName}")
    }

    // ───────────── Entradas ─────────────

    private fun importFolder(dir: File, warnings: MutableList<String>): InstalledPet {
        val jsonFile = File(dir, "mascota.json")
        if (!jsonFile.isFile) fail("La carpeta «${dir.name}» no tiene un archivo mascota.json.")
        val pack = runCatching { json.decodeFromString<PetPack>(jsonFile.readText(Charsets.UTF_8)) }
            .getOrElse { fail("mascota.json no es un JSON válido: ${it.message?.lineSequence()?.firstOrNull()}") }
        if (pack.format != 1) fail("Esta mascota usa el formato ${pack.format}; AoiMelody entiende el formato 1.")
        return build(pack, dir, warnings)
    }

    private fun importSingleFile(file: File, warnings: MutableList<String>): InstalledPet {
        val base = file.nameWithoutExtension
        val pack = PetPack(
            id = slug(base), name = base.replace('_', ' ').replace('-', ' ').trim().ifBlank { "Mascota" },
            stages = listOf(PetStage(id = "etapa1", name = "Etapa 1", level = 1, sheet = file.name)),
        )
        return build(pack, file.parentFile, warnings, single = true)
    }

    // ───────────── Construcción ─────────────

    private fun build(pack: PetPack, dir: File, warnings: MutableList<String>, single: Boolean = false): InstalledPet {
        // Un archivo suelto no trae «reposo»: se genera a partir de sus frames.
        if (!single) pack.structureError()?.let { fail(it) }
        if (pack.fps != 8) warnings += "La mascota indica ${pack.fps} fps; AoiMelody siempre la reproduce a 8 fps."

        val id = slug(pack.id.ifBlank { pack.name }).ifBlank { "mascota" }
        val tmp = File(petsDir, ".$id.tmp").apply { deleteRecursively(); mkdirs() }
        try {
            val usedIds = mutableSetOf<String>()
            val stages = pack.stages.mapIndexed { i, s ->
                var sid = slug(s.id).ifBlank { "etapa${i + 1}" }
                while (!usedIds.add(sid)) sid += "-b"
                buildStage(pack, s, sid, i, dir, tmp, warnings)
            }
            val normalized = pack.copy(id = id, name = pack.name.ifBlank { id }, frame = PET_FRAME, fps = 8, stages = stages)
            normalized.structureError()?.let { fail(it) }
            File(tmp, "mascota.json").writeText(json.encodeToString(PetPack.serializer(), normalized), Charsets.UTF_8)
            val out = File(petsDir, id)
            out.deleteRecursively()
            if (!tmp.renameTo(out)) tmp.copyRecursively(out, overwrite = true)
            return InstalledPet(normalized, out.absolutePath)
        } finally {
            if (tmp.exists()) tmp.deleteRecursively()
        }
    }

    private fun buildStage(pack: PetPack, s: PetStage, sid: String, index: Int, dir: File, out: File, warnings: MutableList<String>): PetStage {
        val label = s.name.ifBlank { sid }
        val frames = mutableListOf<Frame>()
        val anims = LinkedHashMap<String, PetAnim>()

        // Hoja principal: PNG en cuadrícula, o GIF/WebP animado que se convierte en hoja
        val sheetFile = resolveInside(dir, s.sheet) ?: fail("No se encontró la hoja «${s.sheet}» de la etapa «$label».")
        val (sheetBytes, kind) = readChecked(sheetFile)
        var autoIdle: List<Int>? = null
        if (kind == Kind.PNG) {
            frames += decodeSheet(sheetFile, sheetBytes, pack.frame)
        } else {
            val decoded = decodeAnimated(sheetFile, sheetBytes, kind)
            autoIdle = ticks(decoded, base = 0)
            frames += decoded.map { it.first }
        }
        val sheetCount = frames.size

        // Animaciones declaradas
        s.animations.forEach { (name, a) ->
            if (name !in PetAnims.all) warnings += "La animación «$name» de «$label» no es una de las conocidas; se guarda pero no se usa."
            when {
                a.file != null -> {
                    val f = resolveInside(dir, a.file) ?: fail("No se encontró «${a.file}» (animación «$name» de «$label»).")
                    val (bytes, k) = readChecked(f)
                    val decoded = if (k == Kind.PNG) decodeSheet(f, bytes, pack.frame).map { it to PET_TICK_MS.toInt() } else decodeAnimated(f, bytes, k)
                    anims[name] = PetAnim(ticks(decoded, base = frames.size), a.loop)
                    frames += decoded.map { it.first }
                }
                a.frames.isNotEmpty() -> {
                    a.frames.firstOrNull { it >= sheetCount }?.let {
                        fail("La animación «$name» de «$label» usa el frame $it, pero la hoja «${s.sheet}» solo tiene $sheetCount (del 0 al ${sheetCount - 1}).")
                    }
                    anims[name] = PetAnim(a.frames, a.loop)
                }
            }
        }
        if (anims[PetAnims.IDLE] == null) {
            anims[PetAnims.IDLE] = PetAnim(autoIdle ?: (0 until sheetCount).toList(), loop = true)
            if (autoIdle == null && sheetCount > 1) warnings += "«$label» no define «reposo»: se usan todos los frames de la hoja en orden."
        }
        if (frames.size > PET_MAX_FRAMES) fail("La etapa «$label» tiene ${frames.size} frames en total; el máximo es $PET_MAX_FRAMES.")

        // Normalizar: alfa 0/255 y frames centrados en celdas de 96×96
        var semi = 0
        val colors = HashSet<Int>()
        val cells = frames.map { f ->
            val cell = ByteArray(PET_FRAME * PET_FRAME * 4)
            val ox = (PET_FRAME - f.w) / 2
            val oy = (PET_FRAME - f.h) / 2
            for (y in 0 until f.h) for (x in 0 until f.w) {
                val si = (y * f.w + x) * 4
                val a = f.rgba[si + 3].toInt() and 0xFF
                if (a in 1..254) semi++
                if (a < 128) continue
                val di = ((y + oy) * PET_FRAME + (x + ox)) * 4
                cell[di] = f.rgba[si]; cell[di + 1] = f.rgba[si + 1]; cell[di + 2] = f.rgba[si + 2]; cell[di + 3] = 0xFF.toByte()
                colors += ((f.rgba[si].toInt() and 0xFF) shl 16) or ((f.rgba[si + 1].toInt() and 0xFF) shl 8) or (f.rgba[si + 2].toInt() and 0xFF)
            }
            cell
        }
        if (semi > 0) warnings += "«$label» tenía $semi píxeles semitransparentes; se ajustaron a opaco o transparente (el formato solo admite alfa 0 o 255)."
        if (colors.size > 32) warnings += "«$label» usa ${colors.size} colores; el formato recomienda de 8 a 16 y como máximo 32."

        // Hoja final de 8 columnas
        val rows = ((cells.size + PET_COLUMNS - 1) / PET_COLUMNS).coerceAtLeast(1)
        val w = PET_COLUMNS * PET_FRAME
        val h = rows * PET_FRAME
        val sheet = ByteArray(w * h * 4)
        cells.forEachIndexed { i, cell ->
            val cx = (i % PET_COLUMNS) * PET_FRAME
            val cy = (i / PET_COLUMNS) * PET_FRAME
            for (y in 0 until PET_FRAME) System.arraycopy(cell, y * PET_FRAME * 4, sheet, ((cy + y) * w + cx) * 4, PET_FRAME * 4)
        }
        val fileName = "$sid.png"
        File(out, fileName).writeBytes(encodePng(w, h, sheet))
        return PetStage(id = sid, name = s.name.ifBlank { "Etapa ${index + 1}" }, level = s.level, sheet = fileName, animations = anims)
    }

    // ───────────── Lectura y validación de imágenes ─────────────

    private fun readChecked(f: File): Pair<ByteArray, Kind> {
        if (f.length() > PET_MAX_SHEET_BYTES) {
            fail("«${f.name}» pesa ${"%.1f".format(f.length() / 1048576.0)} MB; el máximo por hoja es 2 MB.")
        }
        val bytes = f.readBytes()
        val kind = sniff(bytes) ?: fail("«${f.name}» no es una imagen PNG, APNG, GIF ni WebP (se comprueba el contenido, no la extensión).")
        return bytes to kind
    }

    /** Firma del archivo: PNG (APNG si tiene el bloque `acTL` antes de los datos), GIF o WebP. */
    private fun sniff(b: ByteArray): Kind? {
        fun at(i: Int, s: String) = b.size >= i + s.length && s.indices.all { b[i + it] == s[it].code.toByte() }
        if (b.size >= 8 && (b[0].toInt() and 0xFF) == 0x89 && at(1, "PNG\r\n")) {
            var i = 8
            while (i + 8 <= b.size) {
                val len = ((b[i].toInt() and 0xFF) shl 24) or ((b[i + 1].toInt() and 0xFF) shl 16) or
                    ((b[i + 2].toInt() and 0xFF) shl 8) or (b[i + 3].toInt() and 0xFF)
                if (at(i + 4, "acTL")) return Kind.APNG
                if (at(i + 4, "IDAT") || len < 0) break
                i += 12 + len
            }
            return Kind.PNG
        }
        if (at(0, "GIF87a") || at(0, "GIF89a")) return Kind.GIF
        if (at(0, "RIFF") && at(8, "WEBP")) return Kind.WEBP
        return null
    }

    private fun checkFrameSize(w: Int, h: Int) {
        if (w > PET_FRAME || h > PET_FRAME) fail("Los frames deben medir $PET_FRAME×$PET_FRAME px como máximo. Este mide ${w}×${h}.")
    }

    /**
     * Hoja PNG estática en cuadrícula de `frame` px. Una imagen de 96×96 o menos que no encaja
     * en la cuadrícula se toma como un único frame (se centrará).
     */
    private fun decodeSheet(f: File, bytes: ByteArray, frame: Int): List<Frame> {
        val img = Image.makeFromEncoded(bytes)
        val w = img.width
        val h = img.height
        val rgba = pixels(img)
        val fitsGrid = w % frame == 0 && h % frame == 0
        if (!fitsGrid && w <= PET_FRAME && h <= PET_FRAME) return listOf(Frame(w, h, rgba))
        if (!fitsGrid) fail("La hoja «${f.name}» mide ${w}×${h} px, que no es múltiplo del frame de $frame px.")
        val cols = w / frame
        val rows = h / frame
        if (cols > PET_COLUMNS) fail("La hoja «${f.name}» tiene $cols columnas; el formato usa $PET_COLUMNS (${PET_COLUMNS * frame} px de ancho con frames de $frame px).")
        if (cols * rows > PET_MAX_FRAMES) fail("La hoja «${f.name}» tiene ${cols * rows} frames; el máximo es $PET_MAX_FRAMES por etapa.")
        val all = List(cols * rows) { i ->
            val cx = (i % cols) * frame
            val cy = (i / cols) * frame
            val out = ByteArray(frame * frame * 4)
            for (y in 0 until frame) System.arraycopy(rgba, ((cy + y) * w + cx) * 4, out, y * frame * 4, frame * 4)
            Frame(frame, frame, out)
        }
        // Las celdas vacías del final de la hoja no cuentan como frames
        val last = all.indexOfLast { fr -> (3 until fr.rgba.size step 4).any { fr.rgba[it] != 0.toByte() } }
        return all.take((last + 1).coerceAtLeast(1))
    }

    /** GIF, WebP animado y APNG (si Skia lo decodifica): frames + duración de cada uno en ms. */
    private fun decodeAnimated(f: File, bytes: ByteArray, kind: Kind): List<Pair<Frame, Int>> {
        val codec = Codec.makeFromData(Data.makeFromBytes(bytes))
        try {
            val w = codec.width
            val h = codec.height
            checkFrameSize(w, h)
            val n = codec.frameCount.coerceAtLeast(1)
            if (kind == Kind.APNG && codec.frameCount <= 1) {
                fail("Este APNG animado no se pudo leer («${f.name}»). Expórtalo como GIF, WebP animado u hoja PNG.")
            }
            if (n > PET_MAX_FRAMES) fail("«${f.name}» tiene $n frames; el máximo es $PET_MAX_FRAMES por etapa.")
            val infos = codec.framesInfo
            val info = ImageInfo(w, h, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
            return List(n) { i ->
                val bmp = Bitmap()
                bmp.allocPixels(info)
                codec.readPixels(bmp, i)
                val px = bmp.readPixels(info, w * 4, 0, 0) ?: fail("No se pudo leer el frame $i de «${f.name}».")
                bmp.close()
                Frame(w, h, px) to (infos.getOrNull(i)?.duration ?: 100)
            }
        } finally {
            codec.close()
        }
    }

    /** Retrasos → lista de frames a 8 fps: cada retraso se redondea a múltiplos de 125 ms (mínimo 1 tick). */
    private fun ticks(decoded: List<Pair<Frame, Int>>, base: Int): List<Int> =
        decoded.flatMapIndexed { i, (_, ms) ->
            val reps = (ms.coerceAtLeast(1) / PET_TICK_MS.toDouble()).roundToInt().coerceAtLeast(1)
            List(reps) { base + i }
        }

    private fun pixels(img: Image): ByteArray {
        val info = ImageInfo(img.width, img.height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
        val bmp = Bitmap()
        bmp.allocPixels(info)
        img.readPixels(bmp, 0, 0)
        val px = bmp.readPixels(info, img.width * 4, 0, 0) ?: fail("No se pudo leer la imagen.")
        bmp.close()
        return px
    }

    private fun encodePng(w: Int, h: Int, rgba: ByteArray): ByteArray {
        val info = ImageInfo(w, h, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
        val bmp = Bitmap()
        bmp.allocPixels(info)
        bmp.installPixels(info, rgba, w * 4)
        val img = Image.makeFromBitmap(bmp)
        val data = img.encodeToData(EncodedImageFormat.PNG) ?: fail("No se pudo guardar la hoja.")
        return data.bytes
    }

    /** Solo archivos dentro de la carpeta de la mascota (nada de rutas con «..»). */
    private fun resolveInside(dir: File, name: String): File? {
        if (name.isBlank()) return null
        val root = dir.canonicalFile
        val f = File(root, name).canonicalFile
        return f.takeIf { it.isFile && it.path.startsWith(root.path + File.separator) }
    }

    private fun slug(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "").lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(40)
}

/**
 * Importa accesorios de mascota (sistema-de-mascotas.md, sección «Accesorios»): una carpeta con
 * `accesorio.json` + su imagen, o un PNG/WebP/GIF suelto (se usa su primer frame). Se guardan
 * normalizados como `accesorio.json` + `accesorio.png`.
 */
class AccessoryImporter(private val dir: File) {
    init {
        org.jetbrains.skia.impl.Library.staticLoad()
        dir.mkdirs()
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    private class AccError(message: String) : Exception(message)
    private fun fail(msg: String): Nothing = throw AccError(msg)

    fun list(): List<InstalledAccessory> = dir.listFiles().orEmpty().filter { it.isDirectory && !it.name.startsWith(".") }.mapNotNull { d ->
        runCatching {
            val p = json.decodeFromString<AccessoryPack>(File(d, "accesorio.json").readText(Charsets.UTF_8))
            if (p.structureError() == null && File(d, p.image).isFile) InstalledAccessory(p, d.absolutePath) else null
        }.getOrNull()
    }.sortedBy { it.pack.name.lowercase() }

    fun delete(id: String) {
        val d = File(dir, slug(id))
        if (slug(id).isNotBlank() && d.parentFile == dir) d.deleteRecursively()
    }

    fun import(path: String): AccessoryImportResult = try {
        val src = File(path)
        val warnings = mutableListOf<String>()
        val (pack, base) = when {
            src.isDirectory -> readPack(File(src, "accesorio.json")) to src
            src.isFile && src.name.endsWith(".json", ignoreCase = true) -> readPack(src) to src.parentFile
            src.isFile -> {
                val name = src.nameWithoutExtension.replace('_', ' ').replace('-', ' ').trim().ifBlank { "Accesorio" }
                AccessoryPack(id = slug(src.nameWithoutExtension), name = name, image = src.name) to src.parentFile
            }
            else -> fail("No se encontró «${src.name}».")
        }
        AccessoryImportResult(accessory = build(pack, base, warnings), warnings = warnings)
    } catch (e: AccError) {
        AccessoryImportResult(error = e.message)
    } catch (e: Exception) {
        AccessoryImportResult(error = "No se pudo importar el accesorio: ${e.message ?: e::class.simpleName}")
    }

    private fun readPack(f: File): AccessoryPack {
        if (!f.isFile) fail("La carpeta no tiene un archivo accesorio.json.")
        return runCatching { json.decodeFromString<AccessoryPack>(f.readText(Charsets.UTF_8)) }
            .getOrElse { fail("accesorio.json no es un JSON válido: ${it.message?.lineSequence()?.firstOrNull()}") }
    }

    private fun build(pack: AccessoryPack, base: File, warnings: MutableList<String>): InstalledAccessory {
        pack.structureError()?.let { fail(it) }
        val imgFile = File(base, pack.image)
        if (!imgFile.isFile) fail("No se encuentra la imagen «${pack.image}» junto a accesorio.json.")
        if (imgFile.length() > 512 * 1024) fail("«${pack.image}» pesa más de 512 KB; un accesorio pixel-art debería ocupar muy poco.")
        val img = runCatching { Image.makeFromEncoded(imgFile.readBytes()) }.getOrNull()
            ?: fail("«${pack.image}» no es una imagen válida (usa PNG con transparencia).")
        if (img.width > ACCESSORY_MAX_SIDE || img.height > ACCESSORY_MAX_SIDE) {
            fail("«${pack.image}» mide ${img.width}×${img.height} px; el máximo es $ACCESSORY_MAX_SIDE×$ACCESSORY_MAX_SIDE. Dibújalo a su tamaño real de pixel-art.")
        }
        val bmp = Bitmap.makeFromImage(img)
        val corners = listOf(0 to 0, img.width - 1 to 0, 0 to img.height - 1, img.width - 1 to img.height - 1)
        if (corners.all { (x, y) -> (bmp.getColor(x, y) ushr 24) == 0xFF }) {
            warnings += "La imagen no parece tener fondo transparente: se verá como un recuadro sobre la mascota."
        }
        if (img.width != img.height) warnings += "La imagen no es cuadrada (${img.width}×${img.height}); se encaja sin deformarla."

        val id = slug(pack.id.ifBlank { pack.name }).ifBlank { "accesorio" }
        val tmp = File(dir, ".$id.tmp").apply { deleteRecursively(); mkdirs() }
        try {
            val data = img.encodeToData(EncodedImageFormat.PNG) ?: fail("No se pudo guardar la imagen.")
            File(tmp, "accesorio.png").writeBytes(data.bytes)
            val normalized = pack.copy(id = id, name = pack.name.ifBlank { id }, image = "accesorio.png", layer = if (pack.layer.trim().lowercase().startsWith("detr")) "detras" else "delante")
            File(tmp, "accesorio.json").writeText(json.encodeToString(AccessoryPack.serializer(), normalized), Charsets.UTF_8)
            val out = File(dir, id)
            out.deleteRecursively()
            if (!tmp.renameTo(out)) tmp.copyRecursively(out, overwrite = true)
            return InstalledAccessory(normalized, out.absolutePath)
        } finally {
            tmp.deleteRecursively()
        }
    }

    private fun slug(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "").lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(40)
}
