package io.github.parthkinkar.openink.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt

/*
 * Focus timer UI (FigCraft page "Focus", Dark + Light, Landscape + Portrait).
 * Pure stateless composables + callback lambdas ready for wiring into FocusManager,
 * Settings, Editor, Library Home/Sidebar/Rail, and Tasks.
 */

enum class FocusPhase(val label: String, val shortLabel: String, val sym: String) {
    FOCUS("Focus", "Focus", Sym.Timer),
    SHORT_BREAK("Pause courte", "Court", Sym.Coffee),
    LONG_BREAK("Pause longue", "Longue", Sym.SelfImprovement),
}

enum class FocusStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FOCUS_DONE,
    BREAK_OVER,
}

enum class FocusSoundKind(val label: String) {
    OFF("Désactivé"),
    BINAURAL("Binaural"),
    WHITE("Blanc"),
    PINK("Rose"),
    BROWN("Brun"),
}

enum class BinauralBeat(val label: String, val hz: Int, val shortName: String) {
    FOCUS_14("Focus 14 Hz", 14, "Focus"),
    CALM_10("Calme 10 Hz", 10, "Calme"),
    DEEP_6("Profond 6 Hz", 6, "Profond"),
}

@Immutable
data class FocusSoundInfo(
    val title: String,
    val headphonesNotice: String? = null,
    val whatItIs: String = "",
    val whenToUseIt: String = "",
    val tryAnother: String = "",
    val how: String = "",
    val didYouKnow: String = "",
    val safetyNote: String? = null,
    val overviewRows: List<Pair<String, String>> = emptyList(),
    val credit: String? = null,
)

enum class FocusLibraryCategory { GENERATED, NATURE, OWN }

enum class FocusDownloadState { AVAILABLE, NOT_DOWNLOADED, DOWNLOADING, DOWNLOADED, FAILED }

@Immutable
data class FocusSoundLibraryItem(
    val id: String,
    val name: String,
    val sym: String,
    val category: FocusLibraryCategory,
    val sizeLabel: String = "",
    val downloadState: FocusDownloadState = FocusDownloadState.AVAILABLE,
    val downloadProgress: Float = 0f,
    val inMix: Boolean = false,
    val volume: Float = 0.7f,
    val isBinaural: Boolean = false,
    val info: FocusSoundInfo? = null,
)

@Immutable
data class FocusDownloadAllUi(
    val totalLabel: String = "18 Mo",
    val downloading: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 10,
    val progressLabel: String = "",
    val allDownloaded: Boolean = false,
)

@Immutable
data class FocusOwnImportUi(
    val addingFileName: String? = null,
    val errorMessage: String? = null,
)

@Immutable
data class FocusSoundUi(
    val sound: FocusSoundKind = FocusSoundKind.OFF,
    val beat: BinauralBeat = BinauralBeat.CALM_10,
    val volume: Float = 0.6f,
    val expanded: Boolean = false,
    val playing: Boolean = false,
    val paused: Boolean = false,
    val info: FocusSoundInfo? = null,
    val libraryItems: List<FocusSoundLibraryItem> = emptyList(),
    val mixSummary: String? = null,
    val maxMixSounds: Int = 3,
    val showMaxMixHint: Boolean = false,
    val downloadAll: FocusDownloadAllUi = FocusDownloadAllUi(),
    val ownImport: FocusOwnImportUi = FocusOwnImportUi(),
)

@Immutable
data class FocusTaskOption(
    val id: String,
    val title: String,
    val listColorArgb: Int? = null,
    val done: Boolean = false,
)

@Immutable
data class FocusTimerUi(
    val status: FocusStatus = FocusStatus.IDLE,
    val phase: FocusPhase = FocusPhase.FOCUS,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val sessionIndex: Int = 1,
    val sessionsPerCycle: Int = 4,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val nextBreakMinutes: Int = 5,
    val linkTasksEnabled: Boolean = false,
    val linkedTask: FocusTaskOption? = null,
    val availableTasks: List<FocusTaskOption> = emptyList(),
    val sound: FocusSoundUi = FocusSoundUi(),
)

@Immutable
data class FocusSettingsUi(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakEvery: Int = 4,
    val autoStartBreaks: Boolean = false,
    val autoStartFocus: Boolean = false,
    val keepScreenOnFocus: Boolean = true,
    val alertSound: Boolean = true,
    val alertVibrate: Boolean = true,
    val linkTasks: Boolean = false,
    val todaySessions: Int = 0,
    val todayMinutes: Int = 0,
)

private object FocusAccentColors {
    val ShortBreak = Color(0xFF3DD68C)
    val LongBreak = Color(0xFFB86EF0)
    val Paused = Color(0xFFF59E42)
    val ShortBreakTextLight = Color(0xFF15803D)
    val LongBreakTextLight = Color(0xFF7E22CE)
    val PausedTextLight = Color(0xFFB45309)
}

private data class PhasePalette(val accent: Color, val soft: Color, val onSoft: Color)

@Composable
private fun phasePalette(phase: FocusPhase, status: FocusStatus): PhasePalette {
    val c = Oi.colors
    val dark = LocalDarkUi.current
    if (status == FocusStatus.PAUSED) {
        return PhasePalette(
            accent = FocusAccentColors.Paused,
            soft = FocusAccentColors.Paused.copy(alpha = 0.16f),
            onSoft = if (dark) FocusAccentColors.Paused else FocusAccentColors.PausedTextLight,
        )
    }
    return when (phase) {
        FocusPhase.FOCUS -> PhasePalette(c.primary, c.primarySoft, c.onPrimarySoft)
        FocusPhase.SHORT_BREAK -> PhasePalette(
            accent = FocusAccentColors.ShortBreak,
            soft = FocusAccentColors.ShortBreak.copy(alpha = 0.16f),
            onSoft = if (dark) FocusAccentColors.ShortBreak else FocusAccentColors.ShortBreakTextLight,
        )
        FocusPhase.LONG_BREAK -> PhasePalette(
            accent = FocusAccentColors.LongBreak,
            soft = FocusAccentColors.LongBreak.copy(alpha = 0.16f),
            onSoft = if (dark) FocusAccentColors.LongBreak else FocusAccentColors.LongBreakTextLight,
        )
    }
}

internal fun formatFocusClock(seconds: Int): String {
    val clamped = seconds.coerceAtLeast(0)
    val h = clamped / 3600
    val m = (clamped % 3600) / 60
    val s = clamped % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

internal fun formatFocusTotal(sessions: Int, minutes: Int): String {
    val sessLabel = if (sessions == 1) "session" else "sessions"
    val dur = formatMinutesSpan(minutes)
    return "Aujourd'hui : $sessions $sessLabel · $dur"
}

private fun formatMinutesSpan(minutes: Int): String {
    val m = minutes.coerceAtLeast(0)
    val h = m / 60
    val rem = m % 60
    return when {
        h == 0 -> "$rem min"
        rem == 0 -> "$h h"
        else -> "$h h $rem min"
    }
}

private fun phaseLengthMinutes(state: FocusTimerUi): Int = when (state.phase) {
    FocusPhase.FOCUS -> state.focusMinutes
    FocusPhase.SHORT_BREAK -> state.shortBreakMinutes
    FocusPhase.LONG_BREAK -> state.longBreakMinutes
}

// ---- Timer Card Popover & States ---------------------------------------------------------------

/** Anchored 360-dp Focus timer popover placed directly below its trigger. */
@Composable
fun FocusTimerPopup(
    expanded: Boolean,
    state: FocusTimerUi,
    onDismiss: () -> Unit,
    onPickPhase: (FocusPhase) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onSkip: () -> Unit,
    onReset: () -> Unit,
    onPickTask: (String?) -> Unit = {},
    onToggleTaskDone: (String) -> Unit = {},
    onPickSound: (FocusSoundKind) -> Unit = {},
    onPickBeat: (BinauralBeat) -> Unit = {},
    onSoundVolume: (Float) -> Unit = {},
    onSoundExpandedChange: (Boolean) -> Unit = {},
    onToggleLibrarySound: (String) -> Unit = {},
    onSoundMixVolume: (String, Float) -> Unit = { _, _ -> },
    onClearMix: () -> Unit = {},
    onDownloadSound: (String) -> Unit = {},
    onDownloadAllSounds: () -> Unit = {},
    onCancelDownload: (String?) -> Unit = {},
    onDeleteSound: (String) -> Unit = {},
    onRenameSound: (String, String) -> Unit = { _, _ -> },
    onAddOwnSound: () -> Unit = {},
    onDismissImportError: () -> Unit = {},
    onDismissMaxMixHint: () -> Unit = {},
    alignEnd: Boolean = true,
) {
    if (!expanded) return
    val density = LocalDensity.current
    val room = 20.dp
    val provider = remember(alignEnd, density) {
        FocusPopupPosition(alignEnd, gap = with(density) { 8.dp.roundToPx() }, pad = with(density) { room.roundToPx() })
    }
    val maxH = (LocalConfiguration.current.screenHeightDp - 32).dp - room * 2
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Box(Modifier.padding(room).heightIn(max = maxH)) {
            FocusTimerCard(
                state = state,
                onClose = onDismiss,
                onPickPhase = onPickPhase,
                onStart = onStart,
                onPause = onPause,
                onResume = onResume,
                onAddFiveMinutes = onAddFiveMinutes,
                onSkip = onSkip,
                onReset = onReset,
                onPickTask = onPickTask,
                onToggleTaskDone = onToggleTaskDone,
                onPickSound = onPickSound,
                onPickBeat = onPickBeat,
                onSoundVolume = onSoundVolume,
                onSoundExpandedChange = onSoundExpandedChange,
                onToggleLibrarySound = onToggleLibrarySound,
                onSoundMixVolume = onSoundMixVolume,
                onClearMix = onClearMix,
                onDownloadSound = onDownloadSound,
                onDownloadAllSounds = onDownloadAllSounds,
                onCancelDownload = onCancelDownload,
                onDeleteSound = onDeleteSound,
                onRenameSound = onRenameSound,
                onAddOwnSound = onAddOwnSound,
                onDismissImportError = onDismissImportError,
                onDismissMaxMixHint = onDismissMaxMixHint,
            )
        }
    }
}

private class FocusPopupPosition(val alignEnd: Boolean, val gap: Int, val pad: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val w = popupContentSize.width - 2 * pad
        val h = popupContentSize.height - 2 * pad
        val x = (if (alignEnd) anchorBounds.right - w else anchorBounds.left)
            .coerceIn(gap, (windowSize.width - w - gap).coerceAtLeast(gap))
        val belowY = anchorBounds.bottom + gap
        val y = if (belowY + h <= windowSize.height - gap) belowY
        else (anchorBounds.top - h - gap).coerceAtLeast(gap)
        return IntOffset(x - pad, y - pad)
    }
}

/** The 360-dp Focus timer card shared by Editor, Library Home, Sidebar, and Rail. */
@Composable
fun FocusTimerCard(
    state: FocusTimerUi,
    onClose: () -> Unit,
    onPickPhase: (FocusPhase) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onSkip: () -> Unit,
    onReset: () -> Unit,
    onPickTask: (String?) -> Unit = {},
    onToggleTaskDone: (String) -> Unit = {},
    onPickSound: (FocusSoundKind) -> Unit = {},
    onPickBeat: (BinauralBeat) -> Unit = {},
    onSoundVolume: (Float) -> Unit = {},
    onSoundExpandedChange: (Boolean) -> Unit = {},
    onToggleLibrarySound: (String) -> Unit = {},
    onSoundMixVolume: (String, Float) -> Unit = { _, _ -> },
    onClearMix: () -> Unit = {},
    onDownloadSound: (String) -> Unit = {},
    onDownloadAllSounds: () -> Unit = {},
    onCancelDownload: (String?) -> Unit = {},
    onDeleteSound: (String) -> Unit = {},
    onRenameSound: (String, String) -> Unit = { _, _ -> },
    onAddOwnSound: () -> Unit = {},
    onDismissImportError: () -> Unit = {},
    onDismissMaxMixHint: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = Oi.colors
    val shape = RoundedCornerShape(24.dp)
    val pal = phasePalette(state.phase, state.status)
    var pickingTask by remember { mutableStateOf(false) }
    var showingSoundInfo by remember { mutableStateOf(false) }
    var showingSoundLibrary by remember { mutableStateOf(false) }
    var activeItemInfo by remember { mutableStateOf<FocusSoundInfo?>(null) }
    var infoReturnToLibrary by remember { mutableStateOf(false) }
    var renamingItem by remember { mutableStateOf<FocusSoundLibraryItem?>(null) }
    var soundExpanded by remember(state.sound.expanded) { mutableStateOf(state.sound.expanded) }

    Column(
        modifier
            .width(360.dp)
            .shadow(20.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.outline, shape),
    ) {
        if (showingSoundInfo) {
            FocusSoundInfoSheet(
                info = activeItemInfo ?: state.sound.info ?: defaultSoundInfo(state.sound.sound, state.sound.beat, state.sound.hasActiveSounds()),
                onBack = {
                    showingSoundInfo = false
                    activeItemInfo = null
                    if (infoReturnToLibrary) showingSoundLibrary = true
                },
                onClose = onClose,
            )
            return@Column
        }
        if (showingSoundLibrary) {
            FocusSoundLibrarySheet(
                sound = state.sound,
                onBack = { showingSoundLibrary = false },
                onClose = onClose,
                onPickBeat = onPickBeat,
                onToggleLibrarySound = onToggleLibrarySound,
                onSoundMixVolume = onSoundMixVolume,
                onClearMix = {
                    onClearMix()
                    onPickSound(FocusSoundKind.OFF)
                },
                onDownloadSound = onDownloadSound,
                onDownloadAllSounds = onDownloadAllSounds,
                onCancelDownload = onCancelDownload,
                onDeleteSound = onDeleteSound,
                onOpenRename = { renamingItem = it },
                onAddOwnSound = onAddOwnSound,
                onDismissImportError = onDismissImportError,
                onDismissMaxMixHint = onDismissMaxMixHint,
                onOpenItemInfo = { item ->
                    activeItemInfo = item.info ?: defaultItemInfo(item, state.sound.beat)
                    infoReturnToLibrary = true
                    showingSoundLibrary = false
                    showingSoundInfo = true
                },
            )
            renamingItem?.let { item ->
                FocusRenameSoundDialog(
                    initialName = item.name,
                    onDismiss = { renamingItem = null },
                    onSave = { newName ->
                        onRenameSound(item.id, newName)
                        renamingItem = null
                    },
                )
            }
            return@Column
        }

        // Header (matches ToolSettingsCard)
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 18.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.primarySoft),
                contentAlignment = Alignment.Center,
            ) { SymIcon(Sym.Timer, size = 20.dp, tint = c.onPrimarySoft) }
            Text("Minuteur Focus", style = OiType.Section.copy(fontSize = 16.sp), color = c.text, modifier = Modifier.weight(1f))
            OiIconButton(Sym.Close, "Fermer le minuteur", onClose, size = 34.dp, iconSize = 18.dp, background = c.field)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))

        // Scrollable card body
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (state.status) {
                FocusStatus.IDLE -> {
                    SettingsSegmented(
                        options = FocusPhase.entries.map { it.shortLabel },
                        selected = FocusPhase.entries.indexOf(state.phase).coerceAtLeast(0),
                        fontSize = 13f,
                    ) { onPickPhase(FocusPhase.entries[it]) }
                }
                FocusStatus.RUNNING, FocusStatus.PAUSED -> {
                    val badgeLabel = if (state.status == FocusStatus.PAUSED) {
                        "En pause · ${state.phase.label}"
                    } else {
                        "${state.phase.label} · ${phaseLengthMinutes(state)} min"
                    }
                    Row(
                        Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(pal.soft).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (state.status == FocusStatus.RUNNING && state.phase != FocusPhase.FOCUS) {
                            SymIcon(state.phase.sym, size = 14.dp, tint = pal.onSoft)
                        } else {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(pal.accent))
                        }
                        Text(badgeLabel, style = OiType.Button.copy(fontSize = 12.5.sp), color = pal.onSoft)
                    }
                }
                FocusStatus.FOCUS_DONE, FocusStatus.BREAK_OVER -> Unit
            }

            // Progress Ring + Clock
            val progress = when (state.status) {
                FocusStatus.IDLE, FocusStatus.FOCUS_DONE, FocusStatus.BREAK_OVER -> 1f
                FocusStatus.RUNNING, FocusStatus.PAUSED -> {
                    if (state.totalSeconds <= 0) 0f
                    else (state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()).coerceIn(0f, 1f)
                }
            }
            FocusRingDisplay(state = state, progress = progress, palette = pal)

            // Session dots ("2 of 4")
            if (state.status != FocusStatus.FOCUS_DONE && state.status != FocusStatus.BREAK_OVER) {
                SessionDotsRow(state)
            }

            // Prompt messaging for finished phases
            when (state.status) {
                FocusStatus.FOCUS_DONE -> {
                    Text(
                        "Focus terminé : pause de ${state.nextBreakMinutes} min",
                        style = OiType.Section.copy(fontSize = 16.sp),
                        color = c.text,
                        textAlign = TextAlign.Center,
                    )
                }
                FocusStatus.BREAK_OVER -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pause terminée", style = OiType.Section.copy(fontSize = 16.sp), color = c.text)
                        Text(
                            "Ensuite : session ${state.sessionIndex} sur ${state.sessionsPerCycle} · ${state.focusMinutes} min",
                            style = OiType.Meta,
                            color = c.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                else -> Unit
            }

            // Linked task row (shown only when enabled in Settings)
            if (state.linkTasksEnabled && state.status != FocusStatus.BREAK_OVER) {
                Box(Modifier.fillMaxWidth()) {
                    FocusLinkedTaskRow(
                        task = state.linkedTask,
                        showMarkHint = state.status == FocusStatus.FOCUS_DONE,
                        onToggleDone = { state.linkedTask?.let { onToggleTaskDone(it.id) } },
                        onOpenPicker = { pickingTask = true },
                    )
                    FocusTaskPickerMenu(
                        expanded = pickingTask,
                        tasks = state.availableTasks,
                        selectedId = state.linkedTask?.id,
                        onDismiss = { pickingTask = false },
                        onPick = { id ->
                            pickingTask = false
                            onPickTask(id)
                        },
                    )
                }
            }

            // Actions
            FocusCardActions(
                state = state,
                onStart = onStart,
                onPause = onPause,
                onResume = onResume,
                onAddFiveMinutes = onAddFiveMinutes,
                onSkip = onSkip,
                onReset = onReset,
            )

            // Collapsible Sound controls inside the card
            FocusSoundSection(
                sound = state.sound,
                timerStatus = state.status,
                expanded = soundExpanded,
                onToggleExpanded = { next ->
                    soundExpanded = next
                    onSoundExpandedChange(next)
                },
                onOpenInfo = {
                    activeItemInfo = null
                    infoReturnToLibrary = false
                    showingSoundInfo = true
                },
                onOpenLibrary = { showingSoundLibrary = true },
                onPickSound = onPickSound,
                onPickBeat = onPickBeat,
                onSoundVolume = onSoundVolume,
                onToggleLibrarySound = onToggleLibrarySound,
                onClearMix = {
                    onClearMix()
                    onPickSound(FocusSoundKind.OFF)
                },
                onDismissMaxMixHint = onDismissMaxMixHint,
            )
        }
    }
}

@Composable
private fun FocusRingDisplay(state: FocusTimerUi, progress: Float, palette: PhasePalette) {
    val c = Oi.colors
    Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = 8.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = c.field,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx),
            )
            when (state.status) {
                FocusStatus.FOCUS_DONE -> {
                    drawArc(
                        color = palette.accent,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    val innerInset = inset + 6.dp.toPx()
                    val innerSize = Size(size.width - innerInset * 2, size.height - innerInset * 2)
                    drawArc(
                        color = FocusAccentColors.ShortBreak,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(innerInset, innerInset),
                        size = innerSize,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
                FocusStatus.BREAK_OVER -> {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(FocusAccentColors.ShortBreak, FocusAccentColors.LongBreak, FocusAccentColors.ShortBreak)),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
                else -> {
                    drawArc(
                        color = palette.accent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            when (state.status) {
                FocusStatus.FOCUS_DONE -> {
                    SymIcon(Sym.Check, size = 26.dp, tint = FocusAccentColors.ShortBreak)
                    Text(
                        "00:00",
                        style = OiType.DialogTitle.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = c.text,
                    )
                    Text("Session ${state.sessionIndex} terminée", style = OiType.Meta.copy(fontSize = 11.sp), color = c.textMuted)
                }
                FocusStatus.BREAK_OVER -> {
                    Text(
                        "00:00",
                        style = OiType.ScreenTitle.copy(fontSize = 32.sp, fontFeatureSettings = "tnum"),
                        color = c.text,
                    )
                    Text("Pause terminée", style = OiType.Meta, color = c.textMuted)
                }
                else -> {
                    val elapsed = (state.totalSeconds - state.remainingSeconds).coerceAtLeast(0)
                    val subtitle = when {
                        state.status == FocusStatus.IDLE -> "${state.phase.label} · ${phaseLengthMinutes(state)} min"
                        state.status == FocusStatus.PAUSED -> "En pause"
                        state.phase == FocusPhase.FOCUS && elapsed > 0 -> "${formatFocusClock(elapsed)} écoulées"
                        else -> state.phase.label
                    }
                    Text(
                        formatFocusClock(state.remainingSeconds),
                        style = OiType.ScreenTitle.copy(fontSize = 34.sp, fontFeatureSettings = "tnum"),
                        color = c.text,
                    )
                    Text(subtitle, style = OiType.Meta, color = c.textMuted)
                }
            }
        }
    }
}

@Composable
private fun SessionDotsRow(state: FocusTimerUi) {
    val c = Oi.colors
    val count = state.sessionsPerCycle.coerceIn(1, 8)
    val completed = state.sessionIndex.coerceIn(0, count)
    val label = when {
        state.phase == FocusPhase.LONG_BREAK -> "$count sessions sur $count terminées"
        state.phase == FocusPhase.SHORT_BREAK -> "Pause après $completed sur $count"
        else -> "Session $completed sur $count"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 1..count) {
                val active = i <= completed
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (active) c.primary else c.field)
                        .then(if (!active) Modifier.border(1.dp, c.outline, CircleShape) else Modifier),
                )
            }
        }
        Text(label, style = OiType.Meta, color = c.textMuted)
    }
}

@Composable
private fun FocusLinkedTaskRow(
    task: FocusTaskOption?,
    showMarkHint: Boolean,
    onToggleDone: () -> Unit,
    onOpenPicker: () -> Unit,
) {
    val c = Oi.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("CONCENTRÉ SUR", style = OiType.Caps.copy(fontSize = 11.sp), color = c.textFaint)
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.field)
                .clickable(onClick = onOpenPicker)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (task != null) {
                Box(Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onToggleDone), contentAlignment = Alignment.Center) {
                    if (task.done) {
                        Box(Modifier.size(20.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                            SymIcon(Sym.Check, size = 14.dp, tint = c.onPrimary)
                        }
                    } else {
                        Box(Modifier.size(20.dp).border(2.dp, c.textFaint, CircleShape))
                    }
                }
                Text(
                    task.title,
                    style = OiType.Label.copy(
                        fontSize = 13.5.sp,
                        textDecoration = if (task.done) TextDecoration.LineThrough else null,
                    ),
                    color = if (task.done) c.textFaint else c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showMarkHint && !task.done) {
                    Text("Marquer comme faite ?", style = OiType.Meta.copy(fontSize = 11.5.sp), color = c.textFaint)
                } else {
                    SymIcon(Sym.ExpandMore, size = 18.dp, tint = c.textMuted)
                }
            } else {
                SymIcon(Sym.Checklist, size = 18.dp, tint = c.textMuted)
                Text("Associer une tâche…", style = OiType.Label.copy(fontSize = 13.5.sp), color = c.textMuted, modifier = Modifier.weight(1f))
                SymIcon(Sym.ExpandMore, size = 18.dp, tint = c.textMuted)
            }
        }
    }
}

@Composable
private fun FocusTaskPickerMenu(
    expanded: Boolean,
    tasks: List<FocusTaskOption>,
    selectedId: String?,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit,
) {
    OiMenu(expanded = expanded, onDismiss = onDismiss, width = 320.dp) {
        OiMenuLabel("Choisir une tâche")
        OiMenuItem("Aucune tâche associée", Sym.LinkOff, onClick = { onPick(null) }, selected = selectedId == null)
        if (tasks.isNotEmpty()) OiMenuDivider()
        tasks.forEach { t ->
            OiMenuItem(
                label = t.title,
                sym = if (t.listColorArgb != null) Sym.Circle else Sym.TaskAlt,
                iconTint = t.listColorArgb?.let { Color(it) },
                selected = t.id == selectedId,
                onClick = { onPick(t.id) },
            )
        }
    }
}

@Composable
private fun FocusCardActions(
    state: FocusTimerUi,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onSkip: () -> Unit,
    onReset: () -> Unit,
) {
    val c = Oi.colors
    when (state.status) {
        FocusStatus.IDLE -> {
            val startLabel = when (state.phase) {
                FocusPhase.FOCUS -> "Démarrer le focus"
                FocusPhase.SHORT_BREAK -> "Lancer la pause courte"
                FocusPhase.LONG_BREAK -> "Lancer la pause longue"
            }
            OiButton(startLabel, onStart, Modifier.fillMaxWidth(), sym = Sym.PlayArrow)
        }
        FocusStatus.RUNNING, FocusStatus.PAUSED -> {
            val paused = state.status == FocusStatus.PAUSED
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OiButton(
                    label = if (paused) "Reprendre" else "Pause",
                    onClick = if (paused) onResume else onPause,
                    modifier = Modifier.weight(1f),
                    sym = if (paused) Sym.PlayArrow else Sym.Pause,
                )
                OiPill(onClick = onAddFiveMinutes, height = 44.dp, background = c.field, padding = PaddingValues(horizontal = 14.dp)) {
                    Text("+5 min", style = OiType.Button.copy(fontSize = 13.5.sp), color = c.text)
                }
                OiIconButton(Sym.SkipNext, "Passer la phase", onSkip, size = 44.dp, iconSize = 20.dp, tint = c.textMuted)
                OiIconButton(Sym.RestartAlt, "Réinitialiser le minuteur", onReset, size = 44.dp, iconSize = 20.dp, tint = c.textMuted)
            }
        }
        FocusStatus.FOCUS_DONE -> {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OiButton("Commencer la pause", onStart, Modifier.weight(1f), sym = Sym.Coffee)
                OiButton("Passer la pause", onSkip, kind = OiButtonKind.Secondary)
            }
        }
        FocusStatus.BREAK_OVER -> {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OiButton("Démarrer le focus", onStart, Modifier.weight(1f), sym = Sym.PlayArrow)
                OiButton("Passer", onSkip, kind = OiButtonKind.Secondary)
            }
        }
    }
}

// ---- Sound Drawer & Info Sheet -----------------------------------------------------------------

private fun FocusSoundUi.activeMixItems(): List<FocusSoundLibraryItem> =
    libraryItems.filter { it.inMix }

private fun FocusSoundUi.hasActiveSounds(): Boolean =
    activeMixItems().isNotEmpty() || sound != FocusSoundKind.OFF

private fun FocusSoundUi.summaryLabel(): String {
    mixSummary?.takeIf { it.isNotBlank() }?.let { return it }
    val mix = activeMixItems()
    if (mix.isNotEmpty()) {
        return if (mix.size == 1 && mix[0].isBinaural) "Binaural · ${beat.label}"
        else mix.joinToString(" + ") { it.name }
    }
    return when (sound) {
        FocusSoundKind.OFF -> "Désactivé"
        FocusSoundKind.BINAURAL -> "Binaural · ${beat.label}"
        FocusSoundKind.WHITE -> "Bruit blanc"
        FocusSoundKind.PINK -> "Bruit rose"
        FocusSoundKind.BROWN -> "Bruit brun"
    }
}

private fun FocusSoundUi.compactLabel(): String {
    mixSummary?.takeIf { it.isNotBlank() }?.let { return it }
    val mix = activeMixItems()
    if (mix.isNotEmpty()) {
        return if (mix.size == 1 && mix[0].isBinaural) beat.label
        else mix.joinToString(" + ") { it.name }
    }
    return when (sound) {
        FocusSoundKind.OFF -> "Désactivé"
        FocusSoundKind.BINAURAL -> beat.label
        FocusSoundKind.WHITE -> "Bruit blanc"
        FocusSoundKind.PINK -> "Bruit rose"
        FocusSoundKind.BROWN -> "Bruit brun"
    }
}

private fun FocusTimerUi.isSoundPlayingNow(): Boolean =
    status == FocusStatus.RUNNING && sound.playing && sound.hasActiveSounds()

private fun defaultSoundInfo(sound: FocusSoundKind, beat: BinauralBeat, hasMix: Boolean = false): FocusSoundInfo =
    if (hasMix || sound == FocusSoundKind.OFF) FocusSoundInfo(
        title = "Quel son choisir ?",
        overviewRows = listOf(
            "DES GENS PARLENT À CÔTÉ" to "Bruit blanc. Son souffle clair couvre le mieux les voix : café, open space, télé dans la pièce voisine.",
            "CIRCULATION, VENTILATEUR, RONRONNEMENT" to "Bruit brun. Son grondement couvre les sons graves : circulation, climatisation, bus ou train.",
            "PIÈCE CALME, LONGUE SESSION" to "Bruit rose. Doux et régulier, il se fait oublier pendant des heures de lecture ou d'écriture.",
            "CASQUE, RIEN À COUVRIR" to "Battements binauraux. Focus 14 Hz pour le travail exigeant, Calme 10 Hz pour se poser, Profond 6 Hz pour chercher des idées.",
            "UN SON NATUREL" to "Pluie, Ruisseau ou Vent pour un fond régulier ; Vagues pour ralentir ; Oiseaux pour un travail léger ; Cheminée ou Train pour une chaleur constante ; Café si tu aimes avoir du monde autour. Vent et Vagues sont créés sur la tablette, les autres sont des téléchargements gratuits de 1 à 2 Mo.",
            "MÉLANGE JUSQU'À 3 SONS" to "Chaque son est simple, alors combine-les : Pluie + Tonnerre pour un orage, Pluie + Café pour un café sous la pluie, Pluie + Cheminée pour une soirée douillette. Chacun a son curseur sous « Plus de sons ».",
        ),
        safetyNote = "Chacun réagit différemment : essaie chaque son pendant une session et garde ce qui marche.",
    ) else when (sound) {
        FocusSoundKind.OFF -> defaultSoundInfo(FocusSoundKind.OFF, beat, hasMix = false)
        FocusSoundKind.BINAURAL -> FocusSoundInfo(
            title = "Binaural · ${beat.label}",
            headphonesNotice = "Casque nécessaire : chaque oreille reçoit un son légèrement différent.",
            whatItIs = "Deux sons discrets séparés de ${beat.hz} Hz, un dans chaque oreille, perçus comme une lente pulsation.",
            whenToUseIt = when (beat) {
                BinauralBeat.FOCUS_14 -> "Étudier, résoudre des problèmes ou lire un texte difficile en restant alerte."
                BinauralBeat.CALM_10 -> "Se poser quand tu es agité ou tendu, ou un travail calme comme relire des notes."
                BinauralBeat.DEEP_6 -> "Chercher des idées, dessiner, laisser vagabonder l'esprit. Peut rendre somnolent : à éviter pour un travail minutieux."
            },
            tryAnother = "Il y a du bruit à couvrir : ces sons sont discrets, préfère Blanc (voix) ou Brun (bruits graves). Sans casque : utilise plutôt un bruit.",
            how = "Casque stéréo, à volume bas et confortable.",
            didYouKnow = "La pulsation est créée par ton cerveau, pas par le son. Sur haut-parleurs, les deux sons atteignent les deux oreilles et elle disparaît.",
            safetyNote = "Ne pas utiliser en conduisant ; arrête si c'est désagréable.",
        )
        FocusSoundKind.WHITE -> FocusSoundInfo(
            title = "À propos du bruit blanc",
            whatItIs = "Un souffle clair et régulier, avec la même énergie à chaque fréquence, comme une radio mal réglée ou un gros ventilateur.",
            whenToUseIt = "Des gens parlent à côté : café, open space, télé voisine. Des trois bruits, c'est lui qui couvre le mieux les voix.",
            tryAnother = "Il devient agressif à la longue (Rose est plus doux), ou le bruit ambiant est grave, comme la circulation (Brun le couvre mieux).",
            how = "Juste assez fort pour estomper les voix ; sur haut-parleurs ou casque.",
            didYouKnow = "Son nom vient de la lumière blanche, qui mélange toutes les couleurs à parts égales.",
        )
        FocusSoundKind.PINK -> FocusSoundInfo(
            title = "À propos du bruit rose",
            whatItIs = "Un souffle plus doux et plus rond que le bruit blanc, comme une pluie régulière ou le vent dans les feuilles.",
            whenToUseIt = "Une pièce plutôt calme et une longue session de lecture ou d'écriture : on oublie vite qu'il est là.",
            tryAnother = "Les voix passent encore (Blanc les couvre mieux), ou il y a un grondement autour de toi (Brun).",
            how = "Volume bas ; sur haut-parleurs ou casque.",
            didYouKnow = "Son énergie diminue de moitié quand la fréquence double : chaque octave a la même part. C'est pourquoi il paraît équilibré.",
        )
        FocusSoundKind.BROWN -> FocusSoundInfo(
            title = "À propos du bruit brun",
            whatItIs = "Un grondement grave et régulier, comme une cascade ou une cabine d'avion.",
            whenToUseIt = "Un bruit grave et constant autour de toi : circulation, climatisation, ventilateur, bus ou train. Bien aussi si les souffles te fatiguent.",
            tryAnother = "Ce sont les voix qui te gênent : le grondement les masque mal, utilise Blanc.",
            how = "Volume bas ; les petits haut-parleurs perdent les graves, le casque est plus riche.",
            didYouKnow = "Il doit son nom au mouvement brownien (et au botaniste Robert Brown), pas à la couleur.",
        )
    }

private fun defaultItemInfo(item: FocusSoundLibraryItem, beat: BinauralBeat): FocusSoundInfo = when {
    item.info != null -> item.info
    item.isBinaural || item.id.equals("binaural", ignoreCase = true) -> defaultSoundInfo(FocusSoundKind.BINAURAL, beat)
    item.id.equals("white", ignoreCase = true) -> defaultSoundInfo(FocusSoundKind.WHITE, beat)
    item.id.equals("pink", ignoreCase = true) -> defaultSoundInfo(FocusSoundKind.PINK, beat)
    item.id.equals("brown", ignoreCase = true) -> defaultSoundInfo(FocusSoundKind.BROWN, beat)
    else -> FocusSoundInfo(
        title = "À propos : ${item.name}",
        whatItIs = "Un son enregistré de ta sonothèque Focus.",
        how = "Sur haut-parleurs ou casque. Mélange jusqu'à 3 sons dans la sonothèque.",
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusSoundSection(
    sound: FocusSoundUi,
    timerStatus: FocusStatus,
    expanded: Boolean,
    onToggleExpanded: (Boolean) -> Unit,
    onOpenInfo: () -> Unit,
    onOpenLibrary: () -> Unit,
    onPickSound: (FocusSoundKind) -> Unit,
    onPickBeat: (BinauralBeat) -> Unit,
    onSoundVolume: (Float) -> Unit,
    onToggleLibrarySound: (String) -> Unit,
    onClearMix: () -> Unit,
    onDismissMaxMixHint: () -> Unit,
) {
    val c = Oi.colors
    val activeMix = sound.activeMixItems()
    val hasSound = sound.hasActiveSounds()
    val binauralSelected = sound.sound == FocusSoundKind.BINAURAL || activeMix.any { it.isBinaural }
    val paused = hasSound && (sound.paused || timerStatus == FocusStatus.PAUSED)
    val playing = hasSound && !paused && sound.playing && timerStatus == FocusStatus.RUNNING
    val dark = LocalDarkUi.current
    val pausedFg = if (dark) FocusAccentColors.Paused else FocusAccentColors.PausedTextLight
    val pausedSoft = FocusAccentColors.Paused.copy(alpha = 0.16f)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
        if (!expanded) {
            val rowBg = when {
                paused -> pausedSoft
                playing -> c.primarySoft
                else -> c.field
            }
            val rowBorder = when {
                paused -> FocusAccentColors.Paused
                playing -> c.primary
                else -> null
            }
            val iconTint = when {
                paused -> pausedFg
                playing -> c.onPrimarySoft
                else -> c.textMuted
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(rowBg)
                    .then(if (rowBorder != null) Modifier.border(1.dp, rowBorder, RoundedCornerShape(14.dp)) else Modifier)
                    .clickable { onToggleExpanded(true) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SymIcon(Sym.Headphones, size = 18.dp, tint = iconTint)
                Text(
                    "Son · ${sound.summaryLabel()}",
                    style = OiType.Label.copy(
                        fontSize = 13.5.sp,
                        fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (hasSound) c.text else c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                when {
                    paused -> {
                        Box(
                            Modifier
                                .height(22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(pausedSoft)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("En pause", style = OiType.Count.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = pausedFg)
                        }
                    }
                    playing -> {
                        Box(
                            Modifier
                                .height(22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(c.primarySoft)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SymIcon(Sym.GraphicEq, size = 14.dp, tint = c.onPrimarySoft, contentDescription = "Son en cours")
                        }
                    }
                }
                SymIcon(Sym.ChevronRight, size = 18.dp, tint = iconTint)
            }
        } else {
            val activeAccent = if (paused) FocusAccentColors.Paused else if (hasSound) c.primary else c.textMuted
            val activeIconTint = when {
                paused -> pausedFg
                hasSound -> c.onPrimarySoft
                else -> c.textMuted
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth().height(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SymIcon(Sym.Headphones, size = 18.dp, tint = activeIconTint)
                    Text("Son", style = OiType.LabelStrong.copy(fontSize = 13.5.sp), color = c.text)
                    Text(
                        "· ${sound.compactLabel()}",
                        style = OiType.Meta.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = if (hasSound && !paused) c.onPrimarySoft else c.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (paused) {
                        Row(
                            Modifier
                                .height(22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(pausedSoft)
                                .border(1.dp, FocusAccentColors.Paused, RoundedCornerShape(11.dp))
                                .padding(start = 6.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            SymIcon(Sym.Pause, size = 12.dp, tint = pausedFg)
                            Text("En pause", style = OiType.Count.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = pausedFg)
                        }
                    }
                    OiIconButton(Sym.Info, "À propos : ${sound.summaryLabel()}", onOpenInfo, size = 28.dp, iconSize = 16.dp, background = c.field, tint = c.textMuted)
                    OiIconButton(Sym.ExpandMore, "Masquer les réglages du son", { onToggleExpanded(false) }, size = 28.dp, iconSize = 18.dp, background = c.field, tint = c.textMuted)
                }

                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FocusSoundChip(
                        label = "Désactivé",
                        selected = !hasSound,
                        onClick = onClearMix,
                    )
                    if (sound.libraryItems.isNotEmpty()) {
                        val readyItems = sound.libraryItems.filter { item ->
                            item.category == FocusLibraryCategory.GENERATED ||
                                item.category == FocusLibraryCategory.OWN ||
                                item.downloadState == FocusDownloadState.DOWNLOADED ||
                                item.inMix
                        }
                        readyItems.forEach { item ->
                            val icon = if (item.category != FocusLibraryCategory.GENERATED) item.sym else null
                            FocusSoundChip(
                                label = item.name,
                                selected = item.inMix,
                                sym = icon,
                                onClick = { onToggleLibrarySound(item.id) },
                            )
                        }
                    } else {
                        FocusSoundKind.entries.filter { it != FocusSoundKind.OFF }.forEach { kind ->
                            FocusSoundChip(
                                label = kind.label,
                                selected = sound.sound == kind,
                                onClick = { onPickSound(kind) },
                            )
                        }
                    }
                    FocusSoundMoreChip(onClick = onOpenLibrary)
                }

                if (sound.showMaxMixHint) {
                    MaxMixHintBanner(maxSounds = sound.maxMixSounds, onDismiss = onDismissMaxMixHint)
                }

                if (binauralSelected) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BinauralBeat.entries.forEach { beat ->
                            FocusSoundChip(
                                label = beat.label,
                                selected = sound.beat == beat,
                                compact = true,
                                onClick = { onPickBeat(beat) },
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SymIcon(Sym.Headphones, size = 14.dp, tint = c.textMuted)
                        Text("Casque nécessaire", style = OiType.Meta.copy(fontSize = 12.sp), color = c.textMuted)
                    }
                }

                Row(
                    Modifier.fillMaxWidth().height(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SymIcon(Sym.VolumeMute, size = 18.dp, tint = c.textMuted)
                    OiSlider(
                        fraction = sound.volume,
                        onChange = onSoundVolume,
                        modifier = Modifier.weight(1f),
                        activeColor = activeAccent,
                    )
                    SymIcon(Sym.VolumeUp, size = 18.dp, tint = if (paused) pausedFg else if (hasSound) c.primary else c.textMuted)
                }
            }
        }
    }
}

@Composable
private fun FocusSoundChip(
    label: String,
    selected: Boolean,
    compact: Boolean = false,
    sym: String? = null,
    onClick: () -> Unit,
) {
    val c = Oi.colors
    val h = if (compact) 30.dp else 32.dp
    val shape = RoundedCornerShape(16.dp)
    val startPad = if (sym != null) 9.dp else 11.dp
    Row(
        Modifier
            .height(h)
            .clip(shape)
            .background(if (selected) c.primarySoft else c.field)
            .then(if (selected) Modifier.border(1.dp, c.primary, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = startPad, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (sym != null) {
            SymIcon(sym, size = 15.dp, tint = if (selected) c.onPrimarySoft else c.textMuted)
        }
        Text(
            label,
            style = if (selected) OiType.Button.copy(fontSize = if (compact) 12.5.sp else 13.sp) else OiType.Count.copy(fontSize = if (compact) 12.5.sp else 13.sp),
            color = if (selected) c.onPrimarySoft else c.textMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun FocusSoundMoreChip(onClick: () -> Unit) {
    val c = Oi.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .height(32.dp)
            .clip(shape)
            .background(c.field)
            .border(1.dp, c.outline, shape)
            .clickable(onClick = onClick)
            .padding(start = 9.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SymIcon(Sym.LibraryMusic, size = 15.dp, tint = c.primary)
        Text("Plus de sons", style = OiType.Button.copy(fontSize = 13.sp), color = c.text, maxLines = 1)
    }
}

@Composable
private fun MaxMixHintBanner(maxSounds: Int, onDismiss: () -> Unit) {
    val dark = LocalDarkUi.current
    val fg = if (dark) FocusAccentColors.Paused else FocusAccentColors.PausedTextLight
    val bg = FocusAccentColors.Paused.copy(alpha = 0.16f)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, FocusAccentColors.Paused, RoundedCornerShape(10.dp))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        SymIcon(Sym.Info, size = 14.dp, tint = fg)
        Text(
            "$maxSounds sons au maximum : retires-en un d'abord",
            style = OiType.Meta.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = fg,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FocusSoundLibrarySheet(
    sound: FocusSoundUi,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onPickBeat: (BinauralBeat) -> Unit,
    onToggleLibrarySound: (String) -> Unit,
    onSoundMixVolume: (String, Float) -> Unit,
    onClearMix: () -> Unit,
    onDownloadSound: (String) -> Unit,
    onDownloadAllSounds: () -> Unit,
    onCancelDownload: (String?) -> Unit,
    onDeleteSound: (String) -> Unit,
    onOpenRename: (FocusSoundLibraryItem) -> Unit,
    onAddOwnSound: () -> Unit,
    onDismissImportError: () -> Unit,
    onDismissMaxMixHint: () -> Unit,
    onOpenItemInfo: (FocusSoundLibraryItem) -> Unit,
) {
    val c = Oi.colors
    val activeMix = sound.activeMixItems()
    val generated = sound.libraryItems.filter { it.category == FocusLibraryCategory.GENERATED }
    val nature = sound.libraryItems.filter { it.category == FocusLibraryCategory.NATURE }
    val own = sound.libraryItems.filter { it.category == FocusLibraryCategory.OWN }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OiIconButton(Sym.ArrowBack, "Retour au minuteur", onBack, size = 34.dp, iconSize = 18.dp, background = c.field, tint = c.text)
            Text(
                "Sonothèque",
                style = OiType.Section.copy(fontSize = 16.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            OiIconButton(Sym.Close, "Fermer le minuteur", onClose, size = 34.dp, iconSize = 18.dp, background = c.field)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))

        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (activeMix.isNotEmpty()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "TON MÉLANGE · ${activeMix.size} SUR ${sound.maxMixSounds}",
                            style = OiType.Caps.copy(fontSize = 11.sp),
                            color = c.textFaint,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Effacer",
                            style = OiType.Button.copy(fontSize = 12.sp),
                            color = c.primary,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClearMix).padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    activeMix.forEach { item ->
                        LibraryMixRow(
                            item = item,
                            beat = sound.beat,
                            onPickBeat = onPickBeat,
                            onVolumeChange = { v -> onSoundMixVolume(item.id, v) },
                            onRemove = { onToggleLibrarySound(item.id) },
                        )
                    }
                }
            }

            if (sound.showMaxMixHint) {
                MaxMixHintBanner(maxSounds = sound.maxMixSounds, onDismiss = onDismissMaxMixHint)
            }

            if (generated.isNotEmpty()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GÉNÉRÉS · TOUJOURS DISPONIBLES", style = OiType.Caps.copy(fontSize = 11.sp), color = c.textFaint)
                    generated.chunked(3).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { item ->
                                SoundLibraryTile(
                                    item = item,
                                    compact = true,
                                    modifier = Modifier.weight(1f),
                                    onTap = { onToggleLibrarySound(item.id) },
                                    onOpenInfo = { onOpenItemInfo(item) },
                                    onDelete = {},
                                    onRename = {},
                                )
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("SONS DE LA NATURE", style = OiType.Caps.copy(fontSize = 11.sp), color = c.textFaint, modifier = Modifier.weight(1f))
                    DownloadAllActionPill(
                        state = sound.downloadAll,
                        onDownloadAll = onDownloadAllSounds,
                        onCancel = { onCancelDownload(null) },
                    )
                }
                nature.chunked(3).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { item ->
                            SoundLibraryTile(
                                item = item,
                                modifier = Modifier.weight(1f),
                                onTap = {
                                    when (item.downloadState) {
                                        FocusDownloadState.NOT_DOWNLOADED, FocusDownloadState.FAILED -> onDownloadSound(item.id)
                                        FocusDownloadState.DOWNLOADING -> onCancelDownload(item.id)
                                        FocusDownloadState.DOWNLOADED, FocusDownloadState.AVAILABLE -> onToggleLibrarySound(item.id)
                                    }
                                },
                                onOpenInfo = { onOpenItemInfo(item) },
                                onDelete = { onDeleteSound(item.id) },
                                onRename = {},
                            )
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TES SONS", style = OiType.Caps.copy(fontSize = 11.sp), color = c.textFaint)
                val ownSlots = buildList<(@Composable (Modifier) -> Unit)> {
                    own.forEach { item ->
                        add { mod ->
                            SoundLibraryTile(
                                item = item,
                                modifier = mod,
                                onTap = { onToggleLibrarySound(item.id) },
                                onOpenInfo = {},
                                onDelete = { onDeleteSound(item.id) },
                                onRename = { onOpenRename(item) },
                            )
                        }
                    }
                    sound.ownImport.addingFileName?.let { fileName ->
                        add { mod -> AddingSoundTile(fileName = fileName, modifier = mod) }
                    }
                    add { mod -> AddOwnSoundTile(onClick = onAddOwnSound, modifier = mod) }
                }
                ownSlots.chunked(3).forEach { rowSlots ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowSlots.forEach { render -> render(Modifier.weight(1f)) }
                        repeat(3 - rowSlots.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                sound.ownImport.errorMessage?.let { err ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.danger.copy(alpha = 0.12f))
                            .border(1.dp, c.danger, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        SymIcon(Sym.Info, size = 15.dp, tint = c.danger)
                        Text(err, style = OiType.Meta.copy(fontSize = 11.5.sp, lineHeight = 16.sp), color = c.danger, modifier = Modifier.weight(1f))
                        SymIcon(Sym.Close, size = 15.dp, tint = c.textMuted, modifier = Modifier.clip(CircleShape).clickable(onClick = onDismissImportError))
                    }
                }
                Text(
                    "Ajoute un fichier MP3, WAV, FLAC, OGG ou M4A de cette tablette. Enregistrements gratuits : freesound.org (filtre CC0).",
                    style = OiType.Meta.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                    color = c.textFaint,
                )
            }
        }
    }
}

@Composable
private fun LibraryMixRow(
    item: FocusSoundLibraryItem,
    beat: BinauralBeat,
    onPickBeat: (BinauralBeat) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onRemove: () -> Unit,
) {
    val c = Oi.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.field)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SymIcon(item.sym, size = 18.dp, tint = c.primary)
            Text(
                item.name,
                style = OiType.LabelStrong.copy(fontSize = 13.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(68.dp),
            )
            OiSlider(
                fraction = item.volume,
                onChange = onVolumeChange,
                modifier = Modifier.weight(1f),
            )
            OiIconButton(Sym.Close, "Retirer ${item.name}", onRemove, size = 24.dp, iconSize = 14.dp, background = c.card, tint = c.textMuted)
        }
        if (item.isBinaural) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                BinauralBeat.entries.forEach { b ->
                    val sel = beat == b
                    Box(
                        Modifier
                            .height(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) c.primarySoft else c.card)
                            .then(if (sel) Modifier.border(1.dp, c.primary, RoundedCornerShape(12.dp)) else Modifier)
                            .clickable { onPickBeat(b) }
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            b.label,
                            style = if (sel) OiType.Button.copy(fontSize = 11.5.sp) else OiType.Count.copy(fontSize = 11.5.sp),
                            color = if (sel) c.onPrimarySoft else c.textMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadAllActionPill(
    state: FocusDownloadAllUi,
    onDownloadAll: () -> Unit,
    onCancel: () -> Unit,
) {
    val c = Oi.colors
    when {
        state.downloading -> {
            val label = state.progressLabel.ifBlank { "${state.completedCount}/${state.totalCount}" }
            Row(
                Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(c.field)
                    .border(1.dp, c.primary, RoundedCornerShape(13.dp))
                    .padding(start = 8.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = c.primary, trackColor = c.outline)
                Text(label, style = OiType.Count.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = c.text)
                Text(
                    "Annuler",
                    style = OiType.Button.copy(fontSize = 11.sp),
                    color = c.danger,
                    modifier = Modifier.clickable(onClick = onCancel),
                )
            }
        }
        state.allDownloaded -> {
            Row(
                Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(c.field)
                    .padding(start = 8.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                SymIcon(Sym.DownloadDone, size = 14.dp, tint = c.textFaint)
                Text("Tout est téléchargé", style = OiType.Count.copy(fontSize = 11.5.sp), color = c.textFaint)
            }
        }
        else -> {
            Row(
                Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(c.primarySoft)
                    .border(1.dp, c.primary, RoundedCornerShape(13.dp))
                    .clickable(onClick = onDownloadAll)
                    .padding(start = 8.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                SymIcon(Sym.Download, size = 14.dp, tint = c.onPrimarySoft)
                Text("Tout télécharger · ${state.totalLabel}", style = OiType.Button.copy(fontSize = 11.5.sp), color = c.onPrimarySoft, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SoundLibraryTile(
    item: FocusSoundLibraryItem,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onTap: () -> Unit,
    onOpenInfo: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
) {
    val c = Oi.colors
    var menuOpen by remember { mutableStateOf(false) }
    val canMenu = (item.category == FocusLibraryCategory.NATURE && item.downloadState == FocusDownloadState.DOWNLOADED) ||
        item.category == FocusLibraryCategory.OWN
    val shape = RoundedCornerShape(14.dp)
    val inMix = item.inMix
    val bg = if (inMix) c.primarySoft else c.field
    val borderColor = when {
        inMix -> c.primary
        item.downloadState == FocusDownloadState.DOWNLOADING -> c.primary
        item.downloadState == FocusDownloadState.FAILED -> c.danger
        item.downloadState == FocusDownloadState.DOWNLOADED || item.category == FocusLibraryCategory.OWN -> c.outline
        else -> null
    }
    val h = if (compact) 60.dp else 70.dp

    Box(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(h)
                .clip(shape)
                .background(bg)
                .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = if (canMenu) ({ menuOpen = true }) else null,
                )
                .padding(horizontal = 6.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when (item.downloadState) {
                    FocusDownloadState.DOWNLOADING -> {
                        val p = item.downloadProgress.coerceIn(0f, 1f)
                        CircularProgressIndicator(
                            progress = { if (p > 0f) p else 0.25f },
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = c.primary,
                            trackColor = c.outline,
                        )
                    }
                    else -> {
                        val iconTint = when {
                            inMix -> c.onPrimarySoft
                            item.downloadState == FocusDownloadState.FAILED -> c.textFaint
                            item.downloadState == FocusDownloadState.NOT_DOWNLOADED -> c.textMuted
                            else -> c.text
                        }
                        SymIcon(item.sym, size = 20.dp, tint = iconTint)
                    }
                }
                Text(
                    item.name,
                    style = if (inMix) OiType.Button.copy(fontSize = 11.5.sp) else OiType.Count.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                    color = when {
                        inMix -> c.onPrimarySoft
                        item.downloadState == FocusDownloadState.FAILED -> c.textMuted
                        else -> c.text
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                when (item.downloadState) {
                    FocusDownloadState.NOT_DOWNLOADED -> if (item.sizeLabel.isNotBlank()) {
                        Text(item.sizeLabel, style = OiType.Meta.copy(fontSize = 10.5.sp), color = c.textFaint, maxLines = 1)
                    }
                    FocusDownloadState.DOWNLOADING -> {
                        val pct = (item.downloadProgress.coerceIn(0f, 1f) * 100).roundToInt()
                        Text("$pct%", style = OiType.Count.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold), color = c.primary, maxLines = 1)
                    }
                    FocusDownloadState.FAILED -> Text("Réessayer", style = OiType.Count.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold), color = c.danger, maxLines = 1)
                    FocusDownloadState.AVAILABLE, FocusDownloadState.DOWNLOADED -> Unit
                }
            }

            if (inMix) {
                Box(Modifier.align(Alignment.TopEnd).padding(2.dp).size(7.dp).clip(CircleShape).background(c.primary))
            } else if (item.downloadState == FocusDownloadState.NOT_DOWNLOADED) {
                SymIcon(Sym.Download, size = 13.dp, tint = c.textFaint, modifier = Modifier.align(Alignment.TopEnd))
            } else if (item.downloadState == FocusDownloadState.DOWNLOADING) {
                SymIcon(Sym.Close, size = 12.dp, tint = c.textMuted, modifier = Modifier.align(Alignment.TopEnd))
            }
        }

        if (canMenu && menuOpen) {
            // Long-press actions on the tile itself (a menu inside the floating card would be placed relative to the screen).
            Row(
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(c.card)
                    .border(1.dp, c.primary, shape),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                if (item.category == FocusLibraryCategory.NATURE) {
                    OiIconButton(Sym.Info, "À propos : ${item.name}", { menuOpen = false; onOpenInfo() }, size = 30.dp, iconSize = 16.dp, background = c.field, tint = c.text)
                    OiIconButton(Sym.Delete, "Supprimer le téléchargement de ${item.name}", { menuOpen = false; onDelete() }, size = 30.dp, iconSize = 16.dp, background = c.danger.copy(alpha = 0.14f), tint = c.danger)
                } else {
                    OiIconButton(Sym.Edit, "Renommer ${item.name}", { menuOpen = false; onRename() }, size = 30.dp, iconSize = 16.dp, background = c.field, tint = c.text)
                    OiIconButton(Sym.Delete, "Supprimer ${item.name}", { menuOpen = false; onDelete() }, size = 30.dp, iconSize = 16.dp, background = c.danger.copy(alpha = 0.14f), tint = c.danger)
                }
                OiIconButton(Sym.Close, "Fermer", { menuOpen = false }, size = 30.dp, iconSize = 16.dp, background = c.field, tint = c.textMuted)
            }
        }
    }
}

@Composable
private fun AddingSoundTile(fileName: String, modifier: Modifier = Modifier) {
    val c = Oi.colors
    Column(
        modifier
            .height(70.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.field)
            .border(1.dp, c.primary, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.5.dp, color = c.primary, trackColor = c.outline)
        Text("Ajout…", style = OiType.Button.copy(fontSize = 11.5.sp), color = c.text, maxLines = 1)
        Text(fileName, style = OiType.Meta.copy(fontSize = 9.5.sp), color = c.textFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AddOwnSoundTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Oi.colors
    Column(
        modifier
            .height(70.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.field)
            .border(1.dp, c.outline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        SymIcon(Sym.Add, size = 22.dp, tint = c.primary)
        Text("Ajouter", style = OiType.Button.copy(fontSize = 12.sp), color = c.text, maxLines = 1)
    }
}

@Composable
private fun FocusRenameSoundDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var tfv by remember(initialName) { mutableStateOf(TextFieldValue(initialName, TextRange(initialName.length))) }
    val trimmed = tfv.text.trim()
    val valid = trimmed.isNotEmpty()
    OiDialog(onDismiss = onDismiss, width = 340.dp, gap = 14.dp) {
        OiDialogTitle("Renommer le son")
        OiTextField(
            value = tfv,
            onValueChange = { tfv = it },
            placeholder = "Nom du son",
            onDone = { if (valid) onSave(trimmed) },
        )
        OiDialogActions {
            OiButton("Annuler", onDismiss, kind = OiButtonKind.Secondary)
            OiButton("Enregistrer", { if (valid) onSave(trimmed) }, enabled = valid)
        }
    }
}

@Composable
private fun FocusSoundInfoSheet(
    info: FocusSoundInfo,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val c = Oi.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OiIconButton(Sym.ArrowBack, "Retour", onBack, size = 34.dp, iconSize = 18.dp, background = c.field, tint = c.text)
            Text(
                info.title,
                style = OiType.Section.copy(fontSize = 16.sp),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            OiIconButton(Sym.Close, "Fermer le minuteur", onClose, size = 34.dp, iconSize = 18.dp, background = c.field)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))

        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            info.headphonesNotice?.let { notice ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.primarySoft)
                        .border(1.dp, c.primary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SymIcon(Sym.Headphones, size = 18.dp, tint = c.onPrimarySoft)
                    Text(notice, style = OiType.Button.copy(fontSize = 12.5.sp, lineHeight = 17.sp), color = c.onPrimarySoft)
                }
            }

            if (info.overviewRows.isNotEmpty()) {
                Text(
                    "Choisis selon ce qui t'entoure, ou superpose jusqu'à 3 sons dans la sonothèque.",
                    style = OiType.Body.copy(fontSize = 13.sp, lineHeight = 19.sp),
                    color = c.textMuted,
                )
                info.overviewRows.forEach { (heading, body) ->
                    SoundInfoBlock(heading, body)
                }
            } else {
                if (info.whatItIs.isNotBlank()) SoundInfoBlock("CE QUE C'EST", info.whatItIs)
                if (info.whenToUseIt.isNotBlank()) SoundInfoBlock("IDÉAL POUR", info.whenToUseIt)
                if (info.tryAnother.isNotBlank()) SoundInfoBlock("ESSAIE AUTRE CHOSE SI", info.tryAnother)
                if (info.how.isNotBlank()) SoundInfoBlock("HOW", info.how)
                if (info.didYouKnow.isNotBlank()) SoundInfoBlock("LE SAVAIS-TU ?", info.didYouKnow, mutedBody = true)
            }

            info.safetyNote?.let { safety ->
                Text(
                    safety,
                    style = OiType.Meta.copy(fontSize = 12.sp, lineHeight = 17.sp),
                    color = c.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }

            info.credit?.let { creditLine ->
                Text(
                    creditLine,
                    style = OiType.Meta.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                    color = c.textFaint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }

            OiButton("Compris", onBack, Modifier.fillMaxWidth().padding(top = 2.dp), kind = OiButtonKind.Secondary)
        }
    }
}

@Composable
private fun SoundInfoBlock(label: String, body: String, mutedBody: Boolean = false) {
    val c = Oi.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.field).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = OiType.Caps.copy(fontSize = 11.sp), color = c.onPrimarySoft)
        Text(body, style = OiType.Body.copy(fontSize = 13.sp, lineHeight = 19.sp), color = if (mutedBody) c.textMuted else c.text)
    }
}

// ---- Editor Chip & Trigger ---------------------------------------------------------------------

/** Compact live Focus pill for the Editor's RightCluster (visible in edit & view-only modes). */
@Composable
fun EditorFocusChip(
    state: FocusTimerUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = phasePalette(state.phase, state.status)
    Row(
        modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(pal.soft)
            .border(1.dp, pal.accent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(pal.accent))
        Text(
            formatFocusClock(state.remainingSeconds),
            style = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, fontFeatureSettings = "tnum"),
            color = pal.onSoft,
            maxLines = 1,
        )
        if (state.isSoundPlayingNow()) {
            SymIcon(Sym.Headphones, size = 14.dp, tint = pal.onSoft, contentDescription = "Son en cours")
        }
    }
}

/** Shows the live [EditorFocusChip] while a timer is active, or the 40-dp timer icon when idle. */
@Composable
internal fun EditorFocusTrigger(
    state: FocusTimerUi,
    open: Boolean,
    onClick: () -> Unit,
) {
    if (state.status == FocusStatus.IDLE) {
        ClusterButton(Sym.Timer, "Minuteur Focus", on = open, onClick = onClick)
    } else {
        EditorFocusChip(state, onClick)
    }
}

// ---- Library Home, Sidebar & Portrait Rail -----------------------------------------------------

/** Library Home TopBar pill: shows "Focus" when idle, or phase-tinted live countdown when active. */
@Composable
fun LibraryFocusTopButton(
    state: FocusTimerUi,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val c = Oi.colors
    val active = state.status != FocusStatus.IDLE
    val pal = phasePalette(state.phase, state.status)
    val h = if (compact) 44.dp else 46.dp
    Row(
        Modifier
            .height(h)
            .clip(RoundedCornerShape(h / 2))
            .background(if (active) pal.soft else c.field)
            .then(if (active) Modifier.border(1.dp, pal.accent, RoundedCornerShape(h / 2)) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = if (compact) 10.dp else 12.dp, end = if (compact) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        SymIcon(Sym.Timer, size = 18.dp, tint = if (active) pal.onSoft else c.textMuted)
        Text(
            if (active) formatFocusClock(state.remainingSeconds) else "Focus",
            style = OiType.Button.copy(fontSize = 13.5.sp, fontFeatureSettings = "tnum"),
            color = if (active) pal.onSoft else c.text,
            maxLines = 1,
        )
        if (active && state.isSoundPlayingNow()) {
            SymIcon(Sym.Headphones, size = 14.dp, tint = pal.onSoft, contentDescription = "Son en cours")
        }
    }
}

/** Slim active Focus strip placed inside [LibrarySidebar] above Google Drive. */
@Composable
fun SidebarFocusBar(
    state: FocusTimerUi,
    onOpenCard: () -> Unit,
    onPauseResume: () -> Unit,
    onSkip: () -> Unit,
) {
    val c = Oi.colors
    val pal = phasePalette(state.phase, state.status)
    val paused = state.status == FocusStatus.PAUSED
    val title = "${if (paused) "En pause" else state.phase.label} · ${formatFocusClock(state.remainingSeconds)}"
    val sub = buildString {
        append("${state.sessionIndex} sur ${state.sessionsPerCycle}")
        state.linkedTask?.title?.takeIf { state.linkTasksEnabled && it.isNotBlank() }?.let {
            append(" · ")
            append(it)
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(pal.soft)
            .border(1.dp, pal.accent, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenCard)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(pal.accent))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = OiType.Button.copy(fontSize = 13.sp, fontFeatureSettings = "tnum"), color = pal.onSoft, maxLines = 1)
                if (state.isSoundPlayingNow()) {
                    SymIcon(Sym.Headphones, size = 13.dp, tint = pal.onSoft, contentDescription = "Son en cours")
                }
            }
            Text(sub, style = OiType.Meta.copy(fontSize = 11.sp), color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OiIconButton(
            sym = if (paused) Sym.PlayArrow else Sym.Pause,
            contentDescription = if (paused) "Reprendre le focus" else "Mettre en pause",
            onClick = onPauseResume,
            size = 28.dp,
            iconSize = 16.dp,
            background = c.card,
            tint = c.text,
        )
        OiIconButton(
            sym = Sym.SkipNext,
            contentDescription = "Passer la phase",
            onClick = onSkip,
            size = 28.dp,
            iconSize = 16.dp,
            background = c.card,
            tint = c.textMuted,
        )
    }
}

/** Compact countdown badge for the 88-dp [LibraryRail] above Google Drive & Settings. */
@Composable
fun RailFocusBadge(
    state: FocusTimerUi,
    onClick: () -> Unit,
) {
    val pal = phasePalette(state.phase, state.status)
    Column(
        Modifier
            .size(width = 64.dp, height = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(pal.soft)
            .border(1.dp, pal.accent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SymIcon(Sym.Timer, size = if (state.isSoundPlayingNow()) 15.dp else 16.dp, tint = pal.onSoft)
            if (state.isSoundPlayingNow()) {
                SymIcon(Sym.Headphones, size = 13.dp, tint = pal.onSoft, contentDescription = "Son en cours")
            }
        }
        Text(
            formatFocusClock(state.remainingSeconds),
            style = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, fontFeatureSettings = "tnum"),
            color = pal.onSoft,
            maxLines = 1,
        )
    }
}

// ---- Settings → Focus --------------------------------------------------------------------------

/**
 * Full Settings → Focus section (placed under To-do in [LibrarySettingsScreen]):
 * daily stat line, duration sliders, flow/screen switches, alert toggles, and task linking.
 */
@Composable
fun FocusSettingsSection(
    state: FocusSettingsUi,
    onFocusMinutes: (Int) -> Unit,
    onShortBreakMinutes: (Int) -> Unit,
    onLongBreakMinutes: (Int) -> Unit,
    onLongBreakEvery: (Int) -> Unit,
    onAutoStartBreaks: (Boolean) -> Unit,
    onAutoStartFocus: (Boolean) -> Unit,
    onKeepScreenOnFocus: (Boolean) -> Unit,
    onAlertSound: (Boolean) -> Unit,
    onAlertVibrate: (Boolean) -> Unit,
    onLinkTasks: (Boolean) -> Unit,
    showHeaderTotal: Boolean = true,
) {
    val c = Oi.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(
                title = "Durées",
                trailing = if (showHeaderTotal) {
                    {
                        Text(formatFocusTotal(state.todaySessions, state.todayMinutes), style = aiText(12f, FontWeight.Medium), color = c.textMuted)
                    }
                } else null,
            )
            SettingsGroup {
                SettingsSliderRow("Durée du focus", "${state.focusMinutes} min", state.focusMinutes, 5..90, step = 5, onChange = onFocusMinutes)
                SettingsInsetRule()
                SettingsSliderRow("Pause courte", "${state.shortBreakMinutes} min", state.shortBreakMinutes, 1..30, step = 1, onChange = onShortBreakMinutes)
                SettingsInsetRule()
                SettingsSliderRow("Pause longue", "${state.longBreakMinutes} min", state.longBreakMinutes, 5..60, step = 5, onChange = onLongBreakMinutes)
                SettingsInsetRule()
                val sessWord = if (state.longBreakEvery == 1) "session" else "sessions"
                SettingsSliderRow("Pause longue après", "${state.longBreakEvery} $sessWord", state.longBreakEvery, 2..8, step = 1, onChange = onLongBreakEvery)
            }
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel("Comportement et alertes")
            SettingsGroup {
                SettingsSwitchRow(
                    "Lancer les pauses automatiquement",
                    "Commence la pause dès la fin du focus",
                    state.autoStartBreaks,
                    onAutoStartBreaks,
                )
                SettingsInsetRule()
                SettingsSwitchRow(
                    "Lancer le focus suivant automatiquement",
                    "Enchaîne avec la session suivante après une pause",
                    state.autoStartFocus,
                    onAutoStartFocus,
                )
                SettingsInsetRule()
                SettingsSwitchRow(
                    "Garder l'écran allumé pendant le Focus",
                    "Pas de mise en veille pendant un minuteur Focus",
                    state.keepScreenOnFocus,
                    onKeepScreenOnFocus,
                )
                SettingsInsetRule()
                SettingsSwitchRow(
                    "Son de notification",
                    "Joue le son d'alerte du système à la fin d'une phase",
                    state.alertSound,
                    onAlertSound,
                )
                SettingsInsetRule()
                SettingsSwitchRow(
                    "Vibrer",
                    "Courte vibration à chaque changement de phase",
                    state.alertVibrate,
                    onAlertVibrate,
                )
                SettingsInsetRule()
                SettingsSwitchRow(
                    "Associer les sessions aux tâches",
                    "Choisis une tâche dans la carte Focus et compte les sessions terminées",
                    state.linkTasks,
                    onLinkTasks,
                )
            }
        }
    }
}

// ---- Tasks Additions (when Link sessions to tasks = ON) ----------------------------------------

/** Compact "3 ×" badge rendered inside [TaskMetaLine] when task linking is on and count > 0. */
@Composable
fun TaskFocusCountBadge(count: Int) {
    if (count <= 0) return
    val c = Oi.colors
    Row(
        Modifier.height(22.dp).clip(RoundedCornerShape(11.dp)).background(c.field).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SymIcon(Sym.Timer, size = 13.dp, tint = c.textMuted)
        Text("$count ×", style = OiType.Count.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold), color = c.textMuted)
    }
}

/** "FOCUS" row inside [TaskDetailSheet] with session summary + "Focus on this" button. */
@Composable
fun TaskDetailFocusSection(
    sessions: Int,
    totalMinutes: Int,
    onFocusOnThis: () -> Unit,
) {
    val c = Oi.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("FOCUS", style = OiType.Caps, color = c.textFaint, modifier = Modifier.padding(top = 10.dp))
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(c.field).padding(start = 14.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SymIcon(Sym.Timer, size = 20.dp, tint = c.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                val sessText = if (sessions <= 0) "Aucune session de focus"
                else "$sessions ${if (sessions == 1) "session" else "sessions"} de focus"
                Text(sessText, style = OiType.LabelStrong.copy(fontSize = 13.5.sp), color = c.text, maxLines = 1)
                if (totalMinutes > 0) {
                    Text("${formatMinutesSpan(totalMinutes)} au total", style = OiType.Meta.copy(fontSize = 11.5.sp), color = c.textMuted, maxLines = 1)
                }
            }
            Row(
                Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(c.primarySoft).clickable(onClick = onFocusOnThis).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SymIcon(Sym.PlayArrow, size = 16.dp, tint = c.onPrimarySoft)
                Text("Se concentrer dessus", style = OiType.Button.copy(fontSize = 13.sp), color = c.onPrimarySoft, maxLines = 1)
            }
        }
    }
}
