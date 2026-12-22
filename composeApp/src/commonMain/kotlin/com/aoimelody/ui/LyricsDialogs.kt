package com.aoimelody.ui

import com.aoimelody.ui.components.rememberUiPosition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.Lrc
import com.aoimelody.core.LyricsCandidate
import com.aoimelody.core.LyricsSource
import com.aoimelody.core.formatTime
import com.aoimelody.ui.components.AoiTextField
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import kotlinx.coroutines.launch
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

private val lineStamp = Regex("""^\[\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?]""")
private val anyStamp = Regex("""\[\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?]""")

/** Pone la marca de tiempo [ms] al inicio de la línea del cursor (sustituye la que hubiera) y baja a la siguiente. */
private fun insertStamp(v: TextFieldValue, ms: Long): TextFieldValue {
    val text = v.text
    val cur = v.selection.start.coerceIn(0, text.length)
    val start = text.lastIndexOf('\n', (cur - 1).coerceAtLeast(-1)).let { if (cur == 0) 0 else it + 1 }
    val endNl = text.indexOf('\n', start).let { if (it < 0) text.length else it }
    val line = text.substring(start, endNl).replace(lineStamp, "")
    val newLine = Lrc.stamp(ms) + line
    val out = text.substring(0, start) + newLine + text.substring(endNl)
    val next = (start + newLine.length + 1).coerceAtMost(out.length)
    return TextFieldValue(out, TextRange(next))
}

/** Texto legible de una letra (sin marcas ni cabeceras) para la vista previa. */
private fun previewText(text: String): String =
    Lrc.stripTags(text).lineSequence().map { it.replace(anyStamp, "").trim() }.joinToString("\n").trim()

@Composable
internal fun EditLyricsDialog(close: () -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    if (t == null) { close(); return }
    val initial = remember(t.id) {
        ctl.lyricsDoc?.text?.let { Lrc.withProviderTag(it, null) }?.takeIf { it.isNotBlank() }
            ?: "[ar:${t.artistName}]\n[ti:${t.title}]\n\n"
    }
    var value by remember(t.id) { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    DisposableEffect(Unit) { onDispose { ctl.ui.textFocused = false } }
    Modal(close, 700.dp) {
        ModalTitle("Editar letra", "歌詞")
        Text("${t.title} · ${t.artistName}", style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(AoiSpace.s2))
        Text(
            "Pon [mm:ss.xx] al inicio de cada línea para sincronizarla. «Insertar tiempo» marca la línea del cursor con el momento actual de la canción y pasa a la siguiente: ve pulsándolo mientras suena.",
            style = AoiText.caption,
        )
        Spacer(Modifier.height(AoiSpace.s3))
        val shape = RoundedCornerShape(AoiRadius.sm)
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            textStyle = AoiText.body.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 21.sp, color = c.ink),
            cursorBrush = SolidColor(c.aoiInk),
            modifier = Modifier.fillMaxWidth().height(360.dp).clip(shape).background(c.surfaceSunken).border(1.dp, c.line, shape)
                .padding(AoiSpace.s3).onFocusChanged { ctl.ui.textFocused = it.isFocused },
        )
        Spacer(Modifier.height(AoiSpace.s4))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
            GhostButton("Insertar tiempo (${formatTime(rememberUiPosition(1000).value)})", { value = insertStamp(value, ctl.positionMs) }, icon = Icons.Rounded.Timer, small = true)
            Spacer(Modifier.weight(1f))
            if (ctl.lyricsDoc?.source == LyricsSource.USER) GhostButton("Volver a la automática", { ctl.resetLyrics(); close() }, small = true)
            GhostButton("Cancelar", close, small = true)
            GradientButton("Guardar", {
                val text = value.text.trim()
                if (text.isNotBlank()) { ctl.saveLyrics(text); ctl.toast("", "Letra guardada", "Se usará siempre para esta canción.") }
                close()
            }, small = true)
        }
    }
}

@Composable
internal fun SearchLyricsDialog(versions: Boolean, close: () -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    if (t == null) { close(); return }
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(t.title) }
    var artist by remember { mutableStateOf(t.artist.ifBlank { t.artistName }) }
    var results by remember { mutableStateOf<List<LyricsCandidate>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var searched by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<LyricsCandidate?>(null) }
    val inUse = ctl.lyricsDoc?.text?.let { Lrc.withProviderTag(it, null).trim() }

    fun run() {
        if (title.isBlank() || loading) return
        loading = true
        error = null
        scope.launch {
            runCatching { ctl.searchLyrics(title, artist) }
                .onSuccess { list ->
                    results = list
                    selected = list.firstOrNull { it.text.trim() == inUse } ?: list.firstOrNull()
                }
                .onFailure { error = "No se pudo conectar con las APIs de letras. Comprueba tu conexión." }
            loading = false
            searched = true
        }
    }
    LaunchedEffect(Unit) { run() }
    DisposableEffect(Unit) { onDispose { ctl.ui.textFocused = false } }

    Modal(close, 860.dp) {
        ModalTitle(if (versions) "Elegir versión de la letra" else "Buscar letras en la web", "歌詞検索")
        if (versions) {
            Text("Versiones de LRCLIB y lyrics.ovh para «${t.title}» de ${t.artistName}.", style = AoiText.meta, maxLines = 2)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                AoiTextField(title, { title = it }, "Canción", Modifier.weight(1.3f))
                AoiTextField(artist, { artist = it }, "Artista (opcional)", Modifier.weight(1f))
                GradientButton("Buscar", { run() }, icon = Icons.Rounded.Search, small = true)
            }
        }
        Spacer(Modifier.height(AoiSpace.s3))
        Row(Modifier.fillMaxWidth().height(380.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when {
                    loading -> Text("Buscando en LRCLIB y lyrics.ovh…", style = AoiText.meta, modifier = Modifier.align(Alignment.Center))
                    error != null -> Text(error ?: "", style = AoiText.meta, modifier = Modifier.align(Alignment.Center).padding(AoiSpace.s4))
                    searched && results.isEmpty() -> Text(
                        "Ninguna API devolvió resultados. Prueba con otro título, quita lo que va entre paréntesis o deja vacío el artista.",
                        style = AoiText.meta, modifier = Modifier.align(Alignment.Center).padding(AoiSpace.s4),
                    )
                    else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(AoiSpace.s1)) {
                        items(results) { r -> CandidateRow(r, r == selected, r.text.trim() == inUse) { selected = r } }
                    }
                }
            }
            Spacer(Modifier.width(AoiSpace.s3))
            val shape = RoundedCornerShape(AoiRadius.md)
            Column(Modifier.weight(1f).fillMaxHeight().clip(shape).background(c.surfaceSunken).padding(AoiSpace.s4)) {
                Text("Vista previa", style = AoiText.overline)
                Spacer(Modifier.height(AoiSpace.s2))
                Text(
                    selected?.let { previewText(it.text) } ?: "Elige un resultado para ver su letra.",
                    style = AoiText.body.copy(fontSize = 14.sp, lineHeight = 22.sp, color = if (selected != null) c.ink else c.inkMuted),
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                )
            }
        }
        Spacer(Modifier.height(AoiSpace.s4))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
            Text("Las sincronizadas aparecen primero, ordenadas por la duración más parecida.", style = AoiText.caption, modifier = Modifier.weight(1f))
            GhostButton("Cancelar", close, small = true)
            val sel = selected
            GradientButton("Usar esta versión", {
                if (sel != null) {
                    ctl.saveLyrics(sel.text, sel.provider)
                    ctl.toast("", "Letra actualizada", "Versión de ${sel.provider} guardada para esta canción.")
                    close()
                }
            }, modifier = Modifier.alpha(if (sel != null) 1f else 0.5f), small = true)
        }
    }
}

@Composable
private fun CandidateRow(r: LyricsCandidate, selected: Boolean, inUse: Boolean, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AoiRadius.md)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) c.surfaceRaised else Color.Transparent)
            .border(1.dp, if (selected) c.aoiInk else c.line, shape)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s2),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
            Badge(r.provider)
            Badge(if (r.synced) "Sincronizada" else "Sin sincronizar")
            if (inUse) Text("En uso", style = AoiText.label.copy(color = c.aoiInk, fontSize = 12.sp))
            Spacer(Modifier.weight(1f))
            r.durationSec?.let { Text(formatTime(it * 1000L), style = AoiText.numeric) }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            listOf(r.title, r.artist).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Sin título" },
            style = AoiText.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (r.album.isNotBlank()) Text(r.album, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            previewText(r.text).lineSequence().filter { it.isNotBlank() }.take(2).joinToString(" / "),
            style = AoiText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
