package com.zhousl.aether.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.first

/** Both chat lists have a single header followed by messages with stable keys. */
@Composable
fun <T> ConversationPagination(
    listState: LazyListState,
    items: List<T>,
    key: (T) -> String,
    hasOlder: Boolean,
    loading: Boolean,
    failed: Boolean,
    initialScrollComplete: Boolean,
    onLoadOlder: () -> Unit,
) {
    val firstKey = items.firstOrNull()?.let(key)
    var previousFirstKey by remember(listState) { mutableStateOf(firstKey) }
    val load by rememberUpdatedState(onLoadOlder)
    LaunchedEffect(listState, firstKey, hasOlder, loading, failed, initialScrollComplete) {
        val anchor = previousFirstKey
        previousFirstKey = firstKey
        // LazyColumn already keeps the first visible message in place by key.
        // Only a pinned header (index 0) needs an explicit anchor after a prepend.
        if (anchor != null && anchor != firstKey && listState.firstVisibleItemIndex == 0) {
            val shifted = items.indexOfFirst { key(it) == anchor }
            if (shifted > 0) listState.scrollToItem(shifted + 1)
        }
        if (!hasOlder || loading || failed) return@LaunchedEffect
        if (firstKey != null) {
            if (!initialScrollComplete) return@LaunchedEffect
            withFrameNanos { }
            snapshotFlow { listState.firstVisibleItemIndex <= 4 && listState.layoutInfo.totalItemsCount > 0 }
                .first { it }
        }
        load()
    }
}
