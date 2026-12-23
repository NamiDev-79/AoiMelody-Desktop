package com.aoimelody.ui

import kotlinx.coroutines.delay
import com.aoimelody.ui.components.LocalUiActive
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import com.aoimelody.ui.components.PetEvolutionOverlay

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.key
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.AppController
import com.aoimelody.core.LocalPlatform
import com.aoimelody.core.RightPanel
import com.aoimelody.core.Screen
import com.aoimelody.core.WindowChrome
import com.aoimelody.ui.components.AoiIsotipo
import com.aoimelody.ui.components.AppBackground
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.theme.AoiMotion
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.theme.withSurfaceAlpha
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.screens.AchievementsScreen
import com.aoimelody.ui.screens.AlbumDetailScreen
import com.aoimelody.ui.screens.AlbumsScreen
import com.aoimelody.ui.screens.ArtistDetailScreen
import com.aoimelody.ui.screens.ArtistsScreen
import com.aoimelody.ui.screens.DownloadsScreen
import com.aoimelody.ui.screens.FolderDetailScreen
import com.aoimelody.ui.screens.FoldersScreen
import com.aoimelody.ui.screens.GenreDetailScreen
import com.aoimelody.ui.screens.GenresScreen
import com.aoimelody.ui.screens.HomeScreen
import com.aoimelody.ui.screens.PlaylistDetailScreen
import com.aoimelody.ui.screens.PlaylistsScreen
import com.aoimelody.ui.screens.SearchScreen
import com.aoimelody.ui.screens.SettingsScreen
import com.aoimelody.ui.screens.SmartDetailScreen
import com.aoimelody.ui.screens.SongsScreen
import com.aoimelody.ui.screens.StatsScreen
import com.aoimelody.ui.theme.AoiMelodyTheme
import com.aoimelody.ui.theme.AoiTheme
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.Themes

fun AppController.activeTheme(): AoiTheme {
    val level = levelInfo.level
    val base = Themes.byId(settings.themeId).let { if (it.unlockLevel > level) Themes.aoi else it }
    return base.withAccent(settings.accentHue, settings.accentSat, settings.accentVal)
}

/** Proveedores comunes (controlador, plataforma, tema y escala de UI). */
@Composable
fun AoiProviders(ctl: AppController, scale: Float = ctl.settings.uiScale, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalController provides ctl,
        LocalPlatform provides ctl.platform,
        LocalDensity provides Density(density.density * scale, density.fontScale),
    ) {
        val s = ctl.settings
        // Estado visual de Personalización (observable: se recompone al cambiar)
        AoiLook.cornerScale = s.cornerScale
        AoiLook.cornerSmooth = s.cornerSmooth
        AoiLook.shadow = if (s.cardStyle == 2) 0f else s.shadowStrength
        AoiLook.sheen = s.cardStyle == 0 && s.glassSheen
        AoiLook.edge = s.cardStyle == 0 && s.glassEdge
        AoiLook.borders = s.cardBorders
        AoiLook.spacing = s.spacing
        AoiLook.reduceMotion = s.reduceMotion
        AoiLook.economy = when (s.performance) { 1 -> false; 2 -> true; else -> AoiLook.softwareRender || ctl.platform.lowEndDevice }
        AoiLook.showJapanese = s.showJapanese
        AoiLook.wash = s.washStrength
        AoiLook.washStyle = s.washStyle
        AoiLook.floatingBar = s.floatingPlayerBar
        AoiLook.sidebarPanel = s.navStyle == NavStyle.PANEL
        // Opacidad de las superficies: vidrio según el ajuste; con la protección de contraste no baja
        // del 72 % (90 % con imagen de fondo propia), para que el texto se lea sobre cualquier fondo.
        val alpha = when (s.cardStyle) {
            0 -> if (s.contrastGuard) s.glassOpacity.coerceAtLeast(if (s.customBgPath.isNotBlank()) 0.90f else 0.72f) else s.glassOpacity
            else -> 1f
        }
        val theme = ctl.activeTheme().withSurfaceAlpha(alpha)
        AoiMelodyTheme(theme, ctl.platform.fonts) { content() }
    }
}

@Composable
fun App(ctl: AppController, chrome: WindowChrome) {
    // La interfaz se adapta a la ventana: en una pantalla pequeña baja de escala lo justo para que quepa todo
    val window = LocalWindowInfo.current
    val density = LocalDensity.current.density
    val scale by remember(window, density) {
        derivedStateOf { window.containerSize.let { fittingScale(it.width / density, it.height / density, ctl.settings.uiScale) } }
    }
    val narrow by remember(window, density) { derivedStateOf { window.containerSize.width / density / scale < ROOMY_W } }
    AoiLook.narrow = narrow
    AoiProviders(ctl, scale) {
        val s = ctl.settings
        // Con «Reproduciendo» abierto del todo, lo que queda debajo ni se dibuja ni se anima
        val active = LocalUiActive.current
        var settledOpen by remember { mutableStateOf(false) }
        LaunchedEffect(ctl.ui.nowPlayingOpen) {
            if (ctl.ui.nowPlayingOpen && !AoiLook.economy) delay(450)
            settledOpen = ctl.ui.nowPlayingOpen
        }
        val covered = { settledOpen && ctl.ui.nowPlayingOpen }
        val underActive = remember(ctl, active) { { active() && !(settledOpen && ctl.ui.nowPlayingOpen) } }
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalUiActive provides underActive) {
            Box(Modifier.fillMaxSize().drawWithContent { if (!covered()) drawContent() }) {
            AppBackground(
                ctl.current?.artPath,
                s.artBackdrop,
                s.animatedBackground,
                s.sakura,
                s.petalCount,
                s.customBgPath,
                s.customBgOpacity,
                s.customBgBlur,
                s.customBgDim,
                s.customBgTint,
                s.customBgScale,
            )
            Column(Modifier.fillMaxSize()) {
                TitleBar(chrome)
                val nav = ctl.settings.navStyle
                Row(Modifier.weight(1f)) {
                    when (nav) {
                        NavStyle.PANEL, NavStyle.SIDEBAR -> Sidebar(Modifier.width(if (narrow) 214.dp else 250.dp).fillMaxHeight())
                        NavStyle.RAIL -> NavRail(Modifier.fillMaxHeight())
                        else -> {}
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                        Column(Modifier.fillMaxSize()) {
                            when (nav) {
                                NavStyle.ISLAND -> NavIsland()
                                NavStyle.MOSAIC -> NavMosaicChip()
                                else -> {}
                            }
                            Box(Modifier.weight(1f).fillMaxWidth()) { ScreenHost() }
                        }
                        // Composición áurea: contenido 61,8 % · panel lateral 38,2 %
                        val panelWidth = (maxWidth * 0.382f).coerceIn(340.dp, 460.dp)
                        FloatingRightPanel(Modifier.align(Alignment.TopEnd), panelWidth)
                    }
                }
                PlayerBar()
            }
            }
            }
            if (ctl.settings.navStyle == NavStyle.MOSAIC) NavLauncher()
            PetEvolutionOverlay()
            AnimatedVisibility(
                ctl.ui.nowPlayingOpen,
                enter = if (AoiLook.economy) EnterTransition.None else slideInVertically(tween(380)) { it } + fadeIn(),
                exit = if (AoiLook.economy) ExitTransition.None else slideOutVertically(tween(300)) { it } + fadeOut(),
            ) {
                NowPlayingScreen(chrome)
            }
            if (ctl.ui.eqOpen) EqualizerDialog()
            DialogHost()
            ToastHost(Modifier.align(Alignment.TopEnd).padding(top = 64.dp, end = 20.dp))
            if (ctl.dragHover) DropOverlay()
            if (!s.onboarded) Onboarding()
        }
    }
}

/** Panel de Cola/Letra flotante: se superpone al contenido sin empujarlo. */
@Composable
private fun FloatingRightPanel(modifier: Modifier, width: Dp) {
    val ctl = LocalController.current
    AnimatedVisibility(
        ctl.ui.rightPanel != RightPanel.None,
        modifier = modifier,
        enter = slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(AoiMotion.durationMs)),
        exit = slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(AoiMotion.durationMs)),
    ) {
        RightPanelHost(Modifier.width(width).fillMaxHeight())
    }
}

@Composable
private fun ScreenHost() {
    val ctl = LocalController.current
    // Fundir dos pantallas obliga a componer y dibujar ambas a la vez, justo cuando la nueva se está cargando
    if (AoiLook.economy) key(ctl.ui.screen) { ScreenContent(ctl.ui.screen) }
    else Crossfade(ctl.ui.screen, animationSpec = tween(220)) { screen -> ScreenContent(screen) }
}

@Composable
private fun ScreenContent(screen: Screen) {
    when (screen) {
        Screen.Home -> HomeScreen()
        Screen.Songs -> SongsScreen()
        Screen.Albums -> AlbumsScreen()
        is Screen.AlbumDetail -> AlbumDetailScreen(screen.key)
        Screen.Artists -> ArtistsScreen()
        is Screen.ArtistDetail -> ArtistDetailScreen(screen.name)
        Screen.Genres -> GenresScreen()
        is Screen.GenreDetail -> GenreDetailScreen(screen.name)
        Screen.Folders -> FoldersScreen()
        is Screen.FolderDetail -> FolderDetailScreen(screen.path)
        Screen.Downloads -> DownloadsScreen()
        Screen.Playlists -> PlaylistsScreen()
        is Screen.PlaylistDetail -> PlaylistDetailScreen(screen.id)
        is Screen.SmartDetail -> SmartDetailScreen(screen.list)
        Screen.Stats -> StatsScreen()
        is Screen.Recap -> com.aoimelody.ui.screens.RecapScreen(screen.year, screen.month)
        Screen.Achievements -> AchievementsScreen()
        Screen.Pet -> com.aoimelody.ui.screens.PetScreen()
        Screen.Settings -> SettingsScreen()
        Screen.Customize -> com.aoimelody.ui.screens.CustomizeScreen()
        Screen.Search -> SearchScreen()
    }
}

@Composable
private fun DropOverlay() {
    val c = LocalAoi.current
    Box(
        Modifier.fillMaxSize().background(c.surfaceBase.copy(alpha = 0.86f)).padding(AoiSpace.s7)
            .border(2.dp, c.aoiInk, RoundedCornerShape(AoiRadius.lg)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AoiIsotipo(Modifier.size(72.dp))
            Text("Suelta tu música aquí", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.padding(top = AoiSpace.s4))
            Text("Archivos para reproducir · carpetas para añadir a la biblioteca", fontSize = 14.sp, color = c.inkMuted)
        }
    }
}
