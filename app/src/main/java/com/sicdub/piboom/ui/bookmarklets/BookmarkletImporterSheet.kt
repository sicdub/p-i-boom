package com.sicdub.piboom.ui.bookmarklets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.data.BookmarkletParser
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletRow
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.ui.browser.BookmarkletSlotButton
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookmarkletImporterSheet(
    rows: List<BookmarkletRow>,
    rowCounts: Map<String, Int>,
    initialRowId: String,
    editingBookmarklet: Bookmarklet?,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        rawCode: String,
        iconKey: String,
        customBadgeText: String,
        colorKey: String,
        rowId: String
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

    var name by remember(editingBookmarklet) { mutableStateOf(editingBookmarklet?.name.orEmpty()) }
    var rawCode by remember(editingBookmarklet) { mutableStateOf(editingBookmarklet?.code.orEmpty()) }
    var iconKey by remember(editingBookmarklet) { mutableStateOf(editingBookmarklet?.iconKey ?: "star") }
    var customBadgeText by remember(editingBookmarklet) {
        mutableStateOf(editingBookmarklet?.customBadgeText.orEmpty())
    }
    var colorKey by remember(editingBookmarklet) { mutableStateOf(editingBookmarklet?.colorKey ?: "blue") }
    var selectedRowId by remember(editingBookmarklet, initialRowId) {
        mutableStateOf(editingBookmarklet?.rowId ?: initialRowId)
    }

    val parsed = remember(rawCode) { BookmarkletParser.parse(rawCode) }
    val canSave = name.isNotBlank() && parsed.cleanedCode.isNotBlank()
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.GERMANY) }

    val previewItem = Bookmarklet(
        id = editingBookmarklet?.id ?: "preview",
        name = name.ifBlank { "Vorschau" },
        code = parsed.cleanedCode,
        savedAtMillis = editingBookmarklet?.savedAtMillis ?: System.currentTimeMillis(),
        iconKey = iconKey,
        customBadgeText = customBadgeText.trim().take(2),
        colorKey = colorKey,
        rowId = selectedRowId
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Live Slot Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingBookmarklet == null) "Bookmarklet importieren" else "Bookmarklet bearbeiten",
                        style = MaterialTheme.typography.titleMedium
                    )
                    val dateText = if (editingBookmarklet != null) {
                        "Gespeichert: ${dateFormatter.format(Date(editingBookmarklet.savedAtMillis))}"
                    } else {
                        "Wird mit heutigem Datum lokal gespeichert"
                    }
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(modifier = Modifier.width(78.dp)) {
                    BookmarkletSlotButton(
                        bookmarklet = previewItem,
                        isHighlighted = false,
                        isDarkTheme = isDarkTheme,
                        onClick = {},
                        onLongClick = {}
                    )
                }
            }

            // Name input
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name (z. B. Mass Quest, Adult View)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Code input + Paste from clipboard
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bookmarklet-Code",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            clipboard.getText()?.text?.let { pasted ->
                                rawCode = pasted
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Einfügen")
                    }
                }

                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { rawCode = it },
                    placeholder = { Text("javascript:(function(){ ... })();") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                if (rawCode.isNotBlank()) {
                    when {
                        parsed.warning != null -> {
                            Text(
                                text = parsed.warning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        parsed.wasUrlDecoded -> {
                            Text(
                                text = "URL-codierter Code erkannt — wird beim Speichern automatisch bereinigt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        else -> {
                            Text(
                                text = "Bereit (${parsed.cleanedCode.length} Zeichen) — startet nur bei deinem Tipp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Row selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Reihe im Bottom-Dock",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows.forEach { row ->
                        val count = rowCounts[row.id] ?: 0
                        FilterChip(
                            selected = selectedRowId == row.id,
                            onClick = { selectedRowId = row.id },
                            label = {
                                Text("${row.name} ($count/${PersistedAppState.MAX_SLOTS_PER_ROW})")
                            }
                        )
                    }
                }
                val targetCount = rowCounts[selectedRowId] ?: 0
                val alreadyInRow = editingBookmarklet?.rowId == selectedRowId
                if (!alreadyInRow && targetCount >= PersistedAppState.MAX_SLOTS_PER_ROW) {
                    Text(
                        text = "Diese Reihe hat bereits 5 sichtbare Slots — das Bookmarklet wird gespeichert, aber erst sichtbar, wenn Platz frei ist oder du es verschiebst.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Color picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Farbe",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BookmarkletIconCatalog.badgeColors.forEach { spec ->
                        val selected = colorKey == spec.key
                        val fill = if (isDarkTheme) spec.darkContainer else spec.lightContainer
                        val fg = if (isDarkTheme) spec.darkContent else spec.lightContent
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(fill)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) fg else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { colorKey = spec.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = spec.label,
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Curated Icon Picker + optional Emoji / short badge
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Symbol auswählen",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BookmarkletIconCatalog.icons.forEach { option ->
                        val isSelected = iconKey == option.key && customBadgeText.isBlank()
                        Surface(
                            onClick = {
                                iconKey = option.key
                                customBadgeText = ""
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = option.vector,
                                    contentDescription = option.label,
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customBadgeText,
                    onValueChange = { customBadgeText = it.take(2) },
                    label = { Text("Optional: eigenes Emoji oder 1–2 Buchstaben (z. B. Q1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider()

            // Footer actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingBookmarklet != null && onDelete != null) {
                    TextButton(
                        onClick = {
                            onDelete(editingBookmarklet.id)
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Löschen", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }
                Button(
                    enabled = canSave,
                    onClick = {
                        onSave(
                            editingBookmarklet?.id,
                            name,
                            rawCode,
                            iconKey,
                            customBadgeText,
                            colorKey,
                            selectedRowId
                        )
                        onDismiss()
                    }
                ) {
                    Text("Speichern")
                }
            }
        }
    }
}
