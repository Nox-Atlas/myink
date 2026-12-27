package io.github.parthkinkar.openink.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.parthkinkar.openink.OpeninkApp
import io.github.parthkinkar.openink.ai.cloud.CloudProvider
import io.github.parthkinkar.openink.ai.models.ModelTask
import io.github.parthkinkar.openink.focus.FocusManager
import io.github.parthkinkar.openink.settings.AppSettings
import io.github.parthkinkar.openink.settings.SettingsRepository
import io.github.parthkinkar.openink.settings.ThemeMode
import io.github.parthkinkar.openink.settings.ToolId
import io.github.parthkinkar.openink.settings.ToolbarPosition
import kotlinx.coroutines.delay

/** Legacy full-screen page enum kept for existing MainActivity callers while routing to [SettingsCategory]. */
enum class SettingsPage { MAIN, AI_MODELS }

// Session memory so reopening Library Settings returns to the last viewed category (first time Appearance).
private var lastSessionCategory: SettingsCategory = SettingsCategory.APPEARANCE

/**
 * Rebuilt Library Settings (FigCraft page "Settings rebuild"):
 * - Landscape (`>= 900 dp`): 264 dp category sidebar + searchable list + 760 dp single-column detail pane.
 * - Portrait (`< 900 dp`): grouped category list page (or live search results) -> full-screen category detail.
 */
@Composable
fun LibrarySettingsScreen(
    settings: AppSettings,
    repo: SettingsRepository,
    page: SettingsPage,
    onPage: (SettingsPage) -> Unit,
    onClose: () -> Unit,
    initialCategory: SettingsCategory? = null,
    storageUi: SettingsStorageUi? = null,
    privacyServices: List<PrivacyServiceUi>? = null,
    creditsUi: SettingsCreditsUi = SettingsCreditsUi(),
    onClearCache: () -> Unit = {},
    onOpenFocusLibrary: () -> Unit = {},
    onOpenPrivacyPolicy: (() -> Unit)? = null,
    aiListState: ModelListUiState? = null,
    aiModels: List<ModelListItemUi>? = null,
    aiListActions: ModelListActions? = null,
) {
    val startCategory = remember(page, initialCategory) {
        when {
            initialCategory != null -> initialCategory
            page == SettingsPage.AI_MODELS -> SettingsCategory.AI
            else -> lastSessionCategory
        }
    }
    var selectedCategory by rememberSaveable { mutableStateOf(startCategory) }
    var portraitShowingDetail by rememberSaveable { mutableStateOf(initialCategory != null || page == SettingsPage.AI_MODELS) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var highlightedId by remember { mutableStateOf<String?>(null) }
    var showCreditsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        if (page == SettingsPage.AI_MODELS) {
            selectedCategory = SettingsCategory.AI
            portraitShowingDetail = true
        }
    }
    LaunchedEffect(initialCategory) {
        if (initialCategory != null) {
            selectedCategory = initialCategory
            portraitShowingDetail = true
        }
    }
    LaunchedEffect(highlightedId) {
        if (highlightedId != null) {
            delay(1100L)
            highlightedId = null
        }
    }

    fun selectCategory(cat: SettingsCategory, openDetailInPortrait: Boolean = true) {
        selectedCategory = cat
        lastSessionCategory = cat
        if (openDetailInPortrait) portraitShowingDetail = true
        if (cat == SettingsCategory.AI && page != SettingsPage.AI_MODELS) onPage(SettingsPage.AI_MODELS)
        else if (cat != SettingsCategory.AI && page == SettingsPage.AI_MODELS) onPage(SettingsPage.MAIN)
    }

    val metas = rememberCategoryMetas(settings)
    val searchEntries = remember { settingsSearchIndex() }
    val trimmedQuery = searchQuery.trim()
    val filteredEntries = remember(trimmedQuery, searchEntries) {
        if (trimmedQuery.isEmpty()) emptyList()
        else searchEntries.filter { e ->
            e.title.contains(trimmedQuery, ignoreCase = true) ||
                e.path.contains(trimmedQuery, ignoreCase = true) ||
                e.keywords.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val context = LocalContext.current
    val app = context.applicationContext as OpeninkApp
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val storageWiring = rememberSettingsStorage()
    val resolvedStorage = storageUi ?: storageWiring.ui
    val clearCache = if (storageUi != null) onClearCache else storageWiring.clearCache
    val openPolicy = onOpenPrivacyPolicy ?: { openPrivacyPolicy(context) }
    val resolvedPrivacy = privacyServices ?: rememberPrivacyServices(settings, app)

    BoxWithConstraints(Modifier.fillMaxSize().background(Oi.colors.bg)) {
        val wide = maxWidth >= 900.dp

        BackHandler {
            if (!wide && portraitShowingDetail) {
                portraitShowingDetail = false
            } else {
                onClose()
            }
        }

        if (wide) {
            Row(Modifier.fillMaxSize()) {
                SettingsSidebar(
                    metas = metas,
                    selected = selectedCategory,
                    query = searchQuery,
                    onQuery = { searchQuery = it },
                    searchResults = filteredEntries,
                    highlightedId = highlightedId,
                    onSelectCategory = { cat -> selectCategory(cat, openDetailInPortrait = false) },
                    onPickSearchResult = { entry ->
                    focusManager.clearFocus()
                        selectCategory(entry.category, openDetailInPortrait = false)
                        highlightedId = entry.id
                    },
                    onBack = onClose,
                )
                Box(Modifier.width(1.dp).fillMaxHeight().background(Oi.colors.outline))
                SettingsDetailPane(
                    category = selectedCategory,
                    settings = settings,
                    repo = repo,
                    highlightedId = highlightedId,
                    storageUi = resolvedStorage,
                    privacyServices = resolvedPrivacy,
                    onNavigateCategory = { cat -> selectCategory(cat, openDetailInPortrait = true) },
                    onClearCache = clearCache,
                    onOpenFocusLibrary = onOpenFocusLibrary,
                    onOpenPrivacyPolicy = openPolicy,
                    onOpenCredits = { showCreditsDialog = true },
                    aiListState = aiListState,
                    aiModels = aiModels,
                    aiListActions = aiListActions,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else if (!portraitShowingDetail) {
            SettingsPortraitListPage(
                metas = metas,
                query = searchQuery,
                onQuery = { searchQuery = it },
                searchResults = filteredEntries,
                onSelectCategory = { cat -> selectCategory(cat, openDetailInPortrait = true) },
                onPickSearchResult = { entry ->
                    focusManager.clearFocus()
                    selectCategory(entry.category, openDetailInPortrait = true)
                    highlightedId = entry.id
                },
                onBack = onClose,
            )
        } else {
            SettingsPortraitDetailPage(
                category = selectedCategory,
                settings = settings,
                repo = repo,
                highlightedId = highlightedId,
                storageUi = resolvedStorage,
                privacyServices = resolvedPrivacy,
                onNavigateCategory = { cat -> selectCategory(cat, openDetailInPortrait = true) },
                onClearCache = clearCache,
                onOpenFocusLibrary = onOpenFocusLibrary,
                onOpenPrivacyPolicy = openPolicy,
                onOpenCredits = { showCreditsDialog = true },
                aiListState = aiListState,
                aiModels = aiModels,
                aiListActions = aiListActions,
                onBack = { portraitShowingDetail = false },
            )
        }
    }

    if (showCreditsDialog) {
        SettingsCreditsDialog(credits = creditsUi, onDismiss = { showCreditsDialog = false })
    }
}

@Composable
private fun SettingsSidebar(
    metas: List<SettingsCategoryMeta>,
    selected: SettingsCategory,
    query: String,
    onQuery: (String) -> Unit,
    searchResults: List<SettingsSearchEntry>,
    highlightedId: String?,
    onSelectCategory: (SettingsCategory) -> Unit,
    onPickSearchResult: (SettingsSearchEntry) -> Unit,
    onBack: () -> Unit,
) {
    val c = Oi.colors
    Column(
        Modifier
            .width(264.dp)
            .fillMaxHeight()
            .background(c.sidebar)
            .padding(top = 20.dp, bottom = 16.dp, start = 12.dp, end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c.field)
                    .border(1.dp, c.outline, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                SymIcon(Sym.ArrowBack, size = 18.dp, tint = c.text, contentDescription = "Retour")
            }
            Text("Réglages", style = OiType.Brand, color = c.text, modifier = Modifier.weight(1f))
        }

        OiSearchField(
            query = query,
            onQuery = onQuery,
            placeholder = "Chercher un réglage",
            height = 40.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (query.isNotBlank()) {
                if (searchResults.isEmpty()) {
                    SettingsNoSearchResults(query)
                } else {
                    Text(
                        "${searchResults.size} ${if (searchResults.size == 1) "RÉSULTAT" else "RÉSULTATS"}",
                        style = OiType.Caps.copy(fontSize = 11.5.sp),
                        color = c.textMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        searchResults.forEach { entry ->
                            SettingsSearchResultRow(
                                entry = entry,
                                query = query,
                                selected = highlightedId == entry.id || (highlightedId == null && selected == entry.category),
                                compact = true,
                                onClick = { onPickSearchResult(entry) },
                            )
                        }
                    }
                }
            } else {
                SettingsCategoryGroup.entries.forEach { group ->
                    val groupMetas = metas.filter { it.category.group == group }
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            group.label,
                            style = OiType.Caps.copy(fontSize = 11.5.sp),
                            color = c.textMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                        groupMetas.forEach { meta ->
                            val compactMeta = if (meta.category in setOf(
                                    SettingsCategory.DRIVE, SettingsCategory.TODO, SettingsCategory.FOCUS,
                                )
                            ) meta else meta.copy(status = null)
                            SettingsCategoryItem(
                                meta = compactMeta,
                                selected = meta.category == selected,
                                onClick = { onSelectCategory(meta.category) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPortraitListPage(
    metas: List<SettingsCategoryMeta>,
    query: String,
    onQuery: (String) -> Unit,
    searchResults: List<SettingsSearchEntry>,
    onSelectCategory: (SettingsCategory) -> Unit,
    onPickSearchResult: (SettingsSearchEntry) -> Unit,
    onBack: () -> Unit,
) {
    val c = Oi.colors
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(c.field)
                    .border(1.dp, c.outline, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                SymIcon(Sym.ArrowBack, size = 22.dp, tint = c.text, contentDescription = "Retour")
            }
            Text("Réglages", style = OiType.ScreenTitle, color = c.text, modifier = Modifier.weight(1f))
        }

        OiSearchField(
            query = query,
            onQuery = onQuery,
            placeholder = "Chercher un réglage",
            height = 46.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        if (query.isNotBlank()) {
            if (searchResults.isEmpty()) {
                SettingsNoSearchResults(query)
            } else {
                Text(
                    "${searchResults.size} ${if (searchResults.size == 1) "RÉSULTAT" else "RÉSULTATS"}",
                    style = OiType.Caps,
                    color = c.primary,
                )
                SettingsGroup {
                    searchResults.forEachIndexed { idx, entry ->
                        SettingsSearchResultRow(
                            entry = entry,
                            query = query,
                            selected = false,
                            compact = false,
                            onClick = { onPickSearchResult(entry) },
                        )
                        if (idx < searchResults.lastIndex) SettingsInsetRule()
                    }
                }
            }
        } else {
            SettingsCategoryGroup.entries.forEach { group ->
                val groupMetas = metas.filter { it.category.group == group }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionLabel(group.label)
                    SettingsGroup {
                        groupMetas.forEachIndexed { idx, meta ->
                            SettingsPortraitCategoryRow(meta = meta, onClick = { onSelectCategory(meta.category) })
                            if (idx < groupMetas.lastIndex) SettingsInsetRule()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailPane(
    category: SettingsCategory,
    settings: AppSettings,
    repo: SettingsRepository,
    highlightedId: String?,
    storageUi: SettingsStorageUi,
    privacyServices: List<PrivacyServiceUi>,
    onNavigateCategory: (SettingsCategory) -> Unit,
    onClearCache: () -> Unit,
    onOpenFocusLibrary: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenCredits: () -> Unit,
    aiListState: ModelListUiState?,
    aiModels: List<ModelListItemUi>?,
    aiListActions: ModelListActions?,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    LaunchedEffect(category) { scroll.scrollTo(0) }
    Box(
        modifier
            .verticalScroll(scroll)
            .padding(horizontal = 40.dp, vertical = 32.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            DetailHeader(category = category, showBack = false, onBack = {})
            CategoryBody(
                category = category,
                settings = settings,
                repo = repo,
                wide = true,
                highlightedId = highlightedId,
                storageUi = storageUi,
                privacyServices = privacyServices,
                onNavigateCategory = onNavigateCategory,
                onClearCache = onClearCache,
                onOpenFocusLibrary = onOpenFocusLibrary,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenCredits = onOpenCredits,
                aiListState = aiListState,
                aiModels = aiModels,
                aiListActions = aiListActions,
            )
        }
    }
}

@Composable
private fun SettingsPortraitDetailPage(
    category: SettingsCategory,
    settings: AppSettings,
    repo: SettingsRepository,
    highlightedId: String?,
    storageUi: SettingsStorageUi,
    privacyServices: List<PrivacyServiceUi>,
    onNavigateCategory: (SettingsCategory) -> Unit,
    onClearCache: () -> Unit,
    onOpenFocusLibrary: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenCredits: () -> Unit,
    aiListState: ModelListUiState?,
    aiModels: List<ModelListItemUi>?,
    aiListActions: ModelListActions?,
    onBack: () -> Unit,
) {
    val scroll = rememberScrollState()
    LaunchedEffect(category) { scroll.scrollTo(0) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 28.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        DetailHeader(category = category, showBack = true, onBack = onBack)
        CategoryBody(
            category = category,
            settings = settings,
            repo = repo,
            wide = false,
            highlightedId = highlightedId,
            storageUi = storageUi,
            privacyServices = privacyServices,
            onNavigateCategory = onNavigateCategory,
            onClearCache = onClearCache,
            onOpenFocusLibrary = onOpenFocusLibrary,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onOpenCredits = onOpenCredits,
            aiListState = aiListState,
            aiModels = aiModels,
            aiListActions = aiListActions,
        )
    }
}

@Composable
private fun DetailHeader(category: SettingsCategory, showBack: Boolean, onBack: () -> Unit) {
    val c = Oi.colors
    val app = LocalContext.current.applicationContext as OpeninkApp
    val focusLog by app.focus.log.collectAsState()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (showBack) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(c.field)
                    .border(1.dp, c.outline, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                SymIcon(Sym.ArrowBack, size = 22.dp, tint = c.text, contentDescription = "Retour")
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(category.title, style = OiType.ScreenTitle, color = c.text)
            Text(category.subtitle, style = aiText(13.5f), color = c.textMuted)
        }
        when (category) {
            SettingsCategory.AI -> PrivacyBadge()
            SettingsCategory.FOCUS -> {
                val today = focusLog.days[FocusManager.dayOf(FocusManager.now())] ?: (0 to 0)
                Row(
                    Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.field)
                        .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(formatFocusTotal(today.first, today.second), style = aiText(12.5f, FontWeight.Medium), color = c.textMuted)
                }
            }
            else -> {}
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryBody(
    category: SettingsCategory,
    settings: AppSettings,
    repo: SettingsRepository,
    wide: Boolean,
    highlightedId: String?,
    storageUi: SettingsStorageUi,
    privacyServices: List<PrivacyServiceUi>,
    onNavigateCategory: (SettingsCategory) -> Unit,
    onClearCache: () -> Unit,
    onOpenFocusLibrary: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenCredits: () -> Unit,
    aiListState: ModelListUiState?,
    aiModels: List<ModelListItemUi>?,
    aiListActions: ModelListActions?,
) {
    when (category) {
        SettingsCategory.APPEARANCE -> {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Apparence et écran")
                SettingsGroup {
                    Box(Modifier.flashScrollTarget(highlightedId == "appearance_theme")) {
                        SettingsSegmentedRow(
                            title = "Thème",
                            options = ThemeMode.entries.map { it.label },
                            selected = ThemeMode.entries.indexOf(settings.theme),
                            fontSize = 13.5f,
                            hint = "Le papier garde sa couleur ; le bouton lune d'un carnet active le papier sombre.",
                            highlighted = highlightedId == "appearance_theme",
                            onSelect = { repo.setTheme(ThemeMode.entries[it]) },
                        )
                    }
                    SettingsInsetRule()
                    Box(Modifier.flashScrollTarget(highlightedId == "appearance_awake")) {
                        SettingsSwitchRow(
                            title = "Garder l'écran allumé",
                            hint = "Pas de mise en veille quand un carnet est ouvert. Consomme plus de batterie.",
                            checked = settings.keepScreenOn,
                            onChange = repo::setKeepScreenOn,
                            highlighted = highlightedId == "appearance_awake",
                        )
                    }
                    SettingsInsetRule()
                    Box(Modifier.flashScrollTarget(highlightedId == "appearance_darken_pics")) {
                        SettingsSwitchRow(
                            title = "Assombrir les images en mode nuit",
                            hint = "Désactivé : les photos gardent leurs couleurs ; les PDF importés s'assombrissent toujours avec la page.",
                            checked = settings.nightInvertPictures,
                            onChange = repo::setNightInvertPictures,
                            highlighted = highlightedId == "appearance_darken_pics",
                        )
                    }
                }
            }
        }
        SettingsCategory.NOTEBOOKS -> {
            NotebooksCategoryContent(settings, repo, highlightedId)
        }
        SettingsCategory.HANDWRITING -> {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Reconnaissance")
                Box(Modifier.flashScrollTarget(highlightedId?.startsWith("hw_") == true)) {
                    HandwritingSettingsCard(settings)
                }
                Text(
                    "Ton écriture est lue sur cette tablette et n'est jamais envoyée. L'activation télécharge le modèle de Google pour ta langue, et ML Kit envoie à Google ses données de diagnostic.",
                    style = aiText(12f, lineHeight = 17f),
                    color = Oi.colors.textMuted,
                )
            }
        }
        SettingsCategory.AI -> {
            AiCategoryContent(
                settings = settings,
                repo = repo,
                wide = wide,
                liveListState = aiListState,
                liveModels = aiModels,
                listActions = aiListActions,
            )
        }
        SettingsCategory.DRIVE -> {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Synchronisation et sauvegarde")
                Box(Modifier.flashScrollTarget(highlightedId?.startsWith("drive_") == true)) {
                    DriveSyncCard()
                }
            }
        }
        SettingsCategory.TODO -> {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Synchronisation des tâches")
                Box(Modifier.flashScrollTarget(highlightedId == "todo_sync")) {
                    TodoSyncSettings()
                }
            }
        }
        SettingsCategory.FOCUS -> {
            Box(Modifier.flashScrollTarget(highlightedId?.startsWith("focus_") == true)) {
                FocusSettingsWired()
            }
        }
        SettingsCategory.STORAGE_PRIVACY -> {
            StorageAndPrivacyContent(
                storageUi = storageUi,
                privacyServices = privacyServices,
                highlightedId = highlightedId,
                onNavigateCategory = onNavigateCategory,
                onClearCache = onClearCache,
                onOpenFocusLibrary = onOpenFocusLibrary,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            )
        }
        SettingsCategory.ABOUT -> {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionLabel("Version et code source")
                    Box(Modifier.flashScrollTarget(highlightedId?.startsWith("about_update") == true)) {
                        AboutCard(settings, repo)
                    }
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionLabel("Crédits et licences")
                    SettingsGroup {
                        Box(Modifier.flashScrollTarget(highlightedId == "about_credits")) {
                            SettingsValueChevronRow(
                                title = "Crédits",
                                hint = "Enregistrements des sons Focus (CC0) et bibliothèques open source",
                                highlighted = highlightedId == "about_credits",
                                onClick = onOpenCredits,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.flashScrollTarget(active: Boolean): Modifier {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(active) {
        if (active) requester.bringIntoView()
    }
    return this.bringIntoViewRequester(requester)
}

@Composable
private fun NotebooksCategoryContent(
    settings: AppSettings,
    repo: SettingsRepository,
    highlightedId: String?,
) {
    val c = Oi.colors
    var posOpen by remember { mutableStateOf(false) }
    val shown = settings.toolOrder.count { it !in settings.hiddenTools }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel("Barre d'outils")
            SettingsGroup {
                Box(Modifier.flashScrollTarget(highlightedId == "notebooks_position")) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(settingsHighlightBackground(highlightedId == "notebooks_position"))
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Position", style = aiText(14.5f, FontWeight.Medium), color = c.text)
                            Text("Emplacement de la barre d'outils à l'écran.", style = aiText(12.5f, lineHeight = 17f), color = c.textMuted)
                        }
                        Box {
                            val shape = RoundedCornerShape(18.dp)
                            Row(
                                Modifier
                                    .height(36.dp)
                                    .clip(shape)
                                    .background(c.field)
                                    .border(1.dp, c.outline, shape)
                                    .clickable { posOpen = true }
                                    .padding(start = 14.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(settings.toolbarPosition.label, style = aiText(13.5f, FontWeight.SemiBold), color = c.text)
                                SymIcon(Sym.ExpandMore, size = 18.dp, tint = c.textMuted)
                            }
                            OiMenu(expanded = posOpen, onDismiss = { posOpen = false }) {
                                OiMenuLabel("Position de la barre d'outils")
                                ToolbarPosition.entries.forEach { p ->
                                    val sym = when (p) {
                                        ToolbarPosition.TOP -> Sym.ArrowUpward
                                        ToolbarPosition.BOTTOM -> Sym.ArrowDownward
                                        ToolbarPosition.LEFT -> Sym.ArrowBack
                                        ToolbarPosition.RIGHT -> Sym.ArrowForward
                                    }
                                    OiMenuItem(p.label, sym, onClick = { repo.setToolbarPosition(p); posOpen = false }, selected = p == settings.toolbarPosition)
                                }
                            }
                        }
                    }
                }
                SettingsInsetRule()
                Box(Modifier.flashScrollTarget(highlightedId == "notebooks_tools")) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(settingsHighlightBackground(highlightedId == "notebooks_tools"))
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Outils", style = aiText(14.5f, FontWeight.Medium), color = c.text)
                                Box(
                                    Modifier.height(22.dp).clip(RoundedCornerShape(11.dp)).background(c.primarySoft).padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$shown sur ${settings.toolOrder.size} affichés", style = aiText(11.5f, FontWeight.SemiBold), color = c.onPrimarySoft)
                                }
                            }
                            Text("Glisse la poignée pour réordonner. Désactive pour masquer de la barre.", style = aiText(12.5f, lineHeight = 17f), color = c.textMuted)
                        }
                        val resetShape = RoundedCornerShape(17.dp)
                        Row(
                            Modifier
                                .height(34.dp)
                                .clip(resetShape)
                                .background(c.field)
                                .clickable(onClick = repo::resetToolbar)
                                .padding(start = 10.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SymIcon(Sym.RestartAlt, size = 16.dp, tint = c.textMuted)
                            Text("Réinitialiser", style = aiText(13f, FontWeight.SemiBold), color = c.text)
                        }
                    }
                }
                SettingsInsetRule()
                SettingsToolList(settings, repo)
            }
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel("Stylo et gomme")
            SettingsGroup {
                Box(Modifier.flashScrollTarget(highlightedId == "notebooks_back_to_pen")) {
                    SettingsSwitchRow(
                        title = "Retour au stylo après la gomme",
                        hint = "Reprend le stylo ou le surligneur après un coup de gomme. Les boutons du stylet ne changent pas d'outil.",
                        checked = settings.eraserBackToPen,
                        onChange = repo::setEraserBackToPen,
                        highlighted = highlightedId == "notebooks_back_to_pen",
                    )
                }
                SettingsInsetRule()
                Box(Modifier.flashScrollTarget(highlightedId == "notebooks_scribble_erase")) {
                    SettingsSwitchRow(
                        title = "Gribouiller pour effacer",
                        hint = "Gribouille en va-et-vient sur l'écriture pour effacer traits, mots et formes.",
                        checked = settings.scribbleToErase,
                        onChange = repo::setScribbleToErase,
                        highlighted = highlightedId == "notebooks_scribble_erase",
                    )
                }
            }
        }
    }
}

private fun notebookToolSym(id: ToolId): String = when (id) {
    ToolId.PEN -> Sym.InkPen
    ToolId.HIGHLIGHTER -> Sym.BorderColor
    ToolId.ERASER -> Sym.InkEraser
    ToolId.LASSO -> Sym.LassoSelect
    ToolId.SHAPE -> Sym.Category
    ToolId.TEXT -> Sym.TextFields
    ToolId.IMAGE -> Sym.AddPhotoAlternate
    ToolId.LASER -> Sym.Flare
    ToolId.STICKY -> Sym.StickyNote2
    ToolId.RULER -> Sym.Straighten
    ToolId.CLIPBOARD -> Sym.ContentPaste
    ToolId.TABLE -> Sym.TableChart
}

@Composable
private fun SettingsToolList(settings: AppSettings, repo: SettingsRepository) {
    val c = Oi.colors
    var order by remember(settings.toolOrder) { mutableStateOf(settings.toolOrder) }
    var dragging by remember { mutableStateOf<ToolId?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { 53.dp.toPx() }
    val visibleCount = settings.toolOrder.count { it !in settings.hiddenTools }

    Column {
        order.forEachIndexed { index, tool ->
            key(tool) {
                val isDragged = dragging == tool
                val hidden = tool in settings.hiddenTools
                Column(
                    Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragged) dragOffset else 0f },
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .then(if (isDragged) Modifier.shadow(10.dp, RoundedCornerShape(12.dp)).background(c.card, RoundedCornerShape(12.dp)) else Modifier)
                            .padding(start = 16.dp, end = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SymIcon(
                            Sym.DragIndicator,
                            size = 18.dp,
                            tint = c.textMuted,
                            contentDescription = "Glisser pour déplacer ${tool.label}",
                            modifier = Modifier.pointerInput(tool) {
                                detectDragGestures(
                                    onDragStart = { dragging = tool; dragOffset = 0f },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val i = order.indexOf(tool)
                                        if (dragOffset > rowPx / 2 && i < order.lastIndex) {
                                            order = order.toMutableList().apply { add(i + 1, removeAt(i)) }
                                            dragOffset -= rowPx
                                        } else if (dragOffset < -rowPx / 2 && i > 0) {
                                            order = order.toMutableList().apply { add(i - 1, removeAt(i)) }
                                            dragOffset += rowPx
                                        }
                                    },
                                    onDragEnd = { dragging = null; dragOffset = 0f; repo.setToolOrder(order) },
                                    onDragCancel = { dragging = null; dragOffset = 0f; repo.setToolOrder(order) },
                                )
                            },
                        )
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(c.field), contentAlignment = Alignment.Center) {
                            SymIcon(notebookToolSym(tool), size = 18.dp, tint = if (hidden) c.textMuted else c.text)
                        }
                        Text(
                            tool.label,
                            style = aiText(14.5f, FontWeight.Medium),
                            color = if (hidden) c.textMuted else c.text,
                            modifier = Modifier.weight(1f),
                        )
                        PanelSwitch(
                            checked = !hidden,
                            onChange = { show -> repo.setToolHidden(tool, hidden = !show) },
                            enabled = hidden || visibleCount > 1,
                        )
                    }
                    if (index < order.lastIndex && !isDragged) {
                        SettingsInsetRule()
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageAndPrivacyContent(
    storageUi: SettingsStorageUi,
    privacyServices: List<PrivacyServiceUi>,
    highlightedId: String?,
    onNavigateCategory: (SettingsCategory) -> Unit,
    onClearCache: () -> Unit,
    onOpenFocusLibrary: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel("Stockage sur cette tablette")
            SettingsGroup {
                Box(Modifier.flashScrollTarget(highlightedId == "storage_cache")) {
                    StorageUsageSummaryRow(storage = storageUi, onClearCache = onClearCache)
                }
                storageUi.segments.forEach { seg ->
                    SettingsInsetRule()
                    val onClick: (() -> Unit)? = when {
                        seg.isFocusSounds -> onOpenFocusLibrary
                        seg.targetCategory != null -> ({ onNavigateCategory(seg.targetCategory) })
                        else -> null
                    }
                    StorageBreakdownRow(
                        segment = seg,
                        highlighted = seg.isCache && highlightedId == "storage_cache",
                        onAction = onClick,
                    )
                }
            }
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel("Ce qui quitte cette tablette")
            SettingsGroup {
                privacyServices.forEachIndexed { idx, svc ->
                    PrivacyServiceRow(
                        service = svc,
                        highlighted = highlightedId == "privacy_services",
                        onOpenCategory = { onNavigateCategory(svc.targetCategory) },
                    )
                    SettingsInsetRule()
                    if (idx == privacyServices.lastIndex) {
                        Box(Modifier.flashScrollTarget(highlightedId == "privacy_policy")) {
                            SettingsPrivacyPolicyRow(
                                highlighted = highlightedId == "privacy_policy",
                                onClick = onOpenPrivacyPolicy,
                            )
                        }
                    }
                }
                if (privacyServices.isEmpty()) {
                    SettingsPrivacyPolicyRow(
                        highlighted = highlightedId == "privacy_policy",
                        onClick = onOpenPrivacyPolicy,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberCategoryMetas(settings: AppSettings): List<SettingsCategoryMeta> {
    val app = LocalContext.current.applicationContext as OpeninkApp
    val drive by app.sync.status.collectAsState()
    val todoist by app.todoist.status.collectAsState()
    val focus by app.focus.settings.collectAsState()
    val focusLog by app.focus.log.collectAsState()
    val models by app.models.state.collectAsState()
    val cloud by app.cloud.state.collectAsState()
    val hwState by app.ai.state.collectAsState()

    val shownTools = settings.toolOrder.count { it !in settings.hiddenTools }
    val hwStatus = if (!settings.handwritingOn) "Désactivé" else aiStatus(hwState, settings).let { if (it.failed) "Erreur" else if (it.ready) "Prêt" else "Mise à jour…" }
    val readyModels = ModelTask.entries.flatMap { app.models.entries(it, models) }.filter { app.models.isReady(it, models) }
    val aiStatus = buildList {
        if (readyModels.isNotEmpty()) add("Tablette : ${readyModels.first().name}")
        if (cloud.keys.isNotEmpty()) add("En ligne : ${cloud.keys.sortedBy { it.ordinal }.joinToString(", ") { it.title }}")
    }.joinToString(" · ").ifEmpty { "Désactivé" }

    val driveStatus = when {
        !drive.enabled -> "Désactivé"
        drive.running -> "Synchronisation…"
        drive.needsReconnect || drive.error != null -> "À vérifier"
        drive.lastSync > 0L -> "Synchronisé " + relativeTime(drive.lastSync).replaceFirstChar { it.lowercase() }
        else -> "Connecté"
    }
    val todoStatus = if (todoist.tokenSaved) "Todoist" else "Désactivé"
    val today = focusLog.days[FocusManager.dayOf(FocusManager.now())] ?: (0 to 0)
    val focusStatus = "${focus.focusMinutes} / ${focus.shortBreakMinutes} min" + if (today.first > 0) " · ${today.first} aujourd'hui" else ""

    return listOf(
        SettingsCategoryMeta(SettingsCategory.APPEARANCE, status = "Thème ${settings.theme.label.lowercase()}"),
        SettingsCategoryMeta(SettingsCategory.NOTEBOOKS, status = "Barre ${settings.toolbarPosition.label.lowercase()} · $shownTools outils sur ${settings.toolOrder.size}"),
        SettingsCategoryMeta(SettingsCategory.HANDWRITING, status = hwStatus),
        SettingsCategoryMeta(SettingsCategory.AI, status = aiStatus),
        SettingsCategoryMeta(SettingsCategory.DRIVE, status = driveStatus, statusGreen = drive.enabled && !drive.needsReconnect && drive.error == null),
        SettingsCategoryMeta(SettingsCategory.TODO, status = todoStatus, statusGreen = todoist.tokenSaved),
        SettingsCategoryMeta(SettingsCategory.FOCUS, status = focusStatus),
        SettingsCategoryMeta(SettingsCategory.STORAGE_PRIVACY, status = "Cette tablette et ce qui en sort"),
        SettingsCategoryMeta(
            SettingsCategory.ABOUT,
            status = "Version, code source et crédits",
        ),
    )
}

@Composable
private fun rememberPrivacyServices(settings: AppSettings, app: OpeninkApp): List<PrivacyServiceUi> {
    val drive by app.sync.status.collectAsState()
    val todoist by app.todoist.status.collectAsState()
    val cloud by app.cloud.state.collectAsState()
    return listOf(
        PrivacyServiceUi(
            id = "drive",
            name = "Google Drive",
            summary = "Sauvegardes et copies PDF dans ton Drive",
            statusLabel = if (drive.enabled) "Activé" else "Désactivé",
            statusKind = if (drive.enabled) PrivacyStatusKind.ON else PrivacyStatusKind.OFF,
            targetCategory = SettingsCategory.DRIVE,
        ),
        PrivacyServiceUi(
            id = "todoist",
            name = "Todoist",
            summary = "Tâches et échéances",
            statusLabel = if (todoist.tokenSaved) "Activé" else "Désactivé",
            statusKind = if (todoist.tokenSaved) PrivacyStatusKind.ON else PrivacyStatusKind.OFF,
            targetCategory = SettingsCategory.TODO,
        ),
        PrivacyServiceUi(
            id = "claude",
            name = "Claude (Anthropic)",
            summary = "Notes ou pages choisies, à ta demande",
            statusLabel = if (CloudProvider.CLAUDE in cloud.keys) "Seulement sur demande" else "Désactivé",
            statusKind = if (CloudProvider.CLAUDE in cloud.keys) PrivacyStatusKind.ON_DEMAND else PrivacyStatusKind.OFF,
            targetCategory = SettingsCategory.AI,
        ),
        PrivacyServiceUi(
            id = "gemini",
            name = "Gemini (Google)",
            summary = "Notes ou pages choisies, à ta demande",
            statusLabel = if (CloudProvider.GEMINI in cloud.keys) "Seulement sur demande" else "Désactivé",
            statusKind = if (CloudProvider.GEMINI in cloud.keys) PrivacyStatusKind.ON_DEMAND else PrivacyStatusKind.OFF,
            targetCategory = SettingsCategory.AI,
        ),
        PrivacyServiceUi(
            id = "huggingface",
            name = "Hugging Face",
            summary = "La liste et les fichiers des modèles d'IA",
            statusLabel = "Seulement sur demande",
            statusKind = PrivacyStatusKind.ON_DEMAND,
            targetCategory = SettingsCategory.AI,
        ),
        PrivacyServiceUi(
            id = "github",
            name = "GitHub",
            summary = "Sons Focus téléchargeables",
            statusLabel = "Seulement sur demande",
            statusKind = PrivacyStatusKind.ON_DEMAND,
            targetCategory = SettingsCategory.ABOUT,
        ),
        PrivacyServiceUi(
            id = "mlkit",
            name = "Google ML Kit",
            summary = "Modèles d'écriture et PDF, et mesures de diagnostic",
            statusLabel = if (settings.handwritingOn) "Activé" else "Désactivé",
            statusKind = if (settings.handwritingOn) PrivacyStatusKind.ON else PrivacyStatusKind.OFF,
            targetCategory = SettingsCategory.HANDWRITING,
        ),
    )
}

private fun settingsSearchIndex(): List<SettingsSearchEntry> = listOf(
    SettingsSearchEntry("appearance_theme", "Thème", "Apparence", SettingsCategory.APPEARANCE, "system light dark mode colour système clair sombre nuit couleur"),
    SettingsSearchEntry("appearance_awake", "Garder l'écran allumé", "Apparence", SettingsCategory.APPEARANCE, "dim lock battery veille verrouillage batterie"),
    SettingsSearchEntry("appearance_darken_pics", "Assombrir les images en mode nuit", "Apparence", SettingsCategory.APPEARANCE, "dark paper invert images papier sombre photos"),
    SettingsSearchEntry("notebooks_position", "Position de la barre d'outils", "Carnets › Barre d'outils", SettingsCategory.NOTEBOOKS, "top bottom left right haut bas gauche droite"),
    SettingsSearchEntry("notebooks_tools", "Ordre et affichage des outils", "Carnets › Barre d'outils", SettingsCategory.NOTEBOOKS, "pen highlighter eraser lasso shapes reset stylo surligneur gomme formes"),
    SettingsSearchEntry("notebooks_back_to_pen", "Retour au stylo après la gomme", "Carnets › Stylo et gomme", SettingsCategory.NOTEBOOKS, "eraser pen switch gomme stylo"),
    SettingsSearchEntry("notebooks_scribble_erase", "Gribouiller pour effacer", "Carnets › Stylo et gomme", SettingsCategory.NOTEBOOKS, "gesture scratch geste gratter"),
    SettingsSearchEntry("hw_toggle", "Reconnaissance et recherche d'écriture", "Écriture et recherche", SettingsCategory.HANDWRITING, "ml kit search convert chercher convertir manuscrit"),
    SettingsSearchEntry("hw_lang", "Langue d'écriture", "Écriture et recherche", SettingsCategory.HANDWRITING, "english hindi language français anglais arabe"),
    SettingsSearchEntry("hw_pdf", "Chercher dans les PDF importés", "Écriture et recherche", SettingsCategory.HANDWRITING, "latin ocr pdf"),
    SettingsSearchEntry("ai_mobile_data", "Télécharger aussi en données mobiles", "IA › Sur cette tablette", SettingsCategory.AI, "hotspot wifi metered partage de connexion"),
    SettingsSearchEntry("ai_summary_model", "Modèle de résumé", "IA › Résumés", SettingsCategory.AI, "gemma qwen speed test download import vitesse télécharger importer"),
    SettingsSearchEntry("ai_cloud", "Clés API Claude et Gemini", "IA › IA en ligne", SettingsCategory.AI, "anthropic google key picture clé image"),
    SettingsSearchEntry("drive_sync", "Sauvegarde Google Drive", "Google Drive", SettingsCategory.DRIVE, "connect sync pdf copies quality template dpi connecter synchroniser qualité"),
    SettingsSearchEntry("todo_sync", "Synchroniser les tâches avec Todoist", "À faire", SettingsCategory.TODO, "token project none disconnect jeton projet déconnecter"),
    SettingsSearchEntry("focus_length", "Durée du focus", "Focus › Durées", SettingsCategory.FOCUS, "timer minutes minuteur"),
    SettingsSearchEntry("focus_short_break", "Pause courte", "Focus › Durées", SettingsCategory.FOCUS, "timer minutes minuteur"),
    SettingsSearchEntry("focus_long_break", "Pause longue", "Focus › Durées", SettingsCategory.FOCUS, "timer minutes interval minuteur intervalle"),
    SettingsSearchEntry("focus_behaviour", "Pauses automatiques, écran allumé, son, vibration, tâches", "Focus › Comportement et alertes", SettingsCategory.FOCUS, "notifications alarm end on time alarme heure"),
    SettingsSearchEntry("storage_cache", "Stockage utilisé et vider le cache", "Stockage et confidentialité", SettingsCategory.STORAGE_PRIVACY, "space disk mb gb thumbnails espace disque mo go miniatures"),
    SettingsSearchEntry("privacy_services", "Ce qui quitte cette tablette", "Stockage et confidentialité", SettingsCategory.STORAGE_PRIVACY, "drive todoist claude gemini huggingface github"),
    SettingsSearchEntry("privacy_policy", "Politique de confidentialité", "Stockage et confidentialité", SettingsCategory.STORAGE_PRIVACY, "data legal browser données navigateur"),
    SettingsSearchEntry("about_update", "Version et code source", "À propos", SettingsCategory.ABOUT, "version gpl github source mise à jour f-droid"),
    SettingsSearchEntry("about_credits", "Crédits", "À propos › Crédits et licences", SettingsCategory.ABOUT, "freesound cc0 open source crédits"),
)

// ---- Shared helper building blocks (kept internal for standalone AiModelsPage / legacy callers) ----

/**
 * The frame of standalone full-screen settings pages ([AiModelsPage]).
 */
@Composable
internal fun SettingsPageFrame(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.(wide: Boolean) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Oi.colors.bg)) {
        val wide = maxWidth >= 1000.dp
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 32.dp else 28.dp, vertical = 32.dp),
        ) {
            SettingsTopBar(title, subtitle, onBack, trailing)
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) { content(wide) }
        }
    }
}

/** Two equal columns 28 dp apart, each with its blocks 20 dp apart. */
@Composable
internal fun SettingsColumns(left: @Composable ColumnScope.() -> Unit, right: @Composable ColumnScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp), content = left)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp), content = right)
    }
}

/** A section: the caps label in `primary` (with an optional muted explanation), then its content 10 dp below. */
@Composable
internal fun SettingsBlock(title: String, hint: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsSectionLabel(title = title, hint = hint)
        content()
    }
}

/**
 * The settings segmented pill: `field` track (42 dp, 4 dp inset), equal segments 34 dp tall.
 */
@Composable
internal fun SettingsSegmented(options: List<String>, selected: Int, fontSize: Float, enabled: Boolean = true, onSelect: (Int) -> Unit) {
    val c = Oi.colors
    Row(
        Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(21.dp)).background(c.field).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(17.dp))
                    .background(if (on) c.primarySoft else Color.Transparent)
                    .clickable(enabled = enabled, role = Role.RadioButton) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = aiText(fontSize, if (on) FontWeight.SemiBold else FontWeight.Medium),
                    color = if (on) c.onPrimarySoft else c.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A 1 dp `outline` rule between rows of a card. */
@Composable
internal fun SettingsRule() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Oi.colors.outline))
}
