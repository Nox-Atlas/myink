package io.github.parthkinkar.openink.ui

import io.github.parthkinkar.openink.export.ObsidianExporter
import androidx.compose.runtime.collectAsState
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import io.github.parthkinkar.openink.OpeninkApp
import io.github.parthkinkar.openink.export.PdfExporter
import io.github.parthkinkar.openink.export.PngExporter
import io.github.parthkinkar.openink.model.NotebookKind
import io.github.parthkinkar.openink.model.NotebookMeta
import io.github.parthkinkar.openink.storage.afterSaves
import kotlinx.coroutines.launch
import java.io.File

enum class ExportFormat(val label: String) { PDF("PDF"), PNG("Images PNG") }

/**
 * "Export": PDF or PNG, then Share (share sheet) or Save to device (Android's file picker); PNG can
 * also go to the Gallery or the clipboard. Export runs on the disk thread, so it always sees the
 * latest autosave.
 */
@Composable
fun ExportDialog(
    notebookId: String,
    title: String,
    kind: NotebookKind,
    onDismiss: () -> Unit,
    /** Export only these pages (from the page manager's selection); null = the whole notebook. */
    pageIds: Set<String>? = null,
    /** The page on screen: PNG offers "This page" (preselected) or "All pages". */
    currentPageId: String? = null,
) {
    val context = LocalContext.current
    val app = context.applicationContext as OpeninkApp
    val scope = rememberCoroutineScope()
    var includeBackground by remember { mutableStateOf(true) }
    var layout by remember { mutableStateOf(PdfExporter.CanvasLayout.SPLIT_PAGES) }
    var format by remember { mutableStateOf(ExportFormat.PDF) }
    var quality by remember { mutableStateOf(PngExporter.Quality.HIGH) }
    var allPages by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var pngProgress by remember { mutableStateOf<String?>(null) }
    val png = format == ExportFormat.PNG
    val options = PdfExporter.Options(includeBackground, layout, pageIds)
    val allPictures by produceState<List<PngExporter.Picture>?>(null) {
        value = afterSaves {
            runCatching { PngExporter.pictures(app.notebookStore, notebookId, safeFileName(title)) }.getOrDefault(emptyList())
        }
    }
    val canPickPages = pageIds == null && currentPageId != null && (allPictures?.size ?: 0) > 1
    val wanted = pageIds ?: currentPageId?.takeIf { canPickPages && !allPages }?.let { setOf(it) }
    val pictures = allPictures?.filter { wanted == null || it.pageId in wanted }
    val fileName = safeFileName(title) + (pageIds?.let { " (${pagesLabel(it.size)})" } ?: "") + ".pdf"

    // Android's own "save as" screen: the user picks a folder (Downloads, Drive, …).
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val ok = afterSaves {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { PdfExporter.export(app.notebookStore, notebookId, options, it) }
                }.isSuccess
            }
            busy = false
            Toast.makeText(context, if (ok) "PDF enregistré" else "Impossible d'enregistrer le PDF", Toast.LENGTH_SHORT).show()
            if (ok) onDismiss()
        }
    }

    val settings by app.settings.state.collectAsState()
    fun sendToObsidian(tree: Uri) {
        busy = true
        scope.launch {
            // The text comes from the search index: read this notebook's latest ink first.
            afterSaves {}
            runCatching { app.ai.indexNow(notebookId) }
            val regions = runCatching { app.ai.regionTexts(notebookId) }.getOrDefault(emptyList())
            val created = app.library.state.value.notebook(notebookId)?.createdAt ?: System.currentTimeMillis()
            val saved = afterSaves {
                runCatching { ObsidianExporter.export(context, tree, app.notebookStore, notebookId, title, created, options, regions) }
                    .onFailure { android.util.Log.w("MyInkObsidian", "Export failed", it) }.getOrNull()
            }
            busy = false
            val message = when {
                saved == null -> "Export Obsidian impossible. Choisis à nouveau le dossier."
                !app.ai.canReadInk -> "« $saved » exporté. Active la reconnaissance d'écriture pour inclure ton texte manuscrit."
                else -> "« $saved » exporté vers Obsidian"
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            if (saved == null) app.settings.setObsidianFolder("") else onDismiss()
        }
    }
    val obsidianLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree: Uri? ->
        if (tree == null) return@rememberLauncherForActivityResult
        context.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        app.settings.setObsidianFolder(tree.toString())
        sendToObsidian(tree)
    }
    val obsidianFolder = settings.obsidianFolder.takeIf { it.isNotEmpty() }?.let(Uri::parse)?.takeIf { ObsidianExporter.hasAccess(context, it) }

    val onShare = {
        busy = true
        scope.launch {
            val file = afterSaves {
                runCatching { exportToShareFolder(context, app, notebookId, fileName, options) }.getOrNull()
            }
            busy = false
            if (file == null) {
                Toast.makeText(context, "Impossible de créer le PDF", Toast.LENGTH_SHORT).show()
            } else {
                sharePdf(context, file)
                onDismiss()
            }
        }
        Unit
    }

    OiDialog(onDismiss = { if (!busy && pngProgress == null) onDismiss() }, width = 500.dp, gap = if (png) 16.dp else 18.dp) {
        DlgTitle(if (pageIds == null) "Exporter" else "Exporter ${pagesLabel(pageIds.size)}")
        ExportBody {
            FormatChoice(format, enabled = !busy && pngProgress == null) { format = it }
            if (png && canPickPages) {
                ChoiceGroup(
                    "Pages", listOf("Cette page", "Les ${allPictures?.size} pages"), if (allPages) 1 else 0,
                    hint = pictureCountHint(kind, pictures), enabled = pngProgress == null,
                ) { allPages = it == 1 }
            } else if (png) {
                DlgHint(pictureCountHint(kind, pictures))
            }
            BackgroundSwitch(includeBackground, png, enabled = !busy && pngProgress == null) { includeBackground = it }
            if (png) QualityChoice(quality, enabled = pngProgress == null) { quality = it }
            if (!png && kind == NotebookKind.CANVAS) CanvasLayoutChoice(layout, enabled = !busy) { layout = it }
            if (!png && pageIds == null) {
                DlgHint(
                    if (obsidianFolder == null) "Obsidian : choisis une fois un dossier de ton vault. MyInk y dépose le PDF et une note avec le texte reconnu."
                    else "Obsidian : dossier « ${obsidianFolder.lastPathSegment.orEmpty().substringAfterLast('/').substringAfterLast(':')} ». Un nouvel export met à jour la même note.",
                )
                DlgActions(start = {
                    if (obsidianFolder != null) DlgButton("Changer de dossier…", { obsidianLauncher.launch(obsidianFolder) }, DlgKind.Quiet, enabled = !busy)
                }) {
                    DlgButton(
                        "Envoyer vers Obsidian", { obsidianFolder?.let(::sendToObsidian) ?: obsidianLauncher.launch(null) },
                        DlgKind.Secondary, sym = Sym.Description, enabled = !busy,
                    )
                }
            }
            if (busy) DlgProgress("Création du PDF…")
            pngProgress?.let { DlgProgress(it) }
        }
        if (png) {
            // Cancel also stops a long PNG export (between two pictures).
            PngActions(
                pictures.orEmpty(), PngExporter.Options(includeBackground, quality),
                busy = pngProgress != null, onProgress = { pngProgress = it }, onDone = onDismiss, onCancel = onDismiss,
            )
        } else {
            DlgActions(start = { DlgButton("Annuler", onDismiss, DlgKind.Quiet, enabled = !busy) }) {
                DlgButton("Enregistrer…", { saveLauncher.launch(fileName) }, DlgKind.Secondary, sym = Sym.IosShare, enabled = !busy)
                DlgButton("Partager", onShare, DlgKind.Primary, sym = Sym.Share, enabled = !busy)
            }
        }
    }
}

private fun pictureCountHint(kind: NotebookKind, pictures: List<PngExporter.Picture>?) = when {
    kind == NotebookKind.CANVAS -> "Une image de tout le canevas."
    pictures == null -> "Lecture des pages…"
    pictures.size == 1 -> "Une image."
    else -> "${pictures.size} images, une par page."
}

private fun exportToShareFolder(context: Context, app: OpeninkApp, id: String, fileName: String, options: PdfExporter.Options): File {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(dir, fileName)
    file.outputStream().use { PdfExporter.export(app.notebookStore, id, options, it) }
    return file
}

private fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Partager le PDF"))
}

private fun pagesLabel(count: Int) = if (count == 1) "1 page" else "$count pages"

/** Notebook title → a file name every system accepts. */
private fun safeFileName(title: String): String =
    title.replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]"), "_").trim().ifEmpty { "Carnet" }.take(80)

/**
 * Export of several notebooks at once (library select mode): one PDF each, shared together
 * (share sheet) or saved into a folder the user picks (Android's folder picker); PNGs can also go
 * to the Gallery.
 */
@Composable
fun ExportManyDialog(notebooks: List<NotebookMeta>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as OpeninkApp
    val scope = rememberCoroutineScope()
    var includeBackground by remember { mutableStateOf(true) }
    var layout by remember { mutableStateOf(PdfExporter.CanvasLayout.SPLIT_PAGES) }
    var format by remember { mutableStateOf(ExportFormat.PDF) }
    var quality by remember { mutableStateOf(PngExporter.Quality.HIGH) }
    var progress by remember { mutableStateOf<Int?>(null) } // notebooks done so far, while busy
    var pngProgress by remember { mutableStateOf<String?>(null) }
    val busy = progress != null || pngProgress != null
    val png = format == ExportFormat.PNG
    val options = PdfExporter.Options(includeBackground, layout, null)
    val hasCanvas = notebooks.any { it.kind == NotebookKind.CANVAS }
    // Two notebooks with the same title get "Title (2).pdf".
    val fileNames = remember(notebooks) {
        val used = mutableSetOf<String>()
        notebooks.map { nb ->
            val base = safeFileName(nb.title)
            var name = "$base.pdf"
            var n = 2
            while (!used.add(name.lowercase())) name = "$base (${n++}).pdf"
            name
        }
    }

    val pictures by produceState<List<PngExporter.Picture>?>(null, fileNames) {
        value = afterSaves {
            notebooks.indices.flatMap { i ->
                runCatching { PngExporter.pictures(app.notebookStore, notebooks[i].id, fileNames[i].removeSuffix(".pdf")) }
                    .getOrDefault(emptyList())
            }
        }
    }

    /** Exports every notebook, calling [write] for each with its file name; returns how many failed. */
    suspend fun exportAll(write: (index: Int, fileName: String) -> Unit): Int {
        var failed = 0
        notebooks.indices.forEach { i ->
            progress = i
            val ok = afterSaves { runCatching { write(i, fileNames[i]) }.isSuccess }
            if (!ok) failed++
        }
        progress = null
        return failed
    }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree: Uri? ->
        if (tree == null) return@rememberLauncherForActivityResult
        scope.launch {
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val failed = exportAll { i, name ->
                val doc = DocumentsContract.createDocument(context.contentResolver, parent, "application/pdf", name.removeSuffix(".pdf"))
                    ?: error("Couldn't create $name")
                context.contentResolver.openOutputStream(doc)!!.use { PdfExporter.export(app.notebookStore, notebooks[i].id, options, it) }
            }
            Toast.makeText(
                context,
                if (failed == 0) "Enregistré : ${notebooksLabel(notebooks.size)}" else "$failed PDF sur ${notebooks.size} n'ont pas pu être enregistrés",
                Toast.LENGTH_SHORT,
            ).show()
            if (failed == 0) onDismiss()
        }
    }

    val shareAll = {
        scope.launch {
            val files = mutableListOf<File>()
            val failed = exportAll { i, name ->
                files += exportToShareFolder(context, app, notebooks[i].id, name, options)
            }
            if (files.isEmpty()) {
                Toast.makeText(context, "Impossible de créer les PDF", Toast.LENGTH_SHORT).show()
            } else {
                if (failed > 0) Toast.makeText(context, "$failed PDF sur ${notebooks.size} n'ont pas pu être créés", Toast.LENGTH_SHORT).show()
                sharePdfs(context, files)
                onDismiss()
            }
        }
        Unit
    }

    OiDialog(onDismiss = { if (!busy) onDismiss() }, width = 500.dp, gap = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DlgTitle("Exporter ${notebooksLabel(notebooks.size)}")
            DlgText(
                if (!png) "Un PDF par carnet."
                else pictures?.let { "${it.size} images : une par page, une par canevas." } ?: "Lecture des pages…",
            )
        }
        ExportBody {
            FormatChoice(format, enabled = !busy) { format = it }
            BackgroundSwitch(includeBackground, png, enabled = !busy) { includeBackground = it }
            if (png) QualityChoice(quality, enabled = !busy) { quality = it }
            if (!png && hasCanvas) CanvasLayoutChoice(layout, enabled = !busy, label = "Mise en page (canevas infinis)") { layout = it }
            progress?.let { DlgProgress("Création du PDF ${it + 1} sur ${notebooks.size}…") }
            pngProgress?.let { DlgProgress(it) }
        }
        if (png) {
            PngActions(
                pictures.orEmpty(), PngExporter.Options(includeBackground, quality),
                busy = pngProgress != null, onProgress = { pngProgress = it }, onDone = onDismiss, onCancel = onDismiss,
            )
        } else {
            DlgActions(start = { DlgButton("Annuler", onDismiss, DlgKind.Quiet, enabled = progress == null) }) {
                DlgButton("Enregistrer dans un dossier…", { folderLauncher.launch(null) }, DlgKind.Secondary, sym = Sym.FolderOpen, enabled = !busy)
                DlgButton("Partager", shareAll, DlgKind.Primary, sym = Sym.Share, enabled = !busy)
            }
        }
    }
}

/** The options part of an export dialog: scrolls when the screen is short, the buttons stay. */
@Composable
private fun ColumnScope.ExportBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@Composable
private fun FormatChoice(format: ExportFormat, enabled: Boolean, onPick: (ExportFormat) -> Unit) {
    SettingsSegmented(listOf("PDF", "PNG"), ExportFormat.entries.indexOf(format), fontSize = 13.5f, enabled = enabled) {
        onPick(ExportFormat.entries[it])
    }
}

/** "PAGES" / "QUALITY": caps label, segmented pill, hint. */
@Composable
private fun ChoiceGroup(label: String, options: List<String>, selected: Int, hint: String, enabled: Boolean = true, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DlgCaps(label)
        SettingsSegmented(options, selected, fontSize = 13.5f, enabled = enabled, onSelect = onPick)
        DlgHint(hint)
    }
}

@Composable
private fun CanvasLayoutChoice(
    layout: PdfExporter.CanvasLayout,
    enabled: Boolean,
    label: String = "Mise en page du canevas",
    onPick: (PdfExporter.CanvasLayout) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DlgCaps(label)
        PdfExporter.CanvasLayout.entries.forEach { option ->
            DlgRadioCard(
                option.label,
                if (option == PdfExporter.CanvasLayout.SPLIT_PAGES) "Le contenu large est réduit à la largeur A4, puis découpé en pages."
                else "Tout sur une page, à la taille du contenu.",
                selected = layout == option, enabled = enabled,
            ) { onPick(option) }
        }
    }
}

@Composable
private fun BackgroundSwitch(checked: Boolean, png: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    DlgSwitchRow(
        "Inclure le fond de page",
        when {
            checked -> "La couleur du papier et ses lignes, carreaux ou points sont inclus."
            png -> "Encre et objets seulement, sur fond transparent."
            else -> "Encre et objets sur fond blanc."
        },
        checked, onChange, enabled,
    )
}

@Composable
private fun QualityChoice(quality: PngExporter.Quality, enabled: Boolean, onPick: (PngExporter.Quality) -> Unit) {
    val options = listOf(PngExporter.Quality.HIGH, PngExporter.Quality.STANDARD)
    ChoiceGroup(
        "Qualité", listOf("Haute", "Réduite"), options.indexOf(quality),
        hint = if (quality == PngExporter.Quality.HIGH) "Net même agrandi ; fichiers plus gros." else "Fichiers plus légers, adaptés aux messageries.",
        enabled = enabled,
    ) { onPick(options[it]) }
}

private fun sharePdfs(context: Context, files: List<File>) {
    if (files.size == 1) return sharePdf(context, files.first())
    val uris = ArrayList(files.map { FileProvider.getUriForFile(context, "${context.packageName}.files", it) })
    val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "application/pdf"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Partager les PDF"))
}

private fun notebooksLabel(count: Int) = if (count == 1) "1 carnet" else "$count carnets"
