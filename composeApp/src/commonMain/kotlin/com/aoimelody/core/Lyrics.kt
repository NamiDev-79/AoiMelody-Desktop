package com.aoimelody.core

data class LyricLine(val timeMs: Long, val text: String)

/** De dónde salió la letra que se muestra. */
enum class LyricsSource { USER, LOCAL, EMBEDDED, CACHE, WEB }

/** Letra cargada con su origen; [provider] es la API (LRCLIB, lyrics.ovh…) cuando vino de la web. */
data class LyricsDoc(val text: String, val source: LyricsSource, val provider: String? = null) {
    val label: String get() = when (source) {
        LyricsSource.USER -> if (provider != null) "Versión elegida · $provider" else "Editada por ti"
        LyricsSource.LOCAL -> "Archivo .lrc local"
        LyricsSource.EMBEDDED -> "Incrustada en el archivo"
        LyricsSource.CACHE -> "Caché" + (provider?.let { " · $it" } ?: "")
        LyricsSource.WEB -> provider ?: "Web"
    }
}

/** Una versión de letra encontrada en una API. */
data class LyricsCandidate(
    val provider: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int?,
    val text: String,
) {
    val synced: Boolean get() = Lrc.parse(text) != null
}

sealed interface LyricsState {
    data object None : LyricsState
    data object Loading : LyricsState
    data class NotFound(val message: String) : LyricsState
    data class Plain(val text: String) : LyricsState
    data class Synced(val lines: List<LyricLine>) : LyricsState
}

/** Parser de archivos LRC ([mm:ss.xx] texto). */
object Lrc {
    private val stamp = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val offsetTag = Regex("""\[offset:\s*([+-]?\d+)]""", RegexOption.IGNORE_CASE)

    fun parse(text: String): List<LyricLine>? {
        val offset = offsetTag.find(text)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val out = ArrayList<LyricLine>()
        for (raw in text.lineSequence()) {
            val matches = stamp.findAll(raw).toList()
            if (matches.isEmpty()) continue
            val lyric = raw.substring(matches.last().range.last + 1).trim()
            for (m in matches) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val fracRaw = m.groupValues[3]
                val frac = when (fracRaw.length) {
                    0 -> 0L
                    1 -> fracRaw.toLong() * 100
                    2 -> fracRaw.toLong() * 10
                    else -> fracRaw.take(3).toLong()
                }
                out += LyricLine((min * 60_000 + sec * 1000 + frac - offset).coerceAtLeast(0), lyric)
            }
        }
        if (out.size < 2) return null
        return out.sortedBy { it.timeMs }
    }

    private val idTag = Regex("""^\s*\[(re|by|ar|ti|al|au|length|offset|ve|tool):[^]]*]\s*$""", RegexOption.IGNORE_CASE)

    /** Quita las etiquetas de cabecera ([ar:], [re:]…) para mostrar letra sin sincronizar. */
    fun stripTags(text: String): String = text.lineSequence().filterNot { idTag.matches(it) }.joinToString("\n").trim()

    /** Proveedor guardado en la etiqueta [re:AoiMelody · X] de la caché. */
    fun providerTag(text: String): String? =
        Regex("""\[re:AoiMelody · ([^]]+)]""").find(text)?.groupValues?.get(1)?.trim()

    fun withProviderTag(text: String, provider: String?): String =
        if (provider == null) stripProvider(text) else "[re:AoiMelody · $provider]\n" + stripProvider(text)

    private fun stripProvider(text: String) = text.replace(Regex("""^\[re:AoiMelody[^]]*]\r?\n?"""), "")

    /** Marca de tiempo LRC para [ms]: [mm:ss.xx]. */
    fun stamp(ms: Long): String {
        val cs = (ms.coerceAtLeast(0) / 10)
        return "[%02d:%02d.%02d]".format(cs / 6000, (cs / 100) % 60, cs % 100)
    }

    fun currentIndex(lines: List<LyricLine>, positionMs: Long): Int {
        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (lines[mid].timeMs <= positionMs) { ans = mid; lo = mid + 1 } else hi = mid - 1
        }
        return ans
    }
}
