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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.model.Quicklink
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog
import kotlin.math.roundToInt

/**
 * Compact right-edge swipe handle that uses a bounded Android systemGestureExclusionRect
 * so users can swipe open PI Quicklinks without breaking Android's System Back gesture.
 */
@Composable
fun QuicklinksEdgeSwipeHandle(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var dragDelta by remember { mutableFloatStateOf(0f) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .width(20.dp)
            .height(56.dp)
            .onGloballyPositioned { coords ->
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val b = coords.boundsInWindow()
                    val existing = view.systemGestureExclusionRects.filterNot {
                        it.left > 200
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
                        if (dragDelta < -28f) {
                            onOpen()
                        }
                        dragDelta = 0f
                    }
                )
            }
            .semantics { contentDescription = "Quicklinks per Wisch öffnen" }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Slim right-side Quicklinks drop-out sized tightly to fit small icons + label text.
 */
@Composable
fun QuicklinksDrawerOverlay(
    visible: Boolean,
    quicklinks: List<Quicklink>,
    homeUrl: String,
    onDismiss: () -> Unit,
    onSelectUrl: (String) -> Unit,
    onSetCurrentAsHome: () -> Unit,
    onEditQuicklinks: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            var swipeClose by remember { mutableFloatStateOf(0f) }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .widthIn(min = 160.dp, max = 216.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { swipeClose = 0f },
                            onHorizontalDrag = { _, amount -> swipeClose += amount },
                            onDragEnd = {
                                if (swipeClose > 56f) onDismiss()
                                swipeClose = 0f
                            }
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quicklinks",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Schließen",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp)
                    ) {
                        CompactQuicklinkRow(
                            icon = Icons.Outlined.Home,
                            label = "Startseite",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                onSelectUrl(homeUrl)
                                onDismiss()
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )

                        quicklinks.forEach { link ->
                            CompactQuicklinkRow(
                                icon = BookmarkletIconCatalog.iconFor(link.iconKey),
                                label = link.label,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = {
                                    onSelectUrl(link.url)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        CompactQuicklinkRow(
                            icon = Icons.Outlined.BookmarkAdded,
                            label = "Als Home setzen",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                onSetCurrentAsHome()
                                onDismiss()
                            }
                        )
                        CompactQuicklinkRow(
                            icon = Icons.Outlined.Edit,
                            label = "Bearbeiten",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = {
                                onDismiss()
                                onEditQuicklinks()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactQuicklinkRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(4.dp))
    }
}
