package com.aoimelody.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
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
import com.aoimelody.ui.components.GlassCard
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PageHeader
import com.aoimelody.ui.components.PetFrame
import com.aoimelody.ui.components.PetManager
import com.aoimelody.ui.components.PetSize
import com.aoimelody.ui.components.PetSprite
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.SectionTitle
import com.aoimelody.ui.components.animFrame
import com.aoimelody.ui.components.glassSurface
import com.aoimelody.ui.components.petStill
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/** Qué hace aparecer cada animación: la mascota solo reacciona a eventos reales. */
private val ANIM_INFO = listOf(
    PetAnims.IDLE to ("Reposo" to "Con la app abierta y sin música."),
    PetAnims.BLINK to ("Parpadeo" to "Cada 3 a 7 s mientras está en reposo."),
    PetAnims.DANCE to ("Baile" to "Mientras suena música."),
    PetAnims.SLEEP to ("Dormida" to "Tras 2 minutos sin música."),
    PetAnims.CELEBRATE to ("Celebrar" to "Al subir de nivel, desbloquear un logro o tocarla."),
    PetAnims.SAD to ("Triste" to "Si vuelves tras 3 días o más sin escuchar."),
    PetAnims.REUNION to ("Reencuentro" to "Cuando vuelve la música después de estar triste."),
)

@Composable
fun PetScreen() {
    val ctl = LocalController.current
    // Abrir la pantalla de la mascota es una interacción en primer plano: momento para una evolución pendiente
    LaunchedEffect(Unit) { if (ctl.petEvolutionPending) ctl.startPetEvolution() }
    val pet = ctl.activePet
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            val sub = pet?.let { p -> "${p.pack.name} · ${p.pack.stages.getOrNull(ctl.petStageIndex)?.name ?: ""} · ${ctl.pet.state.label}" }
                ?: "Elige o importa una mascota pixel-art"
            PageHeader("Mascota", "ペット", sub)
        }
        if (pet != null) {
            item { PetHero(pet) }
            item { AccessoriesSection() }
            item { StagesRow(pet) }
            item { AnimationsGallery(pet) }
        }
        item {
            Column {
                SectionTitle("Tus mascotas", "コレクション")
                Spacer(Modifier.height(12.dp))
                GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s5) {
                    PetManager()
                    Spacer(Modifier.height(AoiSpace.s3))
                    val s = ctl.settings
                    ToggleRow("Mostrar la mascota", "En Inicio, Logros, la tarjeta de perfil y el mini reproductor.", !s.petHidden) { v ->
                        ctl.updateSettings { it.copy(petHidden = !v) }
                    }
                    ToggleRow(
                        "La mascota te extraña cuando no escuchas",
                        "Tras 3 días sin música se pone triste hasta que vuelves. Solo dentro de la app y sin consecuencias.",
                        s.petMissesYou,
                    ) { v ->
                        ctl.updateSettings { it.copy(petMissesYou = v) }
                        if (!v) ctl.pet.clearSad()
                    }
                    ToggleRow(
                        "Animar aunque «Reducir movimiento» esté activado",
                        "Con «Reducir movimiento» la mascota se queda quieta en su primer frame.",
                        s.petIgnoreReduceMotion,
                    ) { v -> ctl.updateSettings { it.copy(petIgnoreReduceMotion = v) } }
                }
            }
        }
    }
}

@Composable
private fun PetHero(pet: InstalledPet) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val idx = ctl.petStageIndex
    val stage = pet.pack.stages.getOrNull(idx)
    val next = pet.pack.stages.getOrNull(idx + 1)
    val level = ctl.levelInfo.level
    GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s5) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Placa opaca: la mascota nunca va sobre vidrio
            Box(
                Modifier.size(320.dp).clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceRaised),
                contentAlignment = Alignment.Center,
            ) { PetSprite(PetSize.Large) }
            Spacer(Modifier.width(AoiSpace.s6))
            Column(Modifier.weight(1f)) {
                Text(pet.pack.name, style = AoiText.title)
                Spacer(Modifier.height(AoiSpace.s1))
                Text("Etapa ${idx + 1} de ${pet.pack.stages.size}: ${stage?.name ?: ""} · ${ctl.pet.state.label}", style = AoiText.meta)
                ctl.petLine?.let {
                    Spacer(Modifier.height(AoiSpace.s2))
                    Text(it, style = AoiText.body)
                }
                Spacer(Modifier.height(AoiSpace.s1))
                Text("Tócala para que celebre (una vez cada 10 s, sin XP).", style = AoiText.caption)
                Spacer(Modifier.height(AoiSpace.s4))
                when {
                    ctl.petEvolutionPending -> GradientButton("Ver la evolución", { ctl.startPetEvolution() }, small = true)
                    next != null && stage != null -> {
                        val span = (next.level - stage.level).coerceAtLeast(1)
                        val progress = ((level - stage.level).toFloat() / span).coerceIn(0f, 1f)
                        val left = next.level - level
                        Text("Evoluciona a ${next.name} en el nivel ${next.level}", style = AoiText.bodyStrong)
                        Text(
                            if (left <= 0) "Lista para evolucionar." else "Nivel $level · ${if (left == 1) "falta 1 nivel" else "faltan $left niveles"}",
                            style = AoiText.meta,
                        )
                        Spacer(Modifier.height(AoiSpace.s2))
                        ProgressLine(progress, Modifier.fillMaxWidth(), 6.dp)
                    }
                    else -> Text("Alcanzó su etapa final.", style = AoiText.bodyStrong)
                }
                if (petStill()) {
                    Spacer(Modifier.height(AoiSpace.s4))
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken).padding(AoiSpace.s3),
                    ) {
                        Text("Está quieta porque «Reducir movimiento» está activado en Personalización.", style = AoiText.body)
                        Spacer(Modifier.height(AoiSpace.s2))
                        GradientButton("Animarla de todos modos", { ctl.updateSettings { it.copy(petIgnoreReduceMotion = true) } }, small = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun StagesRow(pet: InstalledPet) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val current = ctl.petStageIndex
    Column {
        SectionTitle("Evolución", "進化")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pet.pack.stages.forEachIndexed { i, st ->
                val reached = i <= current
                val sheet = remember(pet.dir, i) { ctl.platform.petSheet(pet.sheetPath(i)) }
                val shape = RoundedCornerShape(AoiRadius.md)
                Column(
                    Modifier.width(180.dp).clip(shape)
                        .glassSurface(shape, fill = c.surfaceRaised, edge = if (i == current) c.aoiInk else c.lineStrong)
                        .padding(AoiSpace.s3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Las etapas no alcanzadas se ven en silueta: sin adelantar su aspecto
                    PetFrame(sheet, st.resolve(PetAnims.IDLE).frames.firstOrNull() ?: 0, PetSize.Small, silhouette = if (reached) null else c.inkMuted)
                    Spacer(Modifier.height(AoiSpace.s2))
                    Text(if (reached) st.name else "???", style = AoiText.label.copy(color = if (i == current) c.aoiInk else c.ink))
                    Text(
                        when {
                            i == current -> "Actual · nivel ${st.level}"
                            reached -> "Nivel ${st.level}"
                            else -> "Se desbloquea en el nivel ${st.level}"
                        },
                        style = AoiText.caption, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimationsGallery(pet: InstalledPet) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val idx = ctl.petStageIndex
    val stage = pet.pack.stages.getOrNull(idx) ?: return
    val sheet = remember(pet.dir, idx) { ctl.platform.petSheet(pet.sheetPath(idx)) }
    val still = petStill()
    val tick = ctl.pet.tick
    Column {
        SectionTitle("Animaciones", "アニメーション")
        Spacer(Modifier.height(4.dp))
        Text("Vista previa en bucle de la etapa actual. La mascota solo las hace cuando ocurre lo que indica cada una.", style = AoiText.meta)
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ANIM_INFO.forEach { (key, info) ->
                val own = stage.animations[key]?.frames?.isNotEmpty() == true
                val anim = stage.resolve(key)
                val now = ctl.pet.anim == key
                val frame = if (still) anim.frames.firstOrNull() ?: 0 else animFrame(anim.copy(loop = true), tick)
                val shape = RoundedCornerShape(AoiRadius.md)
                Column(
                    Modifier.width(180.dp).clip(shape)
                        .glassSurface(shape, fill = c.surfaceRaised, edge = if (now) c.aoiInk else c.lineStrong)
                        .padding(AoiSpace.s3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PetFrame(sheet, frame, PetSize.Small)
                    Spacer(Modifier.height(AoiSpace.s2))
                    Text(if (now) "${info.first} · ahora" else info.first, style = AoiText.label.copy(color = if (now) c.aoiInk else c.ink))
                    Text(
                        if (own) info.second else "${info.second} Esta mascota no la trae y usa otra en su lugar.",
                        style = AoiText.caption, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

// ───────────────────────── Accesorios ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccessoriesSection() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    var selected by remember { mutableStateOf<String?>(null) }
    var showFormat by remember { mutableStateOf(false) }
    val outfit = ctl.outfit
    val catalog = ctl.accessoryCatalog
    val unlockedCount = catalog.count { ctl.accessoryUnlocked(it) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Accesorios", "アクセサリー", Modifier.weight(1f))
            Text("$unlockedCount de ${catalog.size} desbloqueados", style = AoiText.label.copy(color = c.aoiInk))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Se desbloquean subiendo de nivel y con logros. Pulsa uno para ponérselo y arrástralo sobre la mascota; la rueda del ratón cambia su tamaño.",
            style = AoiText.meta,
        )
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s5) {
            Row(verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OutfitStage(outfit, selected) { selected = it }
                    Spacer(Modifier.height(AoiSpace.s2))
                    Text("${outfit.size} de $ACCESSORY_MAX_EQUIPPED puestos", style = AoiText.caption)
                    if (outfit.isNotEmpty()) {
                        Spacer(Modifier.height(AoiSpace.s2))
                        GhostButton("Quitar todos", { ctl.setOutfit(emptyList()); selected = null }, small = true)
                    }
                }
                Spacer(Modifier.width(AoiSpace.s5))
                Column(Modifier.weight(1f)) {
                    val sel = outfit.firstOrNull { it.id == selected }
                    val selDef = sel?.let { ctl.accessoryDef(it.id) }
                    if (sel != null && selDef != null) {
                        PlacedControls(sel, selDef) { selected = null }
                    } else {
                        Text(
                            "Selecciona un accesorio sobre la mascota para ajustar su tamaño, giro y si va delante o detrás.",
                            style = AoiText.meta,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken).padding(AoiSpace.s3),
                        )
                    }
                    Spacer(Modifier.height(AoiSpace.s4))
                    Text("Colección", style = AoiText.bodyStrong)
                    Spacer(Modifier.height(AoiSpace.s2))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        catalog.forEach { d ->
                            val worn = outfit.any { it.id == d.id }
                            AccessoryTile(d, worn, selected == d.id, ctl.accessoryUnlocked(d)) {
                                if (worn) {
                                    ctl.toggleAccessory(d)
                                    if (selected == d.id) selected = null
                                } else if (ctl.toggleAccessory(d)) {
                                    selected = d.id
                                } else {
                                    ctl.toast("✦", "Ya lleva $ACCESSORY_MAX_EQUIPPED accesorios", "Quita alguno para ponerle otro.", 2)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(AoiSpace.s5))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tus propios accesorios", style = AoiText.bodyStrong)
                            Text("Un PNG pixel-art de hasta 128×128 px con fondo transparente, o una carpeta con accesorio.json.", style = AoiText.meta)
                        }
                        Spacer(Modifier.width(AoiSpace.s3))
                        GhostButton(if (showFormat) "Ocultar formato" else "Ver formato", { showFormat = !showFormat }, small = true)
                        Spacer(Modifier.width(AoiSpace.s2))
                        GradientButton("Importar accesorio…", { ctl.importAccessory() }, small = true)
                    }
                    ctl.accessoryImportMessage?.let { msg ->
                        Spacer(Modifier.height(AoiSpace.s3))
                        Text(
                            msg,
                            style = AoiText.body.copy(color = if (ctl.accessoryImportOk) c.ink else Color(0xFFB0283C)),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md))
                                .background(if (ctl.accessoryImportOk) c.surfaceSunken else Color(0x22E0465A)).padding(AoiSpace.s3),
                        )
                    }
                    if (showFormat) {
                        Spacer(Modifier.height(AoiSpace.s3))
                        AccessoryFormatHelp()
                    }
                }
            }
        }
    }
}

/** Escenario editable: la mascota con sus accesorios, que se seleccionan y arrastran. */
@Composable
private fun OutfitStage(outfit: List<PlacedAccessory>, selected: String?, onSelect: (String?) -> Unit) {
    val c = LocalAoi.current
    val side = integerSide(PetSize.Large)
    Box(
        Modifier.size(side + 32.dp).clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceRaised)
            .pointerInput(Unit) { detectTapGestures { onSelect(null) } },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(side)) {
            EditableLayer(outfit, side, behind = true, selected, onSelect)
            PetSprite(PetSize.Large, interactive = false, showAccessories = false)
            EditableLayer(outfit, side, behind = false, selected, onSelect)
        }
    }
}

@Composable
private fun EditableLayer(outfit: List<PlacedAccessory>, side: Dp, behind: Boolean, selected: String?, onSelect: (String?) -> Unit) {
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
                Modifier.offset(side * p.x - s / 2, side * p.y - s / 2)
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
private fun PlacedControls(p: PlacedAccessory, d: AccessoryDef, onRemoved: () -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken).padding(AoiSpace.s3)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccessoryGlyph(d, 32.dp, icon = true)
            Spacer(Modifier.width(AoiSpace.s2))
            Text(d.name, style = AoiText.bodyStrong, modifier = Modifier.weight(1f))
            GhostButton("Posición inicial", { ctl.updatePlaced(PetAccessories.place(d)) }, small = true)
            Spacer(Modifier.width(AoiSpace.s2))
            GhostButton("Quitar", { ctl.toggleAccessory(d); onRemoved() }, small = true)
        }
        Spacer(Modifier.height(AoiSpace.s2))
        ControlSlider("Tamaño", "${(p.scale * 100).roundToInt()}%", (p.scale - 0.3f) / 2.7f) { ctl.updatePlaced(p.copy(scale = 0.3f + it * 2.7f)) }
        ControlSlider("Giro", "${p.rotation.roundToInt()}°", (p.rotation + 180f) / 360f) { v ->
            // Imán a 0° para enderezarlo fácilmente
            val r = v * 360f - 180f
            ctl.updatePlaced(p.copy(rotation = if (kotlin.math.abs(r) < 4f) 0f else r))
        }
        Spacer(Modifier.height(AoiSpace.s1))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip("Delante", !p.behind, { ctl.updatePlaced(p.copy(behind = false)) })
            Chip("Detrás", p.behind, { ctl.updatePlaced(p.copy(behind = true)) })
            Chip("Voltear", p.flip, { ctl.updatePlaced(p.copy(flip = !p.flip)) })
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
    val shape = RoundedCornerShape(AoiRadius.md)
    Column(
        Modifier.width(96.dp).clip(shape)
            .glassSurface(shape, fill = if (worn) c.surfaceRaised else c.surfaceSunken, edge = if (selected || worn) c.aoiInk else c.lineStrong)
            .then(if (unlocked) Modifier.stateLayer().clickable(onClick = onClick).handCursor() else Modifier)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
            AccessoryGlyph(d, 64.dp, dimmed = !unlocked, icon = true)
            if (!unlocked) Icon(Icons.Rounded.Lock, "Bloqueado", tint = c.inkMuted, modifier = Modifier.size(16.dp).align(Alignment.BottomEnd))
            if (d.custom) IconBtn(
                Icons.Rounded.Close, { ctl.deleteAccessory(d.id.removePrefix("custom:")) }, Modifier.align(Alignment.TopEnd),
                size = 20.dp, iconSize = 12.dp, description = "Eliminar ${d.name}",
            )
        }
        Text(d.name, style = AoiText.caption.copy(color = if (unlocked) c.ink else c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(
            when {
                !unlocked -> PetAccessories.howTo(d)
                worn -> "Puesto"
                d.custom -> if (d.author.isNotBlank()) "de ${d.author}" else "Tuyo"
                else -> "Disponible"
            },
            style = AoiText.caption.copy(fontSize = 10.sp, color = if (worn) c.aoiInk else c.inkMuted),
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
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
