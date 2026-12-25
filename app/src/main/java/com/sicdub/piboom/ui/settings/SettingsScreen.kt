package com.sicdub.piboom.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.BuildConfig
import com.sicdub.piboom.model.AppSettings
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.model.ThemeColorPreset
import com.sicdub.piboom.model.ThemeMode
import com.sicdub.piboom.ui.theme.presetDisplayName
import com.sicdub.piboom.ui.theme.presetSwatchColor
import com.sicdub.piboom.web.CacheMetrics
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appState: PersistedAppState,
    savedAccountCount: Int,
    currentBrowserUrl: String,
    cacheMetrics: CacheMetrics,
    isDarkTheme: Boolean,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetThemeColorPreset: (ThemeColorPreset) -> Unit,
    onSetAdaptPiDarkBackground: (Boolean) -> Unit,
    onSetCurrentAsHome: (String) -> Unit,
    onResetHome: () -> Unit,
    onOpenBookmarkletManager: () -> Unit,
    onOpenBookmarkletImport: () -> Unit,
    onSetShowBookmarkletLabels: (Boolean) -> Unit,
    onOpenQuicklinksManager: () -> Unit,
    onOpenCredentialsManager: () -> Unit,
    onToggleDmNotifications: (Boolean) -> Unit,
    onSetDmIntervalMinutes: (Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onSetPrefetchEnabled: (Boolean) -> Unit,
    onClearCache: () -> Unit
) {
    val settings = appState.settings

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Theme (Dark / Light / System + User Theme Color + PI Dark Page)
            item {
                SectionHeading("Design & Dark Mode")
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val modes = listOf(
                                ThemeMode.SYSTEM to "System",
                                ThemeMode.LIGHT to "Hell",
                                ThemeMode.DARK to "Dunkel"
                            )
                            modes.forEachIndexed { index, (mode, label) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size)
                                ) {
                                    Text(label)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Akzentfarbe",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ThemeColorPreset.entries.forEach { preset ->
                                    if (preset == ThemeColorPreset.DYNAMIC && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                        return@forEach
                                    }
                                    val selected = settings.themeColorPreset == preset
                                    val swatch = presetSwatchColor(preset)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { onSetThemeColorPreset(preset) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = presetDisplayName(preset),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (preset == ThemeColorPreset.DYNAMIC) "System" else presetDisplayName(preset),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PI-Seitenhintergrund im Dark Mode abdunkeln",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "PonyIsland ist nativ hell. Aktiviert eine dezente Abdunklung bei aktivem Dark Mode (Pony-Bilder bleiben farbgetreu).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.adaptPiDarkBackground,
                                onCheckedChange = onSetAdaptPiDarkBackground,
                                enabled = isDarkTheme || settings.themeMode != ThemeMode.LIGHT
                            )
                        }
                    }
                }
            }

            // 2. Bookmarklet Settings
            item {
                SectionHeading("Bookmarklets")
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Bookmarklet-Einstellungen") },
                            supportingContent = {
                                Text(
                                    "${appState.bottomBarBookmarklets.size}/8 unten · ${appState.sidebarBookmarklets.size} in linker Seitenleiste"
                                )
                            },
                            leadingContent = { Icon(Icons.Outlined.Bookmarks, contentDescription = null) },
                            trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onOpenBookmarkletManager)
                        )
                        HorizontalDivider()
                        ListItem(
                            headlineContent = { Text("Neues Bookmarklet importieren") },
                            supportingContent = { Text("Code einfügen, Namen & Symbol vergeben") },
                            leadingContent = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onOpenBookmarkletImport)
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bookmarklet-Namen anzeigen", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Aus = kompakte reine Symbole unten & in der linken Seitenleiste.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.showBookmarkletLabels,
                                onCheckedChange = onSetShowBookmarkletLabels
                            )
                        }
                    }
                }
            }

            // 3. Notifications (Opt-in DMs)
            item {
                SectionHeading("Benachrichtigungen (Opt-in)")
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DM-Benachrichtigungen für PI Messages",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Prüft schonend im Hintergrund sowie beim Spielen auf neue DMs für deinen aktiven Account/Sub. Tippen öffnet direkt Messages.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.dmNotificationsEnabled,
                                onCheckedChange = onToggleDmNotifications
                            )
                        }

                        if (settings.dmNotificationsEnabled) {
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Prüf-Intervall im Hintergrund",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    val intervals = listOf(15 to "15 Min.", 30 to "30 Min.", 60 to "60 Min.")
                                    intervals.forEachIndexed { idx, (mins, label) ->
                                        SegmentedButton(
                                            selected = settings.dmCheckIntervalMinutes == mins,
                                            onClick = { onSetDmIntervalMinutes(mins) },
                                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = intervals.size)
                                        ) {
                                            Text(label)
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Test-Benachrichtigung senden")
                            }
                        }
                    }
                }
            }

            // 4. Set Home
            item {
                SectionHeading("Startseite (Set Home)")
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Aktuelle Startseite", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = settings.homeUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { onSetCurrentAsHome(currentBrowserUrl) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Aktuell angezeigte Seite als Home setzen")
                        }

                        Text(
                            text = "Geöffnet: $currentBrowserUrl",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (settings.homeUrl != AppSettings.DEFAULT_PI_HOME) {
                            TextButton(
                                onClick = onResetHome,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Auf PonyIsland Home zurücksetzen")
                            }
                        }
                    }
                }
            }

            // 5. Credentials
            item {
                SectionHeading("Accounts & Zugangsdaten")
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text("Gespeicherte Credentials") },
                        supportingContent = {
                            Text(
                                if (savedAccountCount == 0) {
                                    "Werden beim Web-Login automatisch angeboten oder hier manuell verwaltet"
                                } else {
                                    "$savedAccountCount Account(s) sicher gespeichert — hinzufügen oder löschen"
                                }
                            )
                        },
                        leadingContent = { Icon(Icons.Outlined.Key, contentDescription = null) },
                        trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                        modifier = Modifier.clickable(onClick = onOpenCredentialsManager)
                    )
                }
            }

            // 6. Quicklinks & Performance
            item {
                SectionHeading("Quicklinks & Lade-Performance")
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Swipe-Quicklinks bearbeiten") },
                            supportingContent = { Text("${appState.quicklinks.size} Schnellzugriffe für die rechte Seitenleiste") },
                            leadingContent = { Icon(Icons.Outlined.Link, contentDescription = null) },
                            trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onOpenQuicklinksManager)
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("RAM-Preloading & Touch-Warmup", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Lädt Pony-Bilder schon beim Antippen in den schnellen Arbeitsspeicher (nur lesendes Caching).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.prefetchEnabled,
                                onCheckedChange = onSetPrefetchEnabled
                            )
                        }
                        HorizontalDivider()
                        val mb = String.format(Locale.GERMANY, "%.1f MB", cacheMetrics.diskSizeBytes / (1024.0 * 1024.0))
                        ListItem(
                            headlineContent = { Text("RAM- & Disk-Cache ($mb)") },
                            supportingContent = {
                                Text(
                                    "RAM: ${cacheMetrics.ramHits} · Disk: ${cacheMetrics.diskHits} · Treffer: ${cacheMetrics.hitRatePercent}% · Vorgeladen: ${cacheMetrics.prefetched}"
                                )
                            },
                            leadingContent = { Icon(Icons.Outlined.CleaningServices, contentDescription = null) },
                            trailingContent = {
                                TextButton(onClick = onClearCache) {
                                    Text("Leeren")
                                }
                            }
                        )
                    }
                }
            }

            // 7. Info & License
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PI-BOOM v${BuildConfig.VERSION_NAME} · Apache License 2.0",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Open-Source-Community-Browser für ponyisland.net (github.com/sicdub/p-i-boom). Kein Botting — alle Bookmarklets laufen ausschließlich auf deinen manuellen Tipp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}
