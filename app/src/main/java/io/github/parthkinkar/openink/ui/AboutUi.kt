package io.github.parthkinkar.openink.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.parthkinkar.openink.settings.AppSettings
import io.github.parthkinkar.openink.settings.SettingsRepository
import java.io.File

/** The Settings gear. */
@Composable
fun SettingsGearIcon() {
    SymIcon(Sym.Settings, size = 20.dp, tint = Oi.colors.textMuted, contentDescription = "Réglages")
}

/** Where MyInk's own code lives. */
const val SOURCE_URL = "https://github.com/nox-atlas/myink"

/** A row that opens [url] in the browser. */
@Composable
private fun AboutLink(title: String, url: String) {
    val context = LocalContext.current
    val c = Oi.colors
    Row(
        Modifier.fillMaxWidth().clickable {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                .onFailure { Toast.makeText(context, "Aucun navigateur pour ouvrir ce lien", Toast.LENGTH_LONG).show() }
        }.padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = aiText(14.5f, FontWeight.Medium), color = c.text)
            Text(url.removePrefix("https://"), style = aiText(12.5f), color = c.textMuted, maxLines = 1)
        }
        SymIcon(Sym.OpenInNew, size = 18.dp, tint = c.textMuted)
    }
}

/** Settings → About: version, licence and where the app comes from. */
@Composable
fun AboutCard(settings: AppSettings, repo: SettingsRepository) {
    val context = LocalContext.current
    val c = Oi.colors
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    SettingsGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MyInk $version", style = aiText(15f, FontWeight.SemiBold), color = c.text, modifier = Modifier.weight(1f))
                Box(Modifier.height(24.dp).clip(RoundedCornerShape(12.dp)).background(c.field).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                    Text("GPL-3.0 · Open source", style = aiText(12f, FontWeight.Medium), color = c.textMuted)
                }
            }
            Text(
                "Appli libre de prise de notes au stylet, basée sur Openink 2.7.2 de Parth Kinkar. Les nouvelles versions arrivent par F-Droid ou GitHub.",
                style = aiText(12.5f, lineHeight = 17f), color = c.textMuted,
            )
        }
        SettingsInsetRule()
        AboutLink("Code source", SOURCE_URL)
        SettingsInsetRule()
        AboutLink("Signaler un problème", "$SOURCE_URL/issues")
        SettingsInsetRule()
        AboutLink("Projet d'origine : Openink", "https://github.com/Parth-Kinkar/openink")
    }
}
