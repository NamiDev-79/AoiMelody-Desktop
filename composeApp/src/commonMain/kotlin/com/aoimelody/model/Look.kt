package com.aoimelody.model

import kotlinx.serialization.Serializable

/**
 * Todo lo que se elige en Personalización, separado del resto de ajustes para poder guardarlo y aplicarlo de golpe.
 * Los valores por defecto son los de [Settings]: el estilo «AoiMelody Classic».
 */
@Serializable
data class Look(
    val themeId: String = Settings().themeId,
    val accentHue: Float = Settings().accentHue,
    val accentSat: Float = Settings().accentSat,
    val accentVal: Float = Settings().accentVal,
    val cardStyle: Int = Settings().cardStyle,
    val cardBorders: Boolean = Settings().cardBorders,
    val glassOpacity: Float = Settings().glassOpacity,
    val contrastGuard: Boolean = Settings().contrastGuard,
    val glassSheen: Boolean = Settings().glassSheen,
    val glassEdge: Boolean = Settings().glassEdge,
    val shadowStrength: Float = Settings().shadowStrength,
    val cornerScale: Float = Settings().cornerScale,
    val cornerSmooth: Boolean = Settings().cornerSmooth,
    val navStyle: Int = Settings().navStyle,
    val spacing: Int = Settings().spacing,
    val uiScale: Float = Settings().uiScale,
    val floatingPlayerBar: Boolean = Settings().floatingPlayerBar,
    val showJapanese: Boolean = Settings().showJapanese,
    val reduceMotion: Boolean = Settings().reduceMotion,
    val nowPlayingTemplate: Int = Settings().nowPlayingTemplate,
    val nowPlayingStyle: Int = Settings().nowPlayingStyle,
    val coverMotion: Boolean = Settings().coverMotion,
    val visualizerStyle: Int = Settings().visualizerStyle,
    val showVisualizerInBar: Boolean = Settings().showVisualizerInBar,
    val miniPlayerStyle: Int = Settings().miniPlayerStyle,
    val washStyle: Int = Settings().washStyle,
    val washStrength: Float = Settings().washStrength,
    val animatedBackground: Boolean = Settings().animatedBackground,
    val artBackdrop: Boolean = Settings().artBackdrop,
    val customBgPath: String = Settings().customBgPath,
    val customBgOpacity: Float = Settings().customBgOpacity,
    val customBgBlur: Float = Settings().customBgBlur,
    val customBgDim: Float = Settings().customBgDim,
    val customBgTint: Float = Settings().customBgTint,
    val customBgScale: Int = Settings().customBgScale,
)

/** Aspecto guardado por el usuario con un nombre. */
@Serializable
data class LookProfile(val name: String, val look: Look)

val Settings.look: Look
    get() = Look(
        themeId, accentHue, accentSat, accentVal, cardStyle, cardBorders, glassOpacity, contrastGuard, glassSheen, glassEdge,
        shadowStrength, cornerScale, cornerSmooth, navStyle, spacing, uiScale, floatingPlayerBar, showJapanese, reduceMotion,
        nowPlayingTemplate, nowPlayingStyle, coverMotion, visualizerStyle, showVisualizerInBar, miniPlayerStyle,
        washStyle, washStrength, animatedBackground, artBackdrop,
        customBgPath, customBgOpacity, customBgBlur, customBgDim, customBgTint, customBgScale,
    )

fun Settings.withLook(l: Look): Settings = copy(
    themeId = l.themeId, accentHue = l.accentHue, accentSat = l.accentSat, accentVal = l.accentVal,
    cardStyle = l.cardStyle, cardBorders = l.cardBorders, glassOpacity = l.glassOpacity, contrastGuard = l.contrastGuard,
    glassSheen = l.glassSheen, glassEdge = l.glassEdge, shadowStrength = l.shadowStrength,
    cornerScale = l.cornerScale, cornerSmooth = l.cornerSmooth, navStyle = l.navStyle, spacing = l.spacing, uiScale = l.uiScale,
    floatingPlayerBar = l.floatingPlayerBar, showJapanese = l.showJapanese, reduceMotion = l.reduceMotion,
    nowPlayingTemplate = l.nowPlayingTemplate, nowPlayingStyle = l.nowPlayingStyle, coverMotion = l.coverMotion,
    visualizerStyle = l.visualizerStyle, showVisualizerInBar = l.showVisualizerInBar, miniPlayerStyle = l.miniPlayerStyle,
    washStyle = l.washStyle, washStrength = l.washStrength, animatedBackground = l.animatedBackground, artBackdrop = l.artBackdrop,
    customBgPath = l.customBgPath, customBgOpacity = l.customBgOpacity, customBgBlur = l.customBgBlur,
    customBgDim = l.customBgDim, customBgTint = l.customBgTint, customBgScale = l.customBgScale,
)

/** Guarda el aspecto actual como [name]; si ya hay un perfil con ese nombre, lo actualiza en su sitio. */
fun Settings.saveLookProfile(name: String): Settings {
    val clean = name.trim().take(40)
    if (clean.isEmpty()) return this
    val i = lookProfiles.indexOfFirst { it.name.equals(clean, ignoreCase = true) }
    return copy(lookProfiles = if (i < 0) lookProfiles + LookProfile(clean, look) else lookProfiles.mapIndexed { n, p -> if (n == i) p.copy(look = look) else p })
}
