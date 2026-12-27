package io.github.parthkinkar.openink.canvas

import org.junit.Assert.assertEquals
import org.junit.Test

class PenKeysTest {
    @Test fun everyPenLineStyleAndFeelSurvivesSaving() {
        val names = mutableSetOf<String>()
        for (t in PenType.entries) for (s in LineStyle.entries) for (f in PenFeel.entries) {
            val key = PenKey(t, s, f)
            assertEquals(key, PenKeys.parse(PenKeys.of(key)))
            names += PenKeys.of(key)
        }
        assertEquals(PenType.entries.size * LineStyle.entries.size * PenFeel.entries.size, names.size)
    }

    @Test fun openinkNamesStayTheSame() {
        assertEquals("pen", PenKeys.of(PenKey(PenType.PRESSURE, LineStyle.SOLID)))
        assertEquals("pen-dashed", PenKeys.of(PenKey(PenType.PRESSURE, LineStyle.DASHED)))
        assertEquals("pen-longdash", PenKeys.of(PenKey(PenType.PRESSURE, LineStyle.LONG_DASH)))
        assertEquals("pen-dotted", PenKeys.of(PenKey(PenType.PRESSURE, LineStyle.DOTTED)))
    }

    @Test fun monInk10NamesStayTheSame() {
        assertEquals(PenKey(PenType.FOUNTAIN, LineStyle.DASHED), PenKeys.parse("fountain-dashed"))
        assertEquals(PenKey(PenType.PENCIL, LineStyle.SOLID), PenKeys.parse("pencil"))
    }

    @Test fun unknownNamesLoadAsTheStandardPen() {
        assertEquals(PenKey(PenType.PRESSURE, LineStyle.SOLID), PenKeys.parse("something-new"))
    }
}
