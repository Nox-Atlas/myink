package io.github.parthkinkar.openink.canvas

import androidx.ink.brush.BrushPaint
import android.annotation.SuppressLint
import androidx.ink.brush.Brush
import androidx.ink.brush.BrushBehavior
import androidx.ink.brush.BrushFamily
import androidx.ink.brush.BrushTip
import androidx.ink.brush.EasingFunction
import androidx.ink.brush.ExperimentalInkCustomBrushApi
import androidx.ink.brush.InputToolType
import androidx.ink.brush.StockBrushes
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer

/** The tools in the toolbar. */
enum class Tool { PEN, HIGHLIGHTER, ERASER, LASSO, SHAPE, TEXT, LASER, STICKY, TABLE }

/** How the lasso tool picks ink: a freehand loop, or a rectangle. */
enum class SelectMode { FREEHAND, RECTANGLE }

/** Line pattern for pen strokes (like boundaries on a map). */
enum class LineStyle(val label: String) {
    SOLID("Continu"),
    DASHED("Tirets"),
    LONG_DASH("Tirets longs"),
    DOTTED("Pointillés"),
}

/** The pens to choose from. [key] is saved in page files: never rename it. */
enum class PenType(val label: String, val key: String) {
    PRESSURE("Standard", "pen"),
    BALLPOINT("Bille", "ballpoint"),
    FINELINER("Feutre fin", "fineliner"),
    FOUNTAIN("Plume", "fountain"),
    CALLIGRAPHY("Calligraphie", "calligraphy"),
    BRUSH("Pinceau", "brush"),
    PENCIL("Crayon", "pencil"),
}

/**
 * How hard to press for the full width: [fullAt] is the pressure (0–1) that gives it. Saved with
 * every stroke ([key]), so changing it never alters older notes: never rename the keys.
 */
enum class PenFeel(val label: String, val key: String, val fullAt: Float) {
    VERY_SOFT("Très douce", "~s2", 0.5f),
    SOFT("Douce", "~s1", 0.72f),
    NORMAL("Normale", "", 1f),
    FIRM("Ferme", "~h1", 1.35f),
    VERY_FIRM("Très ferme", "~h2", 1.8f),
}

data class PenKey(val type: PenType, val style: LineStyle, val feel: PenFeel = PenFeel.NORMAL)

/** The name a pen, line style and feel are saved under ("pen", "pen-dashed", "fountain~s1"…). */
object PenKeys {
    private fun suffix(style: LineStyle) = when (style) {
        LineStyle.SOLID -> ""
        LineStyle.DASHED -> "-dashed"
        LineStyle.LONG_DASH -> "-longdash"
        LineStyle.DOTTED -> "-dotted"
    }

    fun of(key: PenKey) = key.type.key + suffix(key.style) + key.feel.key

    private val byName = PenType.entries.flatMap { t ->
        LineStyle.entries.flatMap { s -> PenFeel.entries.map { f -> PenKey(t, s, f) } }
    }.associateBy { of(it) }

    /** Unknown names load as the standard solid pen. */
    fun parse(name: String): PenKey = byName[name] ?: PenKey(PenType.PRESSURE, LineStyle.SOLID)
}

/** STROKE removes a whole stroke on touch; PARTIAL rubs out only the part you pass over. */
enum class EraserMode { STROKE, PARTIAL }

/** Eraser radius in dp. It's a screen size: the eraser looks equally big at any zoom. */
enum class EraserSize(val radiusDp: Float) {
    SMALL(5f),
    MEDIUM(11f),
    LARGE(22f),
}

/**
 * Which tool a stroke width belongs to, with its range and its three starting presets, in page
 * points (1/72 inch); widths scale with zoom like real ink.
 */
enum class WidthKind(val min: Float, val max: Float, val step: Float, val defaults: List<Float>) {
    PEN(0.1f, 20f, 0.1f, listOf(0.8f, 1.35f, 2.2f)),
    HIGHLIGHTER(2f, 60f, 1f, listOf(7f, 11f, 16f)),
    SHAPE(0.1f, 20f, 0.1f, listOf(1.2f, 2f, 3.3f)),
}

/** The three width circles of one tool: their numbers (editable) and which one is in use. */
data class WidthPresets(val values: List<Float>, val selected: Int = 1) {
    val current: Float get() = values[selected]
    fun withCurrent(width: Float) = copy(values = values.mapIndexed { i, v -> if (i == selected) width else v })
}

/**
 * Every Ink brush the app uses, in one place.
 *
 * Custom brush families are an "experimental" Ink 1.0 API: stable at runtime, but Google may rename
 * parts of it in a later version. Keeping them all here keeps any future update to one file.
 */
@SuppressLint("RestrictedApi")
@OptIn(ExperimentalInkCustomBrushApi::class)
object Brushes {

    /**
     * Pen whose width follows stylus pressure across the whole range: a light touch draws at 30% of
     * the chosen size, and a hard press draws at 150%. A finger or mouse draws at the chosen size.
     */
    private val pressurePen: BrushFamily by lazy {
        BrushFamily(
            tip = BrushTip(
                // Most handwriting happens at low-to-mid pressure, so the EASE_OUT curve gives that
                // range more of the width change; the 16 ms response smooths pressure noise.
                behaviors = listOf(pressureBehavior),
            ),
            // Brush ids are saved inside every .ink file: never rename them (they predate the name Openink).
            clientBrushFamilyId = "tabnotes:pressure-pen:v1",
        )
    }

    /** Width follows pressure (stylus only). Shared by every pen family. */
    private val pressureBehavior by lazy {
        BrushBehavior(
            source = BrushBehavior.Source.NORMALIZED_PRESSURE,
            target = BrushBehavior.Target.SIZE_MULTIPLIER,
            sourceValueRangeStart = 0f,
            sourceValueRangeEnd = 1f,
            targetModifierRangeStart = 0.3f,
            targetModifierRangeEnd = 1.5f,
            sourceOutOfRangeBehavior = BrushBehavior.OutOfRange.CLAMP,
            responseCurve = EasingFunction.Predefined.EASE_OUT,
            responseTimeMillis = 16L,
            enabledToolTypes = setOf(InputToolType.STYLUS),
        )
    }

    /** Turns each dash to follow the direction of the line. */
    private val followDirection by lazy {
        val halfTurn = Math.PI.toFloat()
        BrushBehavior(
            source = BrushBehavior.Source.DIRECTION_ABOUT_ZERO_IN_RADIANS,
            target = BrushBehavior.Target.ROTATION_OFFSET_IN_RADIANS,
            sourceValueRangeStart = -halfTurn,
            sourceValueRangeEnd = halfTurn,
            targetModifierRangeStart = -halfTurn,
            targetModifierRangeEnd = halfTurn,
            sourceOutOfRangeBehavior = BrushBehavior.OutOfRange.CLAMP,
        )
    }

    /**
     * Patterned pen: Ink stamps "particles" (dashes or dots) along the line instead of one
     * continuous shape. A particle is [length]× the pen width long and a new one starts every
     * [period]× the pen width, so the gap is (period − length)× the width.
     */
    private fun patternPen(length: Float, period: Float, rounding: Float, id: String) = BrushFamily(
        tip = BrushTip(
            scaleX = length,
            scaleY = 1f,
            cornerRounding = rounding,
            particleGapDistanceScale = period,
            behaviors = listOf(followDirection, pressureBehavior),
        ),
        clientBrushFamilyId = id,
    )

    private val dashedPen by lazy { patternPen(3f, 5f, 0.5f, "tabnotes:pen-dashed:v1") }
    private val longDashPen by lazy { patternPen(7f, 10f, 0.4f, "tabnotes:pen-longdash:v1") }
    private val dottedPen by lazy { patternPen(1f, 2.6f, 1f, "tabnotes:pen-dotted:v1") }

    private val highlighter: BrushFamily by lazy { StockBrushes.highlighter() }

    /** Width follows stylus pressure from [light] to [hard] times the chosen size (Ink's limit is 2). */
    private fun pressure(feel: PenFeel, light: Float, hard: Float, curve: EasingFunction = EasingFunction.Predefined.EASE_OUT) = BrushBehavior(
        source = BrushBehavior.Source.NORMALIZED_PRESSURE,
        target = BrushBehavior.Target.SIZE_MULTIPLIER,
        sourceValueRangeStart = 0f,
        sourceValueRangeEnd = feel.fullAt,
        targetModifierRangeStart = light,
        targetModifierRangeEnd = hard,
        sourceOutOfRangeBehavior = BrushBehavior.OutOfRange.CLAMP,
        responseCurve = curve,
        responseTimeMillis = 16L,
        enabledToolTypes = setOf(InputToolType.STYLUS),
    )

    /** Fast strokes get thinner, as ink has less time to flow. */
    private val thinnerWhenFast by lazy {
        BrushBehavior(
            source = BrushBehavior.Source.SPEED_IN_MULTIPLES_OF_BRUSH_SIZE_PER_SECOND,
            target = BrushBehavior.Target.SIZE_MULTIPLIER,
            sourceValueRangeStart = 20f,
            sourceValueRangeEnd = 250f,
            targetModifierRangeStart = 1.15f,
            targetModifierRangeEnd = 0.65f,
            sourceOutOfRangeBehavior = BrushBehavior.OutOfRange.CLAMP,
            responseTimeMillis = 60L,
        )
    }

    /** Laying the stylus down shades with the side of the lead. */
    private val widerWhenTilted by lazy {
        BrushBehavior(
            source = BrushBehavior.Source.TILT_IN_RADIANS,
            target = BrushBehavior.Target.SIZE_MULTIPLIER,
            sourceValueRangeStart = 0.7f,
            sourceValueRangeEnd = 1.25f,
            targetModifierRangeStart = 1f,
            targetModifierRangeEnd = 2f,
            sourceOutOfRangeBehavior = BrushBehavior.OutOfRange.CLAMP,
            responseTimeMillis = 30L,
            enabledToolTypes = setOf(InputToolType.STYLUS),
        )
    }

    private fun behaviorsOf(type: PenType, feel: PenFeel): List<BrushBehavior> = when (type) {
        PenType.PRESSURE -> listOf(pressure(feel, 0.3f, 1.5f))
        PenType.BALLPOINT -> listOf(pressure(feel, 0.75f, 1.1f))
        PenType.FINELINER -> emptyList()
        PenType.FOUNTAIN -> listOf(pressure(feel, 0.45f, 1.5f), thinnerWhenFast)
        PenType.CALLIGRAPHY -> listOf(pressure(feel, 0.85f, 1.15f))
        PenType.BRUSH -> listOf(pressure(feel, 0.1f, 1.8f, EasingFunction.Predefined.LINEAR))
        PenType.PENCIL -> listOf(pressure(feel, 0.6f, 1.1f), widerWhenTilted)
    }

    /** Paper grain for the pencil, fixed to the page: strokes that cross catch the same bumps. */
    private val grainPaint by lazy {
        BrushPaint(listOf(BrushPaint.TextureLayer(clientTextureId = PencilGrain.ID, sizeX = PencilGrain.SIZE_PT, sizeY = PencilGrain.SIZE_PT)))
    }

    private fun solidTip(type: PenType, feel: PenFeel): BrushTip = when (type) {
        // Broad flat nib held at 45°: thin going up to the right, thick going down to the right.
        PenType.CALLIGRAPHY -> BrushTip(scaleX = 2f, scaleY = 0.35f, cornerRounding = 0.3f, rotationDegrees = -45f, behaviors = behaviorsOf(type, feel))
        PenType.FOUNTAIN -> BrushTip(scaleX = 1.15f, scaleY = 0.7f, rotationDegrees = -45f, behaviors = behaviorsOf(type, feel))
        PenType.BRUSH -> BrushTip(scaleX = 1.6f, scaleY = 1.6f, behaviors = behaviorsOf(type, feel))
        else -> BrushTip(behaviors = behaviorsOf(type, feel))
    }

    private fun createFamily(key: PenKey): BrushFamily {
        val (type, style, feel) = key
        val id = "monink:${PenKeys.of(key)}:v1"
        val paint = if (type == PenType.PENCIL) grainPaint else BrushPaint()
        fun pattern(length: Float, period: Float, rounding: Float) = BrushFamily(
            tip = BrushTip(
                scaleX = length, scaleY = 1f, cornerRounding = rounding, particleGapDistanceScale = period,
                behaviors = listOf(followDirection) + behaviorsOf(type, feel),
            ),
            paint = paint,
            clientBrushFamilyId = id,
        )
        return when (style) {
            LineStyle.SOLID -> BrushFamily(tip = solidTip(type, feel), paint = paint, clientBrushFamilyId = id)
            LineStyle.DASHED -> pattern(3f, 5f, 0.5f)
            LineStyle.LONG_DASH -> pattern(7f, 10f, 0.4f)
            LineStyle.DOTTED -> pattern(1f, 2.6f, 1f)
        }
    }

    /** Families made so far, and the way back from a family to its pen. */
    private val families = HashMap<PenKey, BrushFamily>()
    private val keys = java.util.IdentityHashMap<BrushFamily, PenKey>()

    /** The standard pen keeps Openink's own families. The fineliner ignores pressure, so it has one feel. */
    @Synchronized
    fun penFamily(style: LineStyle, type: PenType = PenType.PRESSURE, feel: PenFeel = PenFeel.NORMAL): BrushFamily {
        val key = PenKey(type, style, if (type == PenType.FINELINER) PenFeel.NORMAL else feel)
        return families.getOrPut(key) {
            val family = if (type != PenType.PRESSURE || feel != PenFeel.NORMAL) createFamily(key) else when (style) {
                LineStyle.SOLID -> pressurePen
                LineStyle.DASHED -> dashedPen
                LineStyle.LONG_DASH -> longDashPen
                LineStyle.DOTTED -> dottedPen
            }
            keys[family] = key
            family
        }
    }

    /** The pen of a family; null for the highlighter. */
    @Synchronized
    private fun penOf(family: BrushFamily): PenKey? =
        if (isHighlighter(family)) null else keys[family] ?: PenKey(PenType.PRESSURE, LineStyle.SOLID)

    /** Pen type of a family; null for the highlighter. */
    fun penTypeOf(family: BrushFamily): PenType? = penOf(family)?.type

    /** The pencil is slightly see-through; every other pen draws in the colour as picked. */
    private fun inkColor(type: PenType?, colorArgb: Int): Int =
        if (type == PenType.PENCIL) (colorArgb and 0x00FFFFFF) or (PENCIL_ALPHA shl 24) else colorArgb

    /** The same stroke drawn with another pen; colour, size and line style stay. */
    fun withPenType(brush: Brush, type: PenType): Brush {
        val from = penOf(brush.family) ?: return brush
        val color = if (from.type == PenType.PENCIL) brush.colorIntArgb or (0xFF shl 24) else brush.colorIntArgb
        return brush.copy(family = penFamily(from.style, type, from.feel))
            .copyWithColorIntArgb(inkColor(type, color))
    }

    /** The same pen in another line style; highlighter strokes stay as they are. */
    fun withLineStyle(brush: Brush, style: LineStyle): Brush {
        val from = penOf(brush.family) ?: return brush
        return brush.copy(family = penFamily(style, from.type, from.feel))
    }

    fun isHighlighter(family: BrushFamily) = family === highlighter

    /** Line style of a pen family; null for the highlighter. */
    fun lineStyleOf(family: BrushFamily): LineStyle? = penOf(family)?.style

    /**
     * Brush for ink that replaces a shape's outline (partial erasing of a shape): same colour,
     * width and line style. Its samples are finger-type, so the width stays constant.
     */
    fun shapeBrush(colorArgb: Int, width: Float, style: LineStyle): Brush =
        Brush.createWithColorIntArgb(family = penFamily(style), colorIntArgb = colorArgb, size = width.coerceIn(0.05f, 400f), epsilon = EPSILON)

    /** Stroke widths offered for a selection: pen width and highlighter width, in points. */
    val selectionWidths = listOf(0.5f to 5f, 0.8f to 7f, 1.35f to 11f, 2.2f to 16f, 3.5f to 24f)

    /** Same family and size, new colour. Highlighter strokes keep their see-through look. */
    fun recolor(brush: Brush, colorArgb: Int): Brush = brush.copyWithColorIntArgb(
        if (isHighlighter(brush.family)) (colorArgb and 0x00FFFFFF) or (HIGHLIGHTER_ALPHA shl 24)
        else inkColor(penTypeOf(brush.family), colorArgb),
    )

    /** [width] is the highlighter's width for the highlighter, the pen's for every other tool. */
    /** The brush for live drawing; the pen is a [penType] drawing in [lineStyle] (solid, dashed, long dash, dotted). */
    fun create(tool: Tool, colorArgb: Int, width: Float, lineStyle: LineStyle = LineStyle.SOLID, penType: PenType = PenType.PRESSURE, penFeel: PenFeel = PenFeel.NORMAL): Brush = when (tool) {
        Tool.HIGHLIGHTER -> Brush.createWithColorIntArgb(
            family = highlighter,
            colorIntArgb = (colorArgb and 0x00FFFFFF) or (HIGHLIGHTER_ALPHA shl 24),
            size = width,
            epsilon = EPSILON,
        )
        else -> Brush.createWithColorIntArgb(
            family = penFamily(lineStyle, penType, penFeel),
            colorIntArgb = inkColor(penType, colorArgb),
            size = width,
            epsilon = EPSILON,
        )
    }

    /** Short name saved in page files to identify a stroke's brush. Unknown names load as the plain pen. */
    fun keyOf(family: BrushFamily): String = penOf(family)?.let(PenKeys::of) ?: KEY_HIGHLIGHTER

    fun familyOf(key: String): BrushFamily {
        if (key == KEY_HIGHLIGHTER) return highlighter
        val (type, style, feel) = PenKeys.parse(key)
        return penFamily(style, type, feel)
    }

    /**
     * Renderer for drawing into a Bitmap (thumbnails, later PDF export). The default renderer uses
     * GPU meshes, which bitmap canvases can't draw, so this one draws strokes as paths.
     */
    fun createOffscreenRenderer(): CanvasStrokeRenderer =
        CanvasStrokeRenderer.create(forcePathRendering = true, textureStore = PencilGrain.store)

    private const val KEY_HIGHLIGHTER = "highlighter"

    /** Smallest distance (in page points) Ink treats as visibly different. */
    private const val EPSILON = 0.02f
    private const val HIGHLIGHTER_ALPHA = 0x60
    private const val PENCIL_ALPHA = 0xE0
}
