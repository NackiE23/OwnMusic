package com.nackie.ownmusic.ui.player

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay

/** Moves a list item by its handle. The list itself changes in [onSwap]. */
@Stable
internal class DragState(
    private val listState: LazyListState,
) {
    /** Puts the first key in the place of the second; false for a place outside the queue. */
    var onSwap: (String, Any) -> Boolean = { _, _ -> false }
    var onDrop: (String) -> Unit = {}

    /** Key of the item being dragged. */
    var key by mutableStateOf<String?>(null)
        private set

    /** How far the item is from its place in the list. */
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(itemKey: String) {
        key = itemKey
        offset = 0f
    }

    fun dragBy(dy: Float) {
        offset += dy
        settle()
    }

    fun drop() {
        key?.let(onDrop)
        key = null
        offset = 0f
    }

    /** Swaps the dragged item with the one its middle is over. */
    private fun settle() {
        val visible = listState.layoutInfo.visibleItemsInfo
        val dragged = visible.find { it.key == key } ?: return
        val middle = dragged.offset + offset + dragged.size / 2
        val target = visible.find { it.key != key && middle >= it.offset && middle < it.offset + it.size } ?: return
        val firstIndex = listState.firstVisibleItemIndex
        val firstOffset = listState.firstVisibleItemScrollOffset
        if (!onSwap(key.orEmpty(), target.key)) return
        // The list would otherwise scroll after the item when the first visible one moves.
        listState.requestScrollToItem(firstIndex, firstOffset)
        // Where the item stands now, when the neighbour is of another height.
        offset += dragged.offset -
            if (target.index > dragged.index) target.offset + target.size - dragged.size else target.offset
    }

    /** Scrolls while the item is held at the edge of the list. */
    suspend fun scrollAtEdges() {
        while (key != null) {
            val layout = listState.layoutInfo
            val dragged = layout.visibleItemsInfo.find { it.key == key }
            if (dragged != null) {
                val top = dragged.offset + offset
                val over =
                    when {
                        top < layout.viewportStartOffset -> top - layout.viewportStartOffset
                        top + dragged.size > layout.viewportEndOffset -> top + dragged.size - layout.viewportEndOffset
                        else -> 0f
                    }
                if (over != 0f) {
                    offset += listState.scrollBy(over.coerceIn(-MAX_SCROLL_PX, MAX_SCROLL_PX))
                    settle()
                }
            }
            delay(FRAME_MS)
        }
    }

    private companion object {
        const val MAX_SCROLL_PX = 25f
        const val FRAME_MS = 16L
    }
}

@Composable
internal fun rememberDragState(
    listState: LazyListState,
    onSwap: (String, Any) -> Boolean,
    onDrop: (String) -> Unit,
): DragState {
    val state = remember(listState) { DragState(listState) }
    SideEffect {
        state.onSwap = onSwap
        state.onDrop = onDrop
    }
    LaunchedEffect(state.key) { state.scrollAtEdges() }
    return state
}

internal fun Modifier.dragHandle(
    key: String,
    state: DragState,
): Modifier =
    pointerInput(key, state) {
        detectDragGestures(
            onDragStart = { state.start(key) },
            onDragEnd = state::drop,
            onDragCancel = state::drop,
        ) { change, amount ->
            change.consume()
            state.dragBy(amount.y)
        }
    }
