package com.sicdub.piboom.ui.browser

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletPlacement
import kotlin.math.hypot

@Stable
class BookmarkletDragState {
    var wiggleMode by mutableStateOf(false)
    var draggingItem by mutableStateOf<Bookmarklet?>(null)
    var dragWindowPos by mutableStateOf(Offset.Zero)
    var bottomBarBounds by mutableStateOf<Rect?>(null)
    var sidebarBounds by mutableStateOf<Rect?>(null)
    val slotBounds = mutableStateMapOf<String, Rect>()

    fun startDrag(item: Bookmarklet, windowPos: Offset) {
        wiggleMode = true
        draggingItem = item
        dragWindowPos = windowPos
    }

    fun updateDrag(windowPos: Offset) {
        dragWindowPos = windowPos
    }

    fun endDrag() {
        draggingItem = null
    }

    fun isHoveringBottomBar(): Boolean {
        val b = bottomBarBounds ?: return false
        return draggingItem != null && dragWindowPos.y >= (b.top - 56f)
    }

    fun isHoveringSidebar(sidebarOpen: Boolean): Boolean {
        val s = sidebarBounds ?: return false
        return draggingItem != null && sidebarOpen && !isHoveringBottomBar() && s.contains(dragWindowPos)
    }

    /**
     * Resolves the target zone (BOTTOM_BAR or SIDEBAR) and target index for the current drop position.
     */
    fun computeDropTarget(
        bottomItems: List<Bookmarklet>,
        sidebarItems: List<Bookmarklet>,
        sidebarOpen: Boolean,
        screenWidthPx: Float
    ): Pair<BookmarkletPlacement, Int>? {
        val dragged = draggingItem ?: return null
        val pos = dragWindowPos

        val bBounds = bottomBarBounds
        if (bBounds != null && pos.y >= bBounds.top - 56f) {
            val others = bottomItems.filterNot { it.id == dragged.id }
            var insertIdx = others.size
            for ((idx, item) in others.withIndex()) {
                val r = slotBounds[item.id] ?: continue
                if (pos.x < r.center.x) {
                    insertIdx = idx
                    break
                }
            }
            return BookmarkletPlacement.BOTTOM_BAR to insertIdx
        }

        val sBounds = sidebarBounds
        val droppedInLeftZone = (sidebarOpen && sBounds != null && sBounds.contains(pos)) ||
            (pos.x <= screenWidthPx * 0.45f && (bBounds == null || pos.y < bBounds.top - 56f))

        if (droppedInLeftZone) {
            val others = sidebarItems.filterNot { it.id == dragged.id }
            if (others.isEmpty()) return BookmarkletPlacement.SIDEBAR to 0

            var bestIdx = others.size
            var bestDist = Float.MAX_VALUE
            for ((idx, item) in others.withIndex()) {
                val r = slotBounds[item.id] ?: continue
                val d = hypot(pos.x - r.center.x, pos.y - r.center.y)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = if (pos.y > r.bottom) idx + 1 else idx
                }
            }
            return BookmarkletPlacement.SIDEBAR to bestIdx.coerceIn(0, others.size)
        }

        return null
    }
}

@Composable
fun rememberBookmarkletDragState(): BookmarkletDragState = remember { BookmarkletDragState() }

fun Modifier.bookmarkletWiggle(
    enabled: Boolean,
    seed: Int = 0
): Modifier = composed {
    if (!enabled) return@composed this
    val transition = rememberInfiniteTransition(label = "wiggle")
    val phase = if (seed % 2 == 0) 1f else -1f
    val angle by transition.animateFloat(
        initialValue = -2.2f * phase,
        targetValue = 2.2f * phase,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 125, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wiggleAngle"
    )
    this.graphicsLayer { rotationZ = angle }
}

/**
 * Supports:
 * - Normal tap: runs bookmarklet
 * - 1-second hold (1000ms): triggers haptic buzz, enters wiggle mode, and immediately starts dragging
 * - Drag in wiggle mode: picks up immediately to reorder or move between bottom bar & left sidebar
 * - Tap in wiggle mode: edits bookmarklet
 *
 * IMPORTANT: pointerInput is keyed ONLY on bookmarklet.id (never on dragState.wiggleMode),
 * so transitioning into wiggleMode never cancels the active drag gesture.
 */
fun Modifier.bookmarkletTouchGesture(
    bookmarklet: Bookmarklet,
    dragState: BookmarkletDragState,
    windowOriginProvider: () -> Offset,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDragAutoOpenSidebar: (windowPos: Offset) -> Unit,
    onDrop: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val holdDurationMs = 1000L

    val latestBookmarklet by rememberUpdatedState(bookmarklet)
    val latestOriginProvider by rememberUpdatedState(windowOriginProvider)
    val latestOnRun by rememberUpdatedState(onRun)
    val latestOnEdit by rememberUpdatedState(onEdit)
    val latestAutoOpen by rememberUpdatedState(onDragAutoOpenSidebar)
    val latestOnDrop by rememberUpdatedState(onDrop)

    this.pointerInput(bookmarklet.id) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val downPos = down.position
            val startedInWiggle = dragState.wiggleMode

            if (!startedInWiggle) {
                var movedTooFar = false
                var liftedEarly = false
                var lastLocalPos = downPos

                val timedOut = withTimeoutOrNull(holdDurationMs) {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                        lastLocalPos = change.position
                        if (!change.pressed) {
                            liftedEarly = true
                            break
                        }
                        val dist = (change.position - downPos).getDistance()
                        if (dist > touchSlop) {
                            movedTooFar = true
                            break
                        }
                    }
                    false
                } ?: true

                if (liftedEarly && !movedTooFar) {
                    latestOnRun()
                    return@awaitEachGesture
                }
                if (movedTooFar || !timedOut) {
                    return@awaitEachGesture
                }

                // 1000ms hold reached -> enter wiggle mode and start dragging seamlessly
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val initialWindowPos = latestOriginProvider() + lastLocalPos
                dragState.startDrag(latestBookmarklet, initialWindowPos)
                latestAutoOpen(initialWindowPos)

                try {
                    trackActiveDrag(
                        pointerId = down.id,
                        dragState = dragState,
                        windowOriginProvider = { latestOriginProvider() },
                        onDragAutoOpenSidebar = { latestAutoOpen(it) }
                    )
                } finally {
                    latestOnDrop()
                }
            } else {
                // Already in wiggle mode: drag past small slop immediately, or tap to edit
                var startedDrag = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                        if (!change.pressed) {
                            if (!startedDrag) {
                                latestOnEdit()
                            }
                            break
                        }
                        val dist = (change.position - downPos).getDistance()
                        if (!startedDrag && dist > (touchSlop * 0.5f)) {
                            startedDrag = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val wPos = latestOriginProvider() + change.position
                            dragState.startDrag(latestBookmarklet, wPos)
                            latestAutoOpen(wPos)
                        }
                        if (startedDrag) {
                            if (change.positionChanged()) change.consume()
                            val wPos = latestOriginProvider() + change.position
                            dragState.updateDrag(wPos)
                            latestAutoOpen(wPos)
                        }
                    }
                } finally {
                    if (startedDrag) {
                        latestOnDrop()
                    }
                }
            }
        }
    }
}

private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.trackActiveDrag(
    pointerId: androidx.compose.ui.input.pointer.PointerId,
    dragState: BookmarkletDragState,
    windowOriginProvider: () -> Offset,
    onDragAutoOpenSidebar: (windowPos: Offset) -> Unit
) {
    while (true) {
        val event = awaitPointerEvent()
        val change: PointerInputChange = event.changes.firstOrNull { it.id == pointerId } ?: continue
        if (!change.pressed) {
            break
        }
        if (change.positionChanged()) change.consume()
        val wPos = windowOriginProvider() + change.position
        dragState.updateDrag(wPos)
        onDragAutoOpenSidebar(wPos)
    }
}
