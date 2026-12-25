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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletRow
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkletManagerScreen(
    rows: List<BookmarkletRow>,
    bookmarklets: List<Bookmarklet>,
    isDarkTheme: Boolean,
    onBack: () -> Unit,
    onAddBookmarklet: (String) -> Unit,
    onEditBookmarklet: (Bookmarklet) -> Unit,
    onDeleteBookmarklet: (String) -> Unit,
    onMoveBookmarkletWithinRow: (String, Int) -> Unit,
    onMoveBookmarkletToRow: (String, String) -> Unit,
    onAddRow: (String) -> Unit,
    onRenameRow: (String, String) -> Unit,
    onMoveRow: (String, Int) -> Unit,
    onDeleteRow: (String) -> Unit
) {
    var addRowDialogOpen by remember { mutableStateOf(false) }
    var renamingRow by remember { mutableStateOf<BookmarkletRow?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bookmarklet-Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    TextButton(onClick = { addRowDialogOpen = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reihe")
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
                    text = "Ordne deine Bookmarklets in Reihen zu je 5 nebeneinander liegenden Buttons. Im Browser wischst du direkt über die untere Leiste zwischen den Reihen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(rows, key = { it.id }) { row ->
                val rowItems = bookmarklets
                    .filter { it.rowId == row.id }
                    .sortedBy { it.orderInRow }

                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Row Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${rowItems.size} / ${PersistedAppState.MAX_SLOTS_PER_ROW} Slots belegt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (rowItems.size > PersistedAppState.MAX_SLOTS_PER_ROW) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            IconButton(onClick = { onMoveRow(row.id, -1) }) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Reihe hoch")
                            }
                            IconButton(onClick = { onMoveRow(row.id, 1) }) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Reihe runter")
                            }
                            IconButton(onClick = { renamingRow = row }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Reihe umbenennen")
                            }
                            if (rows.size > 1) {
                                IconButton(onClick = { onDeleteRow(row.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Reihe löschen",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        if (rowItems.isEmpty()) {
                            Text(
                                text = "Noch keine Bookmarklets in dieser Reihe.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            rowItems.forEachIndexed { idx, bm ->
                                BookmarkletRowEntry(
                                    bookmarklet = bm,
                                    slotPosition = idx + 1,
                                    rows = rows,
                                    savedDateText = dateFormat.format(Date(bm.savedAtMillis)),
                                    isDarkTheme = isDarkTheme,
                                    canMoveUp = idx > 0,
                                    canMoveDown = idx < rowItems.lastIndex,
                                    onMoveUp = { onMoveBookmarkletWithinRow(bm.id, -1) },
                                    onMoveDown = { onMoveBookmarkletWithinRow(bm.id, 1) },
                                    onMoveToRow = { targetId -> onMoveBookmarkletToRow(bm.id, targetId) },
                                    onEdit = { onEditBookmarklet(bm) },
                                    onDelete = { onDeleteBookmarklet(bm.id) }
                                )
                                if (idx < rowItems.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = { onAddBookmarklet(row.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bookmarklet in „${row.name}“ importieren")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (addRowDialogOpen) {
        RowNameDialog(
            title = "Neue Reihe anlegen",
            initialName = "",
            onDismiss = { addRowDialogOpen = false },
            onConfirm = { newName ->
                onAddRow(newName)
                addRowDialogOpen = false
            }
        )
    }

    renamingRow?.let { row ->
        RowNameDialog(
            title = "Reihe umbenennen",
            initialName = row.name,
            onDismiss = { renamingRow = null },
            onConfirm = { newName ->
                onRenameRow(row.id, newName)
                renamingRow = null
            }
        )
    }
}

@Composable
private fun BookmarkletRowEntry(
    bookmarklet: Bookmarklet,
    slotPosition: Int,
    rows: List<BookmarkletRow>,
    savedDateText: String,
    isDarkTheme: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveToRow: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var moveMenuOpen by remember { mutableStateOf(false) }
    val badgeSpec = BookmarkletIconCatalog.colorFor(bookmarklet.colorKey)
    val badgeBg = if (isDarkTheme) badgeSpec.darkContainer else badgeSpec.lightContainer
    val badgeFg = if (isDarkTheme) badgeSpec.darkContent else badgeSpec.lightContent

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
            if (bookmarklet.customBadgeText.isNotBlank()) {
                Text(
                    text = bookmarklet.customBadgeText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeFg
                )
            } else {
                Icon(
                    imageVector = BookmarkletIconCatalog.iconFor(bookmarklet.iconKey),
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = bookmarklet.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (slotPosition > PersistedAppState.MAX_SLOTS_PER_ROW) {
                    Text(
                        text = "(Überlauf #$slotPosition)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Text(
                text = "Gespeichert: $savedDateText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = bookmarklet.code.replace("\n", " "),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Nach links", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Nach rechts", modifier = Modifier.size(18.dp))
            }
            if (rows.size > 1) {
                Box {
                    IconButton(onClick = { moveMenuOpen = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Outlined.DriveFileMove,
                            contentDescription = "In andere Reihe verschieben",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(expanded = moveMenuOpen, onDismissRequest = { moveMenuOpen = false }) {
                        rows.filterNot { it.id == bookmarklet.rowId }.forEach { target ->
                            DropdownMenuItem(
                                text = { Text("Nach „${target.name}“ verschieben") },
                                onClick = {
                                    moveMenuOpen = false
                                    onMoveToRow(target.id)
                                }
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "Bearbeiten", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Löschen",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RowNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Reihenname (z. B. Householding)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onConfirm(text.trim()) }
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}
