package com.sicdub.piboom.ui.browser

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletRow
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkletDock(
    rows: List<BookmarkletRow>,
    activeRowId: String,
    bookmarkletsInRow: List<Bookmarklet>,
    lastExecutedId: String?,
    isDarkTheme: Boolean,
    onSelectRow: (String) -> Unit,
    onRunBookmarklet: (Bookmarklet) -> Unit,
    onEditBookmarklet: (Bookmarklet) -> Unit,
    onOpenImport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIndex = rows.indexOfFirst { it.id == activeRowId }.coerceAtLeast(0)
    var dragAccumulator by remember(activeRowId) { mutableFloatStateOf(0f) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(rows, activeIndex) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                    },
                    onDragEnd = {
                        val thresholdPx = 90f
                        if (dragAccumulator < -thresholdPx && activeIndex < rows.lastIndex) {
                            onSelectRow(rows[activeIndex + 1].id)
                        } else if (dragAccumulator > thresholdPx && activeIndex > 0) {
                            onSelectRow(rows[activeIndex - 1].id)
                        }
                        dragAccumulator = 0f
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Row selector strip + Import action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rows.forEach { row ->
                        val selected = row.id == activeRowId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRow(row.id) },
                            label = {
                                Text(
                                    text = row.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                TextButton(
                    onClick = { onOpenImport(activeRowId) }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text("Import", style = MaterialTheme.typography.labelLarge)
                }
            }

            // 5-slot bookmarklet row (or helpful empty state)
            if (bookmarkletsInRow.isEmpty()) {
                Surface(
                    onClick = { onOpenImport(activeRowId) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                        .height(60.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Bookmarklet per Text einfügen (bis zu 5 je Reihe)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                val visibleSlots = bookmarkletsInRow.take(PersistedAppState.MAX_SLOTS_PER_ROW)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (slotIndex in 0 until PersistedAppState.MAX_SLOTS_PER_ROW) {
                        val item = visibleSlots.getOrNull(slotIndex)
                        if (item != null) {
                            BookmarkletSlotButton(
                                bookmarklet = item,
                                isHighlighted = item.id == lastExecutedId,
                                isDarkTheme = isDarkTheme,
                                onClick = { onRunBookmarklet(item) },
                                onLongClick = { onEditBookmarklet(item) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            EmptyBookmarkletSlot(
                                onClick = { onOpenImport(activeRowId) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarkletSlotButton(
    bookmarklet: Bookmarklet,
    isHighlighted: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeSpec = BookmarkletIconCatalog.colorFor(bookmarklet.colorKey)
    val badgeBg = if (isDarkTheme) badgeSpec.darkContainer else badgeSpec.lightContainer
    val badgeFg = if (isDarkTheme) badgeSpec.darkContent else badgeSpec.lightContent

    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(180),
        label = "slotBorder"
    )
    val surfaceBg by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "slotSurface"
    )

    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = surfaceBg,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(62.dp)
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics {
                contentDescription = "Bookmarklet ${bookmarklet.name} ausführen"
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                if (bookmarklet.customBadgeText.isNotBlank()) {
                    Text(
                        text = bookmarklet.customBadgeText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = BookmarkletIconCatalog.iconFor(bookmarklet.iconKey),
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = bookmarklet.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EmptyBookmarkletSlot(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .height(62.dp)
            .semantics { contentDescription = "Bookmarklet zu dieser Reihe hinzufügen" }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
