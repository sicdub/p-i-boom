package com.sicdub.piboom.ui.bookmarklets

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletPlacement
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkletManagerScreen(
    bottomBookmarklets: List<Bookmarklet>,
    sidebarBookmarklets: List<Bookmarklet>,
    isDarkTheme: Boolean,
    onBack: () -> Unit,
    onAddBookmarklet: (BookmarkletPlacement) -> Unit,
    onEditBookmarklet: (Bookmarklet) -> Unit,
    onDeleteBookmarklet: (String) -> Unit,
    onMoveWithinPlacement: (String, Int) -> Unit,
    onSwapPlacement: (Bookmarklet) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY) }
    val clipboard = LocalClipboardManager.current
    var importDialogOpen by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bookmarklet-Einstellungen") },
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
            item {
                Text(
                    text = "Unten liegen bis zu 8 Schnellzugriffs-Bookmarklets. Alle weiteren liegen in der 2-spaltigen linken Seitenleiste. Im Browser kannst du sie auch per 1s-Gedrückthalten direkt per Drag & Drop verschieben.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                PlacementSectionCard(
                    title = "Untere Schnellleiste (Quick-Access)",
                    subtitle = "${bottomBookmarklets.size} / ${PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS} Plätze belegt",
                    items = bottomBookmarklets,
                    dateFormat = dateFormat,
                    isDarkTheme = isDarkTheme,
                    swapLabel = "In linke Seitenleiste verschieben",
                    addButtonLabel = "Bookmarklet unten hinzufügen",
                    onAdd = { onAddBookmarklet(BookmarkletPlacement.BOTTOM_BAR) },
                    onEdit = onEditBookmarklet,
                    onDelete = onDeleteBookmarklet,
                    onMoveWithin = onMoveWithinPlacement,
                    onSwapPlacement = onSwapPlacement
                )
            }

            item {
                PlacementSectionCard(
                    title = "Linke Seitenleiste (2-spaltig scrollbar)",
                    subtitle = "${sidebarBookmarklets.size} Bookmarklet(s) — per Griff links reinziehen",
                    items = sidebarBookmarklets,
                    dateFormat = dateFormat,
                    isDarkTheme = isDarkTheme,
                    swapLabel = "In untere Schnellleiste verschieben",
                    addButtonLabel = "Bookmarklet in Seitenleiste hinzufügen",
                    onAdd = { onAddBookmarklet(BookmarkletPlacement.SIDEBAR) },
                    onEdit = onEditBookmarklet,
                    onDelete = onDeleteBookmarklet,
                    onMoveWithin = onMoveWithinPlacement,
                    onSwapPlacement = onSwapPlacement
                )
            }

            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Backup & Teilen (JSON)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Sichere alle Bookmarklets (inkl. Icons, Farben & Reihenfolge) in die Zwischenablage, z. B. für einen Gerätewechsel oder zum Teilen über Discord.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(onExportBackupJson()))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export")
                            }
                            FilledTonalButton(
                                onClick = {
                                    importJsonText = clipboard.getText()?.text.orEmpty()
                                    importDialogOpen = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (importDialogOpen) {
        AlertDialog(
            onDismissRequest = { importDialogOpen = false },
            title = { Text("Bookmarklet-Backup importieren") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Füge ein exportiertes PI-BOOM-Backup (JSON) ein. Vorhandene Bookmarklets bleiben erhalten (Duplikate werden übersprungen).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        minLines = 4,
                        maxLines = 7,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = importJsonText.isNotBlank(),
                    onClick = {
                        onImportBackupJson(importJsonText)
                        importDialogOpen = false
                    }
                ) {
                    Text("Importieren")
                }
            },
            dismissButton = {
                TextButton(onClick = { importDialogOpen = false }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun PlacementSectionCard(
    title: String,
    subtitle: String,
    items: List<Bookmarklet>,
    dateFormat: SimpleDateFormat,
    isDarkTheme: Boolean,
    swapLabel: String,
    addButtonLabel: String,
    onAdd: () -> Unit,
    onEdit: (Bookmarklet) -> Unit,
    onDelete: (String) -> Unit,
    onMoveWithin: (String, Int) -> Unit,
    onSwapPlacement: (Bookmarklet) -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            if (items.isEmpty()) {
                Text(
                    text = "Noch keine Bookmarklets in diesem Bereich.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEachIndexed { idx, bm ->
                    val resolved = BookmarkletIconCatalog.resolveBadgeColors(bm, isDarkTheme)
                    val badgeBg = resolved.container
                    val badgeFg = resolved.content

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bm.customBadgeText.isNotBlank()) {
                                Text(
                                    text = bm.customBadgeText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = badgeFg
                                )
                            } else {
                                Icon(
                                    imageVector = BookmarkletIconCatalog.iconFor(bm.iconKey),
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bm.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Gespeichert: ${dateFormat.format(Date(bm.savedAtMillis))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = bm.code.replace("\n", " "),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onMoveWithin(bm.id, -1) },
                                enabled = idx > 0,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Hoch", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMoveWithin(bm.id, 1) },
                                enabled = idx < items.lastIndex,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Runter", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onSwapPlacement(bm) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.DriveFileMove,
                                    contentDescription = swapLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onEdit(bm) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Bearbeiten", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDelete(bm.id) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Löschen",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (idx < items.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }

            FilledTonalButton(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(addButtonLabel)
            }
        }
    }
}
