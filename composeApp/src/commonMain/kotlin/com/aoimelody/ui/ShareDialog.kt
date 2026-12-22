package com.aoimelody.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aoimelody.core.LocalPlatform
import com.aoimelody.core.Share
import com.aoimelody.model.Track
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.theme.AoiMelodyTheme
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/**
 * Compartir una canción como tarjeta para redes: se elige una plantilla y se copia o guarda.
 * El enlace se resuelve solo; nunca se envía el audio ni la ruta del archivo.
 */
@Composable
fun ShareDialog(track: Track, close: () -> Unit) {
    val ctl = LocalController.current
    val platform = LocalPlatform.current
    val theme = LocalAoi.current
    var template by remember { mutableStateOf(ShareTemplate.byName(ctl.settings.shareTemplate)) }
    var link by remember(track.id) { mutableStateOf(Share.search(track)) }
    LaunchedEffect(track.id) { platform.songLink(track)?.let { link = it } }
    val art by produceState<Pair<ImageBitmap, ImageBitmap>?>(null, track.artPath) {
        val cover = track.artPath?.let { platform.loadArtwork(it, 1080) }
        value = cover?.let { it to platform.blurImage(it, 240, 240, 14f, false) }
    }
    val user = ctl.user[track.id]
    val colors = remember(art, theme) { CoverColors.of(art?.first, theme.aoi) }
    val qr = remember(link) { platform.qrCode(link.url) }
    val data = remember(track, user, link, art, colors) {
        ShareCardData(Share.title(track), track.artist.trim(), track.album.trim(), track.durationMs, user, link, qr, art?.first, art?.second, colors)
    }
    val image = { platform.renderImage(template.width, template.height, ShareTemplate.SCALE) { AoiMelodyTheme(theme, platform.fonts) { ShareCard(template, data) } } }

    Modal(close, 760.dp) {
        Row(Modifier.verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s5)) {
            Box(Modifier.size(330.dp, 480.dp), contentAlignment = Alignment.Center) { CardPreview(template, data, 330.dp, 480.dp) }
            Column(Modifier.weight(1f)) {
                ModalTitle("Compartir canción", "シェア")
                ShareTemplate.entries.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                        row.forEach { t ->
                            TemplateOption(t, data, t == template, Modifier.weight(1f)) {
                                template = t
                                ctl.updateSettings { it.copy(shareTemplate = t.name) }
                            }
                        }
                    }
                    Spacer(Modifier.height(AoiSpace.s2))
                }
                Spacer(Modifier.height(AoiSpace.s2))
                GradientButton("Copiar imagen", { ctl.shareCopyImage(image) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Image)
                Spacer(Modifier.height(AoiSpace.s2))
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                    GhostButton("Guardar…", { ctl.shareSaveImage(track, image) }, icon = Icons.Rounded.SaveAlt, small = true)
                    GhostButton("Copiar enlace", { ctl.shareCopyText(Share.text(track, link)) }, icon = Icons.Rounded.Link, small = true)
                }
            }
        }
    }
}

@Composable
private fun TemplateOption(t: ShareTemplate, d: ShareCardData, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.clip(shape).border(if (selected) 2.dp else 1.dp, if (selected) c.aoiInk else c.line, shape)
            .semantics { contentDescription = "Plantilla ${t.label}" }
            .clickable(onClick = onClick).handCursor().padding(vertical = AoiSpace.s2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(92.dp, 104.dp), contentAlignment = Alignment.Center) { CardPreview(t, d, 92.dp, 104.dp) }
        Spacer(Modifier.height(AoiSpace.s1))
        Text(t.label, style = AoiText.label.copy(color = if (selected) c.aoiInk else c.ink), maxLines = 1)
        Text(t.use, style = AoiText.caption, maxLines = 1)
    }
}

/** La tarjeta real encogida: con la densidad reducida, todo mantiene sus proporciones. */
@Composable
private fun CardPreview(t: ShareTemplate, d: ShareCardData, maxW: Dp, maxH: Dp) {
    val k = minOf(maxW / t.width, maxH / t.height)
    val base = LocalDensity.current
    Box(Modifier.clip(RoundedCornerShape(if (maxW > 200.dp) 12.dp else 4.dp))) {
        CompositionLocalProvider(LocalDensity provides Density(base.density * k, 1f)) { ShareCard(t, d) }
    }
}
