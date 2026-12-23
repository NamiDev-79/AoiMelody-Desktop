package com.aoimelody.ui.screens

import com.aoimelody.ui.components.PetPose
import com.aoimelody.ui.components.rememberPetPose
import com.aoimelody.ui.components.followPet
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.RestartAlt
import kotlinx.coroutines.delay
import com.aoimelody.core.PET_FRAME
import com.aoimelody.core.PetState
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.components.AoiTab
import com.aoimelody.ui.components.OutfitLayer
import com.aoimelody.ui.components.PetEffects
import com.aoimelody.ui.components.rememberQuiet
import kotlin.math.roundToInt
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.integerSide
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.AoiSlider
import com.aoimelody.ui.components.AccessoryGlyph
import com.aoimelody.ui.components.ACCESSORY_BASE
import com.aoimelody.core.PlacedAccessory
import com.aoimelody.core.PetAccessories
import com.aoimelody.core.AccessoryDef
import com.aoimelody.core.ACCESSORY_MAX_EQUIPPED
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoimelody.core.InstalledPet
import com.aoimelody.core.PetAnims
import com.aoimelody.core.resolve
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PetFrame
import com.aoimelody.ui.components.PetManager
import com.aoimelody.ui.components.PetSize
import com.aoimelody.ui.components.PetSprite
import com.aoimelody.ui.components.animFrame
import com.aoimelody.ui.components.petStill
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

private enum class PetTab(val label: String, val jp: String) {
    DRESS("Vestir", "アクセサリー"), GROW("Evolución", "進化"), MOVES("Gestos", "アニメーション"), TEAM("Mascotas", "コレクション")
}

/** Qué hace aparecer cada animación: la mascota solo reacciona a eventos reales. */
private val ANIM_INFO = listOf(
    PetAnims.IDLE to ("Reposo" to "Sin música"),
    PetAnims.BLINK to ("Parpadeo" to "De vez en cuando"),
    PetAnims.DANCE to ("Baile" to "Con música"),
    PetAnims.SLEEP to ("Dormida" to "2 min en silencio"),
    PetAnims.CELEBRATE to ("Celebrar" to "Logros y caricias"),
    PetAnims.SAD to ("Triste" to "3 días sin verte"),
    PetAnims.REUNION to ("Reencuentro" to "Cuando vuelves"),
)

/** Como un juego: la mascota ocupa la pantalla, con sus indicadores en las esquinas y el inventario abajo. */
@Composable
fun PetScreen() {
    val ctl = LocalController.current
    // Abrir la pantalla de la mascota es una interacción en primer plano: momento para una evolución pendiente
    LaunchedEffect(Unit) { if (ctl.petEvolutionPending) ctl.startPetEvolution() }
    val pet = ctl.activePet
    var tab by remember { mutableStateOf(if (pet == null) PetTab.TEAM else PetTab.DRESS) }
    var open by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<String?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
        val dock = if (maxHeight < 620.dp) 206.dp else 246.dp
        val height = maxHeight
        Column(Modifier.fillMaxSize()) {
            PetStage(
                pet, dressing = open && tab == PetTab.DRESS, selected, { selected = it },
                petSize = (height - (if (open) dock else 48.dp) - 40.dp).coerceIn(PetSize.Medium, 400.dp),
                Modifier.weight(1f).fillMaxWidth(),
            )
            PetDock(tab, open, { t -> if (open && t == tab) open = false else { tab = t; open = true }; selected = null }, { open = !open; selected = null }, if (open) dock else 48.dp) {
                when {
                    tab == PetTab.TEAM -> TeamTab()
                    pet == null -> Text("Elige antes una mascota.", style = AoiText.meta)
                    tab == PetTab.DRESS -> DressTab(selected) { selected = it }
                    tab == PetTab.GROW -> GrowTab(pet)
                    else -> MovesTab(pet)
                }
            }
        }
    }
}

/** La mascota en el centro, sobre el fondo de la app, y los indicadores en las esquinas. */
@Composable
private fun PetStage(pet: InstalledPet?, dressing: Boolean, selected: String?, onSelect: (String?) -> Unit, petSize: Dp, modifier: Modifier) {
    val ctl = LocalController.current
    val brain = ctl.pet
    val side = integerSide(petSize)
    val density = LocalDensity.current
    val unit = with(density) { (side.toPx() / PET_FRAME).roundToInt() }.coerceAtLeast(1)
    var touchedAt by remember { mutableStateOf(-1L) }
    var line by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(touchedAt) { if (line != null) { delay(2600); line = null } }
    val pat = {
        if (!ctl.petEvolutionPending) line = when {
            brain.sad -> "Has vuelto."
            brain.state == PetState.SLEEP -> "¿Ya es de día?"
            brain.state == PetState.DANCE -> listOf("Me encanta esta.", "Sube el volumen.", "Otra más, porfa.").random()
            else -> listOf("Eso hace cosquillas.", "¿Ponemos algo?", "Aquí se está bien.").random()
        }
        ctl.touchPet()
        touchedAt = brain.tick
    }
    BoxWithConstraints(modifier.clipToBounds().pointerInput(Unit) { detectTapGestures { onSelect(null) } }) {
        if (pet != null) {
            // El dibujo deja aire por arriba y pisa cerca del borde inferior de su cuadro: se sube un poco para que quede centrado
            val top = ((maxHeight - side) / 2 - side * 0.08f).coerceAtLeast(-side * 0.15f)
            Box(Modifier.align(Alignment.TopCenter).offset(y = top).size(side)) {
                val outfit = ctl.outfit
                val pose = rememberPetPose()
                if (dressing) EditableLayer(outfit, side, behind = true, selected, onSelect, pose) else OutfitLayer(outfit, side, behind = true, pose)
                PetSprite(petSize, showAccessories = false, pose = pose, onTouch = pat)
                if (dressing) EditableLayer(outfit, side, behind = false, selected, onSelect, pose) else OutfitLayer(outfit, side, behind = false, pose)
                PetEffects(touchedAt, unit, Modifier.fillMaxSize())
            }
            (line ?: ctl.petLine)?.let { Bubble(it, Modifier.align(Alignment.TopCenter).padding(top = (top + side * 0.12f - 44.dp).coerceAtLeast(12.dp))) }
            PetHud(pet, Modifier.align(Alignment.TopStart).padding(AoiSpace.s4))
            val sel = ctl.outfit.firstOrNull { it.id == selected }
            val def = sel?.let { ctl.accessoryDef(it.id) }
            if (dressing && sel != null && def != null) PlacedControls(sel, def, Modifier.align(Alignment.TopEnd).padding(AoiSpace.s4)) { onSelect(null) }
            else Row(Modifier.align(Alignment.TopEnd).padding(AoiSpace.s4)) { StateBadge() }
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = AoiSpace.s3)) {
                when {
                    ctl.petEvolutionPending -> GradientButton("Evolucionar", { ctl.startPetEvolution() })
                    petStill() -> GhostButton("Animar la mascota", { ctl.updateSettings { it.copy(petIgnoreReduceMotion = true) } }, Modifier.background(LocalAoi.current.surfaceRaised, CircleShape), small = true)
                }
            }
        }
    }
}

/** Panel opaco de los indicadores: el texto se lee sobre cualquier fondo. */
@Composable
private fun Modifier.hudPanel(): Modifier {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.sm)
    return clip(shape).background(c.surfaceBase).border(2.dp, c.aoiInk.copy(alpha = 0.55f), shape)
}

@Composable
private fun PetHud(pet: InstalledPet, modifier: Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val li = ctl.levelInfo
    val idx = ctl.petStageIndex
    Column(modifier.width(196.dp).hudPanel().padding(AoiSpace.s3)) {
        Text(pet.pack.name, style = AoiText.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(pet.pack.stages.getOrNull(idx)?.name ?: "", style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(AoiSpace.s2))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Nv ${li.level}", style = AoiText.label.copy(color = c.aoiInk, fontFeatureSettings = "tnum"))
            Spacer(Modifier.width(AoiSpace.s2))
            // Barra de experiencia por casillas
            Canvas(Modifier.weight(1f).height(10.dp).semantics { contentDescription = "${li.xpInLevel} de ${li.xpForNext} XP" }) {
                val n = 10
                val gap = 2.dp.toPx()
                val cell = (size.width - gap * (n - 1)) / n
                for (i in 0 until n) {
                    val x = i * (cell + gap)
                    drawRect(c.ink.copy(alpha = 0.16f), Offset(x, 0f), Size(cell, size.height))
                    val f = (li.progress * n - i).coerceIn(0f, 1f)
                    if (f > 0f) drawRect(c.aoi, Offset(x, 0f), Size(cell * f, size.height))
                }
            }
        }
        pet.pack.stages.getOrNull(idx + 1)?.let { next ->
            val sheet = remember(pet.dir, idx + 1) { ctl.platform.petSheet(pet.sheetPath(idx + 1)) }
            Spacer(Modifier.height(AoiSpace.s2))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PetFrame(sheet, next.resolve(PetAnims.IDLE).frames.firstOrNull() ?: 0, 48.dp, silhouette = c.inkMuted)
                Spacer(Modifier.width(AoiSpace.s2))
                Text("Evoluciona\nen el nivel ${next.level}", style = AoiText.caption)
            }
        }
    }
}

@Composable
private fun StateBadge() {
    val state = LocalController.current.pet.state
    Text(state.label.replaceFirstChar { it.uppercase() }, style = AoiText.label, modifier = Modifier.hudPanel().padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s2))
}

@Composable
private fun Bubble(text: String, modifier: Modifier) {
    Text(text, style = AoiText.bodyStrong, maxLines = 1, modifier = modifier.hudPanel().padding(horizontal = AoiSpace.s4, vertical = AoiSpace.s2))
}

/** Barra inferior: pestañas siempre a mano; pulsar la abierta (o la flecha) la recoge y deja a la mascota toda la pantalla. */
@Composable
private fun PetDock(tab: PetTab, open: Boolean, onTab: (PetTab) -> Unit, onToggle: () -> Unit, height: Dp, content: @Composable () -> Unit) {
    val c = LocalAoi.current
    Column(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(AoiRadius.lg)).background(c.surfaceBase)) {
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = AoiSpace.s3), verticalAlignment = Alignment.CenterVertically) {
            PetTab.entries.forEach { t -> AoiTab(t.label, t.jp.takeIf { !AoiLook.narrow }, open && t == tab, { onTab(t) }) }
            Spacer(Modifier.weight(1f))
            IconBtn(if (open) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess, onToggle, description = if (open) "Recoger el panel" else "Abrir el panel")
        }
        if (open) Box(Modifier.fillMaxSize().padding(start = AoiSpace.s4, end = AoiSpace.s4)) { content() }
    }
}

/** Inventario: lo desbloqueado primero. Un clic lo pone o lo quita; sobre la mascota se arrastra. */
@Composable
private fun DressTab(selected: String?, onSelect: (String?) -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    var showFormat by remember { mutableStateOf(false) }
    val outfit = ctl.outfit
    val catalog = ctl.accessoryCatalog.sortedByDescending { ctl.accessoryUnlocked(it) }
    LazyVerticalGrid(
        GridCells.Adaptive(92.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = AoiSpace.s3),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ctl.accessoryImportMessage?.let { msg ->
            item(span = { GridItemSpan(maxLineSpan) }) { Text(msg, style = AoiText.body.copy(color = if (ctl.accessoryImportOk) c.ink else Color(0xFFE0465A))) }
        }
        items(catalog, key = { it.id }) { d ->
            val worn = outfit.any { it.id == d.id }
            AccessoryTile(d, worn, selected == d.id, ctl.accessoryUnlocked(d)) {
                if (worn) {
                    ctl.toggleAccessory(d)
                    if (selected == d.id) onSelect(null)
                } else if (ctl.toggleAccessory(d)) {
                    onSelect(d.id)
                } else {
                    ctl.toastError("✦", "Ya lleva $ACCESSORY_MAX_EQUIPPED accesorios", "Quita alguno para ponerle otro.", 2)
                }
            }
        }
        item { ActionTile(Icons.Rounded.Add, "Añadir") { ctl.importAccessory() } }
        item { ActionTile(Icons.Rounded.HelpOutline, "Crear uno") { showFormat = !showFormat } }
        if (outfit.isNotEmpty()) item { ActionTile(Icons.Rounded.Close, "Quitar todos") { ctl.setOutfit(emptyList()); onSelect(null) } }
        if (showFormat) item(span = { GridItemSpan(maxLineSpan) }) { AccessoryFormatHelp() }
    }
}

@Composable
private fun ActionTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.sm)
    Column(
        Modifier.height(84.dp).clip(shape).border(1.dp, c.lineStrong, shape).stateLayer().clickable(onClick = onClick).handCursor(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = c.aoiInk, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = AoiText.caption, maxLines = 1)
    }
}

/** El camino de evolución: lo que fue, lo que es y la silueta de lo que será. */
@Composable
private fun GrowTab(pet: InstalledPet) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val current = ctl.petStageIndex
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        pet.pack.stages.forEachIndexed { i, st ->
            val reached = i <= current
            val sheet = remember(pet.dir, i) { ctl.platform.petSheet(pet.sheetPath(i)) }
            if (i > 0) Box(Modifier.width(90.dp).height(4.dp).background(if (reached) c.aoi else c.ink.copy(alpha = 0.16f)))
            Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // Las etapas no alcanzadas se ven en silueta: sin adelantar su aspecto
                PetFrame(sheet, st.resolve(PetAnims.IDLE).frames.firstOrNull() ?: 0, PetSize.Small, silhouette = if (reached) null else c.inkMuted)
                Text(if (reached) st.name else "???", style = AoiText.label.copy(color = if (i == current) c.aoiInk else c.ink), maxLines = 1)
                Text(if (i == current) "Ahora" else "Nivel ${st.level}", style = AoiText.caption)
            }
        }
    }
}

/** Sus gestos en movimiento, con lo que los provoca. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovesTab(pet: InstalledPet) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val idx = ctl.petStageIndex
    val stage = pet.pack.stages.getOrNull(idx) ?: return
    val sheet = remember(pet.dir, idx) { ctl.platform.petSheet(pet.sheetPath(idx)) }
    val still = petStill()
    FlowRow(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ANIM_INFO.forEach { (key, info) ->
            val anim = stage.resolve(key).copy(loop = true)
            val frame by rememberQuiet(anim, still) { if (still) anim.frames.firstOrNull() ?: 0 else animFrame(anim, ctl.pet.tick) }
            Column(Modifier.width(122.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PetFrame(sheet, frame, PetSize.Small)
                Text(info.first, style = AoiText.label.copy(color = if (ctl.pet.anim == key) c.aoiInk else c.ink))
                Text(info.second, style = AoiText.caption, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TeamTab() {
    val ctl = LocalController.current
    val s = ctl.settings
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = AoiSpace.s4)) {
        PetManager()
        Spacer(Modifier.height(AoiSpace.s3))
        ToggleRow("Mostrarla por la app", "En Inicio, Logros, tu perfil y el mini reproductor", !s.petHidden) { v -> ctl.updateSettings { it.copy(petHidden = !v) } }
        ToggleRow("Te extraña si no escuchas", "Se pone triste tras 3 días sin música", s.petMissesYou) { v ->
            ctl.updateSettings { it.copy(petMissesYou = v) }
            if (!v) ctl.pet.clearSad()
        }
        ToggleRow("Animarla siempre", "Aunque esté activado «Reducir movimiento»", s.petIgnoreReduceMotion) { v -> ctl.updateSettings { it.copy(petIgnoreReduceMotion = v) } }
    }
}

// ───────────────────────── Accesorios ─────────────────────────

@Composable
private fun EditableLayer(outfit: List<PlacedAccessory>, side: Dp, behind: Boolean, selected: String?, onSelect: (String?) -> Unit, pose: PetPose?) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val sidePx = with(LocalDensity.current) { side.toPx() }
    outfit.filter { it.behind == behind }.forEach { p ->
        val d = ctl.accessoryDef(p.id) ?: return@forEach
        key(p.id) {
            val cur by rememberUpdatedState(p)
            val s = side * ACCESSORY_BASE * p.scale
            val isSel = selected == p.id
            // El arrastre y la rueda van antes del giro/volteo para que el ratón no se mueva «al revés».
            AccessoryGlyph(
                d, s,
                Modifier.offset(side * p.x - s / 2, side * p.y - s / 2).followPet(p, d, pose, side)
                    .then(if (isSel) Modifier.border(1.5.dp, c.aoiInk, RoundedCornerShape(AoiRadius.xs)) else Modifier)
                    .pointerInput(p.id) { detectTapGestures { onSelect(p.id) } }
                    .pointerInput(p.id) {
                        var x = 0f
                        var y = 0f
                        detectDragGestures(onDragStart = { onSelect(p.id); x = cur.x; y = cur.y }) { change, drag ->
                            change.consume()
                            x = (x + drag.x / sidePx).coerceIn(0f, 1f)
                            y = (y + drag.y / sidePx).coerceIn(0f, 1f)
                            ctl.updatePlaced(cur.copy(x = x, y = y))
                        }
                    }
                    .pointerInput(p.id) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent()
                                if (e.type == PointerEventType.Scroll) {
                                    val dy = e.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                    if (dy != 0f) {
                                        ctl.updatePlaced(cur.copy(scale = (cur.scale - dy * 0.08f).coerceIn(0.3f, 3f)))
                                        e.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                    }
                    .handCursor()
                    .graphicsLayer { rotationZ = p.rotation; scaleX = if (p.flip) -1f else 1f },
            )
        }
    }
}

@Composable
private fun PlacedControls(p: PlacedAccessory, d: AccessoryDef, modifier: Modifier, onDone: () -> Unit) {
    val ctl = LocalController.current
    Column(modifier.width(288.dp).hudPanel().padding(AoiSpace.s3)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccessoryGlyph(d, 32.dp, icon = true)
            Spacer(Modifier.width(AoiSpace.s2))
            Text(d.name, style = AoiText.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            IconBtn(Icons.Rounded.RestartAlt, { ctl.updatePlaced(PetAccessories.place(d)) }, size = 30.dp, iconSize = 18.dp, description = "Volver a su sitio")
            IconBtn(Icons.Rounded.Check, onDone, size = 30.dp, iconSize = 18.dp, description = "Listo")
        }
        Spacer(Modifier.height(AoiSpace.s1))
        ControlSlider("Tamaño", "${(p.scale * 100).roundToInt()}%", (p.scale - 0.3f) / 2.7f) { ctl.updatePlaced(p.copy(scale = 0.3f + it * 2.7f)) }
        ControlSlider("Giro", "${p.rotation.roundToInt()}°", (p.rotation + 180f) / 360f) { v ->
            // Imán a 0° para enderezarlo fácilmente
            val r = v * 360f - 180f
            ctl.updatePlaced(p.copy(rotation = if (kotlin.math.abs(r) < 4f) 0f else r))
        }
        Spacer(Modifier.height(AoiSpace.s1))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Detrás", p.behind, { ctl.updatePlaced(p.copy(behind = !p.behind)) })
            Chip("Voltear", p.flip, { ctl.updatePlaced(p.copy(flip = !p.flip)) })
            // Fijo: se queda en su sitio aunque la mascota se mueva
            Chip("Fijar", p.isPinned(d), { ctl.updatePlaced(p.copy(pinned = !p.isPinned(d))) })
        }
    }
}

@Composable
private fun ControlSlider(label: String, value: String, fraction: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = AoiText.label, modifier = Modifier.width(72.dp))
        AoiSlider(fraction.coerceIn(0f, 1f), Modifier.weight(1f)) { onChange(it) }
        Text(value, style = AoiText.caption.copy(fontFeatureSettings = "tnum"), modifier = Modifier.width(52.dp).padding(start = 8.dp))
    }
}

@Composable
private fun AccessoryTile(d: AccessoryDef, worn: Boolean, selected: Boolean, unlocked: Boolean, onClick: () -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.sm)
    Column(
        Modifier.height(84.dp).clip(shape)
            .background(if (worn) c.aoi.copy(alpha = 0.22f) else c.surfaceSunken)
            .border(if (selected || worn) 2.dp else 1.dp, if (selected || worn) c.aoiInk else c.line, shape)
            .then(if (unlocked) Modifier.stateLayer().clickable(onClick = onClick).handCursor() else Modifier)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            AccessoryGlyph(d, 52.dp, dimmed = !unlocked, icon = true)
            if (!unlocked) Icon(Icons.Rounded.Lock, "Bloqueado", tint = c.inkMuted, modifier = Modifier.size(15.dp).align(Alignment.BottomEnd))
            if (d.custom) IconBtn(
                Icons.Rounded.Close, { ctl.deleteAccessory(d.id.removePrefix("custom:")) }, Modifier.align(Alignment.TopEnd),
                size = 20.dp, iconSize = 12.dp, description = "Eliminar ${d.name}",
            )
        }
        // Bloqueado: lo que hace falta para conseguirlo, que es lo que interesa
        Text(
            if (unlocked) d.name else PetAccessories.howTo(d).removePrefix("Logro: "),
            style = AoiText.caption.copy(color = if (worn) c.aoiInk else if (unlocked) c.ink else c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

/** Explicación breve del formato de accesorios (la completa está en sistema-de-mascotas.md). */
@Composable
private fun AccessoryFormatHelp() {
    val c = LocalAoi.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken).padding(AoiSpace.s4)) {
        Text("Formato de accesorio", style = AoiText.bodyStrong)
        Spacer(Modifier.height(AoiSpace.s1))
        Text(
            "Opción rápida: importa un PNG suelto. Se usa el nombre del archivo y aparece encima de la cabeza.\n" +
                "Opción completa: una carpeta con accesorio.json y su imagen:",
            style = AoiText.meta,
        )
        Spacer(Modifier.height(AoiSpace.s2))
        Text(
            """
            {
              "formato": 1,
              "id": "gorro-rana",
              "nombre": "Gorro de rana",
              "autor": "Tu nombre",
              "imagen": "gorro.png",
              "capa": "delante",
              "posicion": { "x": 0.5, "y": 0.18, "escala": 1.2, "giro": 0 },
              "desbloqueo": { "nivel": 5 }
            }
            """.trimIndent(),
            style = AoiText.body.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = c.ink),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.sm)).background(c.surfaceRaised).padding(AoiSpace.s3),
        )
        Spacer(Modifier.height(AoiSpace.s2))
        listOf(
            "imagen: PNG pixel-art, máximo 128×128 px, fondo transparente. Se dibuja sin suavizar, como la mascota.",
            "capa: «delante» o «detras» (alas, halos, fondos).",
            "posicion: x e y del centro, de 0 a 1 dentro del cuadro de la mascota; escala 1 = un tercio de su ancho (de 0.3 a 3); giro en grados.",
            "desbloqueo (opcional): { \"nivel\": 5 } o { \"logro\": \"night_owl\" }. Sin él, está disponible al momento.",
            "Para cambiar el aspecto de un accesorio incluido, pon pixelart/accessory/<id>.png en la carpeta de datos de AoiMelody.",
        ).forEach { Text("· $it", style = AoiText.caption.copy(color = c.text2)) }
    }
}
