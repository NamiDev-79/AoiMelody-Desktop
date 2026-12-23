package com.aoimelody.ui.components

import androidx.compose.runtime.State
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.LocalContentColor
import com.aoimelody.core.stageFor
import com.aoimelody.core.PlacedAccessory
import com.aoimelody.core.AccessoryDef
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.Image
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aoimelody.core.InstalledPet
import com.aoimelody.core.PET_COLUMNS
import com.aoimelody.core.PET_FRAME
import com.aoimelody.core.PetAnims
import com.aoimelody.core.resolve
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import kotlinx.coroutines.delay
import kotlin.math.floor

// ═══════════════════════════════════════════════════════════════════════════
//  Dibujo de mascotas pixel-art (sistema-de-mascotas.md, secciones 2 y 7–8)
//  · Solo escalas enteras y filtro vecino más cercano: el píxel nunca se emborrona.
//  · Sin esquinas, sombras ni contornos; el tema no la recolorea.
// ═══════════════════════════════════════════════════════════════════════════

/** Tamaños oficiales: mini reproductor y listas, Logros, evolución. */
object PetSize {
    val Small = 96.dp
    val Medium = 192.dp
    val Large = 288.dp
}

/**
 * Escala entera más grande que cabe en [target] (en píxeles físicos): el lado final es
 * 96 × escala píxeles reales, nunca un valor intermedio.
 */
@Composable
internal fun integerSide(target: Dp): Dp {
    val density = LocalDensity.current.density
    val px = target.value * density
    // Por debajo de un frame completo (p. ej. el riel a 100 %) se usa media escala, aún nítida.
    if (px < PET_FRAME) return ((PET_FRAME / 2) / density).dp
    val scale = floor(px / PET_FRAME + 0.01f).toInt().coerceAtLeast(1)
    return ((PET_FRAME * scale) / density).dp
}

/** La mascota se queda quieta con «Reducir movimiento», salvo que el usuario pida animarla igualmente. */
@Composable
fun petStill(): Boolean = AoiLook.reduceMotion && !LocalController.current.settings.petIgnoreReduceMotion

/** Frame de [anim] que toca en el reloj global: en bucle o detenido en el último. */
fun animFrame(anim: com.aoimelody.core.PetAnim, elapsed: Long): Int {
    val frames = anim.frames.ifEmpty { listOf(0) }
    val e = elapsed.coerceAtLeast(0).toInt()
    return frames[if (anim.loop) e % frames.size else e.coerceAtMost(frames.size - 1)]
}

/** Dibuja el frame [frame] (índice en la hoja de 8 columnas). */
@Composable
fun PetFrame(sheet: ImageBitmap?, frame: Int, size: Dp, modifier: Modifier = Modifier, silhouette: Color? = null) {
    Canvas(modifier.size(integerSide(size))) {
        val img = sheet ?: return@Canvas
        val cols = (img.width / PET_FRAME).coerceIn(1, PET_COLUMNS)
        val rows = (img.height / PET_FRAME).coerceAtLeast(1)
        val f = frame.coerceIn(0, cols * rows - 1)
        drawImage(
            img,
            srcOffset = IntOffset((f % cols) * PET_FRAME, (f / cols) * PET_FRAME),
            srcSize = IntSize(PET_FRAME, PET_FRAME),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
            filterQuality = FilterQuality.None,
            colorFilter = silhouette?.let { ColorFilter.tint(it, BlendMode.SrcIn) },
        )
    }
}

/** El dibujo que toca ahora y cuánto se ha movido con él cada parte de la mascota. */
class PetPose internal constructor(internal val sheet: ImageBitmap?, internal val frame: State<Int>, private val track: PetTrack?) {
    internal fun shift(p: PlacedAccessory, d: AccessoryDef): IntOffset =
        if (track == null || p.isPinned(d)) IntOffset.Zero else track.shift(frame.value, p.y)
}

/** Pose de la mascota activa. Se comparte entre ella y sus accesorios para que cambien a la vez. */
@Composable
fun rememberPetPose(): PetPose? {
    val ctl = LocalController.current
    val pet = ctl.activePet ?: return null
    val stageIndex = ctl.petStageIndex
    val stage = pet.pack.stages.getOrNull(stageIndex) ?: return null
    val sheet = remember(pet.dir, stage.sheet) { ctl.platform.petSheet(pet.sheetPath(stageIndex)) }
    val brain = ctl.pet
    val still = petStill()
    val active = LocalUiActive.current
    // Recompone solo cuando cambia el dibujo, no en cada tick del reloj
    val first = stage.resolve(PetAnims.IDLE).frames.firstOrNull() ?: 0
    var last = remember(stage) { first }
    val frame = rememberQuiet(stage, still, brain, active) {
        if (!still && active()) last = animFrame(stage.resolve(brain.anim), brain.tick - brain.animStart)
        last
    }
    return remember(sheet, frame, first) { PetPose(sheet, frame, sheet?.let { PetTrack.of(it, first) }) }
}

/** Mueve el accesorio [p] con la parte de la mascota que lo lleva. Solo recoloca: no vuelve a componer. */
internal fun Modifier.followPet(p: PlacedAccessory, d: AccessoryDef, pose: PetPose?, side: Dp): Modifier =
    if (pose == null) this else offset {
        val unit = side.toPx() / PET_FRAME
        val m = pose.shift(p, d)
        IntOffset((m.x * unit).roundToInt(), (m.y * unit).roundToInt())
    }

/**
 * La mascota activa, animada por el reloj global de 8 fps y reactiva a la actividad real.
 * Tocarla la despierta o la hace celebrar (sin XP). Con «reducir movimiento» se ve solo el
 * primer frame de «reposo».
 */
@Composable
fun PetSprite(size: Dp, modifier: Modifier = Modifier, interactive: Boolean = true, showAccessories: Boolean = true, pose: PetPose? = null, onTouch: (() -> Unit)? = null) {
    val ctl = LocalController.current
    val now = pose ?: rememberPetPose() ?: return
    val frame by now.frame
    val label = ctl.petAccessibleName
    var m = modifier.semantics { contentDescription = label }
    if (interactive) {
        m = m.clickable(remember { MutableInteractionSource() }, indication = null) { if (onTouch != null) onTouch() else ctl.touchPet() }.handCursor()
    }
    val outfit = if (showAccessories) ctl.outfit else emptyList()
    if (outfit.isEmpty()) { PetFrame(now.sheet, frame, size, m); return }
    val side = integerSide(size)
    Box(m.size(side)) {
        OutfitLayer(outfit, side, behind = true, now)
        PetFrame(now.sheet, frame, size)
        OutfitLayer(outfit, side, behind = false, now)
    }
}

/** Accesorios de una capa (detrás o delante de la mascota) dentro de un cuadro de lado [side]. */
@Composable
fun OutfitLayer(outfit: List<PlacedAccessory>, side: Dp, behind: Boolean, pose: PetPose?) {
    val ctl = LocalController.current
    outfit.filter { it.behind == behind }.forEach { p ->
        val d = ctl.accessoryDef(p.id) ?: return@forEach
        val s = side * ACCESSORY_BASE * p.scale
        AccessoryGlyph(
            d, s,
            Modifier.offset(side * p.x - s / 2, side * p.y - s / 2).followPet(p, d, pose, side)
                .graphicsLayer { rotationZ = p.rotation; scaleX = if (p.flip) -1f else 1f },
        )
    }
}

/** Tamaño de un accesorio con escala 1: un tercio del lado de la mascota. */
const val ACCESSORY_BASE = 1f / 3f

/**
 * Dibuja un accesorio: su PNG pixel-art (importado o de `pixelart/`) o, si no tiene, su emoji.
 * [icon]: versión de 32 px para listas, en vez de la que lleva puesta la mascota.
 */
@Composable
fun AccessoryGlyph(d: AccessoryDef, size: Dp, modifier: Modifier = Modifier, dimmed: Boolean = false, icon: Boolean = false) {
    val ctl = LocalController.current
    val density = LocalDensity.current
    val bmp = remember(d.id, d.imagePath, icon) {
        d.imagePath?.let { ctl.platform.petSheet(it) }
            ?: (if (icon) ctl.platform.pixelArt("icon/${d.id}") else null)
            ?: ctl.platform.pixelArt("accessory/${d.id}")
    }
    Box(modifier.size(size).graphicsLayer { alpha = if (dimmed) 0.35f else 1f }, contentAlignment = Alignment.Center) {
        if (bmp != null) {
            PixelImage(bmp, Modifier.fillMaxSize().semantics { contentDescription = d.name }, gray = dimmed, grow = !icon)
        } else {
            // Pintado una vez como imagen, para no volver a componer el texto en cada redibujado
            val measurer = rememberTextMeasurer(1)
            val px = with(density) { size.roundToPx() }.coerceIn(8, 512)
            val ink = LocalContentColor.current
            val glyph = remember(d.emoji, px, ink) {
                val fs = with(density) { (px * 0.78f).toSp() }
                val text = measurer.measure(d.emoji ?: "✦", TextStyle(fontSize = fs, lineHeight = fs, color = ink))
                val img = ImageBitmap(px, px)
                CanvasDrawScope().draw(density, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(px.toFloat(), px.toFloat())) {
                    drawText(text, topLeft = Offset((px - text.size.width) / 2f, (px - text.size.height) / 2f))
                }
                ctl.platform.freezeImage(img)
            }
            Image(glyph, d.name, Modifier.fillMaxSize().graphicsLayer { if (dimmed) { alpha = 0.6f } }, contentScale = ContentScale.FillBounds)
        }
    }
}

/**
 * Mascota en un lugar de la interfaz: sobre una placa opaca (nunca detrás de vidrio).
 * Si no hay mascota pixel-art activa, o está oculta, muestra [fallback] (el sello del compañero).
 */
@Composable
fun PetSlot(size: Dp, modifier: Modifier = Modifier, fallback: @Composable () -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    if (!ctl.petVisible) { Box(modifier) { fallback() }; return }
    Box(
        modifier.clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceRaised),
        contentAlignment = Alignment.Center,
    ) {
        PetSprite(size)
    }
}

/**
 * Secuencia de evolución (sección 5): mascota ×3 sobre surface, silueta en tinta, alternancia
 * entre etapas que acelera hasta 3 cambios por segundo durante ~3 s, fundido y celebración.
 * Con «reducir movimiento», un fundido de 500 ms.
 */
@Composable
fun PetEvolutionOverlay() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val evo = ctl.petEvolution ?: return
    val pet: InstalledPet = ctl.activePet ?: return
    val (from, to) = evo
    val sheets = remember(pet.dir, from, to) { ctl.platform.petSheet(pet.sheetPath(from)) to ctl.platform.petSheet(pet.sheetPath(to)) }
    val firstFrame = { i: Int -> pet.pack.stages[i].resolve(PetAnims.IDLE).frames.firstOrNull() ?: 0 }
    var showNew by remember(evo) { mutableStateOf(false) }
    var phase by remember(evo) { mutableIntStateOf(0) } // 0 silueta alternando, 1 color, 2 texto final
    val reveal = remember(evo) { Animatable(0f) }

    LaunchedEffect(evo) {
        if (AoiLook.reduceMotion) {
            showNew = true; phase = 1
            reveal.animateTo(1f, tween(500, easing = LinearEasing))
        } else {
            delay(700)
            // Intervalos decrecientes; el mínimo (333 ms) respeta el límite de 3 cambios por segundo.
            for (ms in listOf(600L, 520L, 440L, 380L, 333L, 333L, 333L, 333L)) {
                showNew = !showNew
                delay(ms)
            }
            showNew = true; phase = 1
            reveal.animateTo(1f, tween(600, easing = LinearEasing))
        }
        phase = 2
        delay(2200)
        ctl.finishPetEvolution()
    }

    Box(
        Modifier.fillMaxSize().background(c.night.copy(alpha = 0.55f))
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.clip(RoundedCornerShape(AoiRadius.xl)).background(c.surfaceRaised).padding(AoiSpace.s6),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (phase == 0) {
                    val idx = if (showNew) to else from
                    PetFrame(if (showNew) sheets.second else sheets.first, firstFrame(idx), PetSize.Large, silhouette = c.ink)
                } else {
                    PetFrame(sheets.second, firstFrame(to), PetSize.Large, Modifier.alpha(1f - reveal.value), silhouette = c.ink)
                    PetFrame(sheets.second, firstFrame(to), PetSize.Large, Modifier.alpha(reveal.value))
                }
            }
            Spacer(Modifier.height(AoiSpace.s4))
            Text(
                if (phase == 2) "Tu mascota evolucionó a ${pet.pack.stages[to].name}." else "${pet.pack.name} está cambiando…",
                style = AoiText.title, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(AoiSpace.s1))
            Text("${pet.pack.stages[from].name} → ${pet.pack.stages[to].name}", style = AoiText.meta, textAlign = TextAlign.Center)
        }
    }
}

/** Gestor de mascotas (en Ajustes): importar, elegir, quitar y ver los avisos del validador. */
@Composable
fun PetManager() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mascotas pixel-art", style = AoiText.bodyStrong)
                Text(
                    "Importa una carpeta con mascota.json y sus hojas PNG, o un GIF, WebP o APNG animado de 96×96 px como máximo.",
                    style = AoiText.meta,
                )
            }
            Spacer(Modifier.width(AoiSpace.s3))
            GradientButton("Importar mascota…", { ctl.importPet() }, small = true)
        }
        ctl.petImportMessage?.let { msg ->
            Spacer(Modifier.height(AoiSpace.s3))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md))
                    .background(if (ctl.petImportOk) c.surfaceSunken else Color(0x22E0465A))
                    .padding(AoiSpace.s3),
            ) {
                Text(msg, style = AoiText.body.copy(color = if (ctl.petImportOk) c.ink else Color(0xFFB0283C)))
            }
        }
        Spacer(Modifier.height(AoiSpace.s3))
        if (ctl.installedPets.isEmpty()) {
            Text("Aún no hay mascotas instaladas. Mientras tanto se muestra el sello del compañero.", style = AoiText.meta)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                ctl.installedPets.forEach { p -> PetChoice(p) }
            }
        }
    }
}

@Composable
private fun PetChoice(p: InstalledPet) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val sel = ctl.profile.activePet == p.pack.id
    val shape = RoundedCornerShape(AoiRadius.md)
    val sheet = remember(p.dir) { ctl.platform.petSheet(p.sheetPath(0)) }
    Column(
        Modifier.width(132.dp).clip(shape)
            .glassSurface(shape, fill = c.surfaceRaised, edge = if (sel) c.aoiInk else c.lineStrong)
            .clickable { ctl.selectPet(if (sel) "" else p.pack.id) }.handCursor()
            .padding(AoiSpace.s3),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PetFrame(sheet, p.pack.stages[0].resolve(PetAnims.IDLE).frames.firstOrNull() ?: 0, PetSize.Small)
        Spacer(Modifier.height(AoiSpace.s2))
        Text(p.pack.name, style = AoiText.label.copy(color = if (sel) c.aoiInk else c.ink), maxLines = 1)
        Text(
            buildString {
                append("${p.pack.stages.size} ${if (p.pack.stages.size == 1) "etapa" else "etapas"}")
                if (p.pack.author.isNotBlank()) append(" · ${p.pack.author}")
            },
            style = AoiText.caption, maxLines = 1,
        )
        Spacer(Modifier.height(AoiSpace.s1))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (sel) "Activa" else "Elegir", style = AoiText.caption.copy(color = if (sel) c.aoiInk else c.inkMuted))
            Spacer(Modifier.width(AoiSpace.s2))
            Text(
                "Quitar", style = AoiText.caption.copy(color = c.inkMuted),
                modifier = Modifier.clickable { ctl.deletePet(p.pack.id) }.handCursor(),
            )
        }
    }
}

/**
 * Selector compacto de las mascotas instaladas (Ajustes, bienvenida): un clic la activa.
 * Sin opciones de borrar ni importar, que están en la sección Mascota.
 */
@Composable
fun PetQuickPicker(modifier: Modifier = Modifier, large: Boolean = false) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    if (ctl.installedPets.isEmpty()) {
        Text("Preparando las mascotas…", style = AoiText.meta, modifier = modifier)
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
        ctl.installedPets.forEach { p ->
            val sel = ctl.profile.activePet == p.pack.id
            val shape = RoundedCornerShape(AoiRadius.md)
            val stage = p.pack.stageFor(ctl.levelInfo.level).coerceAtMost(p.pack.stages.lastIndex)
            val shown = if (sel) ctl.petStageIndex else (ctl.profile.petStageShown[p.pack.id] ?: stage).coerceAtMost(stage)
            val sheet = remember(p.dir, shown) { ctl.platform.petSheet(p.sheetPath(shown)) }
            Column(
                Modifier.width(if (large) 132.dp else 104.dp).clip(shape)
                    .glassSurface(shape, fill = if (sel) c.surfaceRaised else c.surfaceSunken, edge = if (sel) c.aoiInk else c.lineStrong)
                    .stateLayer()
                    .clickable { ctl.selectPet(p.pack.id) }.handCursor()
                    .padding(vertical = AoiSpace.s2, horizontal = AoiSpace.s2),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PetFrame(sheet, p.pack.stages[shown].resolve(PetAnims.IDLE).frames.firstOrNull() ?: 0, if (large) PetSize.Small else 48.dp)
                Spacer(Modifier.height(AoiSpace.s1))
                Text(p.pack.name, style = AoiText.label.copy(color = if (sel) c.aoiInk else c.ink), maxLines = 1)
                Text(
                    p.pack.stages[shown].name,
                    style = AoiText.caption, maxLines = 1,
                )
            }
        }
    }
}
