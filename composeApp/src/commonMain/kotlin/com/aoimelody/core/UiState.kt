package com.aoimelody.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester

sealed interface Screen {
    data object Home : Screen
    data object Songs : Screen
    data object Albums : Screen
    data class AlbumDetail(val key: String) : Screen
    data object Artists : Screen
    data class ArtistDetail(val name: String) : Screen
    data object Genres : Screen
    data class GenreDetail(val name: String) : Screen
    data object Folders : Screen
    data object Downloads : Screen
    data class FolderDetail(val path: String) : Screen
    data object Playlists : Screen
    data class PlaylistDetail(val id: String) : Screen
    data class SmartDetail(val list: SmartList) : Screen
    data object Stats : Screen
    /** Resumen «Rebobinado» de un mes ([month] 1–12) o de un año entero (month = null). */
    data class Recap(val year: Int, val month: Int?) : Screen
    data object Achievements : Screen
    data object Pet : Screen
    data object Settings : Screen
    data object Customize : Screen
    data object Search : Screen
}

/**
 * Listas inteligentes. `listed = false` las oculta de Playlists (RECENT solo alimenta
 * «Continuar escuchando» en Inicio).
 */
enum class SmartList(val title: String, val jp: String, val emoji: String, val listed: Boolean = true) {
    FAVORITES("Favoritas", "お気に入り", "💖"),
    MOST_PLAYED("Más escuchadas", "ヘビロテ", "🔥"),
    RECENT("Escuchadas recientemente", "最近再生", "🕒", listed = false),
    ADDED("Añadidas recientemente", "新着", "✨"),
    NEVER("Sin escuchar", "未再生", "🌱"),
    TOP_RATED("Mejor valoradas", "高評価", "⭐"),
    ;

    companion object {
        val listedEntries: List<SmartList> get() = entries.filter { it.listed }
    }
}

enum class RightPanel { None, Queue, Lyrics }

sealed interface DialogState {
    data class NewPlaylist(val addIds: List<String> = emptyList()) : DialogState
    data class RenamePlaylist(val id: String) : DialogState
    data class AddToPlaylist(val ids: List<String>) : DialogState
    data class ConfirmDeletePlaylist(val id: String) : DialogState
    data class ConfirmDeleteTrack(val id: String) : DialogState
    data class EditTrack(val id: String) : DialogState
    data class ChangeArtwork(val id: String) : DialogState
    data class PasteArtworkUrl(val id: String, val source: ImageSearchSource) : DialogState
    data object SleepTimer : DialogState
    data object ResetStats : DialogState
    data class Share(val id: String) : DialogState
    data class TrackInfo(val id: String) : DialogState
    data object EditLyrics : DialogState
    /** Buscar letras en la web; [versions] abre directamente la lista de versiones de la canción. */
    data class SearchLyrics(val versions: Boolean) : DialogState
}

class UiState {
    val backStack = mutableStateListOf<Screen>(Screen.Home)
    val screen: Screen get() = backStack.last()
    var rightPanel by mutableStateOf(RightPanel.None)
    var nowPlayingOpen by mutableStateOf(false)
    /** Panel abierto dentro de «Reproduciendo» (letra o cola); None = portada centrada. */
    var nowPanel by mutableStateOf(RightPanel.None)
    var eqOpen by mutableStateOf(false)
    var dialog by mutableStateOf<DialogState?>(null)
    var textFocused by mutableStateOf(false)
    val searchFocus = FocusRequester()

    fun toggleNowPanel(p: RightPanel) { nowPanel = if (nowPanel == p) RightPanel.None else p }

    fun go(s: Screen) {
        nowPlayingOpen = false
        if (screen == s) return
        backStack.add(s)
        if (backStack.size > 40) backStack.removeAt(0)
    }

    fun root(s: Screen) {
        nowPlayingOpen = false
        backStack.clear()
        backStack.add(s)
    }

    fun back() {
        if (nowPlayingOpen) { nowPlayingOpen = false; return }
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun togglePanel(p: RightPanel) {
        rightPanel = if (rightPanel == p) RightPanel.None else p
    }
}
