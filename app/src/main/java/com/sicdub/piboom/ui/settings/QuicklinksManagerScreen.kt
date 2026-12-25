package com.sicdub.piboom.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.model.Quicklink
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog
import com.sicdub.piboom.web.PiUrlPolicy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuicklinksManagerScreen(
    quicklinks: List<Quicklink>,
    onBack: () -> Unit,
    onSaveQuicklink: (existingId: String?, label: String, url: String, iconKey: String) -> Boolean,
    onDeleteQuicklink: (String) -> Unit,
    onMoveQuicklink: (String, Int) -> Unit
) {
    var editing by remember { mutableStateOf<Quicklink?>(null) }
    var addDialogOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Swipe-Quicklinks") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { addDialogOpen = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Quicklink hinzufügen")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            itemsIndexed(quicklinks, key = { _, item -> item.id }) { idx, link ->
                ListItem(
                    headlineContent = { Text(link.label) },
                    supportingContent = {
                        Text(
                            text = link.url,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = BookmarkletIconCatalog.iconFor(link.iconKey),
                            contentDescription = null
                        )
                    },
                    trailingContent = {
                        Row {
                            IconButton(
                                onClick = { onMoveQuicklink(link.id, -1) },
                                enabled = idx > 0,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Hoch", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMoveQuicklink(link.id, 1) },
                                enabled = idx < quicklinks.lastIndex,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Runter", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { editing = link },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Bearbeiten", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDeleteQuicklink(link.id) },
                                modifier = Modifier.size(36.dp)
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
                )
                HorizontalDivider()
            }
        }
    }

    if (addDialogOpen || editing != null) {
        QuicklinkEditorDialog(
            initial = editing,
            onDismiss = {
                addDialogOpen = false
                editing = null
            },
            onSave = { label, url, iconKey ->
                val ok = onSaveQuicklink(editing?.id, label, url, iconKey)
                if (ok) {
                    addDialogOpen = false
                    editing = null
                }
                ok
            }
        )
    }
}

@Composable
private fun QuicklinkEditorDialog(
    initial: Quicklink?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Boolean
) {
    var label by remember(initial) { mutableStateOf(initial?.label.orEmpty()) }
    var url by remember(initial) { mutableStateOf(initial?.url ?: "https://ponyisland.net/#!/?src=") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Quicklink hinzufügen" else "Quicklink bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Name (z. B. Forum, Stable)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorText = null
                    },
                    label = { Text("PonyIsland URL oder Pfad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "Nur ponyisland.net-Ziele erlaubt (z. B. https://ponyisland.net/#!/?src=forum oder einfach „forum“).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = label.isNotBlank() && url.isNotBlank(),
                onClick = {
                    val normalized = PiUrlPolicy.normalizePonyIslandUrl(url)
                    if (normalized == null) {
                        errorText = "Bitte gib eine gültige ponyisland.net-Adresse an."
                    } else if (!onSave(label, normalized, initial?.iconKey ?: "link")) {
                        errorText = "Konnte Quicklink nicht speichern."
                    }
                }
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}
