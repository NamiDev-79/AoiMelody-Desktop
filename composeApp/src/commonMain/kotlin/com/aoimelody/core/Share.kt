package com.aoimelody.core

import com.aoimelody.model.Track
import kotlin.math.abs

/** Enlace para escuchar la canción. [exact] = lleva a la canción misma; si no, a una búsqueda. */
data class ShareLink(val url: String, val exact: Boolean, private val art: String? = null) {
    /** Portada pública en internet; null si no se conoce. */
    val cover: String? get() = art ?: url.takeIf { it.startsWith("https://youtu.be/") }?.let { "https://i.ytimg.com/vi/${it.substringAfterLast('/')}/mqdefault.jpg" }
    /** Lo que se lee en la tarjeta: la dirección si es corta y se puede teclear. */
    val label: String get() = if (exact && url.length <= 48) url.substringAfter("://").removePrefix("www.") else if (exact) "Escanea para escucharla" else "Búscala en YouTube"
}

/** Canción de un catálogo público, candidata a ser la que se comparte. */
data class CatalogSong(val id: Long, val title: String, val artist: String, val durationMs: Long, val art: String? = null)

object Share {
    private val noise = Regex(
        """\s*[\[(（【][^\])）】]*\b(official|music video|lyrics?|audio|visuali[sz]er|m/?v|video ?oficial|hd|4k)\b[^\])）】]*[\])）】]""",
        RegexOption.IGNORE_CASE,
    )
    private val youTube = Regex("""(?:youtube\.com/(?:watch\?(?:[^\s#]*&)?v=|shorts/)|youtu\.be/)([\w-]{11})(?![\w-])""")
    private val otherSites = Regex("""https://(?:[\w-]+\.)?(?:soundcloud|bandcamp)\.com/[^\s"<>]+""")
    private val versions = listOf("instrumental", "karaoke", "remix", "live", "acoustic", "cover")

    /** Título sin añadidos de vídeo: ni «(Official Music Video)» ni el nombre del artista delante o detrás. */
    fun title(t: Track): String {
        val clean = t.title.replace(noise, "").trim().ifEmpty { return t.title.trim() }
        val names = listOf(key(t.artist), key(mainArtist(t.artist))).filter { it.isNotEmpty() }
        fun isArtist(s: String) = key(s).let { k -> names.any { k == it || k == it + "mv" || k == it + "musicvideo" } }
        val parts = clean.split(Regex("\\s+[-–—]\\s+"))
        if (parts.size < 2) return clean
        return when {
            isArtist(parts.first()) -> clean.substring(clean.indexOf(parts[1], parts.first().length))
            isArtist(parts.last()) -> clean.substring(0, clean.lastIndexOf(parts.last())).trimEnd(' ', '-', '–', '—')
            else -> clean
        }
    }

    /** Enlace de origen que la descarga dejó en el comentario del archivo. Solo se aceptan sitios de música conocidos. */
    fun fromComment(comment: String): ShareLink? =
        youTube.find(comment)?.let { ShareLink("https://youtu.be/${it.groupValues[1]}", true) }
            ?: otherSites.matchEntire(comment.trim())?.let { ShareLink(it.value, true) }

    fun search(t: Track): ShareLink = ShareLink("https://www.youtube.com/results?search_query=" + percentEncode(query(t)), false)

    /** Título y artista principal: con todos los colaboradores, los buscadores suelen no encontrar nada. */
    fun query(t: Track): String = listOf(title(t), mainArtist(t.artist)).filter { it.isNotEmpty() }.joinToString(" ")

    /** La canción del catálogo que coincide en título, artista, duración y versión; null si ninguna es segura. */
    fun match(t: Track, found: List<CatalogSong>): CatalogSong? {
        val title = key(title(t)); val artist = key(mainArtist(t.artist))
        if (title.isEmpty() || artist.isEmpty() || t.durationMs <= 0) return null
        return found.filter { s ->
            val st = key(s.title); val sa = key(s.artist)
            st.isNotEmpty() && sa.isNotEmpty() && (st in title || title in st) && (sa in artist || artist in sa) &&
                abs(s.durationMs - t.durationMs) < 4000 &&
                versions.all { v -> s.title.contains(v, true) == t.title.contains(v, true) }
        }.minByOrNull { abs(it.durationMs - t.durationMs) }
    }

    /** Página que abre la canción en Spotify, Apple Music, YouTube y demás, a elección de quien la recibe. */
    fun fromCatalog(s: CatalogSong): ShareLink = ShareLink("https://song.link/i/${s.id}", true, s.art)

    /** Mensaje para pegar en un chat. No incluye rutas ni datos del equipo. */
    fun text(t: Track, link: ShareLink): String =
        "«${title(t)}»" + (if (t.artist.isNotBlank()) " de ${t.artist.trim()}" else "") + "\n" + link.url

    private fun mainArtist(a: String) = a.split(',', ';', '/', '&').first().trim()
    private fun key(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
}

internal fun percentEncode(s: String): String = buildString {
    s.encodeToByteArray().forEach { b ->
        val ch = b.toInt().toChar()
        if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch in "-_.~") append(ch)
        else append('%').append((b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
    }
}
