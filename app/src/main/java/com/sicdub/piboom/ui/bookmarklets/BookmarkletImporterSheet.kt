package com.sicdub.piboom.ui.bookmarklets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.data.BookmarkletParser
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletPlacement
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.ui.browser.BookmarkletSlotCard
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen Material 3 Bookmarklet Editor / Importer.
 * Replaces swipe-to-dismiss ModalBottomSheet so scrolling or dragging on the Color Wheel
 * NEVER accidentally dismisses or clears user inputs, and closing with unsaved edits asks first.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookmarkletImporterScreen(
    bottomBarCount: Int,
    initialPlacement: BookmarkletPlacement,
    editingBookmarklet: Bookmarklet?,
    showBookmarkletLabels: Boolean,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        rawCode: String,
        iconKey: String,
        customBadgeText: String,
        colorKey: String,
        customColorHex: String?,
        placement: BookmarkletPlacement
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val clipboard = LocalClipboardManager.current

    val initialName = editingBookmarklet?.name.orEmpty()
    val initialCode = editingBookmarklet?.code.orEmpty()
    val initialIcon = editingBookmarklet?.iconKey ?: "star"
    val initialBadge = editingBookmarklet?.customBadgeText.orEmpty()
    val initialColorKey = editingBookmarklet?.colorKey ?: "rainbow_blue"
    val initialColor = remember(editingBookmarklet) {
        BookmarkletIconCatalog.resolveBaseColor(initialColorKey, editingBookmarklet?.customColorHex)
    }
    val initialColorHex = remember(initialColor) { BookmarkletIconCatalog.toHexString(initialColor) }

    var name by remember(editingBookmarklet) { mutableStateOf(initialName) }
    var rawCode by remember(editingBookmarklet) { mutableStateOf(initialCode) }
    var iconKey by remember(editingBookmarklet) { mutableStateOf(initialIcon) }
    var customBadgeText by remember(editingBookmarklet) { mutableStateOf(initialBadge) }
    var colorKey by remember(editingBookmarklet) { mutableStateOf(initialColorKey) }
    var selectedColor by remember(editingBookmarklet) { mutableStateOf(initialColor) }
    var selectedPlacement by remember(editingBookmarklet, initialPlacement) {
        val defaultPlace = editingBookmarklet?.placement ?: initialPlacement
        mutableStateOf(
            if (
                defaultPlace == BookmarkletPlacement.BOTTOM_BAR &&
                editingBookmarklet?.placement != BookmarkletPlacement.BOTTOM_BAR &&
                bottomBarCount >= PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS
            ) {
                BookmarkletPlacement.SIDEBAR
            } else {
                defaultPlace
            }
        )
    }
    var confirmDiscardOpen by remember { mutableStateOf(false) }

    val selectedColorHex = BookmarkletIconCatalog.toHexString(selectedColor)
    val hasUnsavedChanges = name != initialName ||
        rawCode != initialCode ||
        iconKey != initialIcon ||
        customBadgeText != initialBadge ||
        selectedColorHex != initialColorHex

    fun requestClose() {
        if (hasUnsavedChanges && (name.isNotBlank() || rawCode.isNotBlank())) {
            confirmDiscardOpen = true
        } else {
            onDismiss()
        }
    }

    BackHandler { requestClose() }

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
        customColorHex = selectedColorHex,
        placement = selectedPlacement
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (editingBookmarklet == null) "Bookmarklet importieren" else "Bookmarklet bearbeiten")
                },
                navigationIcon = {
                    IconButton(onClick = { requestClose() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Schließen")
                    }
                },
                actions = {
                    TextButton(
                        enabled = canSave,
                        onClick = {
                            onSave(
                                editingBookmarklet?.id,
                                name,
                                rawCode,
                                iconKey,
                                customBadgeText,
                                colorKey,
                                selectedColorHex,
                                selectedPlacement
                            )
                            onDismiss()
                        }
                    ) {
                        Text("Speichern")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Button Preview + Saved Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live-Vorschau",
                        style = MaterialTheme.typography.titleSmall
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

                Box(modifier = Modifier.width(74.dp)) {
                    BookmarkletSlotCard(
                        bookmarklet = previewItem,
                        isHighlighted = false,
                        isDarkTheme = isDarkTheme,
                        showLabel = showBookmarkletLabels
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name (z. B. Adult Buy, Mass Quest)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Code field + Clipboard Paste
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
                    maxLines = 7,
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
                                text = "URL-codierter Code erkannt — wird automatisch sauber dekodiert.",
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

            // Placement selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Position", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val bottomFull = bottomBarCount >= PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS &&
                        editingBookmarklet?.placement != BookmarkletPlacement.BOTTOM_BAR
                    FilterChip(
                        selected = selectedPlacement == BookmarkletPlacement.BOTTOM_BAR,
                        enabled = !bottomFull,
                        onClick = { selectedPlacement = BookmarkletPlacement.BOTTOM_BAR },
                        label = {
                            Text("Unten ($bottomBarCount/${PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS})")
                        }
                    )
                    FilterChip(
                        selected = selectedPlacement == BookmarkletPlacement.SIDEBAR,
                        onClick = { selectedPlacement = BookmarkletPlacement.SIDEBAR },
                        label = { Text("Seitenleiste (links)") }
                    )
                }
            }

            // Full Photoshop-style Color Picker (Rainbow, Pastel Rainbow, HSV Wheel, RGB)
            BookmarkletColorPickerSection(
                selectedColor = selectedColor,
                onColorSelected = { color, key ->
                    selectedColor = color
                    colorKey = key ?: "custom"
                }
            )

            // Icon Picker + optional Emoji / 1-2 chars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Symbol auswählen", style = MaterialTheme.typography.labelLarge)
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
                    label = { Text("Optional: eigenes Emoji oder 1–2 Zeichen (z. B. 🐴 oder Q1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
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
                TextButton(onClick = { requestClose() }) { Text("Abbrechen") }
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
                            selectedColorHex,
                            selectedPlacement
                        )
                        onDismiss()
                    }
                ) {
                    Text("Speichern")
                }
            }
        }
    }

    if (confirmDiscardOpen) {
        AlertDialog(
            onDismissRequest = { confirmDiscardOpen = false },
            title = { Text("Änderungen verwerfen?") },
            text = { Text("Du hast bereits Text oder Einstellungen eingegeben. Wirklich schließen ohne zu speichern?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDiscardOpen = false
                        onDismiss()
                    }
                ) {
                    Text("Verwerfen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscardOpen = false }) {
                    Text("Weiter bearbeiten")
                }
            }
        )
    }
}
