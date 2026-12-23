package com.aoimelody.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.aoimelody.core.AppController
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.theme.LocalAoi

/** Tamaño del menú de la bandeja. Fijo: la ventana se coloca junto al icono antes de dibujarse. */
val TrayMenuSize = DpSize(248.dp, 263.dp)

/** Menú del icono de la bandeja del sistema: la canción, sus controles y las opciones. */
@Composable
fun TrayMenu(ctl: AppController, onShow: () -> Unit, onMini: () -> Unit, onGaming: () -> Unit, onQuit: () -> Unit) {
    AoiProviders(ctl, scale = 1f) {
        val c = LocalAoi.current
        val shape = RoundedCornerShape(14.dp)
        Column(
            // Sin transparencia: detrás está el escritorio, no el fondo de la app
            Modifier.fillMaxSize().clip(shape).background(c.surfaceRaised.compositeOver(c.surface.copy(alpha = 1f))).border(1.dp, c.line, shape).padding(8.dp),
        ) {
            val t = ctl.current
            Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Artwork(t?.artPath, t?.albumKey ?: "AoiMelody", Modifier.size(40.dp), RoundedCornerShape(8.dp), sizePx = 112)
                Column(Modifier.weight(1f)) {
                    Text(t?.title ?: "AoiMelody", style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t?.artist ?: "Nada en reproducción", style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(Modifier.fillMaxWidth().height(44.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                IconBtn(Icons.Rounded.SkipPrevious, { ctl.previous() }, size = 36.dp, iconSize = 22.dp, description = "Anterior")
                IconBtn(
                    if (ctl.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, { ctl.togglePlay() },
                    size = 40.dp, iconSize = 28.dp, active = true, description = if (ctl.isPlaying) "Pausar" else "Reproducir",
                )
                IconBtn(Icons.Rounded.SkipNext, { ctl.next() }, size = 36.dp, iconSize = 22.dp, description = "Siguiente")
            }
            Box(Modifier.padding(horizontal = 4.dp, vertical = 5.dp).fillMaxWidth().height(1.dp).background(c.line))
            TrayMenuItem(Icons.Rounded.OpenInFull, "Abrir AoiMelody", onShow)
            TrayMenuItem(Icons.Rounded.PictureInPictureAlt, "Mini reproductor", onMini)
            TrayMenuItem(Icons.Rounded.SportsEsports, "Modo Gaming", onGaming)
            TrayMenuItem(Icons.AutoMirrored.Rounded.Logout, "Salir", onQuit)
        }
    }
}

@Composable
private fun TrayMenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().height(35.dp).clip(RoundedCornerShape(8.dp)).hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor().padding(horizontal = 10.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.inkMuted, modifier = Modifier.size(17.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.ink, maxLines = 1)
    }
}
