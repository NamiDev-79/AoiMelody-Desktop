package com.aoimelody.ui.screens

import androidx.compose.foundation.layout.size
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.components.Artwork
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.DownloadFormat
import com.aoimelody.core.DownloadItem
import com.aoimelody.core.DownloadStatus
import com.aoimelody.ui.components.AoiSwitch
import com.aoimelody.ui.components.AoiTextField
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GlassCard
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PageHeader
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.LocalAoi

private fun folderName(path: String) = path.trimEnd('\\', '/').substringAfterLast('\\').substringAfterLast('/')

@Composable
fun DownloadsScreen() {
    val ctl = LocalController.current
    val c = LocalAoi.current

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(AoiSpace.s6), verticalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
        item {
            PageHeader("Descargas", "ダウンロード", "Trae música a tu biblioteca con yt-dlp") {
                if (ctl.downloads.any { !it.active }) GhostButton("Limpiar historial", { ctl.clearFinishedDownloads() }, icon = Icons.Rounded.Delete, small = true)
            }
        }
        item { ToolCard() }
        item { CookiesCard() }
        item { NewDownloadCard() }
        item { Text("Historial", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.ink) }
        if (ctl.downloads.isEmpty()) {
            item { EmptyState("", "Aún no hay descargas", "Tus descargas y su progreso aparecerán aquí.", icon = Icons.Rounded.CloudDownload) }
        }
        items(ctl.downloads, key = { it.id }) { DownloadRow(it) }
    }
}

@Composable
private fun ToolCard() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    GlassCard(Modifier.fillMaxWidth(), padding = AoiSpace.s5) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Herramienta yt-dlp", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink)
                Text(
                    if (ctl.ytdlpInstalled) "Instalada" + (ctl.ytdlpVersion?.let { " · versión $it" } ?: "")
                    else "No está instalada. Se descarga desde GitHub a la carpeta de la aplicación.",
                    fontSize = 12.sp, color = c.inkMuted,
                )
            }
            if (ctl.ytdlpInstalled) {
                GhostButton("Buscar actualización", { ctl.updateYtdlp() }, icon = Icons.Rounded.Refresh, small = true)
            } else {
                GradientButton(if (ctl.ytdlpBusy) "Descargando…" else "Descargar yt-dlp", { ctl.installYtdlp() }, icon = Icons.Rounded.Download)
            }
        }
        if (ctl.ytdlpBusy && !ctl.ytdlpInstalled) {
            Spacer(Modifier.height(AoiSpace.s3))
            ProgressLine(ctl.ytdlpProgress, Modifier.fillMaxWidth(), 6.dp)
        }
    }
}

@Composable
private fun CookiesCard() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    GlassCard(Modifier.fillMaxWidth(), padding = AoiSpace.s5) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Cookies", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink)
                Text(
                    if (ctl.hasCookies) "Archivo cargado. Se guarda solo en tu equipo y se usa únicamente para tus descargas."
                    else "Para descargar necesitas cargar tu propio archivo cookies.txt (formato Netscape).",
                    fontSize = 12.sp, color = c.inkMuted,
                )
            }
            if (ctl.hasCookies) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton("Reemplazar", { ctl.importCookies() }, icon = Icons.Rounded.Lock, small = true)
                    GhostButton("Quitar", { ctl.removeCookies() }, icon = Icons.Rounded.Close, small = true, danger = true)
                }
            } else {
                GradientButton("Cargar cookies.txt", { ctl.importCookies() }, icon = Icons.Rounded.Lock)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewDownloadCard() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val s = ctl.settings
    val ready = ctl.ytdlpInstalled && ctl.hasCookies
    var urls by remember { mutableStateOf("") }
    var playlist by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val folder = s.downloadFolder.takeIf { it in s.folders } ?: s.folders.firstOrNull().orEmpty()
    val format = DownloadFormat.byId(s.downloadFormat)

    GlassCard(Modifier.fillMaxWidth(), padding = AoiSpace.s5) {
        Text("Nueva descarga", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink)
        if (!ready) {
            Text(
                when {
                    !ctl.ytdlpInstalled -> "Descarga yt-dlp para empezar."
                    else -> "Carga tus cookies para habilitar las descargas."
                },
                fontSize = 12.sp, color = c.inkMuted, modifier = Modifier.padding(top = 4.dp),
            )
            return@GlassCard
        }
        Spacer(Modifier.height(AoiSpace.s3))
        AoiTextField(
            urls, { urls = it; error = null },
            "Pega uno o varios enlaces de YouTube / YouTube Music (uno por línea)",
            Modifier.fillMaxWidth(), singleLine = false,
        )

        Spacer(Modifier.height(AoiSpace.s4))
        Text("Guardar en", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.inkMuted)
        Spacer(Modifier.height(6.dp))
        if (s.folders.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Aún no tienes carpetas en la biblioteca.", fontSize = 12.sp, color = c.inkMuted, modifier = Modifier.weight(1f))
                GhostButton("Añadir carpeta", { ctl.addFolder() }, icon = Icons.Rounded.CreateNewFolder, small = true)
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.folders.forEach { f ->
                    Chip(folderName(f).ifBlank { f }, f == folder, { ctl.updateSettings { it.copy(downloadFolder = f) } })
                }
            }
        }

        Spacer(Modifier.height(AoiSpace.s4))
        Text("Formato", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.inkMuted)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DownloadFormat.entries.forEach { f ->
                Chip(f.label, f == format, { ctl.updateSettings { it.copy(downloadFormat = f.id) } })
            }
        }

        Spacer(Modifier.height(AoiSpace.s4))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Descargar listas completas", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Text("Si está apagado, un enlace con lista descarga solo la canción del enlace.", fontSize = 11.sp, color = c.inkMuted)
            }
            AoiSwitch(playlist) { playlist = it }
        }

        Spacer(Modifier.height(AoiSpace.s4))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GradientButton("Descargar", {
                error = ctl.enqueueDownloads(urls, format, folder, playlist)
                if (error == null) urls = ""
            }, icon = Icons.Rounded.Download)
            error?.let { Text(it, fontSize = 12.sp, color = c.inkMuted, modifier = Modifier.padding(start = 12.dp)) }
        }
    }
}

@Composable
private fun DownloadRow(d: DownloadItem) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val statusText = when (d.status) {
        DownloadStatus.QUEUED -> "En cola"
        DownloadStatus.DOWNLOADING -> buildString {
            append("Descargando ${(d.progress * 100).toInt()}%")
            if (d.speed.isNotBlank()) append(" · ${d.speed}")
            if (d.eta.isNotBlank()) append(" · quedan ${d.eta}")
        }
        DownloadStatus.PROCESSING -> "Procesando (metadatos y portada)…"
        DownloadStatus.DONE -> "Completada"
        DownloadStatus.ERROR -> "Error: ${d.error ?: "desconocido"}"
        DownloadStatus.CANCELLED -> "Cancelada"
    }
    // Portada: la de la canción ya importada en la biblioteca (por ruta del archivo descargado)
    val track = d.filePath?.let { fp ->
        ctl.trackById[fp] ?: ctl.tracks.firstOrNull { it.path.replace('\\', '/').equals(fp.replace('\\', '/'), ignoreCase = true) }
    }
    GlassCard(Modifier.fillMaxWidth(), padding = AoiSpace.s3) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(
                track?.artPath, track?.albumKey ?: d.id, Modifier.size(52.dp),
                com.aoimelody.ui.theme.AoiSquircleShape(AoiRadius.sm), sizePx = 140, iconSize = 20.dp,
            )
            Spacer(Modifier.width(AoiSpace.s3))
            Column(Modifier.weight(1f)) {
                val head = d.title.ifBlank { d.url }
                Text(
                    if (d.itemCount > 1) "$head  (${d.itemIndex}/${d.itemCount})" else head,
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(statusText, fontSize = 12.sp, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${DownloadFormat.byId(d.format).label} · ${folderName(d.folder)}",
                    fontSize = 11.sp, color = c.inkMuted.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (d.active) IconBtn(Icons.Rounded.Close, { ctl.cancelDownload(d.id) }, size = 30.dp, iconSize = 17.dp, description = "Cancelar")
            if (d.status == DownloadStatus.DONE && d.filePath != null) {
                IconBtn(Icons.Rounded.FolderOpen, { ctl.platform.revealInExplorer(d.filePath) }, size = 30.dp, iconSize = 17.dp, description = "Mostrar en el explorador")
            }
            if (d.status == DownloadStatus.ERROR || d.status == DownloadStatus.CANCELLED) {
                IconBtn(Icons.Rounded.Replay, { ctl.retryDownload(d.id) }, size = 30.dp, iconSize = 17.dp, description = "Reintentar")
            }
            if (!d.active) IconBtn(Icons.Rounded.Delete, { ctl.removeDownload(d.id) }, size = 30.dp, iconSize = 17.dp, description = "Quitar del historial")
        }
        if (d.active) {
            Spacer(Modifier.height(8.dp))
            ProgressLine(if (d.status == DownloadStatus.QUEUED) 0f else d.progress, Modifier.fillMaxWidth(), 5.dp)
        }
    }
}
