package de.andrew4224.mediawidget.ui.players

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Drag and drop of the items of a LazyColumn whose keys are strings and whose content type is [contentType]. */
internal class ReorderState(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val contentType: Any,
) {
    var onMove: (from: String, to: String) -> Unit = { _, _ -> }
    var onDrop: () -> Unit = {}

    var draggedKey by mutableStateOf<String?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(key: String) {
        draggedKey = key
        offset = 0f
    }

    fun drag(delta: Float) {
        val key = draggedKey ?: return
        offset += delta
        val items = listState.layoutInfo.visibleItemsInfo
        val current = items.firstOrNull { it.key == key } ?: return
        val center = current.offset + offset + current.size / 2f
        val target = items.firstOrNull {
            it.key != key && it.contentType == contentType &&
                    center >= it.offset && center < it.offset + it.size
        } ?: return
        onMove(key, target.key as String)
        offset += current.offset - newOffset(current, target)
        if (current.index == listState.firstVisibleItemIndex || target.index == listState.firstVisibleItemIndex) {
            val index = listState.firstVisibleItemIndex
            val scrollOffset = listState.firstVisibleItemScrollOffset
            scope.launch { listState.scrollToItem(index, scrollOffset) }
        }
    }

    fun end() {
        if (draggedKey == null) return
        draggedKey = null
        offset = 0f
        onDrop()
    }

    private fun newOffset(current: LazyListItemInfo, target: LazyListItemInfo) =
        if (target.index > current.index) target.offset + target.size - current.size else target.offset
}

@Composable
internal fun rememberReorderState(listState: LazyListState, contentType: Any): ReorderState {
    val scope = rememberCoroutineScope()
    return remember(listState, scope, contentType) { ReorderState(listState, scope, contentType) }
}

internal fun Modifier.reorderHandle(state: ReorderState, key: String): Modifier =
    pointerInput(state, key) {
        detectVerticalDragGestures(
            onDragStart = { state.start(key) },
            onDragEnd = { state.end() },
            onDragCancel = { state.end() },
            onVerticalDrag = { change, delta ->
                change.consume()
                state.drag(delta)
            },
        )
    }
