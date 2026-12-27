package io.github.parthkinkar.openink.canvas

import android.annotation.SuppressLint
import android.graphics.Bitmap
import androidx.ink.brush.ExperimentalInkCustomBrushApi
import androidx.ink.brush.TextureBitmapStore
import java.util.Random

/** The pencil's paper grain: a seamless white tile whose transparency varies like graphite on paper. */
@SuppressLint("RestrictedApi")
@OptIn(ExperimentalInkCustomBrushApi::class)
object PencilGrain {
    const val ID = "monink:pencil-grain:v1"
    /** Side of the tile on the page, in points. */
    const val SIZE_PT = 48f
    private const val PX = 192

    val store = TextureBitmapStore { id -> if (id == ID) tile else null }

    private val tile: Bitmap by lazy {
        val fine = noise(cell = 2, seed = 11)
        val coarse = noise(cell = 5, seed = 23)
        val pixels = IntArray(PX * PX) { i ->
            val v = 0.6f * fine[i] + 0.4f * coarse[i]
            val t = ((v - 0.28f) / 0.34f).coerceIn(0f, 1f)
            val alpha = (255 * (0.22f + 0.78f * t * t * (3 - 2 * t))).toInt()
            (alpha shl 24) or 0xFFFFFF
        }
        Bitmap.createBitmap(pixels, PX, PX, Bitmap.Config.ARGB_8888)
    }

    /** Smooth random values (0–1) that wrap around the edges; about [cell] pixels per bump. */
    private fun noise(cell: Int, seed: Long): FloatArray {
        val n = PX / cell
        val random = Random(seed)
        val grid = FloatArray(n * n) { random.nextFloat() }
        return FloatArray(PX * PX) { i ->
            val x = (i % PX) * n / PX.toFloat()
            val y = (i / PX) * n / PX.toFloat()
            val x0 = x.toInt()
            val y0 = y.toInt()
            fun at(gx: Int, gy: Int) = grid[(gy % n) * n + gx % n]
            val fx = x - x0
            val fy = y - y0
            val top = at(x0, y0) * (1 - fx) + at(x0 + 1, y0) * fx
            val bottom = at(x0, y0 + 1) * (1 - fx) + at(x0 + 1, y0 + 1) * fx
            top * (1 - fy) + bottom * fy
        }
    }
}
