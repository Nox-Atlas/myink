package io.github.parthkinkar.openink.canvas

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import io.github.parthkinkar.openink.model.PageStyle
import io.github.parthkinkar.openink.model.PageTemplate

/** Printed forms: meeting minutes, week planner. They adapt to the page size and orientation. */
object FormPainter {

    fun draw(canvas: Canvas, style: PageStyle, lineArgb: Int, dark: Boolean, minWidth: Float) = Form(canvas, style, lineArgb, dark, minWidth).run {
        when (style.template) {
            PageTemplate.MEETING -> meeting()
            PageTemplate.WEEK -> week()
            else -> Unit
        }
    }

    private class Form(val canvas: Canvas, style: PageStyle, lineArgb: Int, dark: Boolean, minWidth: Float) {
        /** 1 on A4. */
        val k = minOf(style.width, style.height) / 595f
        val landscape = style.width > style.height
        val left = 36f * k
        val top = 36f * k
        val right = style.width - 36f * k
        val bottom = style.height - 30f * k
        val pitch = (style.spacing(22f) * k).coerceAtLeast(6f)

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lineArgb; strokeWidth = maxOf(style.stroke(0.6f), minWidth) }
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0x99B9C7E6.toInt() else 0xFF8FA3BF.toInt()
            strokeWidth = maxOf(style.stroke(0.9f), minWidth)
        }
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0xCCDCE4F2.toInt() else 0xFF52637A.toInt()
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        fun h(y: Float, x0: Float = left, x1: Float = right, paint: Paint = frame) = canvas.drawLine(x0, y, x1, y, paint)
        fun v(x: Float, y0: Float, y1: Float) = canvas.drawLine(x, y0, x, y1, frame)
        fun box(x0: Float, y0: Float, x1: Float, y1: Float) { h(y0, x0, x1); h(y1, x0, x1); v(x0, y0, y1); v(x1, y0, y1) }

        fun text(s: String, x: Float, y: Float, size: Float = 9f, centered: Boolean = false) {
            label.textSize = size * k
            label.textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
            canvas.drawText(s, x, y, label)
        }

        /** Writing lines between [y0] and [y1]. */
        fun ruled(x0: Float, y0: Float, x1: Float, y1: Float) {
            var y = y0 + pitch
            while (y < y1 - 3f * k) { h(y, x0, x1, line); y += pitch }
        }

        /** A titled block of writing lines. */
        fun block(title: String, x0: Float, y0: Float, x1: Float, y1: Float) {
            text(title, x0, y0 + 9f * k)
            h(y0 + 14f * k, x0, x1)
            ruled(x0, y0 + 14f * k, x1, y1)
        }

        /** A row of boxed fields; the numbers are their share of the width. */
        fun fields(y: Float, height: Float, vararg parts: Pair<String, Float>) {
            box(left, y, right, y + height)
            var x = left
            val total = parts.sumOf { it.second.toDouble() }.toFloat()
            parts.forEachIndexed { i, (name, share) ->
                if (i > 0) v(x, y, y + height)
                text(name, x + 5f * k, y + 10f * k, 7.5f)
                x += (right - left) * share / total
            }
        }

        fun meeting() {
            text("COMPTE RENDU DE RÉUNION", left, top + 4f * k, 13f)
            val row = 28f * k
            var y = top + 14f * k
            fields(y, row, "Objet" to 3f, "Date" to 1f)
            y += row
            fields(y, row, "Participants" to 3f, "Durée" to 1f)
            y += row + 14f * k
            val free = bottom - y
            val gap = 10f * k
            val actions = 14f * k + 5 * 20f * k
            val agenda = free * 0.17f
            val decisions = free * 0.17f
            block("ORDRE DU JOUR", left, y, right, y + agenda)
            block("NOTES", left, y + agenda + gap, right, bottom - actions - decisions - 2 * gap)
            block("DÉCISIONS", left, bottom - actions - decisions - gap, right, bottom - actions - gap)
            val a = bottom - actions
            text("ACTIONS", left, a + 9f * k)
            val t = a + 14f * k
            box(left, t, right, bottom)
            val who = left + (right - left) * 0.2f
            val due = left + (right - left) * 0.8f
            v(who, t, bottom)
            v(due, t, bottom)
            for (i in 1..4) h(t + i * 20f * k, paint = if (i == 1) frame else line)
            text("Qui", left + 5f * k, t + 13f * k, 8f)
            text("Quoi", who + 5f * k, t + 13f * k, 8f)
            text("Échéance", due + 5f * k, t + 13f * k, 8f)
        }

        fun week() {
            text("SEMAINE DU", left, top + 4f * k, 13f)
            text("AU", left + 230f * k, top + 4f * k, 13f)
            h(top + 6f * k, left + 92f * k, left + 220f * k)
            h(top + 6f * k, left + 256f * k, left + 384f * k)
            val names = listOf("LUNDI", "MARDI", "MERCREDI", "JEUDI", "VENDREDI", "SAMEDI", "DIMANCHE", "À SUIVRE")
            val cols = if (landscape) 4 else 2
            val rows = names.size / cols
            val gap = 10f * k
            val y0 = top + 20f * k
            val w = (right - left - gap * (cols - 1)) / cols
            val height = (bottom - y0 - gap * (rows - 1)) / rows
            names.forEachIndexed { i, name ->
                // Portrait reads down each column, landscape along each row.
                val col = if (landscape) i % cols else i / rows
                val row = if (landscape) i / cols else i % rows
                val x = left + col * (w + gap)
                val y = y0 + row * (height + gap)
                box(x, y, x + w, y + height)
                text(name, x + 6f * k, y + 12f * k)
                h(y + 17f * k, x, x + w)
                ruled(x + 6f * k, y + 17f * k, x + w - 6f * k, y + height)
            }
        }
    }
}
