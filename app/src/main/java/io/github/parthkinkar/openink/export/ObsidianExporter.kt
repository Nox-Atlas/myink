package io.github.parthkinkar.openink.export

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import io.github.parthkinkar.openink.ai.RegionText
import io.github.parthkinkar.openink.storage.NotebookStore
import java.time.Instant
import java.time.ZoneId

/**
 * Puts a notebook into an Obsidian folder: "Title.pdf" and a "Title.md" note that shows it, with the
 * recognised text. Exporting again updates the same two files; only the text between the two
 * markers is replaced, so anything written around it in Obsidian stays.
 */
object ObsidianExporter {
    private const val START = "%% monink:début %%"
    private const val END = "%% monink:fin %%"

    fun fileName(title: String): String =
        title.replace(Regex("[\\\\/:*?\"<>|#^\\[\\]\\n\\r\\t]"), " ").replace(Regex(" +"), " ").trim(' ', '.').take(80).ifEmpty { "Carnet" }

    fun hasAccess(context: Context, tree: Uri) =
        context.contentResolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission && it.isReadPermission }

    /** Returns the name the notebook was saved under. Slow: call it off the main thread. */
    fun export(
        context: Context, tree: Uri, store: NotebookStore, id: String, title: String, createdAt: Long,
        options: PdfExporter.Options, regions: List<RegionText>,
    ): String {
        val resolver = context.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        val root = DocumentsContract.buildDocumentUriUsingTree(tree, rootId)
        val files = HashMap<String, Uri>()
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        checkNotNull(resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId), columns, null, null, null)).use { c ->
            while (c.moveToNext()) files[c.getString(1).lowercase()] = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))
        }
        fun read(uri: Uri) = resolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }

        // The note this notebook was exported to before, or the first free name: never someone else's file.
        val wanted = fileName(title)
        var name = wanted
        var note: String? = null
        var n = 2
        while (true) {
            val md = files["$name.md".lowercase()]
            if (md == null && "$name.pdf".lowercase() !in files) break
            if (md != null) {
                val text = read(md)
                if (Regex("(?m)^monink: ${Regex.escape(id)}\\s*$").containsMatchIn(text)) { note = text; break }
            }
            name = "$wanted (${n++})"
        }

        fun target(file: String, mime: String): Uri = files[file.lowercase()]
            ?: checkNotNull(DocumentsContract.createDocument(resolver, root, mime, file)) { "Création impossible : $file" }
        resolver.openOutputStream(target("$name.pdf", "application/pdf"), "wt")!!.use { PdfExporter.export(store, id, options, it) }
        val markdown = note?.let { update(it, regions) } ?: create(id, title, name, createdAt, regions)
        resolver.openOutputStream(target("$name.md", "text/markdown"), "wt")!!.use { it.write(markdown.toByteArray()) }
        return name
    }

    internal fun create(id: String, title: String, name: String, createdAt: Long, regions: List<RegionText>): String {
        val date = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
        val safeTitle = title.replace("\\", "\\\\").replace("\"", "\\\"").replace('\n', ' ')
        return "---\ntitre: \"$safeTitle\"\ncréé: $date\nsource: MyInk\nmonink: $id\n---\n\n![[$name.pdf]]\n\n${block(regions)}\n"
    }

    internal fun update(note: String, regions: List<RegionText>): String {
        val from = note.indexOf(START)
        val to = if (from < 0) -1 else note.indexOf(END, from)
        return if (to < 0) note.trimEnd() + "\n\n" + block(regions) + "\n"
        else note.substring(0, from) + block(regions) + note.substring(to + END.length)
    }

    private fun block(regions: List<RegionText>) = buildString {
        append(START).append("\n## Texte reconnu\n")
        val written = regions.filter { it.text.isNotBlank() }
        if (written.isEmpty()) append("\n*Aucun texte reconnu.*\n")
        for (r in written) {
            r.page?.let { append("\n### Page ${it + 1}\n") }
            append("\n").append(r.text.replace("%%", "% %")).append("\n")
        }
        append(END)
    }
}
