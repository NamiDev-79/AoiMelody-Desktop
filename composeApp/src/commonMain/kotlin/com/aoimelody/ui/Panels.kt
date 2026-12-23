package com.aoimelody.ui

import androidx.compose.runtime.derivedStateOf
import com.aoimelody.ui.components.LocalUiActive
import com.aoimelody.ui.components.rememberQuiet
import com.aoimelody.ui.components.rememberLoopMillis
import com.aoimelody.ui.components.glassSurface

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.LyricsState
import com.aoimelody.core.LyricsSource
import com.aoimelody.core.Transliteration
import com.aoimelody.core.TranslateLanguages
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.foundation.layout.widthIn
import com.aoimelody.core.DialogState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import com.aoimelody.core.Lrc
import com.aoimelody.core.RightPanel
import com.aoimelody.core.formatTime
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PlayingBars
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.AoiTab
import com.aoimelody.ui.components.trackTitleStyle
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.aoiShadow2
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts

@Composable
fun RightPanelHost(modifier: Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.lg)
    // Hoja flotante: surface-raised + line + shadow-2, radio lg (máximo para contenedores)
    Column(
        modifier.padding(start = AoiSpace.s2, end = AoiSpace.s3, bottom = AoiSpace.s3)
            .aoiShadow2(shape, c.dark)
            // Va encima del contenido: sin base, con el vidrio muy transparente se mezclarían los dos textos
            .background(c.surfaceBase.copy(alpha = 0.94f), shape)
            .glassSurface(shape)
            .padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s2),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AoiTab("Cola", "次の曲", ctl.ui.rightPanel == RightPanel.Queue, { ctl.ui.rightPanel = RightPanel.Queue })
            AoiTab("Letra", "歌詞", ctl.ui.rightPanel == RightPanel.Lyrics, { ctl.ui.rightPanel = RightPanel.Lyrics; ctl.noteLyricsViewed() })
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.Rounded.Close, { ctl.ui.rightPanel = RightPanel.None }, size = 32.dp, iconSize = 18.dp, description = "Cerrar panel")
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        Spacer(Modifier.height(AoiSpace.s3))
        if (ctl.ui.rightPanel == RightPanel.Lyrics) {
            LyricsToolbar()
            Spacer(Modifier.height(AoiSpace.s2))
            LyricsView(Modifier.fillMaxSize(), big = false)
        } else QueueView(Modifier.fillMaxSize())
    }
}

@Composable
fun LyricsView(modifier: Modifier, big: Boolean) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    when (val l = ctl.lyrics) {
        LyricsState.Loading -> Box(modifier, contentAlignment = Alignment.Center) { Text("Buscando letra…", color = c.inkMuted) }
        LyricsState.None -> Box(modifier, contentAlignment = Alignment.Center) {
            EmptyState(
                "", "Sin letra",
                "No hay un archivo .lrc con el mismo nombre ni letra incrustada.",
                icon = Icons.Rounded.Lyrics,
            ) {
                if (ctl.current != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                        GradientButton("Buscar en la web", { ctl.fetchOnlineLyrics() }, icon = Icons.Rounded.CloudDownload)
                        GhostButton("Cargar archivo…", { ctl.loadLyricsFromFile() }, icon = Icons.Rounded.UploadFile)
                    }
                }
            }
        }
        is LyricsState.NotFound -> Box(modifier, contentAlignment = Alignment.Center) {
            EmptyState(
                "", "Sin resultados",
                l.message,
                icon = Icons.Rounded.Lyrics,
            ) {
                if (ctl.current != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                        GradientButton("Buscar a mano…", { ctl.ui.dialog = DialogState.SearchLyrics(versions = false) }, icon = Icons.Rounded.Search)
                        GhostButton("Cargar archivo…", { ctl.loadLyricsFromFile() }, icon = Icons.Rounded.UploadFile)
                    }
                }
            }
        }
        is LyricsState.Plain, is LyricsState.Synced -> {
            val synced = l as? LyricsState.Synced
            val lines = remember(l) { ctl.lyricLines() }
            val st = ctl.settings
            LaunchedEffect(lines, st.lyricsShowKana, st.lyricsShowRomaji, st.lyricsShowTranslation, st.lyricsTranslateTo) { ctl.ensureLyricsLayers(lines) }
            // Recompone al cambiar de línea, no con cada avance de la posición
            val active = LocalUiActive.current
            var last = remember(synced) { -1 }
            val idx by rememberQuiet(synced, active) {
                if (active()) last = if (synced != null) Lrc.currentIndex(synced.lines, ctl.positionMs + 250) else -1
                last
            }
            val state = rememberLazyListState()
            BoxWithConstraints(modifier) {
                val pad = if (synced != null) maxHeight * 0.38f else 0.dp
                if (synced != null) LaunchedEffect(idx) { if (idx >= 0) state.animateScrollToItem(idx) }
                LazyColumn(
                    Modifier.fillMaxSize(), state = state,
                    contentPadding = PaddingValues(top = pad, bottom = if (synced != null) maxHeight - pad else AoiSpace.s4),
                ) {
                    itemsIndexed(lines) { i, text ->
                        LyricLine(
                            i, text, active = i == idx, past = idx >= 0 && i < idx, big = big, synced = synced != null,
                            onClick = { synced?.lines?.getOrNull(i)?.let { ctl.seek(it.timeMs) } },
                        )
                    }
                }
            }
        }
    }
}

/** Una línea de la letra con sus capas activas: original, lectura en hiragana, romaji y traducción. */
@Composable
private fun LyricLine(i: Int, text: String, active: Boolean, past: Boolean, big: Boolean, synced: Boolean, onClick: () -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val st = ctl.settings
    val layers = ctl.lyricsLayers
    fun extra(v: String?) = v?.trim()?.takeIf { it.isNotBlank() && it != text.trim() }
    val kana = if (st.lyricsShowKana) extra(layers.kana?.getOrNull(i)) else null
    val romaji = if (st.lyricsShowRomaji) extra(layers.romaji?.getOrNull(i)) else null
    val translation = if (st.lyricsShowTranslation) extra(layers.translation?.lines?.getOrNull(i)) else null
    val showOriginal = st.lyricsShowOriginal || (kana == null && romaji == null && translation == null)
    val sideBySide = st.lyricsSideBySide && st.lyricsShowTranslation
    val scale by animateFloatAsState(if (!synced || active) 1f else 0.94f)
    val col by animateColorAsState(
        when {
            !synced -> c.text
            active -> c.aoiInk
            past -> c.text3
            else -> c.text2
        },
    )
    val main = if (big) 18.sp else 14.sp
    val mainActive = if (big) 24.sp else 18.sp
    val align = if (sideBySide) TextAlign.Start else TextAlign.Center
    val primary = TextStyle(color = col, fontSize = if (active) mainActive else main, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, textAlign = align)
    val sub = TextStyle(color = if (active) c.ink.copy(alpha = 0.85f) else col.copy(alpha = 0.8f), fontSize = main * 0.78f, textAlign = align)
    val tr = TextStyle(color = if (active) c.aoiInk.copy(alpha = 0.8f) else col.copy(alpha = 0.75f), fontSize = main * 0.82f, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, textAlign = align)

    @Composable
    fun SourceColumn(m: Modifier) = Column(m) {
        // Sin el original, la primera capa visible pasa a ser la línea principal
        val first = when {
            showOriginal -> text.ifBlank { "—" }
            romaji != null -> romaji
            kana != null -> kana
            else -> text.ifBlank { "—" }
        }
        if (kana != null && showOriginal) Text(kana, style = sub, modifier = Modifier.fillMaxWidth())
        Text(first, style = primary, modifier = Modifier.fillMaxWidth())
        if (romaji != null && first != romaji) Text(romaji, style = sub, modifier = Modifier.fillMaxWidth())
        if (kana != null && !showOriginal && first != kana) Text(kana, style = sub, modifier = Modifier.fillMaxWidth())
        if (translation != null && !sideBySide) Text(translation, style = tr, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
    }

    val m = Modifier.fillMaxWidth().scale(scale).padding(vertical = if (big) 8.dp else 5.dp)
        .then(if (synced) Modifier.clickable(onClick = onClick).handCursor() else Modifier)
    if (sideBySide) {
        Row(m, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
            SourceColumn(Modifier.weight(1f))
            Text(translation ?: "", style = tr.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Normal, fontSize = main * 0.9f), modifier = Modifier.weight(1f))
        }
    } else {
        SourceColumn(m)
    }
}

/** Elegir capas de la letra (original, hiragana, romaji, traducción), idioma y modo comparar. */
@Composable
private fun LyricsLayersButton(enabled: Boolean) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val st = ctl.settings
    var open by remember { mutableStateOf(false) }
    val lines = remember(ctl.lyrics) { ctl.lyricLines() }
    val jp = remember(lines) { Transliteration.isJapanese(lines) }
    val canRoman = remember(lines) { Transliteration.canRomanize(lines) }
    val any = st.lyricsShowKana || st.lyricsShowRomaji || st.lyricsShowTranslation
    Box {
        IconBtn(Icons.Rounded.Translate, { open = true }, enabled = enabled, active = any, size = 32.dp, iconSize = 18.dp, description = "Traducción y romaji")
        DropdownMenu(open, { open = false }) {
            @Composable
            fun Check(label: String, on: Boolean, enabledItem: Boolean = true, toggle: (com.aoimelody.model.Settings) -> com.aoimelody.model.Settings) {
                DropdownMenuItem(
                    text = { Text(label, style = AoiText.body.copy(fontSize = 14.sp, color = if (enabledItem) c.ink else c.inkMuted)) },
                    leadingIcon = { Icon(if (on) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, null, tint = if (on) c.aoiInk else c.inkMuted, modifier = Modifier.size(18.dp)) },
                    enabled = enabledItem,
                    onClick = {
                        ctl.updateSettings { old ->
                            val n = toggle(old)
                            // Siempre queda al menos una capa visible
                            if (!n.lyricsShowOriginal && !n.lyricsShowKana && !n.lyricsShowRomaji && !n.lyricsShowTranslation) old else n
                        }
                    },
                )
            }
            Text("Mostrar", style = AoiText.overline, modifier = Modifier.padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s1))
            Check("Original", st.lyricsShowOriginal) { it.copy(lyricsShowOriginal = !it.lyricsShowOriginal) }
            Check(if (jp) "Lectura en hiragana (furigana)" else "Lectura en hiragana · solo japonés", st.lyricsShowKana, jp) { it.copy(lyricsShowKana = !it.lyricsShowKana) }
            Check(if (canRoman) "Romaji" else "Romaji · solo japonés o coreano", st.lyricsShowRomaji, canRoman) { it.copy(lyricsShowRomaji = !it.lyricsShowRomaji) }
            Check("Traducción", st.lyricsShowTranslation) { it.copy(lyricsShowTranslation = !it.lyricsShowTranslation) }
            Check("Comparar lado a lado", st.lyricsSideBySide, st.lyricsShowTranslation) { it.copy(lyricsSideBySide = !it.lyricsSideBySide) }
            HorizontalDivider(color = c.line)
            Text("Traducir a", style = AoiText.overline, modifier = Modifier.padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s1))
            TranslateLanguages.all.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name, style = AoiText.body.copy(fontSize = 14.sp)) },
                    leadingIcon = { if (code == st.lyricsTranslateTo) Icon(Icons.Rounded.Check, null, tint = c.aoiInk, modifier = Modifier.size(18.dp)) else Spacer(Modifier.size(18.dp)) },
                    onClick = { ctl.updateSettings { it.copy(lyricsTranslateTo = code, lyricsShowTranslation = true) }; open = false },
                )
            }
            Text(
                "El romaji y la lectura se calculan en tu equipo. La traducción envía la letra a Google Translate.",
                style = AoiText.caption, modifier = Modifier.padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s2).widthIn(max = 280.dp),
            )
        }
    }
}

/** Estado de la traducción bajo la barra de letras. */
@Composable
private fun TranslationStatus() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    if (!ctl.settings.lyricsShowTranslation || ctl.lyricsDoc == null) return
    val l = ctl.lyricsLayers
    val text = when {
        l.translating -> "Traduciendo…"
        l.translationError != null -> l.translationError
        l.translation != null -> {
            val from = TranslateLanguages.nameOf(l.translation.sourceLang)
            val to = TranslateLanguages.all.firstOrNull { it.first == l.translationLang }?.second ?: l.translationLang
            (if (from != null) "Traducido del $from" else "Traducido") + " al $to · ${l.translation.provider}"
        }
        else -> null
    } ?: return
    Row(Modifier.fillMaxWidth().padding(top = AoiSpace.s1), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = AoiText.caption.copy(color = if (l.translationError != null) c.danger else c.inkMuted), modifier = Modifier.weight(1f, fill = false))
        if (l.translationError != null) {
            Spacer(Modifier.width(AoiSpace.s2))
            Text(
                "Reintentar", style = AoiText.caption.copy(color = c.aoiInk, fontWeight = FontWeight.Bold),
                modifier = Modifier.clickable { ctl.ensureLyricsLayers(ctl.lyricLines(), retry = true) }.handCursor(),
            )
        }
    }
}

/** Fuente de la letra y sus acciones: recargar de la web, editar y menú con búsqueda, archivo y versiones. */
@Composable
fun LyricsToolbar() {
    Column(Modifier.fillMaxWidth()) {
        LyricsToolbarRow()
        TranslationStatus()
    }
}

@Composable
private fun LyricsToolbarRow() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val doc = ctl.lyricsDoc
    var menu by remember { mutableStateOf(false) }
    val has = ctl.current != null
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // La caja ocupa todo el hueco libre: el chip queda a la izquierda y los botones al borde derecho
        Box(Modifier.weight(1f).padding(end = AoiSpace.s2)) {
            Text(
                when {
                    ctl.lyrics is LyricsState.Loading -> "Buscando letra…"
                    doc != null -> "Fuente: ${doc.label}"
                    else -> "Sin letra"
                },
                style = AoiText.caption.copy(color = c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken)
                    .padding(horizontal = AoiSpace.s3, vertical = 4.dp),
            )
        }
        Row(
            Modifier.clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken).padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LyricsLayersButton(enabled = has && ctl.lyricsDoc != null)
            IconBtn(Icons.Rounded.Refresh, { ctl.fetchOnlineLyrics() }, enabled = has, size = 32.dp, iconSize = 18.dp, description = "Recargar letras de la web")
            IconBtn(Icons.Rounded.Edit, { ctl.ui.dialog = DialogState.EditLyrics }, enabled = has, size = 32.dp, iconSize = 18.dp, description = "Editar letras")
            Box {
                IconBtn(Icons.Rounded.MoreVert, { menu = true }, enabled = has, size = 32.dp, iconSize = 18.dp, description = "Más opciones de letra")
                DropdownMenu(menu, { menu = false }) {
                    @Composable
                    fun Item(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
                        DropdownMenuItem(
                            text = { Text(text, style = AoiText.body.copy(fontSize = 14.sp)) },
                            leadingIcon = { Icon(icon, null, tint = c.inkMuted, modifier = Modifier.size(18.dp)) },
                            onClick = { menu = false; action() },
                        )
                    }
                    Item("Buscar letras en la web…", Icons.Rounded.Search) { ctl.ui.dialog = DialogState.SearchLyrics(versions = false) }
                    Item("Cargar letras desde archivo…", Icons.Rounded.UploadFile) { ctl.loadLyricsFromFile() }
                    Item("Elegir versión de letras…", Icons.Rounded.LibraryMusic) { ctl.ui.dialog = DialogState.SearchLyrics(versions = true) }
                    if (doc?.source == LyricsSource.USER) Item("Volver a la letra automática", Icons.Rounded.Restore) { ctl.resetLyrics() }
                    HorizontalDivider(color = c.line)
                    DropdownMenuItem(
                        text = { Text("Buscar en internet si no hay letra local", style = AoiText.body.copy(fontSize = 14.sp)) },
                        leadingIcon = {
                            Icon(if (ctl.settings.lyricsAutoSearch) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = if (ctl.settings.lyricsAutoSearch) c.aoiInk else c.inkMuted, modifier = Modifier.size(18.dp))
                        },
                        onClick = { ctl.updateSettings { it.copy(lyricsAutoSearch = !it.lyricsAutoSearch) } },
                    )
                }
            }
        }
    }
}

@Composable
fun QueueView(modifier: Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    if (ctl.queue.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) { EmptyState("", "La cola está vacía", "Reproduce un álbum o una playlist para llenarla.") }
        return
    }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = ctl.queueIndex.coerceAtLeast(0))
    // Claves estables (id + nº de aparición) para que un ítem conserve su gesto mientras se arrastra.
    val snapshot = ctl.queue.toList()
    val keys = remember(snapshot) {
        val seen = HashMap<String, Int>()
        snapshot.map { id -> val n = (seen[id] ?: 0) + 1; seen[id] = n; "$id#$n" }
    }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    /** Si el ítem arrastrado cruza el centro de un vecino, lo mueve en la cola. */
    fun trySwap() {
        val key = dragKey ?: return
        val visible = state.layoutInfo.visibleItemsInfo
        val item = visible.firstOrNull { it.key == key } ?: return
        val center = item.offset + dragOffset + item.size / 2f
        val target = visible.firstOrNull { it.key != key && center >= it.offset && center <= it.offset + it.size } ?: return
        val targetCenter = target.offset + target.size / 2f
        val down = target.index > item.index
        if ((down && center < targetCenter) || (!down && center > targetCenter)) return
        val newTop = if (down) target.offset + target.size - item.size else target.offset
        if (item.index == state.firstVisibleItemIndex || target.index == state.firstVisibleItemIndex) {
            state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        }
        ctl.moveInQueue(item.index, target.index)
        dragOffset += (item.offset - newTop)
    }

    // Auto-desplazamiento al acercar el ítem arrastrado a los bordes de la lista.
    LaunchedEffect(dragKey) {
        while (dragKey != null) {
            withFrameNanos { }
            val info = state.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.key == dragKey } ?: continue
            val top = item.offset + dragOffset
            val bottom = top + item.size
            val edge = item.size * 0.6f
            val delta = when {
                dragOffset > 0 && bottom > info.viewportEndOffset - edge -> 14f
                dragOffset < 0 && top < info.viewportStartOffset + edge -> -14f
                else -> 0f
            }
            if (delta != 0f) {
                val consumed = state.scrollBy(delta)
                dragOffset += consumed
                trySwap()
            }
        }
    }

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val remaining = ctl.queue.drop(ctl.queueIndex + 1).sumOf { ctl.trackById[it]?.durationMs ?: 0L }
            Text(
                "${ctl.queue.size} canciones · quedan ${formatTime(remaining)}",
                style = AoiText.numeric, modifier = Modifier.weight(1f),
            )
            IconBtn(Icons.Rounded.Casino, { ctl.shuffleQueue() }, size = 36.dp, iconSize = 18.dp, enabled = ctl.queue.size > 1, description = "Barajar cola")
            IconBtn(Icons.Rounded.DeleteSweep, { ctl.clearQueue() }, size = 36.dp, iconSize = 18.dp, description = "Vaciar cola y detener")
        }
        Spacer(Modifier.height(AoiSpace.s2))
        LazyColumn(Modifier.fillMaxSize(), state = state) {
            itemsIndexed(ctl.queue, key = { i, id -> keys.getOrElse(i) { "$id@$i" } }) { i, id ->
                val t = ctl.trackById[id] ?: return@itemsIndexed
                val key = keys.getOrElse(i) { "$id@$i" }
                val dragging = key == dragKey
                val isCur = i == ctl.queueIndex
                val src = remember { MutableInteractionSource() }
                val hovered by src.collectIsHoveredAsState()
                val shape = RoundedCornerShape(AoiRadius.md)
                // Fila de pista (TrackRow): actual en surface-raised con contorno line; el resto plano.
                Row(
                    Modifier
                        .then(
                            if (dragging) Modifier.zIndex(1f).graphicsLayer { translationY = dragOffset }
                            else Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null),
                        )
                        .fillMaxWidth().padding(vertical = 2.dp)
                        .then(if (dragging) Modifier.aoiShadow2(shape, c.dark) else Modifier)
                        .clip(shape)
                        .background(if (isCur || dragging) c.surfaceRaised else Color.Transparent)
                        .then(if (isCur || dragging) Modifier.border(1.dp, c.line, shape) else Modifier)
                        .hoverable(src).stateLayer(src)
                        .clickable(interactionSource = src, indication = null) { ctl.playQueueIndex(i) }.handCursor()
                        .padding(start = 0.dp, end = AoiSpace.s3, top = AoiSpace.s2, bottom = AoiSpace.s2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Asa para arrastrar y reordenar
                    Box(
                        Modifier.size(width = 28.dp, height = 48.dp)
                            .pointerInput(key) {
                                detectDragGestures(
                                    onDragStart = { dragKey = key; dragOffset = 0f },
                                    onDragEnd = { dragKey = null; dragOffset = 0f },
                                    onDragCancel = { dragKey = null; dragOffset = 0f },
                                    onDrag = { change, amount -> change.consume(); dragOffset += amount.y; trySwap() },
                                )
                            }.handCursor(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.DragHandle, "Arrastrar para reordenar", tint = if (dragging) c.aoiInk else c.inkMuted, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(AoiSpace.s1))
                    Artwork(t.artPath, t.albumKey, Modifier.size(48.dp), RoundedCornerShape(AoiRadius.xs), sizePx = 120, iconSize = 18.dp)
                    Spacer(Modifier.width(AoiSpace.s3))
                    Column(Modifier.weight(1f)) {
                        Text(
                            t.title, style = trackTitleStyle(t.title), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (isCur) c.aoiInk else c.ink,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t.artistName, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (t.album.isNotBlank()) {
                                Box(Modifier.padding(horizontal = AoiSpace.s2).size(width = 1.dp, height = 12.dp).background(c.line))
                                Text(t.album, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            }
                        }
                    }
                    Spacer(Modifier.width(AoiSpace.s2))
                    when {
                        isCur -> QueueWave(ctl.isPlaying, c.aoiInk)
                        hovered -> IconBtn(Icons.Rounded.Close, { ctl.removeFromQueue(i) }, size = 32.dp, iconSize = 16.dp, description = "Quitar de la cola")
                        else -> Text(formatTime(t.durationMs), style = AoiText.numeric)
                    }
                }
            }
        }
    }
}

/** Onda de audio animada (barras centradas) para la canción en reproducción. */
@Composable
private fun QueueWave(playing: Boolean, color: Color) {
    val clock = rememberLoopMillis(playing, 16)
    val base = floatArrayOf(0.35f, 0.65f, 0.95f, 0.55f, 0.85f, 0.5f, 0.3f)
    Box(Modifier.size(width = 28.dp, height = 26.dp).drawBehind {
        val phase = (clock.longValue % 900L) / 900f * (2 * PI).toFloat()
        val n = base.size
        val w = size.width / (n * 2 - 1)
        for (k in 0 until n) {
            val h = if (playing) (base[k] * (0.55f + 0.45f * sin(phase + k * 0.9f).absoluteValue)) else base[k] * 0.4f
            val bh = (size.height * h).coerceAtLeast(w)
            drawRoundRect(color, Offset(k * w * 2, (size.height - bh) / 2), Size(w, bh), CornerRadius(w / 2))
        }
    })
}
