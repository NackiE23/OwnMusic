package com.nackie.ownmusic.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nackie.ownmusic.R
import com.nackie.ownmusic.domain.PlayerState
import com.nackie.ownmusic.domain.QueueItem
import com.nackie.ownmusic.domain.Track
import com.nackie.ownmusic.ui.components.ItemRow
import com.nackie.ownmusic.ui.components.ScreenHeader
import com.nackie.ownmusic.ui.components.SmallCover
import com.nackie.ownmusic.ui.components.formatDuration
import com.nackie.ownmusic.ui.components.formatTotal
import kotlinx.coroutines.flow.map

@Composable
fun QueueScreen(
    state: PlayerState,
    queue: List<QueueItem>,
    onPlay: (String) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (key: String, afterKey: String) -> Unit,
    onClear: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = queue.getOrNull(state.index)
    val upcoming = remember(queue, state.index) { queue.drop(state.index + 1) }
    // Follows the finger; the player gets the new order when the finger is up.
    val items = remember(upcoming) { upcoming.toMutableStateList() }
    val listState = rememberLazyListState()
    val drag =
        rememberDragState(
            listState = listState,
            onSwap = { key, target ->
                val from = items.indexOfFirst { it.key == key }
                val to = items.indexOfFirst { it.key == target }
                if (from >= 0 && to >= 0) items.add(to, items.removeAt(from))
                from >= 0 && to >= 0
            },
        ) { key ->
            val index = items.indexOfFirst { it.key == key }
            val before = if (index > 0) items[index - 1] else current
            if (index >= 0 && before != null && upcoming.getOrNull(index)?.key != key) onMove(key, before.key)
        }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.queue), onBack = onBack) {
            if (upcoming.isNotEmpty()) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.queue_clear)) }
            }
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            if (current != null) {
                item(key = "now") { NowRow(current.track, state.isPlaying, onTogglePlayPause) }
            }
            item(key = "next") { Label(upcomingSummary(upcoming)) }
            items(items, key = { it.key }) { item ->
                val dragging = drag.key == item.key
                QueueRow(
                    item = item,
                    dragging = dragging,
                    onClick = { onPlay(item.key) },
                    onRemove = {
                        items.remove(item)
                        onRemove(item.key)
                    },
                    onMoveBy = { step ->
                        val index = items.indexOf(item)
                        // Up: after the one before the previous; down: after the next one.
                        val after = if (step < 0) items.getOrNull(index - 2) ?: current else items.getOrNull(index + 1)
                        if (after != null && (step > 0 || index > 0)) onMove(item.key, after.key)
                    },
                    handle = {
                        Icon(
                            painter = painterResource(R.drawable.ic_drag),
                            contentDescription = stringResource(R.string.queue_drag),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.dragHandle(item.key, drag).padding(12.dp),
                        )
                    },
                    modifier =
                        if (dragging) {
                            Modifier.zIndex(1f).graphicsLayer { translationY = drag.offset }
                        } else {
                            Modifier.animateItem()
                        },
                )
            }
            if (items.isNotEmpty()) {
                item(key = "hint") { Label(stringResource(R.string.queue_hint)) }
            }
        }
    }
}

@Composable
private fun upcomingSummary(items: List<QueueItem>): String =
    if (items.isEmpty()) {
        stringResource(R.string.queue_next_empty)
    } else {
        stringResource(
            R.string.queue_next,
            pluralStringResource(R.plurals.track_count, items.size, items.size),
            formatTotal(items.map { it.track }),
        )
    }

@Composable
private fun Label(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun NowRow(
    track: Track,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Label(stringResource(R.string.queue_now))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            ItemRow(
                title = track.title,
                subtitle = trackDetails(track),
                leading = { SmallCover(track.id) },
                titleColor = MaterialTheme.colorScheme.primary,
            ) {
                IconButton(onClick = onTogglePlayPause) { PlayPauseIcon(isPlaying) }
            }
        }
    }
}

@Composable
private fun trackDetails(track: Track): String =
    "${track.artist ?: stringResource(R.string.unknown_artist)} · ${formatDuration(track.durationMs)}"

@Composable
private fun QueueRow(
    item: QueueItem,
    dragging: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onMoveBy: (Int) -> Unit,
    handle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swipe = rememberSwipeToDismissBoxState()
    val up = stringResource(R.string.queue_move_up)
    val down = stringResource(R.string.queue_move_down)
    val remove = stringResource(R.string.queue_remove)
    SwipeToDismissBox(
        state = swipe,
        backgroundContent = {},
        onDismiss = { onRemove() },
        modifier = modifier,
    ) {
        Surface(
            color =
                if (dragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
            onClick = onClick,
            // Swiping and dragging have no other way for screen readers.
            modifier =
                Modifier.semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(up) {
                                onMoveBy(-1)
                                true
                            },
                            CustomAccessibilityAction(down) {
                                onMoveBy(1)
                                true
                            },
                            CustomAccessibilityAction(remove) {
                                onRemove()
                                true
                            },
                        )
                },
        ) {
            ItemRow(
                title = item.track.title,
                subtitle = trackDetails(item.track),
                leading = { SmallCover(item.track.id) },
                trailing = handle,
            )
        }
    }
}
