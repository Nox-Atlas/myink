package io.github.parthkinkar.openink.export

import io.github.parthkinkar.openink.ai.RegionText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianExporterTest {
    private fun page(i: Int, text: String) = RegionText("p$i", i, text, true)

    @Test fun newNoteShowsThePdfAndTheText() {
        val note = ObsidianExporter.create("id-1", "Point \"QS\"", "Point QS", 0L, listOf(page(0, "Bonjour"), page(1, "")))
        assertTrue(note.contains("monink: id-1\n"))
        assertTrue(note.contains("titre: \"Point \\\"QS\\\"\""))
        assertTrue(note.contains("![[Point QS.pdf]]"))
        assertTrue(note.contains("### Page 1\n\nBonjour"))
        assertFalse(note.contains("Page 2"))
    }

    @Test fun updatingKeepsWhatWasWrittenInObsidian() {
        val first = ObsidianExporter.create("id-1", "T", "T", 0L, listOf(page(0, "ancien")))
        val edited = first.replace("![[T.pdf]]", "![[T.pdf]]\nMes liens [[Hub]]") + "\nMa conclusion"
        val updated = ObsidianExporter.update(edited, listOf(page(0, "nouveau \$1")))
        assertTrue(updated.contains("Mes liens [[Hub]]"))
        assertTrue(updated.endsWith("Ma conclusion"))
        assertTrue(updated.contains("nouveau \$1"))
        assertFalse(updated.contains("ancien"))
    }

    @Test fun missingMarkersNeverLoseTheNote() {
        val updated = ObsidianExporter.update("Mon texte", listOf(page(0, "lu")))
        assertTrue(updated.startsWith("Mon texte"))
        assertTrue(updated.contains("lu"))
    }

    @Test fun namesAreSafeForObsidian() {
        assertEquals("Point QS 12 5", ObsidianExporter.fileName("Point #QS [12/5]"))
        assertEquals("Carnet", ObsidianExporter.fileName(" // "))
    }
}
