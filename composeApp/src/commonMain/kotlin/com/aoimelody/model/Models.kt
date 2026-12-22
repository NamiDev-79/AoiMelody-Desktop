package com.aoimelody.model

import kotlinx.serialization.Serializable

/** Pista de audio local. El id es la ruta absoluta del archivo. */
@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: Int = 0,
    val trackNo: Int = 0,
    val discNo: Int = 0,
    val durationMs: Long = 0,
    val bitrate: Int = 0,
    val sampleRate: Int = 0,
    val format: String = "",
    val artPath: String? = null,
    val folder: String = "",
    val fileSize: Long = 0,
    val lastModified: Long = 0,
    val addedAt: Long = 0,
) {
    val path: String get() = id
    val artistName: String get() = artist.ifBlank { "Artista desconocido" }
    val albumName: String get() = album.ifBlank { "Sin álbum" }
    val albumArtistName: String get() = albumArtist.ifBlank { artistName }
    val albumKey: String get() = (albumArtistName + "|" + albumName).lowercase()
    val genreName: String get() = genre.ifBlank { "Sin género" }
}

/** Datos del usuario por pista (sobreviven a los re-escaneos). */
@Serializable
data class TrackUser(
    val favorite: Boolean = false,
    val rating: Int = 0,
    val playCount: Int = 0,
    val skipCount: Int = 0,
    val lastPlayed: Long = 0,
    val listenedMs: Long = 0,
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
    val createdAt: Long = 0,
    val emoji: String = "🎵",
    /** Portada propia: ruta a una imagen (vacío = automática). */
    val coverPath: String = "",
    /** Portada con icono: clave de [com.aoimelody.ui.components.PlaylistIcons] (vacío = sin icono). */
    val coverIcon: String = "",
)

/** Un evento de escucha, usado para estadísticas y gamificación. */
@Serializable
data class PlayEvent(
    val trackId: String,
    val at: Long,
    val listenedMs: Long,
    val completed: Boolean,
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val title: String = "",
)

@Serializable
enum class RepeatMode { OFF, ALL, ONE }

@Serializable
data class Settings(
    val themeId: String = "aoi",
    val accentHue: Float = -1f,
    val sakura: Boolean = false,
    val petalCount: Int = 22,
    val animatedBackground: Boolean = false,
    val artBackdrop: Boolean = true,
    val visualizerStyle: Int = 0,
    val nowPlayingStyle: Int = 0,
    /** Animación de la portada en «Reproduciendo» (giro del vinilo/círculo, latido del pulso). */
    val coverMotion: Boolean = true,
    /** Plantilla del mini reproductor (ui/MiniPlayers.kt · MiniStyles). */
    val miniPlayerStyle: Int = 0,
    /** Plantilla de la pantalla «Reproduciendo» (ver NowPlayingTemplates). */
    val nowPlayingTemplate: Int = 0,
    /** Buscar la letra en internet (artista + canción) cuando no hay letra local. */
    val lyricsAutoSearch: Boolean = true,
    /** Capas de la letra: original, lectura en hiragana, romaji y traducción (se pueden combinar). */
    val lyricsShowOriginal: Boolean = true,
    val lyricsShowKana: Boolean = false,
    val lyricsShowRomaji: Boolean = false,
    val lyricsShowTranslation: Boolean = false,
    val lyricsTranslateTo: String = "es",
    /** Traducción en una columna aparte, para comparar con el original. */
    val lyricsSideBySide: Boolean = false,
    val uiScale: Float = 1f,
    val folders: List<String> = emptyList(),
    val volume: Float = 0.8f,
    val playbackRate: Float = 1f,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val eqEnabled: Boolean = false,
    val eqGains: List<Float> = List(10) { 0f },
    val eqPreamp: Float = 0f,
    val eqPreset: String = "Plano",
    val lastTrackId: String? = null,
    val lastPositionMs: Long = 0,
    val lastQueue: List<String> = emptyList(),
    val closeToTray: Boolean = false,
    /** Ceder recursos mientras haya un juego u otra app a pantalla completa. */
    val gameMode: Boolean = true,
    /** Mascota: ocultarla en toda la app. */
    val petHidden: Boolean = false,
    /** «La mascota te extraña cuando no escuchas» (tristeza por ausencia). */
    val petMissesYou: Boolean = true,
    /** Neiro ya se instaló (versión anterior a [bundledPetsInstalled]). */
    val petDefaultInstalled: Boolean = false,
    /** Mascotas incluidas que ya se instalaron una vez; si el usuario quita una, no vuelve. */
    val bundledPetsInstalled: List<String> = emptyList(),
    /** Animar la mascota aunque «Reducir movimiento» esté activado. */
    val petIgnoreReduceMotion: Boolean = false,
    val notifications: Boolean = true,
    val onboarded: Boolean = false,
    val showVisualizerInBar: Boolean = true,
    val downloadFormat: String = "m4a",
    val downloadFolder: String = "",
    val customBgPath: String = "",
    val customBgOpacity: Float = 0.35f,
    val customBgBlur: Float = 18f,
    val customBgDim: Float = 0.40f,
    val customBgTint: Float = 0.15f,
    val customBgScale: Int = 0,
    // ── Personalización del sistema visual
    /** 0 vidrio · 1 sólido · 2 plano (sin sombras ni reflejos). */
    val cardStyle: Int = 0,
    val glassOpacity: Float = 0.78f,
    /** Impide que el vidrio baje de la opacidad mínima legible. */
    val contrastGuard: Boolean = true,
    val glassSheen: Boolean = true,
    val glassEdge: Boolean = true,
    /** Multiplica todos los radios (1 = estilo iPhone). */
    val cornerScale: Float = 1f,
    /** Esquinas continuas tipo iOS (true) o arcos circulares (false). */
    val cornerSmooth: Boolean = true,
    val shadowStrength: Float = 1f,
    /** 0 compacta · 1 normal · 2 amplia. */
    val spacing: Int = 1,
    val reduceMotion: Boolean = false,
    val showJapanese: Boolean = true,
    val washStrength: Float = 1f,
    /** Estilo de las manchas del fondo (ver WashStyles): 0 clásica. */
    val washStyle: Int = 0,
    val floatingPlayerBar: Boolean = true,
    val sidebarPanel: Boolean = true,
    /** 0 panel lateral · 1 lateral libre · 2 riel · 3 isla superior · 4 mosaico */
    val navStyle: Int = 0,
)

@Serializable
data class Profile(
    val name: String = "",
    val petId: String = "neko",
    /** Mascota pixel-art activa (id de la carpeta en pets/), "" = ninguna. */
    val activePet: String = "",
    /** Última etapa mostrada por mascota: la evolución es permanente y se muestra una sola vez. */
    val petStageShown: Map<String, Int> = emptyMap(),
    val xp: Long = 0,
    val unlocked: Map<String, Long> = emptyMap(),
    val missionsDate: String = "",
    val missionsDone: List<String> = emptyList(),
    val counters: Map<String, Long> = emptyMap(),
    val createdAt: Long = 0,
    /** Accesorios colocados en cada mascota (clave: id de la mascota pixel-art). */
    val petOutfits: Map<String, List<com.aoimelody.core.PlacedAccessory>> = emptyMap(),
)

@Serializable
data class LibraryFile(val tracks: List<Track> = emptyList())
