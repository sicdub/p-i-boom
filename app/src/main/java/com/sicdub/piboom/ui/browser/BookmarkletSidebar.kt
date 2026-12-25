package com.sicdub.piboom.ui.browser

import android.graphics.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletPlacement
import kotlin.math.roundToInt

/**
 * Subtle left-edge triangle handle sitting strictly inside the WebView container
 * (never overlapping the bottom Quick-Access bar).
 */
@Composable
fun LeftBookmarkletTriangleHandle(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var dragDelta by remember { mutableFloatStateOf(0f) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .width(20.dp)
            .height(38.dp)
            .onGloballyPositioned { coords ->
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val b = coords.boundsInWindow()
                    val existing = view.systemGestureExclusionRects.filterNot {
                        it.left < 60 && it.width() < 80
                    }
                    view.systemGestureExclusionRects = existing + Rect(
                        b.left.roundToInt(),
                        b.top.roundToInt(),
                        b.right.roundToInt(),
                        b.bottom.roundToInt()
                    )
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragDelta = 0f },
                    onHorizontalDrag = { _, amount -> dragDelta += amount },
                    onDragEnd = {
                        if (dragDelta > 28f) onOpen()
                        dragDelta = 0f
                    }
                )
            }
            .semantics { contentDescription = "Bookmarklet-Seitenleiste öffnen" }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * 1/3-width slide-in overlay from the left edge showing a vertically scrollable 2-column grid
 * of bookmarklets. Placed strictly inside the WebView area so it never overlaps the bottom bar.
 */
@Composable
fun LeftBookmarkletSidebarOverlay(
    visible: Boolean,
    bookmarklets: List<Bookmarklet>,
    lastExecutedId: String?,
    showLabels: Boolean,
    isDarkTheme: Boolean,
    dragState: BookmarkletDragState,
    onDismiss: () -> Unit,
    onRunBookmarklet: (Bookmarklet) -> Unit,
    onEditBookmarklet: (Bookmarklet) -> Unit,
    onOpenImport: (BookmarkletPlacement) -> Unit,
    onDragAutoOpenSidebar: (Offset) -> Unit,
    onDropBookmarklet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHoverTarget = dragState.isHoveringSidebar(visible)

    Box(modifier = modifier.fillMaxSize()) {
        // Dim scrim over the remaining 2/3 of the page (let drag pass through when actively dragging)
        AnimatedVisibility(
            visible = visible && dragState.draggingItem == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            var swipeClose by remember { mutableFloatStateOf(0f) }

            Surface(
                color = if (isHoverTarget) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (isHoverTarget) 2.dp else 1.dp,
                    color = if (isHoverTarget) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .widthIn(min = 132.dp, max = 176.dp)
                    .fillMaxHeight()
                    .onGloballyPositioned { coords ->
                        dragState.sidebarBounds = coords.boundsInWindow()
                    }
                    .pointerInput(dragState.wiggleMode) {
                        if (!dragState.wiggleMode) {
                            detectHorizontalDragGestures(
                                onDragStart = { swipeClose = 0f },
                                onHorizontalDrag = { _, amount -> swipeClose += amount },
                                onDragEnd = {
                                    if (swipeClose < -56f) onDismiss()
                                    swipeClose = 0f
                                }
                            )
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bookmarklets",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        IconButton(
                            onClick = { onOpenImport(BookmarkletPlacement.SIDEBAR) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Bookmarklet hinzufügen",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Seitenleiste schließen",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (bookmarklets.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Hierher ziehen oder + tippen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "(1s halten zum Verschieben)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            userScrollEnabled = dragState.draggingItem == null,
                            contentPadding = PaddingValues(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(bookmarklets, key = { _, bm -> bm.id }) { idx, item ->
                                var originInWindow by remember(item.id) { mutableStateOf(Offset.Zero) }
                                val isBeingDragged = dragState.draggingItem?.id == item.id

                                BookmarkletSlotCard(
                                    bookmarklet = item,
                                    isHighlighted = item.id == lastExecutedId,
                                    isDarkTheme = isDarkTheme,
                                    compact = true,
                                    showLabel = showLabels,
                                    modifier = Modifier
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
                                            onRun = {
                                                onRunBookmarklet(item)
                                                onDismiss()
                                            },
                                            onEdit = { onEditBookmarklet(item) },
                                            onDragAutoOpenSidebar = onDragAutoOpenSidebar,
                                            onDrop = onDropBookmarklet
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
