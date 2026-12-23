package com.aoimelody.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.aoimelody.model.LibraryFile
import com.aoimelody.model.PlayEvent
import com.aoimelody.model.Playlist
import com.aoimelody.model.Profile
import com.aoimelody.model.RepeatMode
import com.aoimelody.model.Settings
import com.aoimelody.model.Track
import com.aoimelody.model.TrackUser
import androidx.compose.runtime.derivedStateOf
import kotlinx.datetime.LocalDate
import com.aoimelody.ui.theme.Themes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

data class Toast(val id: Long, val emoji: String, val title: String, val message: String, val accent: Int = 0, val art: String? = null)

/** Espera sin juego a la vista antes de cerrar el modo Gaming que se abrió solo. */
private const val GAMING_END_MS = 8_000L

class AppController(val platform: PlatformServices, val scope: CoroutineScope) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
    val audio: AudioEngine get() = platform.audio
    val ui = UiState()

    // ── Biblioteca ──
    var tracks by mutableStateOf<List<Track>>(emptyList()); private set
    val hiddenTrackIds = mutableStateListOf<String>()
    private val visibleState = derivedStateOf {
        if (hiddenTrackIds.isEmpty()) tracks else hiddenTrackIds.toHashSet().let { hidden -> tracks.filterNot { it.id in hidden } }
    }
    val visibleTracks: List<Track> get() = visibleState.value
    var trackById by mutableStateOf<Map<String, Track>>(emptyMap()); private set
    val user = mutableStateMapOf<String, TrackUser>()
    val playlists = mutableStateListOf<Playlist>()
    var events by mutableStateOf<List<PlayEvent>>(emptyList()); private set
    var settings by mutableStateOf(Settings()); private set
    var profile by mutableStateOf(Profile()); private set

    // ── Reproducción ──
    val queue = mutableStateListOf<String>()
    var queueIndex by mutableStateOf(-1); private set
    private var originalQueue: List<String>? = null
    var current by mutableStateOf<Track?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    private var positionState by mutableStateOf(0L)
    var positionMs: Long
        get() = positionState
        private set(v) { positionState = v; positionStepMs = v / 250 * 250 }
    /** Posición en pasos de 250 ms, para barras y relojes: quien la observa no se entera de los avances intermedios. */
    var positionStepMs by mutableStateOf(0L); private set
    val durationMs: Long get() = current?.durationMs ?: 0L
    var muted by mutableStateOf(false); private set
    var lyrics by mutableStateOf<LyricsState>(LyricsState.None); private set
    /** Letra actual con su origen (archivo local, caché, API…); null si no hay. */
    var lyricsDoc by mutableStateOf<LyricsDoc?>(null); private set
    /** Romaji, lectura y traducción de la letra actual (se calculan cuando se piden). */
    var lyricsLayers by mutableStateOf(LyricsLayers()); private set

    // ── Estado varios ──
    var scanning by mutableStateOf(false); private set
    var scanDone by mutableStateOf(0); private set
    var scanTotal by mutableStateOf(0); private set
    var scanCurrent by mutableStateOf(""); private set
    val toasts = mutableStateListOf<Toast>()

    // ── Descargas (yt-dlp) ──
    val downloads = mutableStateListOf<DownloadItem>()
    var ytdlpInstalled by mutableStateOf(false); private set
    var ytdlpVersion by mutableStateOf<String?>(null); private set
    var ytdlpBusy by mutableStateOf(false); private set
    var ytdlpProgress by mutableStateOf(0f); private set
    var hasCookies by mutableStateOf(false); private set
    /** Lo asigna la ventana: muestra una notificación del sistema (bandeja) cuando la app no está visible. */
    var systemNotifier: ((title: String, message: String) -> Unit)? = null
    private val downloadJobs = HashMap<String, Job>()
    private val cancelRequested = HashSet<String>()
    private val downloadGate = Mutex() // una descarga a la vez
    private val trackMetadataGate = Mutex()
    private var downloadSeq = 0L
    var sleepAt by mutableStateOf<Long?>(null); private set
    var sleepAfterTrack by mutableStateOf(false); private set
    var miniMode by mutableStateOf(false)
    var dragHover by mutableStateOf(false)
    var search by mutableStateOf("")
    /** Decenas de segundos escuchadas de la pista actual: lo que observa la interfaz, para no recomponer 10 veces por segundo. */
    var liveListenedStep by mutableStateOf(0L); private set
    /** Tiempo exacto escuchado de la pista actual. No es observable; para la interfaz, [liveListenedStep]. */
    var liveListenedMs = 0L
        private set(v) {
            field = v
            liveListenedStep = v / 10_000
        }

    private var lastTickAt = 0L
    private var xpCarryMs = 0L
    private var lastSlowTickAt = 0L
    private var savedPositionMs = -1L
    private var toastSeq = 0L
    private val saveJobs = HashMap<String, Job>()
    private var lyricsJob: Job? = null
    private var lyricsCountedFor: String? = null

    init {
        loadAll()
        audio.listener = object : AudioListener {
            override fun onEnded() { scope.launch { handleEnded() } }
            override fun onError(message: String) {
                scope.launch {
                    isPlaying = false
                    syncMediaSession()
                    toastError("⚠️", "No se pudo reproducir", message, 2)
                }
            }
        }
        applyAudioSettings()
        restoreSession()
        platform.startMediaBridge(onFullscreenApp = { g -> scope.launch { applyFullscreenApp(g) } }) { cmd -> scope.launch { handleMediaCommand(cmd) } }
        syncMediaSession()
        startTicker()
        // Re-escaneo silencioso al iniciar: recoge archivos nuevos o formatos recién soportados.
        rescan()
    }

    // ───────────────────────── Persistencia ─────────────────────────

    private fun loadAll() {
        platform.readStore("settings.json")?.let { runCatching { settings = json.decodeFromString<Settings>(it) } }
        platform.readStore("library.json")?.let { runCatching { replaceLibrary(json.decodeFromString<LibraryFile>(it).tracks) } }
        platform.readStore("hidden-tracks.json")?.let {
            runCatching { hiddenTrackIds.addAll(json.decodeFromString<List<String>>(it)) }
        }
        platform.readStore("user.json")?.let { runCatching { user.putAll(json.decodeFromString<Map<String, TrackUser>>(it)) } }
        platform.readStore("playlists.json")?.let { runCatching { playlists.addAll(json.decodeFromString<List<Playlist>>(it)) } }
        platform.readStore("events.json")?.let { runCatching { events = json.decodeFromString<List<PlayEvent>>(it) } }
        platform.readStore("profile.json")?.let { runCatching { profile = json.decodeFromString<Profile>(it) } }
        platform.readStore("downloads.json")?.let {
            runCatching {
                downloads.addAll(json.decodeFromString<List<DownloadItem>>(it).map { d ->
                    if (d.active) d.copy(status = DownloadStatus.ERROR, error = "Interrumpida al cerrar la aplicación", speed = "", eta = "") else d
                }.map { repairGarbled(it) })
            }
        }
        refreshDownloader()
        if (profile.createdAt == 0L) profile = profile.copy(createdAt = nowMs())
    }

    private fun save(what: String) {
        saveJobs[what]?.cancel()
        saveJobs[what] = scope.launch {
            delay(700)
            // La copia se toma en el hilo de la interfaz; convertirla a JSON y escribirla, fuera de él
            val encode: () -> String = when (what) {
                "settings" -> {
                    val cur = current
                    val v = if (cur != null) settings.copy(lastTrackId = cur.id, lastPositionMs = positionMs) else settings
                    val f = { json.encodeToString(Settings.serializer(), v) }
                    f
                }
                "library" -> { val v = LibraryFile(tracks); val f = { json.encodeToString(LibraryFile.serializer(), v) }; f }
                "hidden-tracks" -> { val v = hiddenTrackIds.toList(); val f = { json.encodeToString(ListSerializer(String.serializer()), v) }; f }
                "user" -> { val v = user.toMap(); val f = { json.encodeToString(MapSerializer(String.serializer(), TrackUser.serializer()), v) }; f }
                "playlists" -> { val v = playlists.toList(); val f = { json.encodeToString(ListSerializer(Playlist.serializer()), v) }; f }
                "events" -> { val v = events; val f = { json.encodeToString(ListSerializer(PlayEvent.serializer()), v) }; f }
                "profile" -> { val v = profile; val f = { json.encodeToString(Profile.serializer(), v) }; f }
                "downloads" -> { val v = downloads.toList(); val f = { json.encodeToString(ListSerializer(DownloadItem.serializer()), v) }; f }
                else -> return@launch
            }
            withContext(Dispatchers.Default) { platform.writeStore("$what.json", encode()) }
        }
    }

    fun shutdown() {
        platform.downloader.cancelAll()
        downloads.indices.forEach { i -> if (downloads[i].active) downloads[i] = downloads[i].copy(status = DownloadStatus.CANCELLED, speed = "", eta = "") }
        platform.writeStore("downloads.json", json.encodeToString(ListSerializer(DownloadItem.serializer()), downloads.toList()))
        finalizeListening(false)
        settings = settings.copy(lastTrackId = current?.id, lastPositionMs = positionMs, lastQueue = queue.take(3000))
        platform.writeStore("settings.json", json.encodeToString(Settings.serializer(), settings))
        platform.writeStore("events.json", json.encodeToString(ListSerializer(PlayEvent.serializer()), events))
        platform.writeStore("user.json", json.encodeToString(MapSerializer(String.serializer(), TrackUser.serializer()), user.toMap()))
        platform.writeStore("profile.json", json.encodeToString(Profile.serializer(), profile))
        platform.writeStore("hidden-tracks.json", json.encodeToString(ListSerializer(String.serializer()), hiddenTrackIds.toList()))
        platform.stopMediaBridge()
        audio.release()
    }

    private fun replaceLibrary(list: List<Track>) {
        tracks = list.sortedWith(compareBy({ it.artistName.lowercase() }, { it.albumName.lowercase() }, { it.discNo }, { it.trackNo }, { it.title.lowercase() }))
        trackById = tracks.associateBy { it.id }
    }

    // ───────────────────────── Ajustes ─────────────────────────

    fun updateSettings(transform: (Settings) -> Settings) {
        val old = settings
        settings = transform(settings)
        if (old.themeId != settings.themeId || old.accentHue != settings.accentHue || old.accentSat != settings.accentSat || old.accentVal != settings.accentVal) bumpCounter("theme")
        save("settings")
    }

    fun updateProfile(transform: (Profile) -> Profile) {
        profile = transform(profile)
        save("profile")
    }

    private fun applyAudioSettings() {
        audio.setPlaybackRate(settings.playbackRate)
        audio.setVolume(if (muted) 0f else settings.volume)
        audio.setEqualizer(settings.eqEnabled, settings.eqGains.toFloatArray(), settings.eqPreamp)
    }

    private fun restoreSession() {
        val ids = settings.lastQueue.filter { it in trackById }
        queue.addAll(ids)
        val last = settings.lastTrackId?.let { trackById[it] } ?: return
        val idx = queue.indexOf(last.id).takeIf { it >= 0 } ?: run { queue.add(0, last.id); 0 }
        queueIndex = idx
        current = last
        positionMs = settings.lastPositionMs
        audio.load(last.path, settings.lastPositionMs, autoPlay = false)
        loadLyrics(last)
    }

    // ───────────────────────── Ticker ─────────────────────────

    // ───────────────────────── Mascota ─────────────────────────

    /** Estado de la mascota (un reloj de 8 fps independiente del ticker de 100 ms). */
    val pet = PetBrain()
    val installedPets = mutableStateListOf<InstalledPet>()
    /** Evolución en curso: (índice de etapa anterior, nueva). */
    var petEvolution by mutableStateOf<Pair<Int, Int>?>(null); private set

    val activePet: InstalledPet? get() = installedPets.firstOrNull { it.pack.id == profile.activePet }
    /** Etapa ya mostrada (las evoluciones pendientes no se adelantan hasta verse). */
    val petStageIndex: Int get() = activePet?.let { p ->
        val reached = p.pack.stageFor(levelInfo.level)
        val shown = profile.petStageShown[p.pack.id]
        if (petEvolution != null) petEvolution!!.second else if (shown == null) reached else shown.coerceAtMost(reached)
    } ?: 0
    val petEvolutionPending: Boolean get() = activePet?.let { p ->
        petEvolution == null && p.pack.stageFor(levelInfo.level) > (profile.petStageShown[p.pack.id] ?: p.pack.stageFor(levelInfo.level))
    } ?: false
    val petVisible: Boolean get() = !settings.petHidden && activePet != null

    /** Texto accesible: «Ōruri, etapa Joven, dormida». */
    val petAccessibleName: String get() = activePet?.let { p ->
        val st = p.pack.stages.getOrNull(petStageIndex)
        "${p.pack.name}, etapa ${st?.name ?: "1"}, ${pet.state.label}"
    } ?: ""

    /** Frase sin culpa ni exclamaciones, siempre sobre la mascota. */
    val petLine: String? get() = activePet?.let { p ->
        when {
            pet.sad && pet.missedLong -> "${p.pack.name} te extrañó estos días."
            pet.sad -> "${p.pack.name} te echaba de menos."
            petEvolutionPending -> "${p.pack.name} está lista para evolucionar. Tócala para verlo."
            else -> null
        }
    }

    // ───────────── Accesorios ─────────────

    val installedAccessories = mutableStateListOf<InstalledAccessory>()
    var accessoryImportMessage by mutableStateOf<String?>(null)
    var accessoryImportOk by mutableStateOf(true)

    /** Catálogo completo: incluidos + importados por el usuario. */
    val accessoryCatalog: List<AccessoryDef> get() = PetAccessories.builtIn + installedAccessories.map(PetAccessories::fromInstalled)

    fun accessoryUnlocked(d: AccessoryDef): Boolean = PetAccessories.isUnlocked(d, levelInfo.level, profile.unlocked.keys)

    /** Accesorios colocados en la mascota activa (solo los que siguen existiendo y desbloqueados). */
    val outfit: List<PlacedAccessory> get() {
        val catalog = accessoryCatalog.associateBy { it.id }
        return profile.petOutfits[profile.activePet].orEmpty().filter { p -> catalog[p.id]?.let(::accessoryUnlocked) == true }
    }

    fun accessoryDef(id: String): AccessoryDef? = accessoryCatalog.firstOrNull { it.id == id }

    fun setOutfit(list: List<PlacedAccessory>) {
        val id = profile.activePet
        if (id.isEmpty()) return
        updateProfile { it.copy(petOutfits = it.petOutfits + (id to list.take(ACCESSORY_MAX_EQUIPPED))) }
    }

    /** Pone o quita un accesorio; devuelve false si ya hay el máximo puesto. */
    fun toggleAccessory(d: AccessoryDef): Boolean {
        if (!accessoryUnlocked(d)) return false
        val cur = profile.petOutfits[profile.activePet].orEmpty()
        if (cur.any { it.id == d.id }) { setOutfit(cur.filterNot { it.id == d.id }); return true }
        if (cur.size >= ACCESSORY_MAX_EQUIPPED) return false
        setOutfit(cur + PetAccessories.place(d))
        bumpCounter("accessory")
        return true
    }

    fun updatePlaced(p: PlacedAccessory) {
        setOutfit(profile.petOutfits[profile.activePet].orEmpty().map { if (it.id == p.id) p else it })
    }

    fun importAccessory() {
        val path = platform.pickAccessorySource() ?: return
        scope.launch {
            val r = platform.importAccessory(path)
            val a = r.accessory
            if (a == null) {
                accessoryImportOk = false
                accessoryImportMessage = r.error ?: "No se pudo importar el accesorio."
                return@launch
            }
            installedAccessories.removeAll { it.pack.id == a.pack.id }
            installedAccessories.add(a)
            installedAccessories.sortBy { it.pack.name.lowercase() }
            accessoryImportOk = true
            accessoryImportMessage = buildString {
                append("«${a.pack.name}» se añadió a tus accesorios.")
                r.warnings.forEach { append("\n· ").append(it) }
            }
        }
    }

    fun deleteAccessory(id: String) {
        platform.deleteAccessory(id)
        installedAccessories.removeAll { it.pack.id == id }
        val key = "custom:$id"
        updateProfile { pr -> pr.copy(petOutfits = pr.petOutfits.mapValues { (_, l) -> l.filterNot { it.id == key } }) }
    }

    /** Avisa de los accesorios que se acaban de desbloquear. */
    private fun notifyAccessories(levelBefore: Int, achBefore: Set<String>) {
        PetAccessories.newlyUnlocked(accessoryCatalog, levelBefore, levelInfo.level, achBefore, profile.unlocked.keys).forEach {
            toast(it.emoji ?: "✦", "Accesorio desbloqueado", "${it.name} · pónselo a tu mascota en Mascota", 2, art = "icon/${it.id}")
        }
    }

    private fun setupPet() {
        installedPets.clear()
        installedPets.addAll(platform.listPets())
        installedAccessories.clear()
        installedAccessories.addAll(platform.listAccessories())
        pet.lengthOf = { name -> activePet?.pack?.stages?.getOrNull(petStageIndex)?.resolve(name)?.frames?.size ?: 1 }
        pet.hasBlink = { activePet?.pack?.stages?.getOrNull(petStageIndex)?.animations?.get(PetAnims.BLINK)?.frames?.isNotEmpty() == true }
        pet.start(nowMs(), events.maxOfOrNull { it.at + it.listenedMs } ?: 0L, settings.petMissesYou)
        val seen = settings.bundledPetsInstalled.toSet() + (if (settings.petDefaultInstalled) setOf("neiro") else emptySet())
        scope.launch {
            val added = platform.installBundledPets(seen)
            if (added.isEmpty()) return@launch
            val ids = added.map { it.pack.id }
            installedPets.removeAll { it.pack.id in ids }
            installedPets.addAll(added)
            installedPets.sortBy { it.pack.name.lowercase() }
            updateSettings { it.copy(bundledPetsInstalled = (seen + ids).toList()) }
            if (profile.activePet.isEmpty()) selectPet(added.first().pack.id)
        }
        scope.launch {
            while (isActive) {
                // En la rejilla común del reloj, para compartir redibujado con el resto de animaciones
                SharedClock.awaitStep(PET_TICK_MS)
                pet.onTick(nowMs(), isPlaying && !muted && settings.volume > 0f)
            }
        }
    }

    fun touchPet() {
        if (petEvolutionPending) { startPetEvolution(); return }
        pet.touch(nowMs())
        bumpCounter("pet_touch")
        if ((profile.counters["pet_touch"] ?: 0L) == 30L) checkAchievements()
    }

    /** Se abrió un resumen «Rebobinado» (mensual o anual). */
    fun noteRecapOpened() {
        bumpCounter("recap")
        checkAchievements()
    }

    /** Se llama solo tras una interacción del usuario y con la ventana en primer plano. */
    fun startPetEvolution() {
        val p = activePet ?: return
        val reached = p.pack.stageFor(levelInfo.level)
        val from = profile.petStageShown[p.pack.id] ?: return
        if (reached <= from) return
        petEvolution = from to reached
    }

    fun finishPetEvolution() {
        val p = activePet ?: return
        val evo = petEvolution ?: return
        updateProfile { it.copy(petStageShown = it.petStageShown + (p.pack.id to evo.second)) }
        petEvolution = null
        pet.celebrate()
        toast("✦", "Tu mascota evolucionó a ${p.pack.stages[evo.second].name}.", p.pack.name, 1)
    }

    fun selectPet(id: String) {
        val p = installedPets.firstOrNull { it.pack.id == id }
        updateProfile {
            val shown = if (p != null && id !in it.petStageShown) it.petStageShown + (id to p.pack.stageFor(levelInfo.level)) else it.petStageShown
            it.copy(activePet = id, petStageShown = shown)
        }
    }

    fun importPet() {
        val path = platform.pickPetSource() ?: return
        scope.launch {
            val r = platform.importPet(path)
            val p = r.pet
            if (p == null) {
                petImportMessage = r.error ?: "No se pudo importar la mascota."
                petImportOk = false
                return@launch
            }
            installedPets.removeAll { it.pack.id == p.pack.id }
            installedPets.add(p)
            installedPets.sortBy { it.pack.name.lowercase() }
            // Reimportar: la etapa mostrada se recalcula por si cambiaron los niveles
            updateProfile { it.copy(petStageShown = it.petStageShown - p.pack.id) }
            selectPet(p.pack.id)
            petImportOk = true
            petImportMessage = buildString {
                append("${p.pack.name} se instaló con ${p.pack.stages.size} ${if (p.pack.stages.size == 1) "etapa" else "etapas"}.")
                r.warnings.forEach { append("\n· ").append(it) }
            }
        }
    }

    fun deletePet(id: String) {
        platform.deletePet(id)
        installedPets.removeAll { it.pack.id == id }
        if (profile.activePet == id) updateProfile { it.copy(activePet = "") }
    }

    var petImportMessage by mutableStateOf<String?>(null)
    var petImportOk by mutableStateOf(true)

    // Va después de declarar el estado de la mascota: los bloques init corren en orden de declaración.
    init { setupPet() }

    private fun startTicker() {
        scope.launch {
            lastTickAt = nowMs()
            while (isActive) {
                val step = if (isPlaying) 125L else 500L
                SharedClock.awaitStep(step)
                val now = nowMs()
                val dt = (now - lastTickAt).coerceIn(0, 2000)
                lastTickAt = now
                if (current != null) positionMs = audio.positionMs()
                if (isPlaying) {
                    liveListenedMs += dt
                    xpCarryMs += dt
                    if (xpCarryMs >= 60_000) {
                        xpCarryMs -= 60_000
                        addXp(2)
                    }
                }
                sleepAt?.let {
                    if (now >= it) {
                        sleepAt = null
                        if (isPlaying) togglePlay()
                        toast("💤", "Temporizador", "おやすみなさい · Buenas noches", 1)
                    }
                }
                if (now - lastSlowTickAt >= 10_000) {
                    lastSlowTickAt = now
                    checkMissions()
                    // La posición se añade al guardar, sin cambiar `settings`: eso recompondría toda la interfaz
                    if (current != null && positionMs != savedPositionMs) {
                        savedPositionMs = positionMs
                        save("settings")
                    }
                }
            }
        }
    }

    // ───────────────────────── Reproducción ─────────────────────────

    fun playQueueIndex(index: Int, startMs: Long = 0) {
        if (index !in queue.indices) return
        finalizeListening(false)
        val t = trackById[queue[index]]
        if (t == null) {
            queue.removeAt(index)
            if (index < queue.size) playQueueIndex(index)
            return
        }
        queueIndex = index
        current = t
        positionMs = startMs
        audio.load(t.path, startMs, true)
        isPlaying = true
        onTrackStarted(t)
    }

    private fun onTrackStarted(t: Track) {
        liveListenedMs = 0
        loadLyrics(t)
        syncMediaSession()
        settings = settings.copy(lastTrackId = t.id, lastPositionMs = 0, lastQueue = queue.take(3000))
        save("settings")
    }

    fun playTracks(ids: List<String>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (ids.isEmpty()) return
        val doShuffle = shuffle ?: settings.shuffle
        if (shuffle == true && !settings.shuffle) updateSettings { it.copy(shuffle = true) }
        queue.clear()
        if (doShuffle) {
            originalQueue = ids
            val first = if (shuffle == true) ids.random() else ids.getOrElse(startIndex) { ids.first() }
            val rest = ids.filter { it != first }.shuffled()
            queue.add(first)
            queue.addAll(rest)
            playQueueIndex(0)
        } else {
            originalQueue = null
            queue.addAll(ids)
            playQueueIndex(startIndex.coerceIn(0, ids.lastIndex))
        }
    }

    fun playTrack(id: String, context: List<String>) {
        val idx = context.indexOf(id)
        if (idx < 0) playTracks(listOf(id)) else playTracks(context, idx)
    }

    fun togglePlay() {
        val cur = current
        if (cur == null) {
            if (queue.isNotEmpty()) playQueueIndex(0)
            else if (tracks.isNotEmpty()) playTracks(tracks.map { it.id }, 0, shuffle = true)
            return
        }
        if (isPlaying) {
            audio.pause(); isPlaying = false
        } else {
            audio.play(); isPlaying = true
        }
        syncMediaSession()
    }

    fun play() {
        if (current == null) { togglePlay(); return }
        if (!isPlaying) {
            audio.play(); isPlaying = true
            syncMediaSession()
        }
    }

    fun pause() {
        if (isPlaying) {
            audio.pause(); isPlaying = false
            syncMediaSession()
        }
    }

    fun stop() {
        if (current == null) return
        if (isPlaying) {
            audio.pause()
            isPlaying = false
        }
        seek(0)
        syncMediaSession()
    }

    private fun syncMediaSession() {
        platform.updateMediaSession(isPlaying, current)
        syncDiscord()
    }

    private var discordTrack: Track? = null
    private var discordLink: ShareLink? = null
    private var discordJob: Job? = null

    /** Publica en Discord la canción que suena; en pausa no se muestra nada. */
    private fun syncDiscord() {
        val t = current
        if (!settings.discord || t == null || !isPlaying) {
            // La búsqueda a medias se cancela y se repite al volver a sonar
            if (discordJob?.isActive == true) { discordJob?.cancel(); discordTrack = null }
            platform.setDiscord(settings.discord, null)
            return
        }
        if (t != discordTrack) {
            discordTrack = t
            discordLink = null
            discordJob?.cancel()
            discordJob = scope.launch {
                delay(800) // saltando canciones no se busca cada una
                discordLink = runCatching { platform.songLink(t) }.getOrNull() ?: return@launch
                if (!isActive) return@launch
                publishDiscord(t)
            }
        }
        publishDiscord(t)
    }

    private fun publishDiscord(t: Track) {
        if (!settings.discord || !isPlaying || current != t) return
        platform.setDiscord(true, Discord.presence(t, positionMs, durationMs, settings.playbackRate, nowMs(), discordLink, settings.discordButtons))
    }

    fun setDiscord(on: Boolean) {
        updateSettings { it.copy(discord = on) }
        syncDiscord()
    }

    fun setDiscordButtons(on: Boolean) {
        updateSettings { it.copy(discordButtons = on) }
        syncDiscord()
    }

    private var lastMediaCmdAt = 0L

    /** Un juego tapa por completo la ventana principal: no hace falta dibujarla. */
    var coveredByFullscreen by mutableStateOf(false); private set

    private fun applyFullscreenApp(state: Int) {
        val playing = settings.gameMode && state > 0
        fullscreenApp = state
        com.aoimelody.ui.theme.AoiLook.lowPower = playing || gaming
        coveredByFullscreen = settings.gameMode && state == 2
        platform.setLowPriority(playing || gaming)
        if (state > 0) {
            gamingEnd?.cancel()
            gamingEnd = null
            if (settings.gamingAuto && !gaming && !gamingDismissed && current != null) startGaming(auto = true)
        } else {
            gamingDismissed = false
            // Con margen: salir un momento del juego (Alt+Tab, una carga) no lo cierra
            if (gaming && gamingAuto && gamingEnd == null) gamingEnd = scope.launch { delay(GAMING_END_MS); stopGaming() }
        }
    }

    /** Modo Gaming: en vez de la ventana principal, una barra mínima encima del juego. */
    var gaming by mutableStateOf(false); private set
    /** La barra se escondió con el atajo; la música y los atajos siguen. */
    var gamingBarHidden by mutableStateOf(false); private set
    private var gamingAuto = false
    /** Se salió a mano con el juego delante: no se vuelve a abrir solo hasta la próxima vez. */
    private var gamingDismissed = false
    private var gamingEnd: Job? = null

    fun startGaming(auto: Boolean = false) {
        if (gaming) return
        gamingAuto = auto
        gamingBarHidden = false
        miniMode = false
        gaming = true
        platform.setGamingKeys(settings.gamingKeys)
        applyFullscreenApp(fullscreenApp)
    }

    fun stopGaming() {
        if (!gaming) return
        gaming = false
        gamingDismissed = fullscreenApp > 0
        platform.setGamingKeys(false)
        applyFullscreenApp(fullscreenApp)
    }

    fun setGamingKeys(on: Boolean) {
        updateSettings { it.copy(gamingKeys = on) }
        if (gaming) platform.setGamingKeys(on)
    }

    private var fullscreenApp = 0

    fun setGameMode(on: Boolean) {
        updateSettings { it.copy(gameMode = on) }
        applyFullscreenApp(fullscreenApp)
    }

    fun handleMediaCommand(cmd: MediaCommand) {
        // Mantener pulsado el atajo del volumen lo sigue moviendo
        when (cmd) {
            MediaCommand.VOLUME_UP -> { setVolume(settings.volume + 0.05f); return }
            MediaCommand.VOLUME_DOWN -> { setVolume(settings.volume - 0.05f); return }
            MediaCommand.GAMING_BAR -> { if (gaming) gamingBarHidden = !gamingBarHidden; return }
            else -> {}
        }
        val now = nowMs()
        if (now - lastMediaCmdAt < 250) return
        lastMediaCmdAt = now
        when (cmd) {
            MediaCommand.PLAY -> play()
            MediaCommand.PAUSE -> pause()
            MediaCommand.TOGGLE -> togglePlay()
            MediaCommand.STOP -> stop()
            MediaCommand.NEXT -> next()
            MediaCommand.PREVIOUS -> previous()
            else -> {}
        }
    }

    fun next() {
        when {
            queueIndex < queue.lastIndex -> playQueueIndex(queueIndex + 1)
            queue.isNotEmpty() && settings.repeat == RepeatMode.ALL -> playQueueIndex(0)
            queue.isNotEmpty() -> toast("🏁", "Fin de la cola", "Activa la repetición o añade más canciones", 0)
        }
    }

    fun previous() {
        if (positionMs > 3000 || queueIndex <= 0) seek(0) else playQueueIndex(queueIndex - 1)
    }

    fun seek(ms: Long) {
        val target = ms.coerceIn(0, (durationMs - 500).coerceAtLeast(0))
        audio.seekTo(target)
        positionMs = target
        syncDiscord()
    }

    fun seekBy(deltaMs: Long) { if (current != null) seek(positionMs + deltaMs) }

    fun setPlaybackRate(rate: Float) {
        val playbackRate = rate.coerceIn(0.5f, 2f)
        if (settings.playbackRate == playbackRate) return
        audio.setPlaybackRate(playbackRate)
        updateSettings { it.copy(playbackRate = playbackRate) }
        syncDiscord()
    }

    fun setVolume(v: Float) {
        val vol = v.coerceIn(0f, 1f)
        settings = settings.copy(volume = vol)
        if (muted && vol > 0f) muted = false
        audio.setVolume(if (muted) 0f else vol)
        save("settings")
    }

    fun toggleMute() {
        muted = !muted
        audio.setVolume(if (muted) 0f else settings.volume)
    }

    fun toggleShuffle() {
        val on = !settings.shuffle
        updateSettings { it.copy(shuffle = on) }
        val cur = queue.getOrNull(queueIndex)
        if (on) {
            originalQueue = queue.toList()
            val rest = queue.filterIndexed { i, _ -> i != queueIndex }.shuffled()
            queue.clear()
            if (cur != null) queue.add(cur)
            queue.addAll(rest)
            queueIndex = if (cur != null) 0 else -1
        } else {
            val orig = originalQueue
            if (orig != null) {
                queue.clear(); queue.addAll(orig)
                queueIndex = cur?.let { orig.indexOf(it) } ?: -1
            }
            originalQueue = null
        }
    }

    fun cycleRepeat() {
        val next = when (settings.repeat) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        updateSettings { it.copy(repeat = next) }
    }

    private fun handleEnded() {
        finalizeListening(true)
        val cur = current ?: return
        if (sleepAfterTrack) {
            sleepAfterTrack = false
            isPlaying = false
            positionMs = 0
            audio.load(cur.path, 0, false)
            syncMediaSession()
            toast("💤", "Temporizador", "おやすみなさい · Buenas noches", 1)
            return
        }
        when {
            settings.repeat == RepeatMode.ONE -> playQueueIndex(queueIndex)
            queueIndex < queue.lastIndex -> playQueueIndex(queueIndex + 1)
            settings.repeat == RepeatMode.ALL && queue.isNotEmpty() -> playQueueIndex(0)
            else -> {
                isPlaying = false
                positionMs = 0
                audio.load(cur.path, 0, false)
                syncMediaSession()
            }
        }
    }

    /** Registra la escucha de la pista actual (estadísticas + XP). */
    private fun finalizeListening(completed: Boolean) {
        val t = current ?: return
        val listened = liveListenedMs
        liveListenedMs = 0
        if (listened < 10_000 && !completed) return
        val counted = completed || listened >= 30_000 || (t.durationMs > 0 && listened >= t.durationMs / 2)
        val u = user[t.id] ?: TrackUser()
        val firstEver = u.playCount == 0
        events = events + PlayEvent(t.id, nowMs() - listened, listened, completed, t.artistName, t.albumName, t.genre, t.title)
        user[t.id] = u.copy(
            playCount = u.playCount + if (counted) 1 else 0,
            skipCount = u.skipCount + if (counted) 0 else 1,
            lastPlayed = nowMs(),
            listenedMs = u.listenedMs + listened,
        )
        var xp = 0
        if (completed) xp += 5
        if (firstEver && counted) xp += 10
        if (xp > 0) addXp(xp)
        save("events"); save("user")
        checkAchievements()
        checkMissions()
    }

    // ───────────────────────── Cola ─────────────────────────

    fun playNext(ids: List<String>) {
        if (ids.isEmpty()) return
        if (current == null) { playTracks(ids); return }
        queue.addAll((queueIndex + 1).coerceAtMost(queue.size), ids)
        toast("⏭️", "Se reproducirá a continuación", if (ids.size == 1) trackById[ids[0]]?.title ?: "" else "${ids.size} canciones")
    }

    fun addToQueue(ids: List<String>) {
        if (ids.isEmpty()) return
        if (current == null) { playTracks(ids); return }
        queue.addAll(ids)
        toast("➕", "Añadido a la cola", if (ids.size == 1) trackById[ids[0]]?.title ?: "" else "${ids.size} canciones")
    }

    fun removeTrackFromQueue(id: String) {
        val activeIndex = queueIndex
        val retained = queue.mapIndexedNotNull { index, queuedId ->
            queuedId.takeIf { queuedId != id || index == activeIndex }
        }
        val removedBeforeActive = queue.take(activeIndex.coerceAtLeast(0)).count { it == id }
        if (retained.size == queue.size) return
        queue.clear()
        queue.addAll(retained)
        if (activeIndex >= 0) queueIndex -= removedBeforeActive
        settings = settings.copy(lastQueue = queue.take(3000))
        save("settings")
    }

    fun removeFromQueue(index: Int) {
        if (index !in queue.indices || index == queueIndex) return
        queue.removeAt(index)
        if (index < queueIndex) queueIndex--
    }

    fun isHidden(id: String) = id in hiddenTrackIds

    fun setTrackHidden(id: String, hidden: Boolean) {
        if (id !in trackById) return
        if (hidden) {
            if (id !in hiddenTrackIds) hiddenTrackIds.add(id)
        } else {
            hiddenTrackIds.remove(id)
        }
        save("hidden-tracks")
        val track = trackById[id]
        toast("", if (hidden) "Canción oculta" else "Canción visible", track?.title.orEmpty())
    }

    fun saveTrackMetadata(track: Track) {
        scope.launch {
            persistTrackEdits(
                trackById[track.id] ?: return@launch,
                track,
                "Etiquetas guardadas",
                "No se pudieron guardar las etiquetas",
            )
        }
    }

    fun setTrackArtwork(trackId: String, artworkSource: String, isUrl: Boolean = false) {
        val track = trackById[trackId] ?: return
        scope.launch {
            try {
                val path = if (isUrl) withContext(Dispatchers.IO) { platform.downloadArtwork(artworkSource) } else artworkSource
                persistTrackEdits(track, track.copy(artPath = path), "Portada actualizada", "No se pudo cambiar la portada")
            } catch (e: Exception) {
                toastError("", "No se pudo cambiar la portada", e.message ?: "Comprueba que la imagen y el archivo sean compatibles", 2)
            }
        }
    }

    private suspend fun persistTrackEdits(original: Track, edited: Track, successMessage: String, errorTitle: String) {
        val wasCurrent = current?.id == original.id
        val wasPlaying = isPlaying
        val oldPosition = positionMs
        try {
            if (wasCurrent) {
                audio.stop()
                isPlaying = false
            }
            val updated = trackMetadataGate.withLock {
                withContext(Dispatchers.IO) { platform.writeTrackMetadata(edited) }
            }
            replaceLibrary(tracks.map { if (it.id == updated.id) updated else it })
            if (wasCurrent) {
                current = updated
                positionMs = oldPosition.coerceAtMost(updated.durationMs)
                audio.load(updated.path, positionMs, wasPlaying)
                isPlaying = wasPlaying
                syncMediaSession()
            }
            save("library")
            toast("", successMessage, updated.title)
            ui.dialog = null
        } catch (e: Exception) {
            if (wasCurrent) {
                try {
                    audio.load(original.path, oldPosition, wasPlaying)
                } catch (restoreError: Exception) {
                    e.addSuppressed(restoreError)
                }
                isPlaying = wasPlaying
            }
            val detail = e.suppressed.firstOrNull()?.message
            toastError("", errorTitle, detail ?: e.message ?: "Comprueba que el archivo sea compatible", 2)
        }
    }

    fun searchTrackArtwork(trackId: String, source: ImageSearchSource) {
        val track = trackById[trackId] ?: return
        try {
            platform.openImageSearch(
                track,
                source,
                onImageSelected = { imageUrl ->
                    scope.launch { setTrackArtwork(trackId, imageUrl, isUrl = true) }
                },
                onError = { message ->
                    scope.launch {
                        toastError("", "No se pudo iniciar WebView2", message, 2)
                    }
                },
            )
            ui.dialog = DialogState.PasteArtworkUrl(trackId, source)
        } catch (e: Exception) {
            toastError("", "No se pudo abrir la búsqueda de imágenes", e.message ?: "Comprueba la conexión o vuelve a intentarlo", 2)
        }
    }

    fun deleteTrackFromDevice(id: String) {
        val track = trackById[id] ?: return
        scope.launch {
            val wasCurrent = current?.id == id
            val wasPlaying = isPlaying
            val oldPosition = positionMs
            try {
                if (wasCurrent) {
                    audio.stop()
                    isPlaying = false
                }
                withContext(Dispatchers.IO) { platform.deleteTrack(track.path) }
                val activeIndex = queueIndex
                val retained = queue.mapIndexedNotNull { index, queuedId ->
                    queuedId.takeIf { queuedId != id || index == activeIndex && !wasCurrent }
                }
                val removedBeforeActive = queue.take(activeIndex.coerceAtLeast(0)).count { it == id }
                queue.clear()
                queue.addAll(retained)
                queueIndex = if (wasCurrent) -1 else (activeIndex - removedBeforeActive).coerceAtLeast(-1)
                if (wasCurrent) {
                    current = null
                    positionMs = 0
                    lyrics = LyricsState.None; lyricsDoc = null
                    syncMediaSession()
                }
                replaceLibrary(tracks.filterNot { it.id == id })
                hiddenTrackIds.remove(id)
                playlists.indices.forEach { index ->
                    playlists[index] = playlists[index].copy(trackIds = playlists[index].trackIds.filterNot { it == id })
                }
                save("library")
                save("hidden-tracks")
                save("playlists")
                settings = settings.copy(lastTrackId = current?.id, lastPositionMs = positionMs, lastQueue = queue.take(3000))
                save("settings")
                ui.dialog = null
                toast("", "Canción eliminada del dispositivo", track.title)
            } catch (e: Exception) {
                if (wasCurrent) {
                    audio.load(track.path, oldPosition, wasPlaying)
                    isPlaying = wasPlaying
                }
                toastError("", "No se pudo eliminar la canción", e.message ?: "Comprueba que el archivo no esté en uso", 2)
            }
        }
    }

    /** Abre en el navegador un reporte preparado; el usuario lo revisa y lo publica. */
    fun openSupport(topic: SupportTopic?) {
        val url = if (topic == null) Support.ISSUES else Support.url(topic, platform.systemName)
        runCatching { platform.openLink(url) }.onFailure {
            runCatching { platform.copyText(url) }
            toastError("", "No se pudo abrir el navegador", "El enlace está copiado: pégalo en tu navegador")
        }
    }

    fun shareCopyText(text: String) = sharing { platform.copyText(text); toast("", "Enlace copiado", "Pégalo en un chat o donde quieras compartirla.") }

    fun shareCopyImage(image: () -> ByteArray) = sharing {
        val png = withContext(Dispatchers.Default) { image() }
        platform.copyImage(png)
        toast("", "Imagen copiada", "Pégala con Ctrl+V en un chat o publicación.")
    }

    fun shareSaveImage(track: Track, image: () -> ByteArray) = sharing {
        val png = withContext(Dispatchers.Default) { image() }
        if (platform.saveImage("${Share.title(track)}.png", png)) toast("", "Imagen guardada", Share.title(track))
    }

    /** Dibujar la tarjeta tarda unas décimas de segundo: se hace fuera del hilo de la interfaz y de una en una. */
    private fun sharing(action: suspend () -> Unit) {
        if (shareJob?.isActive == true) return
        shareJob = scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toastError("", "No se pudo compartir la canción", e.message ?: "Inténtalo de nuevo", 2)
            }
        }
    }

    private var shareJob: Job? = null

    fun searchYouTube(track: Track) {
        try {
            platform.searchYouTube(track)
        } catch (e: Exception) {
            toastError("", "No se pudo abrir YouTube", e.message ?: "Comprueba la conexión o el navegador", 2)
        }
    }

    fun moveInQueue(from: Int, to: Int) {
        if (from !in queue.indices || to !in queue.indices || from == to) return
        val item = queue.removeAt(from)
        queue.add(to, item)
        queueIndex = when (queueIndex) {
            from -> to
            in (minOf(from, to))..(maxOf(from, to)) -> if (from < to) queueIndex - 1 else queueIndex + 1
            else -> queueIndex
        }
    }

    /** Baraja la cola: la canción actual pasa al puesto 1 y el resto se reordena al azar. */
    fun shuffleQueue() {
        if (queue.size < 2) return
        val cur = queue.getOrNull(queueIndex)
        val rest = queue.filterIndexed { i, _ -> i != queueIndex }.shuffled()
        queue.clear()
        if (cur != null) queue.add(cur)
        queue.addAll(rest)
        queueIndex = if (cur != null) 0 else -1
        toast("🎲", "Cola barajada", "${queue.size} canciones", 0)
    }

    /** Vacía la cola por completo y detiene la reproducción. */
    fun clearQueue() {
        finalizeListening(false)
        audio.stop()
        queue.clear()
        originalQueue = null
        queueIndex = -1
        current = null
        isPlaying = false
        positionMs = 0
        liveListenedMs = 0
        lyrics = LyricsState.None; lyricsDoc = null
        syncMediaSession()
        settings = settings.copy(lastTrackId = null, lastPositionMs = 0, lastQueue = emptyList())
        save("settings")
    }

    // ───────────────────────── Temporizador ─────────────────────────

    fun setSleepTimer(minutes: Int?) {
        sleepAfterTrack = false
        sleepAt = minutes?.let { nowMs() + it * 60_000L }
        if (minutes != null) toast("🌙", "Temporizador activado", "La música se pausará en $minutes min", 0)
    }

    fun sleepAtEndOfTrack() {
        sleepAt = null
        sleepAfterTrack = true
        toast("🌙", "Temporizador activado", "Se pausará al terminar esta canción", 0)
    }

    // ───────────────────────── Ecualizador ─────────────────────────

    fun setEqEnabled(on: Boolean) {
        updateSettings { it.copy(eqEnabled = on) }
        if (on) bumpCounter("eq")
        applyAudioSettings()
    }

    fun setEqBand(band: Int, db: Float) {
        val gains = settings.eqGains.toMutableList().also { it[band] = db.coerceIn(-12f, 12f) }
        updateSettings { it.copy(eqGains = gains, eqPreset = "Personalizado", eqEnabled = true) }
        applyAudioSettings()
    }

    fun setPreamp(db: Float) {
        updateSettings { it.copy(eqPreamp = db.coerceIn(-12f, 12f)) }
        applyAudioSettings()
    }

    fun applyEqPreset(name: String) {
        val p = EqPresets.presets.firstOrNull { it.first == name } ?: return
        updateSettings { it.copy(eqGains = p.second, eqPreset = name, eqEnabled = true) }
        bumpCounter("eq")
        applyAudioSettings()
    }

    // ───────────────────────── Biblioteca ─────────────────────────

    fun addFolder() {
        val f = platform.pickFolder() ?: return
        addFolderPath(f)
    }

    fun addFolderPath(f: String) {
        if (settings.folders.none { it.equals(f, ignoreCase = true) }) updateSettings { it.copy(folders = it.folders + f) }
        rescan()
    }

    fun removeFolder(f: String) {
        updateSettings { it.copy(folders = it.folders - f) }
        replaceLibrary(tracks.filterNot { it.id.startsWith(f) })
        save("library")
    }

    fun rescan() {
        if (scanning) return
        if (settings.folders.isEmpty()) return
        scanning = true
        scanDone = 0; scanTotal = 0; scanCurrent = ""
        scope.launch {
            val known = trackById
            val result = runCatching {
                withContext(Dispatchers.Default) {
                    platform.scanLibrary(settings.folders, known) { d, t, c -> scanDone = d; scanTotal = t; scanCurrent = c }
                }
            }.getOrElse { emptyList() }
            val loose = tracks.filter { t -> settings.folders.none { t.id.startsWith(it) } }
            val before = tracks.size
            replaceLibrary((result + loose).distinctBy { it.id })
            scanning = false
            save("library")
            val diff = tracks.size - before
            toast("📚", "Biblioteca actualizada", "${tracks.size} canciones" + if (diff > 0) " · +$diff nuevas" else "", 0)
            checkAchievements()
        }
    }

    /** Abre archivos o carpetas (arrastrar y soltar / línea de comandos). */
    fun openPaths(paths: List<String>, play: Boolean = true) {
        if (paths.isEmpty()) return
        val dirs = paths.filter { platform.isDirectory(it) }
        val files = paths - dirs.toSet()
        if (dirs.isNotEmpty()) {
            updateSettings { s -> s.copy(folders = (s.folders + dirs).distinct()) }
            rescan()
        }
        if (files.isEmpty()) return
        scope.launch {
            val read = withContext(Dispatchers.Default) { platform.readPaths(files) }
            if (read.isEmpty()) return@launch
            replaceLibrary((tracks + read).distinctBy { it.id })
            save("library")
            if (play) playTracks(read.map { it.id }) else addToQueue(read.map { it.id })
        }
    }

    fun addFilesDialog() {
        val files = platform.pickAudioFiles()
        if (files.isNotEmpty()) openPaths(files)
    }

    // ───────────────────────── Favoritos y valoración ─────────────────────────

    fun isFavorite(id: String) = user[id]?.favorite == true

    fun toggleFavorite(id: String) {
        val u = user[id] ?: TrackUser()
        val fav = !u.favorite
        user[id] = u.copy(favorite = fav)
        if (fav) {
            bumpCounter("fav:${dateKey()}")
            addXp(2)
        }
        save("user")
        checkMissions()
        checkAchievements()
    }

    fun setRating(id: String, stars: Int) {
        val u = user[id] ?: TrackUser()
        user[id] = u.copy(rating = if (u.rating == stars) 0 else stars)
        save("user")
        checkAchievements()
    }

    // ───────────────────────── Playlists ─────────────────────────

    fun createPlaylist(name: String, emoji: String = "🎵", ids: List<String> = emptyList(), coverPath: String = "", coverIcon: String = ""): Playlist {
        val p = Playlist("pl" + nowMs().toString(36) + (0..999).random(), name.ifBlank { "Nueva playlist" }, ids, nowMs(), emoji, coverPath, coverIcon)
        playlists.add(p)
        save("playlists")
        toast(emoji, "Playlist creada", p.name)
        checkAchievements()
        return p
    }

    fun renamePlaylist(id: String, name: String, emoji: String, coverPath: String? = null, coverIcon: String? = null) {
        val i = playlists.indexOfFirst { it.id == id }
        if (i >= 0) {
            val p = playlists[i]
            playlists[i] = p.copy(name = name, emoji = emoji, coverPath = coverPath ?: p.coverPath, coverIcon = coverIcon ?: p.coverIcon)
            save("playlists")
        }
    }

    fun deletePlaylist(id: String) {
        playlists.removeAll { it.id == id }
        save("playlists")
    }

    fun addToPlaylist(id: String, ids: List<String>) {
        val i = playlists.indexOfFirst { it.id == id }
        if (i < 0) return
        val p = playlists[i]
        val newIds = ids.filter { it !in p.trackIds }
        playlists[i] = p.copy(trackIds = p.trackIds + newIds)
        save("playlists")
        toast(p.emoji, "Añadido a ${p.name}", if (newIds.size == 1) trackById[newIds[0]]?.title ?: "" else "${newIds.size} canciones")
    }

    fun removeFromPlaylist(id: String, index: Int) {
        val i = playlists.indexOfFirst { it.id == id }
        if (i < 0) return
        val p = playlists[i]
        if (index !in p.trackIds.indices) return
        playlists[i] = p.copy(trackIds = p.trackIds.toMutableList().also { it.removeAt(index) })
        save("playlists")
    }

    fun movePlaylistItem(id: String, from: Int, to: Int) {
        val i = playlists.indexOfFirst { it.id == id }
        if (i < 0) return
        val list = playlists[i].trackIds.toMutableList()
        if (from !in list.indices || to !in list.indices) return
        list.add(to, list.removeAt(from))
        playlists[i] = playlists[i].copy(trackIds = list)
        save("playlists")
    }

    fun exportPlaylist(name: String, ids: List<String>) {
        val sb = StringBuilder("#EXTM3U\n")
        for (id in ids) {
            val t = trackById[id] ?: continue
            sb.append("#EXTINF:").append(t.durationMs / 1000).append(',').append(t.artistName).append(" - ").append(t.title).append('\n')
            sb.append(t.path).append('\n')
        }
        if (platform.saveTextFile("$name.m3u8", sb.toString())) toast("💾", "Playlist exportada", name)
    }

    fun importPlaylist() {
        val (name, paths) = platform.importM3u() ?: return
        scope.launch {
            val missing = paths.filter { it !in trackById }
            if (missing.isNotEmpty()) {
                val read = withContext(Dispatchers.Default) { platform.readPaths(missing) }
                replaceLibrary((tracks + read).distinctBy { it.id })
                save("library")
            }
            val ids = paths.filter { it in trackById }
            createPlaylist(name, "📥", ids)
        }
    }

    fun smartTracks(s: SmartList): List<Track> = when (s) {
        SmartList.FAVORITES -> visibleTracks.filter { user[it.id]?.favorite == true }
        SmartList.MOST_PLAYED -> visibleTracks.filter { (user[it.id]?.playCount ?: 0) > 0 }.sortedByDescending { user[it.id]?.playCount ?: 0 }.take(100)
        SmartList.RECENT -> visibleTracks.filter { (user[it.id]?.lastPlayed ?: 0) > 0 }.sortedByDescending { user[it.id]?.lastPlayed ?: 0 }.take(100)
        SmartList.ADDED -> visibleTracks.sortedByDescending { it.addedAt }.take(100)
        SmartList.NEVER -> visibleTracks.filter { (user[it.id]?.playCount ?: 0) == 0 }
        SmartList.TOP_RATED -> visibleTracks.filter { (user[it.id]?.rating ?: 0) >= 4 }.sortedByDescending { user[it.id]?.rating ?: 0 }
    }

    // ───────────────────────── Letras ─────────────────────────

    private fun showLyrics(doc: LyricsDoc?, notFound: String? = null) {
        lyricsDoc = doc
        lyrics = when {
            doc == null || doc.text.isBlank() -> if (notFound != null) LyricsState.NotFound(notFound) else LyricsState.None
            else -> Lrc.parse(doc.text)?.let { LyricsState.Synced(it) } ?: LyricsState.Plain(Lrc.stripTags(doc.text))
        }
    }

    /**
     * 1) .lrc local con el mismo nombre (o la versión guardada por el usuario, incrustada o en caché)
     * 2) si no hay, API de letras con artista + canción  3) se guarda en caché  4) se muestra sincronizada.
     */
    private fun loadLyrics(t: Track) {
        lyricsJob?.cancel()
        lyrics = LyricsState.Loading
        lyricsDoc = null
        lyricsJob = scope.launch {
            val local = runCatching { withContext(Dispatchers.Default) { platform.readLyrics(t) } }.getOrNull()
            if (local != null || !settings.lyricsAutoSearch) { showLyrics(local); return@launch }
            val web = runCatching { withContext(Dispatchers.Default) { platform.fetchOnlineLyrics(t) } }
            if (current?.id != t.id) return@launch
            showLyrics(web.getOrNull(), if (web.isFailure) "Sin letra local y sin conexión para buscarla en la web." else "No hay letra local y ninguna API la tiene.")
        }
    }

    /** Recargar de la web: descarta la versión guardada y vuelve a descargar la mejor coincidencia. */
    fun fetchOnlineLyrics() {
        val t = current ?: return
        lyricsJob?.cancel()
        lyrics = LyricsState.Loading
        lyricsJob = scope.launch {
            runCatching { platform.saveUserLyrics(t, null, null) }
            val result = runCatching { withContext(Dispatchers.Default) { platform.fetchOnlineLyrics(t) } }
            if (current?.id != t.id) return@launch
            result.fold(
                onSuccess = { doc ->
                    showLyrics(doc, "Ninguna API tiene letra para esta canción.")
                    noteLyricsViewed()
                },
                onFailure = { showLyrics(null, "No se pudo conectar con las APIs de letras. Comprueba tu conexión.") },
            )
        }
    }

    suspend fun searchLyrics(title: String, artist: String): List<LyricsCandidate> {
        val t = current
        return withContext(Dispatchers.Default) { platform.searchLyrics(title, artist, t?.album ?: "", t?.durationMs ?: 0L) }
    }

    /** Guarda una letra editada o elegida para la canción actual; tiene prioridad sobre las demás. */
    fun saveLyrics(text: String, provider: String? = null) {
        val t = current ?: return
        scope.launch {
            runCatching { platform.saveUserLyrics(t, text, provider) }
                .onFailure { toastError("", "No se pudo guardar la letra", it.message ?: ""); return@launch }
            if (current?.id == t.id) showLyrics(LyricsDoc(text, LyricsSource.USER, provider))
        }
    }

    /** Quita la versión guardada por el usuario y vuelve a la letra automática. */
    fun resetLyrics() {
        val t = current ?: return
        scope.launch {
            runCatching { platform.saveUserLyrics(t, null, null) }
            loadLyrics(t)
        }
    }

    /** Líneas de la letra actual tal como se muestran (sincronizada o no). */
    fun lyricLines(): List<String> = when (val l = lyrics) {
        is LyricsState.Synced -> l.lines.map { it.text }
        is LyricsState.Plain -> l.text.lines()
        else -> emptyList()
    }

    /** Calcula lo que falte de las capas activas (romaji/lectura sin conexión, traducción por internet). */
    fun ensureLyricsLayers(lines: List<String>, retry: Boolean = false) {
        if (lines.isEmpty()) return
        val key = lines.hashCode()
        if (lyricsLayers.key != key) lyricsLayers = LyricsLayers(key)
        val cur = lyricsLayers
        val s = settings
        val wantReading = (s.lyricsShowRomaji || s.lyricsShowKana) && Transliteration.canRomanize(lines)
        if (wantReading && cur.romaji == null && !cur.readingBusy) {
            lyricsLayers = cur.copy(readingBusy = true)
            scope.launch {
                val r = runCatching { withContext(Dispatchers.Default) { Transliteration.layers(lines) { platform.tokenizeJapanese(it) } } }.getOrNull()
                if (lyricsLayers.key == key) lyricsLayers = lyricsLayers.copy(romaji = r?.first ?: lines, kana = r?.second ?: lines, readingBusy = false)
            }
        }
        val lang = s.lyricsTranslateTo
        val stale = lyricsLayers.translationLang != lang
        val failed = lyricsLayers.translationError != null && lyricsLayers.translationLang == lang
        if (s.lyricsShowTranslation && !lyricsLayers.translating && (stale || (failed && retry))) {
            lyricsLayers = lyricsLayers.copy(translating = true, translationError = null, translationLang = lang, translation = null)
            scope.launch {
                val r = runCatching { platform.translateLines(lines, lang) }
                if (lyricsLayers.key != key || lyricsLayers.translationLang != lang) return@launch
                lyricsLayers = r.fold(
                    onSuccess = {
                        bumpCounter("translate")
                        checkAchievements()
                        lyricsLayers.copy(translation = it, translating = false)
                    },
                    onFailure = { e ->
                        val msg = if (e is TranslationLimitException) "Los servicios de traducción han limitado las peticiones. Prueba más tarde."
                        else "No se pudo traducir. Comprueba tu conexión."
                        lyricsLayers.copy(translating = false, translationError = msg)
                    },
                )
            }
        }
    }

    fun loadLyricsFromFile() {
        val path = platform.pickLyricsFile() ?: return
        scope.launch {
            val text = platform.readTextFile(path)
            if (text.isNullOrBlank()) { toastError("", "No se pudo leer la letra", "El archivo está vacío o no es de texto."); return@launch }
            saveLyrics(text)
            toast("", "Letra cargada", path.substringAfterLast('\\').substringAfterLast('/'))
        }
    }

    fun noteLyricsViewed() {
        val t = current ?: return
        if (lyrics is LyricsState.Synced && lyricsCountedFor != t.id) {
            lyricsCountedFor = t.id
            bumpCounter("lyrics")
            checkAchievements()
        }
    }

    fun noteMiniUsed() { bumpCounter("mini"); checkAchievements() }

    // ───────────────────────── Gamificación ─────────────────────────

    val levelInfo: LevelInfo get() = Levels.info(profile.xp)

    fun setTheme(id: String) {
        if (settings.themeId == id) return
        updateSettings { it.copy(themeId = id, accentHue = -1f) }
        bumpCounter("theme")
        checkAchievements()
    }

    private fun bumpCounter(key: String, by: Long = 1) {
        val c = profile.counters.toMutableMap()
        c[key] = (c[key] ?: 0L) + by
        profile = profile.copy(counters = c)
        save("profile")
    }

    fun addXp(amount: Int) {
        if (amount <= 0) return
        val before = Levels.info(profile.xp).level
        profile = profile.copy(xp = profile.xp + amount)
        val after = Levels.info(profile.xp).level
        if (after > before) {
            notifyAccessories(before, profile.unlocked.keys)
            val t = Levels.title(after)
            toast("🎉", "Nivel $after alcanzado", "${t.emoji} ${t.jp} · ${t.es}", 1, art = "rank/${t.minLevel}")
            Themes.all.filter { it.unlockLevel in (before + 1)..after }.forEach {
                toast("青", "Tema desbloqueado", "${it.name} · ${it.jp}", 2)
            }
            checkAchievements()
            pet.celebrate()
        }
        save("profile")
    }

    private var checkingAchievements = false

    fun checkAchievements() {
        if (checkingAchievements) return
        checkingAchievements = true
        try {
            val ctx = Achievements.build(events, user, playlists.size, tracks.size, profile)
            val achBefore = profile.unlocked.keys.toSet()
            for (a in Achievements.all) {
                if (a.id in profile.unlocked) continue
                if (a.progress(ctx) >= a.target) {
                    profile = profile.copy(unlocked = profile.unlocked + (a.id to nowMs()))
                    pet.celebrate()
                    toast(a.emoji, "Logro desbloqueado · ${a.tier.label}", "${a.title} (+${a.xp} XP)", 1, art = "achievement/${a.id}")
                    addXp(a.xp)
                }
            }
            if (profile.unlocked.size != achBefore.size) notifyAccessories(levelInfo.level, achBefore) // los de nivel ya los avisó addXp
            save("profile")
        } finally {
            checkingAchievements = false
        }
    }

    fun missions(): List<MissionProgress> {
        liveListenedStep // lo que observa la interfaz
        return Missions.progress(events, profile, liveListenedMs)
    }

    fun checkMissions() {
        val key = dateKey()
        val before = profile
        if (profile.missionsDate != key) profile = profile.copy(missionsDate = key, missionsDone = emptyList())
        for (mp in missions()) {
            if (mp.done && mp.mission.id !in profile.missionsDone) {
                profile = profile.copy(missionsDone = profile.missionsDone + mp.mission.id)
                toast(mp.mission.emoji, "Misión diaria completada", "${mp.mission.text} (+${mp.mission.xp} XP)", 2)
                addXp(mp.mission.xp)
            }
        }
        if (profile !== before) save("profile")
    }

    fun todayListenedMs(): Long {
        val d = today()
        liveListenedStep // lo que observa la interfaz
        // Se pide en cada redibujo de Inicio; convertir miles de fechas cada vez se nota en equipos lentos
        val log = events
        val saved = todaySum?.takeIf { it.log === log && it.day == d }
            ?: TodaySum(log, d, log.filter { localDate(it.at) == d }.sumOf { it.listenedMs }).also { todaySum = it }
        return saved.ms + liveListenedMs
    }

    private class TodaySum(val log: List<PlayEvent>, val day: LocalDate, val ms: Long)
    private var todaySum: TodaySum? = null

    fun resetStats() {
        events = emptyList()
        user.keys.toList().forEach { k -> user[k] = user[k]!!.copy(playCount = 0, skipCount = 0, lastPlayed = 0, listenedMs = 0) }
        save("events"); save("user")
        toast("🧹", "Estadísticas reiniciadas", "Tu nivel y logros se conservan")
    }

    // ───────────────────────── Descargas (yt-dlp) ─────────────────────────

    private fun refreshDownloader() {
        ytdlpInstalled = platform.downloader.isToolInstalled()
        hasCookies = platform.downloader.hasCookies()
        if (ytdlpInstalled) scope.launch { ytdlpVersion = platform.downloader.toolVersion() } else ytdlpVersion = null
    }

    fun installYtdlp() {
        if (ytdlpBusy) return
        ytdlpBusy = true; ytdlpProgress = 0f
        scope.launch {
            val r = platform.downloader.installTool { ytdlpProgress = it }
            ytdlpBusy = false
            r.onSuccess { refreshDownloader(); toast("⬇️", "yt-dlp instalado", "Versión $it") }
                .onFailure { toastError("⚠️", "No se pudo instalar yt-dlp", it.message ?: "", 2) }
        }
    }

    fun updateYtdlp() {
        if (ytdlpBusy) return
        ytdlpBusy = true; ytdlpProgress = 0f
        scope.launch {
            val r = platform.downloader.updateTool()
            ytdlpBusy = false
            r.onSuccess { ytdlpVersion = it; toast("🔄", "yt-dlp al día", "Versión $it") }
                .onFailure { toastError("⚠️", "No se pudo actualizar yt-dlp", it.message ?: "", 2) }
        }
    }

    fun importCookies() {
        when (platform.downloader.importCookies()) {
            true -> { hasCookies = true; toast("🔐", "Cookies cargadas", "Ya puedes descargar") }
            false -> toastError("⚠️", "Archivo no válido", "No parece un cookies.txt en formato Netscape", 2)
            null -> Unit
        }
    }

    fun removeCookies() {
        platform.downloader.removeCookies()
        hasCookies = false
    }

    /** Devuelve un mensaje de error para mostrar en la interfaz, o null si todo salió bien. */
    fun enqueueDownloads(raw: String, format: DownloadFormat, folder: String, playlist: Boolean): String? {
        if (!ytdlpInstalled) return "Primero descarga yt-dlp."
        if (!hasCookies) return "Carga tu archivo cookies.txt para poder descargar."
        if (folder.isBlank()) return "Elige una carpeta de destino."
        val urls = raw.split(Regex("\\s+")).map { it.trim() }.filter { it.startsWith("http://") || it.startsWith("https://") }.distinct()
        if (urls.isEmpty()) return "Pega al menos un enlace que empiece por http:// o https://."
        if (urls.size > 50) return "Máximo 50 enlaces por vez."
        urls.forEach { url ->
            val item = DownloadItem(
                id = "${nowMs()}-${++downloadSeq}", url = url, format = format.id, folder = folder,
                playlist = playlist, createdAt = nowMs(),
            )
            downloads.add(0, item)
            startDownloadJob(item.id)
        }
        save("downloads")
        return null
    }

    private fun patchDownload(id: String, persist: Boolean = false, transform: (DownloadItem) -> DownloadItem) {
        val i = downloads.indexOfFirst { it.id == id }
        if (i < 0) return
        downloads[i] = transform(downloads[i])
        if (persist) save("downloads")
    }

    private fun startDownloadJob(id: String) {
        val job = scope.launch {
            try {
                downloadGate.withLock {
                    val item = downloads.firstOrNull { it.id == id } ?: return@withLock
                    patchDownload(id, persist = true) { it.copy(status = DownloadStatus.DOWNLOADING, progress = 0f, error = null, speed = "", eta = "") }
                    toast("⬇️", "Descarga iniciada", item.url)
                    val req = DownloadRequest(item.url, DownloadFormat.byId(item.format), item.folder, item.playlist)
                    val result = platform.downloader.download(req) { ev -> scope.launch { onDownloadEvent(id, ev) } }
                    if (id in cancelRequested) throw CancellationException("cancelada por el usuario")
                    result.onSuccess { files -> finishDownload(id, files) }
                        .onFailure { e -> failDownload(id, e.message ?: "Error desconocido") }
                }
            } catch (e: CancellationException) {
                patchDownload(id, persist = true) { it.copy(status = DownloadStatus.CANCELLED, speed = "", eta = "", finishedAt = nowMs()) }
                throw e
            } finally {
                cancelRequested.remove(id)
                downloadJobs.remove(id)
            }
        }
        downloadJobs[id] = job
    }

    private fun onDownloadEvent(id: String, ev: DownloadEvent) {
        patchDownload(id) { d ->
            if (!d.active) d else when (ev) {
                is DownloadEvent.Title -> d.copy(title = ev.title, itemIndex = ev.index, itemCount = ev.count)
                is DownloadEvent.Progress -> d.copy(status = DownloadStatus.DOWNLOADING, progress = ev.fraction, speed = ev.speed, eta = ev.eta)
                DownloadEvent.Processing -> d.copy(status = DownloadStatus.PROCESSING, progress = 1f, speed = "", eta = "")
                is DownloadEvent.Output -> d.copy(filePath = ev.path)
            }
        }
    }

    /**
     * Descargas guardadas antes de forzar UTF-8: en el título y la ruta los acentos salen como «�»
     * y los caracteres que no existen en cp1252 (japonés, «｜»…) desaparecen. Buscamos en la carpeta
     * el archivo real comparando el «esqueleto ASCII» del nombre (sin no-ASCII ni espacios).
     */
    private fun repairGarbled(d: DownloadItem): DownloadItem {
        val bad = '\uFFFD'
        val fp = d.filePath
        if (bad !in d.title && (fp == null || bad !in fp)) return d
        return runCatching {
            fun skeleton(s: String) = s.filter { it.code < 128 && !it.isWhitespace() }.lowercase()
            val known = fp?.let { java.io.File(it) }
            if (known != null && known.exists()) return@runCatching d.copy(title = known.nameWithoutExtension)
            val dir = known?.parentFile ?: java.io.File(d.folder)
            val target = skeleton(known?.nameWithoutExtension ?: d.title)
            val ext = known?.extension
            if (target.length < 4) return@runCatching d
            val match = dir.listFiles()?.firstOrNull {
                it.isFile && (ext == null || it.extension.equals(ext, ignoreCase = true)) && skeleton(it.nameWithoutExtension) == target
            } ?: return@runCatching d
            d.copy(filePath = match.absolutePath, title = match.nameWithoutExtension)
        }.getOrDefault(d)
    }

    private suspend fun finishDownload(id: String, files: List<String>) {
        patchDownload(id, persist = true) {
            it.copy(
                status = DownloadStatus.DONE, progress = 1f, speed = "", eta = "", finishedAt = nowMs(),
                filePath = files.lastOrNull() ?: it.filePath,
                title = it.title.ifBlank { files.lastOrNull()?.let { f -> java.io.File(f).nameWithoutExtension } ?: it.url },
            )
        }
        val d = downloads.firstOrNull { it.id == id }
        val label = d?.title?.ifBlank { d.url } ?: ""
        toast("✅", "Descarga completada", label)
        systemNotifier?.invoke("Descarga completada", label)
        // Añadir a la biblioteca solo lo que cayó en una carpeta ya registrada.
        val inLibrary = files.filter { f -> settings.folders.any { f.startsWith(it, ignoreCase = true) } }
        if (inLibrary.isNotEmpty()) {
            val read = withContext(Dispatchers.Default) { platform.readPaths(inLibrary) }
            if (read.isNotEmpty()) {
                replaceLibrary((tracks.filterNot { t -> read.any { it.id == t.id } } + read).distinctBy { it.id })
                save("library")
            }
        } else if (files.isEmpty()) rescan()
    }

    private fun failDownload(id: String, message: String) {
        patchDownload(id, persist = true) { it.copy(status = DownloadStatus.ERROR, error = message, speed = "", eta = "", finishedAt = nowMs()) }
        toastError("⚠️", "Falló la descarga", message, 2)
        systemNotifier?.invoke("Falló la descarga", message)
    }

    fun cancelDownload(id: String) {
        val job = downloadJobs[id] ?: return
        cancelRequested.add(id)
        job.cancel()
    }

    fun retryDownload(id: String) {
        val d = downloads.firstOrNull { it.id == id } ?: return
        if (d.active) return
        patchDownload(id, persist = true) { it.copy(status = DownloadStatus.QUEUED, progress = 0f, error = null, speed = "", eta = "", finishedAt = 0) }
        startDownloadJob(id)
    }

    fun removeDownload(id: String) {
        cancelDownload(id)
        downloads.removeAll { it.id == id }
        save("downloads")
    }

    fun clearFinishedDownloads() {
        downloads.removeAll { !it.active }
        save("downloads")
    }

    // ───────────────────────── Toasts ─────────────────────────

    fun toast(emoji: String, title: String, message: String, accent: Int = 0, art: String? = null) {
        if (settings.notifications) showToast(emoji, title, message, accent, art)
    }

    /** Algo que pidió el usuario no se pudo hacer: se avisa aunque las notificaciones estén apagadas. */
    fun toastError(emoji: String, title: String, message: String, accent: Int = 2) = showToast(emoji, title, message, accent, null)

    fun setNotifications(on: Boolean) {
        updateSettings { it.copy(notifications = on) }
        if (!on) toasts.clear()
    }

    private fun showToast(emoji: String, title: String, message: String, accent: Int, art: String?) {
        val t = Toast(++toastSeq, emoji, title, message, accent, art)
        toasts.add(t)
        while (toasts.size > 4) toasts.removeAt(0)
        scope.launch {
            delay(4800)
            toasts.remove(t)
        }
    }

    // ───────────────────────── Atajos de teclado ─────────────────────────

    fun handleKey(e: KeyEvent): Boolean {
        if (e.type != KeyEventType.KeyDown) return false
        val ctrl = e.isCtrlPressed
        if (!ctrl && ui.textFocused) {
            if (e.key == Key.Escape) { ui.back(); return true }
            return false
        }
        when {
            ctrl && e.key == Key.F -> { ui.go(Screen.Search); runCatching { ui.searchFocus.requestFocus() }; return true }
            ctrl && e.key == Key.DirectionRight -> { next(); return true }
            ctrl && e.key == Key.DirectionLeft -> { previous(); return true }
            ctrl && e.key == Key.DirectionUp -> { setVolume(settings.volume + 0.05f); return true }
            ctrl && e.key == Key.DirectionDown -> { setVolume(settings.volume - 0.05f); return true }
            ctrl && e.key == Key.S -> { toggleShuffle(); return true }
            ctrl && e.key == Key.R -> { cycleRepeat(); return true }
            ctrl && e.key == Key.L -> { if (ui.nowPlayingOpen) ui.toggleNowPanel(RightPanel.Lyrics) else ui.togglePanel(RightPanel.Lyrics); return true }
            ctrl && e.key == Key.Q -> { if (ui.nowPlayingOpen) ui.toggleNowPanel(RightPanel.Queue) else ui.togglePanel(RightPanel.Queue); return true }
            ctrl && e.key == Key.E -> { ui.eqOpen = !ui.eqOpen; return true }
            ctrl && e.key == Key.M -> { miniMode = !miniMode; if (miniMode) noteMiniUsed(); return true }
            ctrl && e.key == Key.G -> { startGaming(); return true }
            ctrl && e.key == Key.D -> { current?.let { toggleFavorite(it.id) }; return true }
            ctrl && e.isShiftPressed && e.key == Key.N -> { ui.dialog = DialogState.NewPlaylist(); return true }
            ctrl && e.key == Key.O -> { addFilesDialog(); return true }
            e.key == Key.Spacebar -> { togglePlay(); return true }
            e.key == Key.MediaPlayPause -> { handleMediaCommand(MediaCommand.TOGGLE); return true }
            e.key == Key.MediaPlay -> { handleMediaCommand(MediaCommand.PLAY); return true }
            e.key == Key.MediaPause -> { handleMediaCommand(MediaCommand.PAUSE); return true }
            e.key == Key.MediaStop -> { handleMediaCommand(MediaCommand.STOP); return true }
            e.key == Key.MediaNext -> { handleMediaCommand(MediaCommand.NEXT); return true }
            e.key == Key.MediaPrevious -> { handleMediaCommand(MediaCommand.PREVIOUS); return true }
            e.key == Key.DirectionRight -> { seekBy(5000); return true }
            e.key == Key.DirectionLeft -> { seekBy(-5000); return true }
            e.key == Key.F11 -> { ui.nowPlayingOpen = !ui.nowPlayingOpen; return true }
            e.key == Key.Escape -> { if (ui.dialog != null) ui.dialog = null else if (ui.eqOpen) ui.eqOpen = false else ui.back(); return true }
        }
        return false
    }
}
