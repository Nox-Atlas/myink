package io.github.parthkinkar.openink.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.parthkinkar.openink.canvas.LineStyle
import io.github.parthkinkar.openink.canvas.PenFeel
import io.github.parthkinkar.openink.canvas.PenType
import io.github.parthkinkar.openink.canvas.WidthKind
import org.json.JSONArray
import org.json.JSONObject

/** A pen ready to use: type, line style, feel, colour and width, picked with one tap. */
internal data class PenFavorite(
    val type: PenType,
    val style: LineStyle,
    val feel: PenFeel,
    val colorArgb: Int,
    val width: Float,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("type", type.name).put("style", style.name).put("feel", feel.name)
        .put("color", colorArgb).put("width", width.toDouble())

    companion object {
        const val MAX = 5

        val defaults = listOf(
            PenFavorite(PenType.BALLPOINT, LineStyle.SOLID, PenFeel.NORMAL, InkColors[0].toArgb(), 1.35f),
            PenFavorite(PenType.FOUNTAIN, LineStyle.SOLID, PenFeel.NORMAL, InkColors[1].toArgb(), 1.35f),
            PenFavorite(PenType.FINELINER, LineStyle.SOLID, PenFeel.NORMAL, InkColors[2].toArgb(), 0.8f),
            PenFavorite(PenType.PENCIL, LineStyle.SOLID, PenFeel.NORMAL, 0xFF6B7280.toInt(), 1.35f),
        )

        fun list(a: JSONArray): List<PenFavorite> = (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            PenFavorite(
                type = PenType.entries.firstOrNull { it.name == o.optString("type") } ?: return@mapNotNull null,
                style = LineStyle.entries.firstOrNull { it.name == o.optString("style") } ?: LineStyle.SOLID,
                feel = PenFeel.entries.firstOrNull { it.name == o.optString("feel") } ?: PenFeel.NORMAL,
                colorArgb = o.optInt("color", 0xFF000000.toInt()),
                width = o.optDouble("width", 1.35).toFloat().coerceIn(WidthKind.PEN.min, WidthKind.PEN.max),
            )
        }.take(MAX)
    }
}

/** The favourite pens: tap to use one, press and hold to replace or remove it, + to keep the current pen. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FavoritePens(
    favorites: List<PenFavorite>, current: PenFavorite, night: Boolean,
    onUse: (PenFavorite) -> Unit, onChange: (List<PenFavorite>) -> Unit,
) {
    val c = Oi.colors
    val shape = RoundedCornerShape(16.dp)
    favorites.forEachIndexed { i, f ->
        var menu by remember { mutableStateOf(false) }
        val on = f == current
        val ink = Color(f.colorArgb).shownAt(night).visibleOn(if (on) c.primarySoft else c.card, c.text)
        Box {
            Box(
                Modifier.width(38.dp).height(32.dp).clip(shape)
                    .then(if (on) Modifier.background(c.primarySoft).border(1.dp, c.primary, shape) else Modifier)
                    .combinedClickable(onClick = { onUse(f) }, onLongClick = { menu = true })
                    .semantics { contentDescription = "Favori ${i + 1} : ${f.type.label}, ${formatPt(f.width)} pt" },
                contentAlignment = Alignment.Center,
            ) { PenTypeSample(f.type, ink, width = 28.dp) }
            OiMenu(expanded = menu, onDismiss = { menu = false }, width = 270.dp) {
                OiMenuRow("Remplacer par le stylo actuel", selected = false, onClick = {
                    menu = false
                    onChange(favorites.mapIndexed { j, old -> if (j == i) current else old })
                }) { SymIcon(Sym.Edit, size = 20.dp, tint = it) }
                OiMenuRow("Retirer des favoris", selected = false, danger = true, onClick = {
                    menu = false
                    onChange(favorites.filterIndexed { j, _ -> j != i })
                }) { SymIcon(Sym.Delete, size = 20.dp, tint = it) }
            }
        }
    }
    if (favorites.size < PenFavorite.MAX && current !in favorites) {
        BarSymChoice(Sym.Add, "Ajouter le stylo actuel aux favoris", selected = false) { onChange(favorites + current) }
    }
}
