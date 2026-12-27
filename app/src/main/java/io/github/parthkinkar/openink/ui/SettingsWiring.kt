package io.github.parthkinkar.openink.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.github.parthkinkar.openink.OpeninkApp
import io.github.parthkinkar.openink.ai.models.formatBytes
import io.github.parthkinkar.openink.storage.StorageScanner
import io.github.parthkinkar.openink.storage.StorageUsage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings → Storage & privacy: sizes from [StorageScanner] (scanned when Settings opens) and Clear cache. */
class SettingsStorageWiring(val ui: SettingsStorageUi, val clearCache: () -> Unit)

@Composable
fun rememberSettingsStorage(): SettingsStorageWiring {
    val context = LocalContext.current
    val app = context.applicationContext as OpeninkApp
    val scope = rememberCoroutineScope()
    var usage by remember { mutableStateOf<StorageUsage?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var freed by remember { mutableStateOf<Long?>(null) }
    var scans by remember { mutableIntStateOf(0) }
    LaunchedEffect(scans) { usage = withContext(Dispatchers.IO) { StorageScanner.scan(context) } }

    val c = Oi.colors
    val u = usage
    val ui = if (u == null) {
        SettingsStorageUi(totalLabel = "Calcul de l'espace utilisé…", freeLabel = "", cacheLabel = "", cacheEmpty = true)
    } else {
        fun seg(id: String, label: String, hint: String?, size: Long, color: Color, target: SettingsCategory? = null, sounds: Boolean = false, cache: Boolean = false) =
            StorageSegmentUi(id, label, hint, size, formatBytes(size), color, targetCategory = target, isFocusSounds = sounds, isCache = cache)
        SettingsStorageUi(
            totalLabel = "${formatBytes(u.total)} utilisés sur cette tablette",
            freeLabel = "${formatBytes(u.free)} libres",
            cacheLabel = formatBytes(u.cache),
            cacheEmpty = u.cache < 1_000,
            clearingCache = clearing,
            cacheClearedNote = freed?.let { "Cache vidé : ${formatBytes(it)} libérés" },
            segments = listOf(
                seg("notebooks", "Carnets", "Encre, pages, miniatures", u.notebooks, OiAccent.Star),
                seg("pdfs", "PDF et images importés", null, u.pdfsAndPictures, AiGreenBase),
                seg("ai", "Modèles d'IA", "À gérer ou supprimer dans IA", u.aiModels, c.primary, target = SettingsCategory.AI),
                seg("hw", "Modèles d'écriture et recherche", "À gérer dans Écriture et recherche", u.handwriting, Color(0xFFA78BFA), target = SettingsCategory.HANDWRITING),
                seg("sounds", "Sons Focus", "À supprimer dans la sonothèque du minuteur", u.focusSounds, Color(0xFFF59E42)),
                seg("cache", "Cache", "Copies partagées et téléchargements", u.cache, c.textMuted, cache = true),
                seg("other", "Autres données", "Réglages, presse-papiers, fichiers de synchro", u.other, c.outline),
            ),
        )
    }
    return SettingsStorageWiring(ui) {
        if (clearing) return@SettingsStorageWiring
        clearing = true
        scope.launch {
            val before = usage?.cache ?: 0L
            val after = withContext(Dispatchers.IO) {
                StorageScanner.clearCache(context)
                StorageScanner.scan(context)
            }
            usage = after
            freed = (before - after.cache).coerceAtLeast(0L)
            clearing = false
        }
    }
}

/** The privacy policy on the project's website, in the browser. */
fun openPrivacyPolicy(context: android.content.Context) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$SOURCE_URL/blob/main/PRIVACY.fr.md")))
    }.onFailure { Toast.makeText(context, "Aucun navigateur pour ouvrir la politique de confidentialité", Toast.LENGTH_LONG).show() }
}
