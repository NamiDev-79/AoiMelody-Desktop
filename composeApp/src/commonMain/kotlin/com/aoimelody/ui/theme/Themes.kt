package com.aoimelody.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.AoiFonts

/**
 * Espaciado AoiMelody: 4, 8, 12, 16 dentro de un componente y progresión áurea
 * 28 (entre bloques), 44 (entre secciones) y 68 (márgenes de escritorio).
 */
/**
 * Estado visual personalizable (pantalla Personalización). Es estado observable: al cambiarlo,
 * todo lo que lee radios, espaciado, sombras o vidrio se recompone al momento.
 */
object AoiLook {
    var cornerScale by mutableFloatStateOf(1f)
    var cornerSmooth by mutableStateOf(true)
    var shadow by mutableFloatStateOf(1f)
    var sheen by mutableStateOf(true)
    var edge by mutableStateOf(true)
    var borders by mutableStateOf(true)
    /** Ventana estrecha: menús, barras y paneles usan su versión compacta. */
    var narrow by mutableStateOf(false)
    var spacing by mutableIntStateOf(1)
    var reduceMotion by mutableStateOf(false)
    var showJapanese by mutableStateOf(false)
    var wash by mutableFloatStateOf(1f)
    var washStyle by mutableIntStateOf(0)
    var floatingBar by mutableStateOf(true)
    var sidebarPanel by mutableStateOf(true)
    /** Refresco (Hz) de la pantalla en la que está la ventana: lo pone la plataforma. */
    @kotlin.concurrent.Volatile var displayHz = 60
    /** Hay un juego (u otra app) a pantalla completa: solo lo imprescindible, para no quitarle recursos. */
    var lowPower by mutableStateOf(false)
    /** Equipo justo (o el usuario eligió «Fluidez»): decorados precalculados y cambios de pantalla sin transición. */
    var economy by mutableStateOf(false)
    /** La interfaz la dibuja la CPU porque no hay aceleración gráfica: lo pone la plataforma. */
    var softwareRender by mutableStateOf(false)

    val spaceFactor: Float get() = when (spacing) { 0 -> 0.8f; 2 -> 1.2f; else -> 1f }
}

object AoiSpace {
    val s1: Dp get() = (4 * AoiLook.spaceFactor).dp
    val s2: Dp get() = (8 * AoiLook.spaceFactor).dp
    val s3: Dp get() = (12 * AoiLook.spaceFactor).dp
    val s4: Dp get() = (16 * AoiLook.spaceFactor).dp
    val s5: Dp get() = (28 * AoiLook.spaceFactor).dp
    val s6: Dp get() = (44 * AoiLook.spaceFactor).dp
    val s7: Dp get() = (68 * AoiLook.spaceFactor).dp
}

/**
 * Radios con esquinas continuas, escalables desde Personalización:
 * xs carátulas en filas, sm botones y campos, md filas y menús, lg tarjetas y vidrio, xl paneles grandes.
 */
object AoiRadius {
    val xs: Dp get() = (6 * AoiLook.cornerScale).dp
    val sm: Dp get() = (12 * AoiLook.cornerScale).dp
    val md: Dp get() = (18 * AoiLook.cornerScale).dp
    val lg: Dp get() = (26 * AoiLook.cornerScale).dp
    val xl: Dp get() = (34 * AoiLook.cornerScale).dp
    val full = 999.dp
}

/** Proporción áurea para dividir zonas (61,8 % / 38,2 %). */
object AoiRatio {
    const val phi = 1.618f
}

@Immutable
data class AoiSquircleShape(val cornerRadius: Dp, val smooth: Boolean = AoiLook.cornerSmooth) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // Esquina continua: la curva empieza a 1,45·r del vértice y no tiene
        // salto de curvatura donde se une con el lado recto, a diferencia de un arco circular.
        val r = with(density) { cornerRadius.toPx() }
        // Circular: la curva ocupa r y el control está a 0,4477·r del vértice (aprox. de arco).
        val a = (r * if (smooth) 1.45f else 1f).coerceIn(0f, minOf(size.width, size.height) / 2f)
        val b = a * if (smooth) (0.36f / 1.45f) else 0.4477f
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(a, 0f)
            lineTo(w - a, 0f)
            cubicTo(w - b, 0f, w, b, w, a)
            lineTo(w, h - a)
            cubicTo(w, h - b, w - b, h, w - a, h)
            lineTo(a, h)
            cubicTo(b, h, 0f, h - b, 0f, h - a)
            lineTo(0f, a)
            cubicTo(0f, b, b, 0f, a, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Duración estándar de transiciones (150ms). */
object AoiMotion {
    val durationMs: Int get() = if (AoiLook.reduceMotion) 0 else 150
}

@Immutable
data class AoiTheme(
    val id: String,
    val name: String,
    val jp: String,
    val dark: Boolean,
    val paper: Color = Color(0xFFF3F6FF),
    val night: Color = Color(0xFF0A0F2C),
    val focus: Color,
    val aoi: Color,
    val aoiInk: Color,
    val aoiCyan: Color,
    val aoiAzure: Color,
    val onAoi: Color = Color(0xFF0A0F2C),
    val surfaceBase: Color,
    val surfaceRaised: Color,
    val surfaceSunken: Color,
    val ink: Color,
    val inkMuted: Color,
    val line: Color,
    val lineStrong: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val petal: Color,
    val unlockLevel: Int = 1,
) {
    // Alias compatibles para preservar toda la personalización y vistas existentes
    val bg: Color get() = surfaceBase
    val bg2: Color get() = surfaceSunken
    val surface: Color get() = surfaceRaised
    val surface2: Color get() = surfaceSunken
    val primary: Color get() = aoiInk
    val secondary: Color get() = aoiAzure
    val tertiary: Color get() = aoiCyan
    val text: Color get() = ink
    val text2: Color get() = inkMuted
    val text3: Color get() = inkMuted
    val border: Color get() = line
    val borderSoft: Color get() = line
    val glass: Color get() = glassFill
    val glassStrong: Color get() = glassFill
    val glow: Color get() = aoi.copy(alpha = 0.18f)

    /** Capas de estado: solo lo pulsable reacciona (hover y pulsado). */
    val stateHover: Color get() = ink.copy(alpha = if (dark) 0.08f else 0.06f)
    val statePressed: Color get() = ink.copy(alpha = if (dark) 0.14f else 0.11f)

    /** Opacidad de las manchas de acuarela del fondo (multiply en claro, screen en oscuro). */
    val washOpacity: Float get() = if (dark) 0.20f else 0.24f

    // Degradados análogos oficiales (atributos.md)
    val gradientAoi: Brush get() = Brush.linearGradient(listOf(aoiCyan, aoi, aoiAzure))
    val gradientAoiH: Brush get() = Brush.horizontalGradient(listOf(aoiCyan, aoi, aoiAzure))
    val gradientTint: Brush
        get() = if (dark) {
            Brush.linearGradient(listOf(Color(0xCC0D3150), Color(0xCC0A1D4A), surfaceRaised))
        } else {
            Brush.linearGradient(listOf(Color(0xC7D9F4FB), Color(0xC7DCECFD), Color(0xC7E3E9FD)))
        }

    /** Borde del vidrio: luz arriba, más tenue abajo (como el canto de un cristal). */
    val glassEdge: Brush
        get() = if (dark) Brush.verticalGradient(listOf(Color(0x47FFFFFF), Color(0x14FFFFFF)))
        else Brush.verticalGradient(listOf(Color(0xF2FFFFFF), Color(0x66FFFFFF)))

    /** Reflejo superior sutil del vidrio. */
    val glassSheen: Brush
        get() = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.07f else 0.35f),
            0.45f to Color.Transparent,
        )

    val accentBrush: Brush get() = gradientAoi
    val accentBrushH: Brush get() = gradientAoiH

    // Sin colores complementarios de estado en la marca: todo en tokens de tinta/acento
    val gold: Color get() = aoiInk
    val success: Color get() = aoiInk
    val danger: Color get() = ink

    /**
     * Tema con otro color de acento. El color elegido puede ser cualquiera, así que se corrige lo justo para que
     * los rellenos se distingan del fondo, el acento se lea como texto y el texto se lea encima del acento.
     */
    fun withAccent(hue: Float, sat: Float, value: Float): AoiTheme {
        if (hue < 0f) return this
        fun hsv(h: Float, s: Float, v: Float) = Color.hsv((h + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
        val fill = hsv(hue, sat, value).ensureContrast(surfaceBase, 1.4f)
        val inkAccent = (if (dark) fill else hsv(hue, sat * 1.08f, value * 0.68f)).ensureContrast(surfaceBase, 4.5f)
        return copy(
            aoi = fill,
            aoiInk = inkAccent,
            aoiCyan = hsv(hue - 15f, sat * 0.965f, value * 0.94f).ensureContrast(surfaceBase, 1.4f),
            aoiAzure = hsv(hue + 18f, sat * 0.92f, value * 0.99f).ensureContrast(surfaceBase, 1.4f),
            onAoi = if (contrast(fill, night) >= contrast(fill, Color.White)) night else Color.White,
            focus = inkAccent,
        )
    }
}

/** Contraste WCAG entre dos colores opacos (1–21). */
internal fun contrast(a: Color, b: Color): Float {
    val x = a.luminance(); val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

/** Acerca el color al blanco o al negro (lo que se aleje de [bg]) hasta llegar al contraste [min]. */
internal fun Color.ensureContrast(bg: Color, min: Float): Color {
    val target = if (bg.luminance() < 0.18f) Color.White else Color.Black
    var c = this
    var i = 0
    while (contrast(c, bg) < min && i < 40) c = lerp(this, target, ++i / 40f)
    return c
}

object Themes {
    val aoi = AoiTheme(
        id = "aoi",
        name = "AoiMelody Oscuro",
        jp = "青い旋律",
        dark = true,
        focus = Color(0xFF03A9F4),
        aoi = Color(0xFF03A9F4),
        aoiInk = Color(0xFF03A9F4),
        aoiCyan = Color(0xFF1FC8E3),
        aoiAzure = Color(0xFF3D8BF2),
        onAoi = Color(0xFF0A0F2C),
        surfaceBase = Color(0xFF0A0F2C),
        surfaceRaised = Color(0xCC131A3D),
        surfaceSunken = Color(0xB8060A1F),
        ink = Color(0xFFF3F6FF),
        inkMuted = Color(0xFFA9B2D6),
        line = Color(0xFF2A3366),
        lineStrong = Color(0xFF6C77AD),
        glassFill = Color(0xCC131A3D), // vidrio: 80 % (texto legible sobre cualquier fondo)
        glassBorder = Color(0x29F3F6FF), // #F3F6FF 16%
        petal = Color(0xFF1FC8E3),
    )

    val aoiLight = AoiTheme(
        id = "aoi_light",
        name = "AoiMelody Claro",
        jp = "青い紙",
        dark = false,
        focus = Color(0xFF026AA7),
        aoi = Color(0xFF03A9F4),
        aoiInk = Color(0xFF026AA7),
        aoiCyan = Color(0xFF1FC8E3),
        aoiAzure = Color(0xFF3D8BF2),
        onAoi = Color(0xFF0A0F2C),
        surfaceBase = Color(0xFFF3F6FF),
        surfaceRaised = Color(0xC7FFFFFF),
        surfaceSunken = Color(0xB3E6ECFA),
        ink = Color(0xFF0A0F2C),
        inkMuted = Color(0xFF4A5170),
        line = Color(0xFFC9D2EC),
        lineStrong = Color(0xFF6B7499),
        glassFill = Color(0xC7FFFFFF), // vidrio: 78 % (texto legible sobre cualquier fondo)
        glassBorder = Color(0xB8FFFFFF), // #FFFFFF 72%
        petal = Color(0xFF3D8BF2),
    )

    val sakura = AoiTheme(
        id = "sakura",
        name = "Sakura",
        jp = "桜",
        dark = false,
        focus = Color(0xFFB52B65),
        aoi = Color(0xFFE85D93),
        aoiInk = Color(0xFFB52B65),
        aoiCyan = Color(0xFFF48FB1),
        aoiAzure = Color(0xFFC2599A),
        onAoi = Color(0xFFFFFFFF),
        surfaceBase = Color(0xFFFFF5F8),
        surfaceRaised = Color(0xC7FFFFFF),
        surfaceSunken = Color(0xB3FCE6EE),
        ink = Color(0xFF2E1B27),
        inkMuted = Color(0xFF6E4B5E),
        line = Color(0xFFEBC8D6),
        lineStrong = Color(0xFF9C6D82),
        glassFill = Color(0xC7FFFFFF),
        glassBorder = Color(0xB8FFFFFF),
        petal = Color(0xFFFF9CC2),
    )

    val neon = AoiTheme(
        id = "neon",
        name = "Tokyo Neon",
        jp = "東京ネオン",
        dark = true,
        focus = Color(0xFF00E5FF),
        aoi = Color(0xFF00E5FF),
        aoiInk = Color(0xFF00E5FF),
        aoiCyan = Color(0xFF38F9D7),
        aoiAzure = Color(0xFF7B61FF),
        onAoi = Color(0xFF0A0614),
        surfaceBase = Color(0xFF0A0614),
        surfaceRaised = Color(0xCC140D26),
        surfaceSunken = Color(0xB806030D),
        ink = Color(0xFFF5E9FF),
        inkMuted = Color(0xFFB59CD6),
        line = Color(0xFF2D1E52),
        lineStrong = Color(0xFF6C5A8C),
        glassFill = Color(0xCC140D26),
        glassBorder = Color(0x29F5E9FF),
        petal = Color(0xFF00E5FF),
    )

    val matcha = AoiTheme(
        id = "matcha",
        name = "Matcha",
        jp = "抹茶",
        dark = true,
        focus = Color(0xFF7BD389),
        aoi = Color(0xFF7BD389),
        aoiInk = Color(0xFF7BD389),
        aoiCyan = Color(0xFF9BE7A8),
        aoiAzure = Color(0xFF52B788),
        onAoi = Color(0xFF0B130E),
        surfaceBase = Color(0xFF0B130E),
        surfaceRaised = Color(0xCC142219),
        surfaceSunken = Color(0xB8070D09),
        ink = Color(0xFFEEF7EF),
        inkMuted = Color(0xFF9BB8A2),
        line = Color(0xFF233A2B),
        lineStrong = Color(0xFF5B7A63),
        glassFill = Color(0xCC142219),
        glassBorder = Color(0x29EEF7EF),
        petal = Color(0xFF7BD389),
    )

    val yuzu = AoiTheme(
        id = "yuzu",
        name = "Yuzu Pop",
        jp = "柚子",
        dark = false,
        focus = Color(0xFFB35900),
        aoi = Color(0xFFF59E0B),
        aoiInk = Color(0xFFB35900),
        aoiCyan = Color(0xFFFBBF24),
        aoiAzure = Color(0xFFD97706),
        onAoi = Color(0xFF2B1D0E),
        surfaceBase = Color(0xFFFFFAF0),
        surfaceRaised = Color(0xC7FFFFFF),
        surfaceSunken = Color(0xB3F7ECD6),
        ink = Color(0xFF2B1D0E),
        inkMuted = Color(0xFF6E5840),
        line = Color(0xFFE6D5B8),
        lineStrong = Color(0xFF8C7355),
        glassFill = Color(0xC7FFFFFF),
        glassBorder = Color(0xB8FFFFFF),
        petal = Color(0xFFF59E0B),
    )

    val yume = AoiTheme(
        id = "yume",
        name = "Lavender Dream",
        jp = "夢",
        dark = true,
        focus = Color(0xFFB69CFF),
        aoi = Color(0xFFB69CFF),
        aoiInk = Color(0xFFB69CFF),
        aoiCyan = Color(0xFFD0BFFF),
        aoiAzure = Color(0xFF8F7CFF),
        onAoi = Color(0xFF120F1F),
        surfaceBase = Color(0xFF120F1F),
        surfaceRaised = Color(0xCC1E1933),
        surfaceSunken = Color(0xB80B0914),
        ink = Color(0xFFF1ECFF),
        inkMuted = Color(0xFFB0A6D6),
        line = Color(0xFF332B54),
        lineStrong = Color(0xFF6D6494),
        glassFill = Color(0xCC1E1933),
        glassBorder = Color(0x29F1ECFF),
        petal = Color(0xFFB69CFF),
        unlockLevel = 5,
    )

    val vapor = AoiTheme(
        id = "vapor",
        name = "Vaporwave",
        jp = "ヴェイパー",
        dark = true,
        focus = Color(0xFF01CDFE),
        aoi = Color(0xFF01CDFE),
        aoiInk = Color(0xFF01CDFE),
        aoiCyan = Color(0xFF05FFA1),
        aoiAzure = Color(0xFFB967FF),
        onAoi = Color(0xFF1B0B2E),
        surfaceBase = Color(0xFF1B0B2E),
        surfaceRaised = Color(0xCC291345),
        surfaceSunken = Color(0xB8120720),
        ink = Color(0xFFFFF0FB),
        inkMuted = Color(0xFFC7A6E0),
        line = Color(0xFF42226B),
        lineStrong = Color(0xFF7E5A9E),
        glassFill = Color(0xCC291345),
        glassBorder = Color(0x29FFF0FB),
        petal = Color(0xFF01CDFE),
        unlockLevel = 10,
    )

    val kitsune = AoiTheme(
        id = "kitsune",
        name = "Kitsune Sunset",
        jp = "狐の夕焼け",
        dark = true,
        focus = Color(0xFFFF8A5B),
        aoi = Color(0xFFFF8A5B),
        aoiInk = Color(0xFFFF8A5B),
        aoiCyan = Color(0xFFFFB38A),
        aoiAzure = Color(0xFFE86A3D),
        onAoi = Color(0xFF140A08),
        surfaceBase = Color(0xFF140A08),
        surfaceRaised = Color(0xCC24120E),
        surfaceSunken = Color(0xB80D0605),
        ink = Color(0xFFFFF1EA),
        inkMuted = Color(0xFFD1A594),
        line = Color(0xFF42231B),
        lineStrong = Color(0xFF8A6052),
        glassFill = Color(0xCC24120E),
        glassBorder = Color(0x29FFF1EA),
        petal = Color(0xFFFF8A5B),
        unlockLevel = 15,
    )

    val all = listOf(aoi, aoiLight, sakura, neon, matcha, yuzu, yume, vapor, kitsune)
    fun byId(id: String) = all.firstOrNull { it.id == id } ?: aoi
}

val LocalAoi = staticCompositionLocalOf { Themes.aoi }
val LocalAoiFonts = staticCompositionLocalOf { AoiFonts() }

@Composable
fun AoiMelodyTheme(theme: AoiTheme, fonts: AoiFonts = AoiFonts(), content: @Composable () -> Unit) {
    val scheme = if (theme.dark) darkColorScheme(
        primary = theme.aoi, onPrimary = theme.onAoi,
        secondary = theme.aoiAzure, onSecondary = theme.onAoi,
        tertiary = theme.aoiCyan,
        background = theme.surfaceBase, onBackground = theme.ink,
        surface = theme.surfaceRaised.copy(alpha = 0.97f), onSurface = theme.ink,
        surfaceVariant = theme.surfaceSunken, onSurfaceVariant = theme.inkMuted,
        surfaceContainer = theme.surfaceRaised.copy(alpha = 0.97f), surfaceContainerHigh = theme.surfaceRaised.copy(alpha = 0.97f),
        outline = theme.line,
    ) else lightColorScheme(
        primary = theme.aoi, onPrimary = theme.onAoi,
        secondary = theme.aoiAzure, onSecondary = theme.onAoi,
        tertiary = theme.aoiCyan,
        background = theme.surfaceBase, onBackground = theme.ink,
        surface = theme.surfaceRaised.copy(alpha = 0.97f), onSurface = theme.ink,
        surfaceVariant = theme.surfaceSunken, onSurfaceVariant = theme.inkMuted,
        surfaceContainer = theme.surfaceRaised.copy(alpha = 0.97f), surfaceContainerHigh = theme.surfaceRaised.copy(alpha = 0.97f),
        outline = theme.line,
    )
    val sans = fonts.sans
    val typography = Typography(
        displaySmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 32.sp, fontFeatureSettings = "tnum"),
        headlineMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 28.sp),
        titleLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 20.sp),
        titleMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 15.sp),
        bodyLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 15.sp),
        bodyMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 14.sp),
        bodySmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Light, fontSize = 12.sp),
        labelLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 13.sp),
        labelMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Light, fontSize = 11.sp),
    )
    MaterialTheme(colorScheme = scheme, typography = typography) {
        CompositionLocalProvider(
            LocalAoi provides theme,
            LocalAoiFonts provides fonts,
            LocalContentColor provides theme.ink,
        ) {
            content()
        }
    }
}

/**
 * Sube la opacidad mínima del vidrio. Se usa cuando el fondo es una imagen propia (con mucho detalle
 * y contraste variable), para que el texto sobre tarjetas siga siendo legible.
 */
fun AoiTheme.withGlassFloor(min: Float): AoiTheme = copy(
    surfaceRaised = surfaceRaised.copy(alpha = maxOf(surfaceRaised.alpha, min)),
    glassFill = glassFill.copy(alpha = maxOf(glassFill.alpha, min)),
    surfaceSunken = surfaceSunken.copy(alpha = maxOf(surfaceSunken.alpha, min - 0.06f)),
)

/** Fija la opacidad de las superficies (vidrio o sólido). */
fun AoiTheme.withSurfaceAlpha(a: Float): AoiTheme = copy(
    surfaceRaised = surfaceRaised.copy(alpha = a),
    glassFill = glassFill.copy(alpha = a),
    surfaceSunken = surfaceSunken.copy(alpha = if (a >= 1f) 1f else (a - 0.06f).coerceAtLeast(0.3f)),
)
