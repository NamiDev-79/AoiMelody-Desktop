package com.aoimelody.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ═══════════════════════════════════════════════════════════════════════════
//  Sistema de mascotas — ver sistema-de-mascotas.md
//  Formato: mascota.json + una hoja PNG por etapa (8 columnas, frames de 96×96, 8 fps).
// ═══════════════════════════════════════════════════════════════════════════

/** Tamaño fijo del frame una vez importado (las hojas se normalizan a esta celda). */
const val PET_FRAME = 96
const val PET_COLUMNS = 8
const val PET_MAX_FRAMES = 64
const val PET_TICK_MS = 125L
const val PET_MAX_SHEET_BYTES = 2L * 1024 * 1024

@Serializable
data class PetPack(
    @SerialName("formato") val format: Int = 1,
    val id: String = "",
    @SerialName("nombre") val name: String = "",
    @SerialName("autor") val author: String = "",
    @SerialName("licencia") val license: String = "",
    val frame: Int = PET_FRAME,
    val fps: Int = 8,
    @SerialName("etapas") val stages: List<PetStage> = emptyList(),
)

@Serializable
data class PetStage(
    val id: String = "",
    @SerialName("nombre") val name: String = "",
    @SerialName("nivel") val level: Int = 1,
    /** Hoja PNG de la etapa (o, al importar, un GIF/WebP animado que se convierte en hoja). */
    @SerialName("hoja") val sheet: String = "",
    @SerialName("animaciones") val animations: Map<String, PetAnim> = emptyMap(),
)

@Serializable
data class PetAnim(
    val frames: List<Int> = emptyList(),
    @SerialName("bucle") val loop: Boolean = true,
    /** Solo al importar: archivo animado (GIF/WebP) cuyos frames se añaden a la hoja de la etapa. */
    @SerialName("archivo") val file: String? = null,
)

/** Mascota instalada en el equipo: su JSON normalizado y la carpeta donde están las hojas. */
data class InstalledPet(val pack: PetPack, val dir: String) {
    fun sheetPath(stage: Int): String = "$dir/${pack.stages[stage].sheet}"
}

/** Resultado de importar: la mascota instalada o un error concreto, más avisos no bloqueantes. */
data class PetImportResult(val pet: InstalledPet? = null, val error: String? = null, val warnings: List<String> = emptyList())

/** Animaciones que entiende el sistema. */
object PetAnims {
    const val IDLE = "reposo"
    const val BLINK = "parpadeo"
    const val DANCE = "baile"
    const val SLEEP = "dormida"
    const val CELEBRATE = "celebrar"
    const val SAD = "triste"
    const val REUNION = "reencuentro"
    val all = listOf(IDLE, BLINK, DANCE, SLEEP, CELEBRATE, SAD, REUNION)
}

/**
 * Validación de la estructura del JSON (sin mirar las imágenes; eso lo hace la plataforma).
 * Devuelve el primer error con un mensaje concreto, o null si es válida.
 */
fun PetPack.structureError(): String? {
    if (stages.isEmpty()) return "La mascota no tiene etapas. Necesita al menos una con la animación «reposo»."
    if (stages.size > 3) return "Una mascota tiene de 1 a 3 etapas. Esta tiene ${stages.size}."
    if (stages.first().level != 1) return "La primera etapa debe empezar en el nivel 1 (está en el ${stages.first().level})."
    stages.zipWithNext().forEach { (a, b) ->
        if (b.level <= a.level) return "Los niveles de las etapas deben crecer: «${b.name.ifBlank { b.id }}» (nivel ${b.level}) no es mayor que «${a.name.ifBlank { a.id }}» (nivel ${a.level})."
    }
    if (frame !in 1..PET_FRAME) return "Los frames deben medir $PET_FRAME×$PET_FRAME px como máximo. Este mide $frame×$frame."
    stages.forEachIndexed { i, s ->
        val label = s.name.ifBlank { s.id.ifBlank { "etapa ${i + 1}" } }
        if (s.sheet.isBlank()) return "La etapa «$label» no indica su hoja («hoja»)."
        val idle = s.animations[PetAnims.IDLE]
        if (idle == null) return "La etapa «$label» no tiene la animación «reposo», que es obligatoria."
        if (idle.frames.isEmpty() && idle.file == null) return "La animación «reposo» de «$label» no tiene frames."
        s.animations.forEach { (name, a) ->
            a.frames.firstOrNull { it !in 0 until PET_MAX_FRAMES }?.let {
                return "La animación «$name» de «$label» usa el frame $it; los frames van de 0 a ${PET_MAX_FRAMES - 1}."
            }
        }
    }
    return null
}

// ─────────────────────────── Estados ───────────────────────────

enum class PetState(val label: String) {
    IDLE("en reposo"), DANCE("bailando"), SLEEP("dormida"), CELEBRATE("celebrando"), SAD("triste"), REUNION("contenta de verte")
}

/**
 * Cerebro de la mascota: un solo estado a la vez, siempre provocado por un evento real
 * (sección 4). Lo avanza un reloj único de 8 fps ([tick]); el UI solo lee [anim] y [animStart].
 */
class PetBrain {
    /** Reloj global de animación (ticks de 125 ms). Se detiene si [paused]. */
    var tick by mutableLongStateOf(0L); private set
    var paused by mutableStateOf(false)

    var state by mutableStateOf(PetState.IDLE); private set
    /** Animación que se está mostrando y el tick en que empezó. */
    var anim by mutableStateOf(PetAnims.IDLE); private set
    var animStart by mutableLongStateOf(1L); private set

    /** Tristeza por ausencia (4.1). [missedLong] = 7 días o más. */
    var sad by mutableStateOf(false); private set
    var missedLong by mutableStateOf(false); private set

    private var idleSinceMs = 0L
    private var sadSinceMs = 0L
    private var lastTouchMs = 0L
    private var nextBlinkTick = 0L
    /** Animación de una sola vez en curso (celebrar, reencuentro o parpadeo) y su duración en ticks. */
    private var oneShot: String? = null
    private var oneShotEnd = 0L
    private var pendingOneShot: String? = null

    /** Duración en ticks de una animación ya resuelta (la pone el controlador según la mascota activa). */
    var lengthOf: (String) -> Int = { 1 }
    var hasBlink: () -> Boolean = { false }

    /** Llamar al abrir la app. [lastListenMs] = última escucha real (0 si nunca). */
    fun start(nowMs: Long, lastListenMs: Long, missesYou: Boolean) {
        idleSinceMs = nowMs
        val days = if (lastListenMs > 0) (nowMs - lastListenMs) / 86_400_000L else 0
        if (missesYou && lastListenMs > 0 && days >= 3) {
            sad = true
            missedLong = days >= 7
            sadSinceMs = nowMs
        }
        scheduleBlink()
    }

    /** Un tick del reloj de 8 fps. */
    fun onTick(nowMs: Long, playing: Boolean) {
        if (paused) return
        tick++
        if (playing) idleSinceMs = nowMs

        // Fin de la tristeza: suena música (reencuentro) o pasa 1 minuto.
        if (sad && playing) endSad(reunion = true)
        else if (sad && nowMs - sadSinceMs >= 60_000) endSad(reunion = false)

        // ¿Terminó la animación de una sola vez?
        if (oneShot != null && tick >= oneShotEnd) oneShot = null
        if (oneShot == null && pendingOneShot != null) {
            startOneShot(pendingOneShot!!)
            pendingOneShot = null
        }

        val base = when {
            sad -> PetState.SAD
            playing -> PetState.DANCE
            nowMs - idleSinceMs >= 120_000 -> PetState.SLEEP
            else -> PetState.IDLE
        }
        if (oneShot == null) {
            // Parpadeo intercalado en reposo: el único elemento aleatorio permitido.
            if (base == PetState.IDLE && hasBlink() && tick >= nextBlinkTick) {
                state = base
                startOneShot(PetAnims.BLINK)
                scheduleBlink()
                return
            }
            val wanted = when (base) {
                PetState.IDLE -> PetAnims.IDLE
                PetState.DANCE -> PetAnims.DANCE
                PetState.SLEEP -> PetAnims.SLEEP
                PetState.SAD -> PetAnims.SAD
                else -> PetAnims.IDLE
            }
            state = base
            setAnim(wanted)
        }
    }

    /** Subida de nivel o logro: una sola celebración aunque lleguen varios eventos seguidos. */
    fun celebrate() {
        if (oneShot == PetAnims.CELEBRATE || oneShot == PetAnims.REUNION || pendingOneShot != null) return
        if (oneShot != null && oneShot != PetAnims.BLINK) pendingOneShot = PetAnims.CELEBRATE else startOneShot(PetAnims.CELEBRATE)
    }

    /** Tocar la mascota: despierta, termina la tristeza y celebra como máximo una vez cada 10 s. */
    fun touch(nowMs: Long) {
        idleSinceMs = nowMs
        if (sad) { endSad(reunion = true); return }
        if (nowMs - lastTouchMs < 10_000) return
        lastTouchMs = nowMs
        celebrate()
    }

    /** Desactivar la tristeza desde ajustes la quita sin más. */
    fun clearSad() { sad = false }

    private fun endSad(reunion: Boolean) {
        sad = false
        if (reunion) { oneShot = null; startOneShot(PetAnims.REUNION) }
    }

    private fun startOneShot(name: String) {
        oneShot = name
        state = when (name) {
            PetAnims.CELEBRATE -> PetState.CELEBRATE
            PetAnims.REUNION -> PetState.REUNION
            else -> state
        }
        setAnim(name, force = true)
        oneShotEnd = animStart + lengthOf(name).coerceAtLeast(1)
    }

    private fun setAnim(name: String, force: Boolean = false) {
        if (!force && anim == name) return
        anim = name
        // La nueva animación empieza en su primer frame en el siguiente tick, sin interpolar.
        animStart = tick + 1
    }

    private fun scheduleBlink() {
        nextBlinkTick = tick + (24..56).random() // 3 a 7 s
    }
}

/**
 * Resuelve una animación con sus sustitutas (sección 3) y devuelve la lista de frames y si va en bucle.
 * `dormida` sin frames propios = primer frame de `reposo`, quieto.
 */
fun PetStage.resolve(name: String): PetAnim {
    fun has(n: String) = animations[n]?.frames?.isNotEmpty() == true
    val idle = animations[PetAnims.IDLE] ?: PetAnim(listOf(0))
    return when {
        has(name) -> animations.getValue(name)
        name == PetAnims.BLINK -> idle
        name == PetAnims.DANCE -> idle
        name == PetAnims.SLEEP -> PetAnim(listOf(idle.frames.firstOrNull() ?: 0), loop = true)
        name == PetAnims.CELEBRATE -> idle.copy(loop = false)
        name == PetAnims.SAD -> resolve(PetAnims.SLEEP)
        name == PetAnims.REUNION -> resolve(PetAnims.CELEBRATE).copy(loop = false)
        else -> idle
    }
}

/** Índice de etapa alcanzada para un nivel: la más alta cuyo nivel mínimo se cumple. */
fun PetPack.stageFor(level: Int): Int = stages.indexOfLast { level >= it.level }.coerceAtLeast(0)


// ═══════════════════════════════════════════════════════════════════════════
//  Accesorios de mascota — ver sistema-de-mascotas.md, sección «Accesorios»
//  Formato: accesorio.json + una imagen PNG (pixel-art, 128×128 como máximo), o un PNG suelto.
// ═══════════════════════════════════════════════════════════════════════════

const val ACCESSORY_MAX_SIDE = 128
const val ACCESSORY_MAX_EQUIPPED = 8

/** Posición dentro del cuadro de la mascota: centro en fracciones (0..1), escala y giro en grados. */
@Serializable
data class AccessoryPos(
    val x: Float = 0.5f,
    val y: Float = 0.3f,
    @SerialName("escala") val scale: Float = 1f,
    @SerialName("giro") val rotation: Float = 0f,
)

/** Condición de desbloqueo de un accesorio importado (opcional: sin ella está siempre disponible). */
@Serializable
data class AccessoryUnlockSpec(
    @SerialName("nivel") val level: Int? = null,
    @SerialName("logro") val achievement: String? = null,
)

/** accesorio.json */
@Serializable
data class AccessoryPack(
    @SerialName("formato") val format: Int = 1,
    val id: String = "",
    @SerialName("nombre") val name: String = "",
    @SerialName("autor") val author: String = "",
    @SerialName("licencia") val license: String = "",
    @SerialName("imagen") val image: String = "accesorio.png",
    /** «delante» (sobre la mascota) o «detras» (por detrás, p. ej. alas o un fondo). */
    @SerialName("capa") val layer: String = "delante",
    @SerialName("posicion") val position: AccessoryPos = AccessoryPos(),
    @SerialName("desbloqueo") val unlock: AccessoryUnlockSpec? = null,
)

/** Accesorio importado por el usuario, ya normalizado en su carpeta. */
data class InstalledAccessory(val pack: AccessoryPack, val dir: String) {
    val imagePath: String get() = "$dir/${pack.image}"
}

data class AccessoryImportResult(val accessory: InstalledAccessory? = null, val error: String? = null, val warnings: List<String> = emptyList())

/** Cómo se consigue un accesorio. */
sealed interface AccessoryUnlock {
    data object Free : AccessoryUnlock
    data class Level(val level: Int) : AccessoryUnlock
    data class Achievement(val id: String) : AccessoryUnlock
}

/**
 * Accesorio del catálogo (incluido o importado). Los incluidos se dibujan con `pixelart/accessory/<id>.png`
 * (y `pixelart/icon/<id>.png` en el catálogo); [emoji] es solo el recambio. Los importados llevan [imagePath].
 */
data class AccessoryDef(
    val id: String,
    val name: String,
    val emoji: String? = null,
    val imagePath: String? = null,
    val unlock: AccessoryUnlock = AccessoryUnlock.Free,
    val default: AccessoryPos = AccessoryPos(),
    val behind: Boolean = false,
    /** Decorado (un torii, un arcoíris): salvo que se pida, no sigue a la mascota. */
    val scenery: Boolean = false,
    val custom: Boolean = false,
    val author: String = "",
)

/** Accesorio colocado sobre una mascota concreta. */
@Serializable
data class PlacedAccessory(
    val id: String,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val flip: Boolean = false,
    val behind: Boolean = false,
    /** Fijo en su sitio (true) o siguiendo a la mascota (false); sin elegir, según el accesorio. */
    val pinned: Boolean? = null,
) {
    fun isPinned(d: AccessoryDef): Boolean = pinned ?: d.scenery
}

object PetAccessories {
    /** Centro en píxeles del cuadro de la mascota (96×96) y lado del dibujo: así sus píxeles miden lo mismo que los de ella. */
    private fun at(x: Float, y: Float, side: Int) = AccessoryPos(x / PET_FRAME, y / PET_FRAME, side / 32f)

    /** Catálogo incluido: se desbloquea subiendo de nivel o con logros concretos. */
    val builtIn: List<AccessoryDef> = listOf(
        AccessoryDef("note", "Nota musical", "🎵", unlock = AccessoryUnlock.Achievement("first_song"), default = at(72f, 38f, 16)),
        AccessoryDef("bow", "Lazo", "🎀", unlock = AccessoryUnlock.Level(2), default = at(57f, 44f, 18)),
        AccessoryDef("sakura", "Flor de cerezo", "🌸", unlock = AccessoryUnlock.Level(3), default = at(36f, 45f, 15)),
        AccessoryDef("star", "Estrella", "⭐", unlock = AccessoryUnlock.Level(5), default = at(23f, 42f, 15)),
        AccessoryDef("shades", "Gafas de sol", "🕶️", unlock = AccessoryUnlock.Level(8), default = at(47.5f, 60f, 28)),
        AccessoryDef("tophat", "Chistera", "🎩", unlock = AccessoryUnlock.Level(12), default = at(47.5f, 37f, 22)),
        AccessoryDef("sparkles", "Destellos", "✨", unlock = AccessoryUnlock.Level(16), default = at(73f, 42f, 20)),
        AccessoryDef("gem", "Gema", "💎", unlock = AccessoryUnlock.Level(20), default = at(47.5f, 77f, 11)),
        AccessoryDef("torii", "Torii", "⛩️", unlock = AccessoryUnlock.Level(30), default = at(48f, 46f, 84), behind = true, scenery = true),
        AccessoryDef("headphones", "Auriculares", "🎧", unlock = AccessoryUnlock.Achievement("hours_10"), default = at(47.5f, 53f, 42)),
        AccessoryDef("crown", "Corona", "👑", unlock = AccessoryUnlock.Achievement("center"), default = at(47.5f, 39f, 20)),
        AccessoryDef("mic", "Micrófono", "🎤", unlock = AccessoryUnlock.Achievement("karaoke"), default = at(64f, 76f, 18)),
        AccessoryDef("heart", "Corazón", "💖", unlock = AccessoryUnlock.Achievement("fav_10"), default = at(24f, 46f, 14)),
        AccessoryDef("flame", "Llama de racha", "🔥", unlock = AccessoryUnlock.Achievement("streak_3"), default = at(23f, 78f, 17)),
        AccessoryDef("moon", "Luna", "🌙", unlock = AccessoryUnlock.Achievement("night_owl"), default = at(23f, 36f, 18)),
        AccessoryDef("medal", "Medalla", "🏅", unlock = AccessoryUnlock.Achievement("plays_100"), default = at(47.5f, 79f, 14)),
        AccessoryDef("rainbow", "Arcoíris", "🌈", unlock = AccessoryUnlock.Achievement("rainbow"), default = at(48f, 54f, 72), behind = true, scenery = true),
        AccessoryDef("maple", "Hoja de arce", "🍁", unlock = AccessoryUnlock.Achievement("four_seasons"), default = at(36f, 44f, 20)),
        AccessoryDef("kadomatsu", "Kadomatsu", "🎍", unlock = AccessoryUnlock.Achievement("new_year"), default = at(18f, 75f, 26), scenery = true),
        AccessoryDef("cassette", "Casete", "📼", unlock = AccessoryUnlock.Achievement("rewind"), default = at(77f, 78f, 20)),
        AccessoryDef("palette", "Paleta", "🎨", unlock = AccessoryUnlock.Achievement("stylist"), default = at(20f, 78f, 20)),
        AccessoryDef("paw", "Huellita", "🐾", unlock = AccessoryUnlock.Achievement("pet_pal"), default = at(74f, 50f, 14)),
        AccessoryDef("lantern", "Farolillo", "🏮", unlock = AccessoryUnlock.Achievement("midnight"), default = at(18f, 52f, 19)),
        AccessoryDef("wave", "Ola", "🌊", unlock = AccessoryUnlock.Achievement("session_2h"), default = at(44f, 59f, 60), behind = true, scenery = true),
    )

    fun fromInstalled(a: InstalledAccessory): AccessoryDef = AccessoryDef(
        id = "custom:${a.pack.id}",
        name = a.pack.name.ifBlank { a.pack.id },
        imagePath = a.imagePath,
        unlock = when {
            a.pack.unlock?.level != null -> AccessoryUnlock.Level(a.pack.unlock.level)
            a.pack.unlock?.achievement != null -> AccessoryUnlock.Achievement(a.pack.unlock.achievement)
            else -> AccessoryUnlock.Free
        },
        default = a.pack.position,
        behind = a.pack.layer.trim().lowercase().startsWith("detr"),
        custom = true,
        author = a.pack.author,
    )

    fun isUnlocked(d: AccessoryDef, level: Int, achievements: Set<String>): Boolean = when (val u = d.unlock) {
        AccessoryUnlock.Free -> true
        is AccessoryUnlock.Level -> level >= u.level
        is AccessoryUnlock.Achievement -> u.id in achievements
    }

    /** Texto de cómo se consigue («Nivel 8», «Logro: Audiófilo»). */
    fun howTo(d: AccessoryDef): String = when (val u = d.unlock) {
        AccessoryUnlock.Free -> "Disponible"
        is AccessoryUnlock.Level -> "Nivel ${u.level}"
        is AccessoryUnlock.Achievement -> "Logro: ${Achievements.all.firstOrNull { it.id == u.id }?.title ?: u.id}"
    }

    /** Accesorios que pasan a estar disponibles entre dos estados (para avisar al desbloquearlos). */
    fun newlyUnlocked(defs: List<AccessoryDef>, levelBefore: Int, levelAfter: Int, achBefore: Set<String>, achAfter: Set<String>): List<AccessoryDef> =
        defs.filter { !isUnlocked(it, levelBefore, achBefore) && isUnlocked(it, levelAfter, achAfter) }

    fun place(d: AccessoryDef): PlacedAccessory =
        PlacedAccessory(d.id, d.default.x, d.default.y, d.default.scale.coerceIn(0.3f, 3f), d.default.rotation, behind = d.behind)
}

/** Validación de accesorio.json (la imagen la comprueba la plataforma). */
fun AccessoryPack.structureError(): String? {
    if (format != 1) return "Este accesorio usa el formato $format; AoiMelody entiende el formato 1."
    if (image.isBlank()) return "Falta «imagen»: el nombre del PNG del accesorio."
    val layerOk = layer.trim().lowercase().let { it == "delante" || it.startsWith("detr") }
    if (!layerOk) return "«capa» debe ser «delante» o «detras» (es «$layer»)."
    if (position.x !in 0f..1f || position.y !in 0f..1f) return "«posicion» x e y van de 0 a 1 (centro del accesorio dentro del cuadro de la mascota)."
    if (position.scale !in 0.3f..3f) return "«escala» va de 0.3 a 3 (1 = un tercio del ancho de la mascota)."
    if (unlock?.level != null && unlock.level !in 1..99) return "«desbloqueo.nivel» va de 1 a 99."
    return null
}
