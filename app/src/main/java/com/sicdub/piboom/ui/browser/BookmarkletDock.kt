package com.sicdub.piboom.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletPlacement
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog

/**
 * Single persistent Quick-Access bottom bar holding up to 8 bookmarklets side-by-side.
 * Cards squish smoothly as more bookmarklets are added (up to 8).
 * Long-press for 1 second enters wiggle mode for reordering and cross-zone drag & drop.
 */
@Composable
fun BookmarkletDock(
    bookmarklets: List<Bookmarklet>,
    lastExecutedId: String?,
    showLabels: Boolean,
    isDarkTheme: Boolean,
    dragState: BookmarkletDragState,
    onRunBookmarklet: (Bookmarklet) -> Unit,
    onEditBookmarklet: (Bookmarklet) -> Unit,
    onOpenImport: (BookmarkletPlacement) -> Unit,
    onDragAutoOpenSidebar: (Offset) -> Unit,
    onDropBookmarklet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleItems = bookmarklets.take(PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS)
    val isHoverTarget = dragState.isHoveringBottomBar()
    val squished = visibleItems.size >= 6

    Surface(
        color = if (isHoverTarget) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                dragState.bottomBarBounds = coords.boundsInWindow()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(
                thickness = if (isHoverTarget) 2.dp else 1.dp,
                color = if (isHoverTarget) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )

            // Compact Wiggle-Mode banner (only shown while arranging)
            AnimatedVisibility(visible = dragState.wiggleMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ziehen zum Verschieben · Tippen = Bearbeiten",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onOpenImport(BookmarkletPlacement.BOTTOM_BAR) }
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Neu", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = { dragState.wiggleMode = false }
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Fertig", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (visibleItems.isEmpty()) {
                Surface(
                    onClick = { onOpenImport(BookmarkletPlacement.BOTTOM_BAR) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isHoverTarget) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isHoverTarget) 2.dp else 1.dp,
                        color = if (isHoverTarget) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .height(56.dp)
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
                            text = if (isHoverTarget) {
                                "Hier in der Schnellleiste ablegen"
                            } else {
                                "Bookmarklet einfügen (bis zu 8 unten · 1s halten zum Verschieben)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isHoverTarget) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (squished) 4.dp else 8.dp,
                            vertical = 6.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(if (squished) 3.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleItems.forEachIndexed { idx, item ->
                        var originInWindow by remember(item.id) { mutableStateOf(Offset.Zero) }
                        val isBeingDragged = dragState.draggingItem?.id == item.id

                        BookmarkletSlotCard(
                            bookmarklet = item,
                            isHighlighted = item.id == lastExecutedId,
                            isDarkTheme = isDarkTheme,
                            compact = squished,
                            showLabel = showLabels,
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (isBeingDragged) 0.25f else 1f)
                                .bookmarkletWiggle(
                                    enabled = dragState.wiggleMode && !isBeingDragged,
                                    seed = idx
                                )
                                .onGloballyPositioned { coords ->
                                    originInWindow = coords.positionInWindow()
                                    dragState.slotBounds[item.id] = coords.boundsInWindow()
                                }
                                .bookmarkletTouchGesture(
                                    bookmarklet = item,
                                    dragState = dragState,
                                    windowOriginProvider = { originInWindow },
                                    onRun = { onRunBookmarklet(item) },
                                    onEdit = { onEditBookmarklet(item) },
                                    onDragAutoOpenSidebar = onDragAutoOpenSidebar,
                                    onDrop = onDropBookmarklet
                                )
                        )
                    }

                    // Show a compact "+" slot when fewer than 8 bookmarklets are in the bottom bar
                    if (visibleItems.size < PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS) {
                        Surface(
                            onClick = { onOpenImport(BookmarkletPlacement.BOTTOM_BAR) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier
                                .width(if (squished) 34.dp else 44.dp)
                                .height(58.dp)
                                .semantics { contentDescription = "Neues Bookmarklet importieren" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarkletSlotCard(
    bookmarklet: Bookmarklet,
    isHighlighted: Boolean,
    isDarkTheme: Boolean,
    compact: Boolean = false,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val resolvedColors = BookmarkletIconCatalog.resolveBadgeColors(bookmarklet, isDarkTheme)
    val badgeBg = resolvedColors.container
    val badgeFg = resolvedColors.content

    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(160),
        label = "slotBorder"
    )
    val surfaceBg by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(160),
        label = "slotSurface"
    )

    val shape = RoundedCornerShape(if (compact) 9.dp else 12.dp)
    val badgeSize = when {
        !showLabel && compact -> 32.dp
        !showLabel -> 38.dp
        compact -> 26.dp
        else -> 30.dp
    }
    val iconSize = when {
        !showLabel && compact -> 19.dp
        !showLabel -> 22.dp
        compact -> 16.dp
        else -> 18.dp
    }

    Surface(
        shape = shape,
        color = surfaceBg,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(if (showLabel) 58.dp else 54.dp)
            .clip(shape)
            .semantics {
                contentDescription = "Bookmarklet ${bookmarklet.name}"
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 2.dp else 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(RoundedCornerShape(if (compact) 8.dp else 10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                if (bookmarklet.customBadgeText.isNotBlank()) {
                    Text(
                        text = bookmarklet.customBadgeText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (!showLabel) 14.sp else if (compact) 10.sp else 12.sp
                        ),
                        color = badgeFg,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = BookmarkletIconCatalog.iconFor(bookmarklet.iconKey),
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            if (showLabel) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = bookmarklet.name,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.sp else 10.5.sp,
                        lineHeight = if (compact) 11.sp else 13.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
