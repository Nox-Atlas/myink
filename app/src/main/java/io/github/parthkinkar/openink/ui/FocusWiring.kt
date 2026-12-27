package io.github.parthkinkar.openink.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import io.github.parthkinkar.openink.OpeninkApp
import io.github.parthkinkar.openink.focus.FocusManager
import io.github.parthkinkar.openink.focus.FocusPhaseKind
import io.github.parthkinkar.openink.focus.FocusRun
import io.github.parthkinkar.openink.focus.FocusSettings
import io.github.parthkinkar.openink.focus.FocusMix
import io.github.parthkinkar.openink.focus.FocusSoundLibrary
import io.github.parthkinkar.openink.focus.GeneratedSound
import io.github.parthkinkar.openink.focus.NatureSound
import io.github.parthkinkar.openink.focus.OwnSound
import io.github.parthkinkar.openink.focus.FocusState
import io.github.parthkinkar.openink.storage.TaskStore
import kotlinx.coroutines.delay

/*
 * Wiring of the focus timer UI (FocusUi.kt) to [FocusManager]. The clock ticks only inside
 * [FocusScope], so a running timer recomposes just the chip / strip / card, not whole screens.
 */

/** Focus sessions per task, for the "3 ×" on task rows; empty while "Link sessions to tasks" is off. */
val LocalFocusCounts = staticCompositionLocalOf<Map<String, Int>> { emptyMap() }

private fun FocusPhaseKind.ui() = when (this) {
    FocusPhaseKind.FOCUS -> FocusPhase.FOCUS
    FocusPhaseKind.SHORT_BREAK -> FocusPhase.SHORT_BREAK
    FocusPhaseKind.LONG_BREAK -> FocusPhase.LONG_BREAK
}

private fun FocusPhase.kind() = when (this) {
    FocusPhase.FOCUS -> FocusPhaseKind.FOCUS
    FocusPhase.SHORT_BREAK -> FocusPhaseKind.SHORT_BREAK
    FocusPhase.LONG_BREAK -> FocusPhaseKind.LONG_BREAK
}

private fun option(t: io.github.parthkinkar.openink.model.TaskItem, tasks: TaskStore.State) =
    FocusTaskOption(t.id, t.title, tasks.list(t.listId)?.colorArgb, t.done)

/** What the sound library looks like right now (downloads, own files, the "Adding…" tile, errors). */
internal data class FocusLibraryUiState(
    val downloads: Map<String, FocusSoundLibrary.Download> = emptyMap(),
    val downloadingAll: Boolean = false,
    val own: List<OwnSound> = emptyList(),
    val importing: String? = null,
    val importError: String? = null,
    val mixFull: Boolean = false,
)

private fun generatedSym(g: GeneratedSound) = when (g) {
    GeneratedSound.BINAURAL -> Sym.Headphones
    GeneratedSound.WHITE, GeneratedSound.PINK, GeneratedSound.BROWN -> Sym.GraphicEq
    GeneratedSound.WIND -> Sym.Air
    GeneratedSound.OCEAN -> Sym.Waves
}

private fun natureSym(id: String) = when (id) {
    "rain" -> Sym.Rainy
    "thunder" -> Sym.Thunderstorm
    "birds" -> Sym.Forest
    "stream" -> Sym.Water
    "fire" -> Sym.Fireplace
    "cafe" -> Sym.LocalCafe
    "crickets" -> Sym.NightsStay
    "train" -> Sym.Train
    else -> Sym.MusicNote
}

private fun generatedName(g: GeneratedSound) = when (g) {
    GeneratedSound.BINAURAL -> "Binaural"
    GeneratedSound.WHITE -> "Blanc"
    GeneratedSound.PINK -> "Rose"
    GeneratedSound.BROWN -> "Brun"
    GeneratedSound.WIND -> "Vent"
    GeneratedSound.OCEAN -> "Océan"
}

private fun mb(bytes: Long) = if (bytes < 1_000_000) "${(bytes / 1000).coerceAtLeast(1)} Ko" else "%.1f Mo".format(bytes / 1_000_000.0)

/** The ⓘ sheet for generated sounds without a sheet of their own (wind, ocean) and for nature sounds, with credits. */
private fun soundInfo(id: String): FocusSoundInfo? {
    val n = NatureSound.of(id)
    val credit = n?.let { "Enregistrement : ${it.author} · freesound.org #${it.freesoundId} · CC0 (domaine public). Monté en boucle continue pour le projet Openink." }
    return when (id) {
        "wind" -> FocusSoundInfo(
            title = "À propos du vent",
            whatItIs = "Des rafales dans les arbres, créées sur cette tablette : elles montent, retombent et ne se répètent jamais.",
            whenToUseIt = "Tu veux un son naturel un peu mouvant, sans bruit soudain.",
            tryAnother = "Les rafales attirent ton attention : le bruit rose est aussi doux et reste stable.",
            how = "Volume bas ; sur haut-parleurs ou casque, sans téléchargement.",
            didYouKnow = "Chaque rafale atteint une oreille juste avant l'autre, comme un vrai vent.",
        )
        "ocean" -> FocusSoundInfo(
            title = "À propos des vagues",
            whatItIs = "De lentes vagues toutes les 7 à 12 secondes, créées sur cette tablette.",
            whenToUseIt = "Lecture calme ou détente : le rythme lent accompagne la respiration.",
            tryAnother = "Tu dois couvrir des voix : les vagues laissent des silences, ajoute du bruit blanc ou utilise-le à la place.",
            how = "Volume bas ; le casque fait ressortir les graves. Sans téléchargement.",
            didYouKnow = "Chaque vague est différente : hauteur, longueur et rythme sont tirés au hasard.",
        )
        "rain" -> FocusSoundInfo("À propos de la pluie", whatItIs = "Une pluie forte et régulière sur un toit, sans tonnerre ni circulation.",
            whenToUseIt = "Toute longue session : elle couvre les petits bruits et se fait vite oublier.",
            tryAnother = "Les voix passent encore : ajoute du bruit blanc, ou du tonnerre pour un orage.",
            how = "À mélanger avec Tonnerre (orage) ou Cheminée (soirée pluvieuse à l'intérieur).", credit = credit)
        "thunder" -> FocusSoundInfo("À propos du tonnerre", whatItIs = "Des roulements lointains, presque sans pluie : à toi de doser la pluie.",
            whenToUseIt = "Sous Pluie, pour un orage. Seul, il est rare : longs silences entre les roulements.",
            tryAnother = "Les grondements soudains te surprennent : garde Pluie seule.",
            how = "Règle-le plus bas que Pluie pour un orage lointain.", credit = credit)
        "birds" -> FocusSoundInfo("À propos des oiseaux de forêt", whatItIs = "Merles, mésanges et autres oiseaux sur un sentier, un jour calme de printemps.",
            whenToUseIt = "Travail léger et matinées : un fond clair et vivant.",
            tryAnother = "Les chants sont trop vifs pour une lecture difficile : essaie Ruisseau ou Pluie, plus réguliers.",
            how = "Volume bas ; va bien avec Ruisseau ou Vent.", credit = credit)
        "stream" -> FocusSoundInfo("À propos du ruisseau", whatItIs = "L'eau qui clapote dans un petit ruisseau.",
            whenToUseIt = "Longues sessions avec un son naturel et régulier.",
            tryAnother = "Tu veux plus grave : bruit brun ou vagues.",
            how = "Sur haut-parleurs ou casque ; va bien avec Oiseaux de forêt.", credit = credit)
        "fire" -> FocusSoundInfo("À propos de la cheminée", whatItIs = "Un feu de bois qui crépite doucement, enregistré pour le casque.",
            whenToUseIt = "Soirées et lecture au chaud ; seul ou sous Pluie.",
            tryAnother = "Les crépitements te distraient : le bruit brun a la même chaleur sans eux.",
            how = "Le casque situe chaque crépitement.", credit = credit)
        "cafe" -> FocusSoundInfo("À propos du café", whatItIs = "Un café animé : des voix indistinctes, des tasses et des assiettes.",
            whenToUseIt = "Si tu travailles mieux entouré, ou pour couvrir une voix trop distincte.",
            tryAnother = "Les conversations t'attirent : les bruits blanc ou rose couvrent les voix sans paroles.",
            how = "Volume bas ; avec Pluie, c'est un café sous la pluie.", credit = credit)
        "crickets" -> FocusSoundInfo("À propos des grillons de nuit", whatItIs = "Des grillons par une calme nuit d'été.",
            whenToUseIt = "Sessions tardives et détente : un fond doux et régulier.",
            tryAnother = "Les aigus te fatiguent : bruit rose ou Ruisseau sont plus doux.",
            how = "Volume bas ; va bien avec Vent ou Ruisseau.", credit = credit)
        "train" -> FocusSoundInfo("À propos du train", whatItIs = "Dans un train en marche : un grondement régulier et le rythme des rails.",
            whenToUseIt = "Travail régulier : le grondement couvre la circulation comme le bruit brun, avec un rythme doux.",
            tryAnother = "Le rythme te distrait : le bruit brun est le même grondement sans lui.",
            how = "Le casque fait ressortir les graves.", credit = credit)
        else -> null
    }
}

internal fun soundUi(s: FocusSettings, lib: FocusLibraryUiState, playing: Boolean, paused: Boolean): FocusSoundUi {
    val mix = s.mix.associateBy { it.id }
    val gen = GeneratedSound.entries.map { g ->
        FocusSoundLibraryItem(
            id = g.id, name = generatedName(g), sym = generatedSym(g), category = FocusLibraryCategory.GENERATED,
            inMix = g.id in mix, volume = mix[g.id]?.volume ?: 0.7f, isBinaural = g == GeneratedSound.BINAURAL, info = soundInfo(g.id),
        )
    }
    val nature = NatureSound.ALL.map { n ->
        val d = lib.downloads[n.id]
        FocusSoundLibraryItem(
            id = n.id, name = n.label, sym = natureSym(n.id), category = FocusLibraryCategory.NATURE, sizeLabel = mb(n.bytes),
            downloadState = when (d?.state) {
                FocusSoundLibrary.Dl.DONE -> FocusDownloadState.DOWNLOADED
                FocusSoundLibrary.Dl.DOWNLOADING -> FocusDownloadState.DOWNLOADING
                FocusSoundLibrary.Dl.FAILED -> FocusDownloadState.FAILED
                else -> FocusDownloadState.NOT_DOWNLOADED
            },
            downloadProgress = d?.progress ?: 0f,
            inMix = n.id in mix && d?.state == FocusSoundLibrary.Dl.DONE, volume = mix[n.id]?.volume ?: 0.7f, info = soundInfo(n.id),
        )
    }
    val own = lib.own.map { o ->
        FocusSoundLibraryItem(
            id = o.id, name = o.name, sym = Sym.MusicNote, category = FocusLibraryCategory.OWN,
            sizeLabel = if (o.seconds >= 60) "${o.seconds / 60} min" else "${o.seconds} s",
            inMix = o.id in mix, volume = mix[o.id]?.volume ?: 0.7f,
            info = FocusSoundInfo(
                title = o.name,
                whatItIs = "Un son ajouté depuis cette tablette.",
                how = if (o.seconds > 300) "Il dure ${o.seconds / 60} minutes : les 5 premières sont lues en boucle, la fin fondue dans le début." else "Il est lu en boucle, la fin fondue dans le début.",
            ),
        )
    }
    val items = gen + nature + own
    val missing = NatureSound.ALL.filter { lib.downloads[it.id]?.state != FocusSoundLibrary.Dl.DONE }
    val done = NatureSound.ALL.size - missing.size
    val active = items.filter { it.inMix }
    return FocusSoundUi(
        // The mix is in libraryItems (inMix); the single-sound field of 2.3.0 stays Off.
        sound = FocusSoundKind.OFF,
        beat = BinauralBeat.entries.firstOrNull { it.hz == s.beatHz } ?: BinauralBeat.CALM_10,
        volume = s.soundVolume,
        expanded = s.soundOpen,
        playing = playing,
        paused = paused && active.isNotEmpty(),
        libraryItems = items,
        maxMixSounds = FocusMix.MAX,
        showMaxMixHint = lib.mixFull,
        downloadAll = FocusDownloadAllUi(
            totalLabel = mb(missing.sumOf { it.bytes }),
            downloading = lib.downloadingAll,
            completedCount = done,
            totalCount = NatureSound.ALL.size,
            progressLabel = if (lib.downloadingAll) "$done sur ${NatureSound.ALL.size}" else "",
            allDownloaded = missing.isEmpty(),
        ),
        ownImport = FocusOwnImportUi(addingFileName = lib.importing, errorMessage = lib.importError),
    )
}

internal fun focusUi(
    st: FocusState, s: FocusSettings, now: Long, tasks: TaskStore.State,
    soundPlaying: Boolean = false, soundPaused: Boolean = false, lib: FocusLibraryUiState = FocusLibraryUiState(),
): FocusTimerUi {
    val every = s.longBreakEvery
    val running = st.run == FocusRun.RUNNING || st.run == FocusRun.PAUSED
    val len = s.minutes(st.phase) * 60
    val index = when {
        st.run == FocusRun.FOCUS_DONE -> st.done
        st.run == FocusRun.BREAK_OVER || st.phase == FocusPhaseKind.FOCUS -> st.done + 1
        else -> st.done
    }.coerceIn(0, every)
    return FocusTimerUi(
        status = when (st.run) {
            FocusRun.IDLE -> FocusStatus.IDLE
            FocusRun.RUNNING -> FocusStatus.RUNNING
            FocusRun.PAUSED -> FocusStatus.PAUSED
            FocusRun.FOCUS_DONE -> FocusStatus.FOCUS_DONE
            FocusRun.BREAK_OVER -> FocusStatus.BREAK_OVER
        },
        phase = st.phase.ui(),
        remainingSeconds = when {
            running -> ((st.remainingMs(now) + 999) / 1000).toInt()
            st.run == FocusRun.IDLE -> len
            else -> 0
        },
        totalSeconds = if (running) (st.totalMs / 1000).toInt() else len,
        sessionIndex = index,
        sessionsPerCycle = every,
        focusMinutes = s.focusMinutes,
        shortBreakMinutes = s.shortBreakMinutes,
        longBreakMinutes = s.longBreakMinutes,
        nextBreakMinutes = s.minutes(st.nextBreak),
        linkTasksEnabled = s.linkTasks,
        linkedTask = if (s.linkTasks) st.taskId?.let { tasks.task(it) }?.let { option(it, tasks) } else null,
        availableTasks = if (s.linkTasks) tasks.open.take(80).map { option(it, tasks) } else emptyList(),
        sound = soundUi(s, lib, soundPlaying, soundPaused),
    )
}

/** The timer as the UI shows it, ticking once a second while it runs. */
@Composable
fun rememberFocusUi(): FocusTimerUi {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val st by app.focus.state.collectAsState()
    val s by app.focus.settings.collectAsState()
    val tasks by app.tasks.state.collectAsState()
    val soundPlaying by app.focus.soundPlaying.collectAsState()
    val soundPause by app.focus.soundPause.collectAsState()
    val downloads by app.focus.library.downloads.collectAsState()
    val downloadingAll by app.focus.library.downloadingAll.collectAsState()
    val own by app.focus.library.own.collectAsState()
    val importing by app.focus.library.importing.collectAsState()
    val importError by app.focus.library.importError.collectAsState()
    val mixFull by app.focus.mixFull.collectAsState()
    var now by remember { mutableLongStateOf(FocusManager.now()) }
    LaunchedEffect(st) {
        now = FocusManager.now()
        while (st.run == FocusRun.RUNNING) {
            // Wake just after the shown second changes (the time left is rounded up).
            val toNext = ((st.endAt - FocusManager.now()) % 1000).let { if (it <= 0) 1000 else it }
            delay(toNext + 15)
            now = FocusManager.now()
        }
    }
    return focusUi(
        st, s, now, tasks, soundPlaying, soundPause != FocusManager.SoundPause.NONE,
        FocusLibraryUiState(downloads, downloadingAll, own, importing, importError, mixFull),
    )
}

/** Runs [content] with the live timer; only this scope recomposes each second. */
@Composable
fun FocusScope(content: @Composable (FocusTimerUi) -> Unit) = content(rememberFocusUi())

/** Whether Android lets the timer's end alarm ring exactly ("Alarms & reminders", Android 12+). */
internal fun exactAlarmsAllowed(context: android.content.Context) = android.os.Build.VERSION.SDK_INT < 31 ||
    context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()

/** Opens Android's "Alarms & reminders" switch for Openink. */
internal fun openExactAlarmSettings(context: android.content.Context) {
    if (android.os.Build.VERSION.SDK_INT < 31) return
    runCatching {
        context.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Every card button, wired. The first Start without exact alarms asks once to allow them. */
private class FocusActions(val app: OpeninkApp, val ask: () -> Unit, val pickFile: () -> Unit) {
    val focus get() = app.focus
    var askExact by mutableStateOf(false)
    fun start() {
        ask()
        val prefs = app.getSharedPreferences("focus_ui", android.content.Context.MODE_PRIVATE)
        if (!exactAlarmsAllowed(app) && !prefs.getBoolean("exactAsked", false)) {
            prefs.edit().putBoolean("exactAsked", true).apply()
            askExact = true
        }
        focus.start()
    }
}

@Composable
private fun ExactAlarmDialog(a: FocusActions) {
    if (!a.askExact) return
    val context = LocalContext.current
    OiDialog(onDismiss = { a.askExact = false }, width = 420.dp, gap = 14.dp) {
        DlgTitle("Finir à l'heure ?", Sym.Alarm)
        DlgText("Quand MyInk est fermé, Android ne le laisse sonner à l'heure exacte que si « Alarmes et rappels » est autorisé. Sinon, la fin peut arriver quelques minutes en retard. Modifiable dans Réglages → Focus.")
        DlgActions {
            DlgButton("Plus tard", { a.askExact = false }, DlgKind.Quiet)
            DlgButton("Autoriser", { a.askExact = false; openExactAlarmSettings(context) }, DlgKind.Primary)
        }
    }
}

@Composable
private fun rememberFocusActions(): FocusActions {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val ask = rememberFocusNotificationAsk()
    // "+ Add" in the sound library: Android's file picker, audio files only (copied into the app).
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { app.focus.addOwnSound(it) } }
    return remember(ask, picker) { FocusActions(app, ask) { runCatching { picker.launch(arrayOf("audio/*")) } } }
}

/** Asks once for notifications (Android 13+) when a timer starts; once allowed, shows the timer's notification. */
@Composable
private fun rememberFocusNotificationAsk(): () -> Unit {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) app.focus.repost() }
    return remember(launcher) {
        {
            val prefs = app.getSharedPreferences("focus_ui", android.content.Context.MODE_PRIVATE)
            if (android.os.Build.VERSION.SDK_INT >= 33 && !io.github.parthkinkar.openink.tasks.TaskReminders.allowed(app) && !prefs.getBoolean("asked", false)) {
                prefs.edit().putBoolean("asked", true).apply()
                launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun WiredCard(ui: FocusTimerUi, onClose: () -> Unit) {
    val a = rememberFocusActions()
    FocusTimerCard(
        state = ui,
        onClose = onClose,
        onPickPhase = { a.focus.pick(it.kind()) },
        onStart = { a.start() },
        onPause = { a.focus.pause() },
        onResume = { a.focus.resume() },
        onAddFiveMinutes = { a.focus.addFive() },
        onSkip = { a.focus.skip() },
        onReset = { a.focus.reset() },
        onPickTask = { a.focus.linkTask(it) },
        onToggleTaskDone = { id -> a.app.tasks.state.value.task(id)?.let { a.app.tasks.setDone(id, !it.done) } },
        onPickBeat = { a.focus.pickBeat(it.hz) },
        onSoundVolume = { a.focus.setSoundVolume(it) },
        onSoundExpandedChange = { a.focus.setSoundOpen(it) },
        onToggleLibrarySound = { a.focus.toggleSound(it) },
        onSoundMixVolume = { id, v -> a.focus.setLayerVolume(id, v) },
        onClearMix = { a.focus.clearMix() },
        onDownloadSound = { a.focus.downloadSound(it) },
        onDownloadAllSounds = { a.focus.downloadAllSounds() },
        onCancelDownload = { a.focus.cancelDownload(it) },
        onDeleteSound = { a.focus.deleteSound(it) },
        onRenameSound = { id, name -> a.focus.renameSound(id, name) },
        onAddOwnSound = { a.pickFile() },
        onDismissImportError = { a.focus.library.dismissImportError() },
        onDismissMaxMixHint = { a.focus.dismissMixFull() },
    )
    ExactAlarmDialog(a)
}

/** The timer card below its button (editor cluster, Home top bar). Put it in the button's Box. */
@Composable
fun FocusCardPopup(open: Boolean, onDismiss: () -> Unit, ui: FocusTimerUi, alignEnd: Boolean = true) {
    val a = rememberFocusActions()
    FocusTimerPopup(
        expanded = open,
        state = ui,
        onDismiss = onDismiss,
        onPickPhase = { a.focus.pick(it.kind()) },
        onStart = { a.start() },
        onPause = { a.focus.pause() },
        onResume = { a.focus.resume() },
        onAddFiveMinutes = { a.focus.addFive() },
        onSkip = { a.focus.skip() },
        onReset = { a.focus.reset() },
        onPickTask = { a.focus.linkTask(it) },
        onToggleTaskDone = { id -> a.app.tasks.state.value.task(id)?.let { a.app.tasks.setDone(id, !it.done) } },
        onPickBeat = { a.focus.pickBeat(it.hz) },
        onSoundVolume = { a.focus.setSoundVolume(it) },
        onSoundExpandedChange = { a.focus.setSoundOpen(it) },
        onToggleLibrarySound = { a.focus.toggleSound(it) },
        onSoundMixVolume = { id, v -> a.focus.setLayerVolume(id, v) },
        onClearMix = { a.focus.clearMix() },
        onDownloadSound = { a.focus.downloadSound(it) },
        onDownloadAllSounds = { a.focus.downloadAllSounds() },
        onCancelDownload = { a.focus.cancelDownload(it) },
        onDeleteSound = { a.focus.deleteSound(it) },
        onRenameSound = { id, name -> a.focus.renameSound(id, name) },
        onAddOwnSound = { a.pickFile() },
        onDismissImportError = { a.focus.library.dismissImportError() },
        onDismissMaxMixHint = { a.focus.dismissMixFull() },
        alignEnd = alignEnd,
    )
    ExactAlarmDialog(a)
}

/** The timer card beside the sidebar or rail ([railWidth] wide), bottom-aligned with it. */
@Composable
fun FocusSideCardPopup(open: Boolean, onDismiss: () -> Unit, ui: FocusTimerUi, railWidth: Dp) {
    if (!open) return
    val d = LocalDensity.current
    Popup(
        alignment = Alignment.BottomStart,
        offset = with(d) { IntOffset((railWidth + 12.dp).roundToPx(), -(16.dp).roundToPx()) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) { Box(Modifier.padding(4.dp)) { WiredCard(ui, onDismiss) } }
}

/** Home top bar: the "Focus" pill (live time while running) and its card. */
@Composable
fun FocusTopButtonWired(compact: Boolean) {
    var open by remember { mutableStateOf(false) }
    FocusScope { ui ->
        Box {
            LibraryFocusTopButton(ui, compact) { open = !open }
            FocusCardPopup(open, { open = false }, ui)
        }
    }
}

/** Settings → Focus. */
@Composable
fun FocusSettingsWired() {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val s by app.focus.settings.collectAsState()
    val log by app.focus.log.collectAsState()
    val today = log.days[FocusManager.dayOf(FocusManager.now())] ?: (0 to 0)
    fun set(f: (FocusSettings) -> FocusSettings) = app.focus.updateSettings(f)
    // Without "Alarms & reminders" the end alarm may come late while Openink is closed.
    val context = LocalContext.current
    var exact by remember { mutableStateOf(exactAlarmsAllowed(context)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        exact = exactAlarmsAllowed(context)
        if (exact) app.focus.repost()
        onPauseOrDispose { }
    }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp)) {
    FocusSettingsSection(
        state = FocusSettingsUi(
            focusMinutes = s.focusMinutes, shortBreakMinutes = s.shortBreakMinutes, longBreakMinutes = s.longBreakMinutes,
            longBreakEvery = s.longBreakEvery, autoStartBreaks = s.autoStartBreaks, autoStartFocus = s.autoStartFocus,
            keepScreenOnFocus = s.keepScreenOn, alertSound = s.alertSound, alertVibrate = s.alertVibrate, linkTasks = s.linkTasks,
            todaySessions = today.first, todayMinutes = today.second,
        ),
        onFocusMinutes = { v -> set { it.copy(focusMinutes = v) } },
        onShortBreakMinutes = { v -> set { it.copy(shortBreakMinutes = v) } },
        onLongBreakMinutes = { v -> set { it.copy(longBreakMinutes = v) } },
        onLongBreakEvery = { v -> set { it.copy(longBreakEvery = v) } },
        onAutoStartBreaks = { v -> set { it.copy(autoStartBreaks = v) } },
        onAutoStartFocus = { v -> set { it.copy(autoStartFocus = v) } },
        onKeepScreenOnFocus = { v -> set { it.copy(keepScreenOn = v) } },
        onAlertSound = { v -> set { it.copy(alertSound = v) } },
        onAlertVibrate = { v -> set { it.copy(alertVibrate = v) } },
        onLinkTasks = { v -> set { it.copy(linkTasks = v) } },
        showHeaderTotal = false,
    )
    if (!exact) {
        SettingsGroup {
            SettingsActionPillRow(
                title = "Finir à l'heure",
                hint = "Autorise « Alarmes et rappels » pour qu'une phase finisse à l'heure quand MyInk est fermé",
                actionLabel = "Autoriser",
                onClick = { openExactAlarmSettings(context) },
            )
        }
    }
    }
}

/** Task details' "Focus" section; null while "Link sessions to tasks" is off. */
class TaskFocusHook(private val app: OpeninkApp, private val counts: Map<String, Pair<Int, Int>>, private val ask: () -> Unit) {
    fun sessions(id: String) = counts[id]?.first ?: 0
    fun minutes(id: String) = counts[id]?.second ?: 0
    fun focusOn(id: String) { ask(); app.focus.focusOn(id) }
}

@Composable
fun rememberTaskFocus(): TaskFocusHook? {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val s by app.focus.settings.collectAsState()
    val log by app.focus.log.collectAsState()
    val ask = rememberFocusNotificationAsk()
    if (!s.linkTasks) return null
    return remember(log, ask) { TaskFocusHook(app, log.tasks, ask) }
}

/** App-wide: task focus counts for rows, and the screen kept on while a timer runs (if set). */
@Composable
fun focusCounts(): Map<String, Int> {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val s by app.focus.settings.collectAsState()
    val log by app.focus.log.collectAsState()
    return remember(s.linkTasks, log) { if (s.linkTasks) log.tasks.mapValues { it.value.first } else emptyMap() }
}

@Composable
fun FocusKeepScreenOn() {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val st by app.focus.state.collectAsState()
    val s by app.focus.settings.collectAsState()
    val on = s.keepScreenOn && st.run == FocusRun.RUNNING
    val view = LocalView.current
    // A view flag, separate from the editor's own "Keep screen on" window flag; only counts while visible.
    DisposableEffect(on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}
