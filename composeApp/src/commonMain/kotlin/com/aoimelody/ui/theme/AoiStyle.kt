package com.aoimelody.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Estilos tipográficos de AoiMelody.
 * Oxygen (`sans`) para todo texto en español/inglés; Kaisei Decol (`jp`) para todo texto japonés.
 * Escala: 13 · 15 · 18 · 21 · 25 · 29 · 34.
 */
object AoiText {
    private const val TNUM = "tnum"

    val titleLg: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Bold, fontSize = 29.sp, lineHeight = 36.sp, color = LocalAoi.current.ink)
    val title: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 28.sp, color = LocalAoi.current.ink)
    val heading: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, color = LocalAoi.current.ink)
    val body: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, color = LocalAoi.current.ink)
    val bodyStrong: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp, color = LocalAoi.current.ink)
    val label: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.02.em, color = LocalAoi.current.ink)
    val meta: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, color = LocalAoi.current.inkMuted)
    val caption: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Light, fontSize = 12.sp, lineHeight = 16.sp, color = LocalAoi.current.inkMuted)
    /** Etiqueta de sección en mayúsculas pequeñas (11/16, 0.06em). */
    val overline: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.06.em, color = LocalAoi.current.inkMuted)
    val stat: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, fontFeatureSettings = TNUM, color = LocalAoi.current.ink)
    /** Cifras de duración y XP con números tabulares. */
    val numeric: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = TNUM, color = LocalAoi.current.inkMuted)

    val jaTitle: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.jp, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp, color = LocalAoi.current.ink)
    val jaHeading: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.jp, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp, color = LocalAoi.current.ink)
    val jaBody: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.jp, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 24.sp, color = LocalAoi.current.ink)
    val jaCaption: TextStyle @Composable @ReadOnlyComposable get() =
        TextStyle(fontFamily = LocalAoiFonts.current.jp, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp, color = LocalAoi.current.inkMuted)
}

/** `shadow-1`: tarjetas elevadas. */
fun Modifier.aoiShadow1(shape: Shape, dark: Boolean): Modifier =
    if (AoiLook.shadow <= 0f) this else shadow((3 * AoiLook.shadow).dp, shape, ambientColor = Color.Black.copy(alpha = if (dark) 0.5f else 0.14f), spotColor = Color.Black.copy(alpha = if (dark) 0.5f else 0.14f))

/** `shadow-2`: solo para lo que flota (mini reproductor, menús, hojas, paneles). */
fun Modifier.aoiShadow2(shape: Shape, dark: Boolean): Modifier =
    if (AoiLook.shadow <= 0f) this else shadow((16 * AoiLook.shadow).dp, shape, ambientColor = Color.Black.copy(alpha = if (dark) 0.6f else 0.24f), spotColor = Color.Black.copy(alpha = if (dark) 0.6f else 0.24f))
