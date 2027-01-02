package com.zhousl.aether.data.chatdb

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okio.Buffer

internal const val InlineMessageBytes = 256 * 1024

/**
 * Read only complete active rows in one database snapshot. Never substitute a
 * preview for a failed read: the result may later be used as a writable history.
 */
suspend fun <T> ChatHistoryDao.readMessageRange(
    sessionId: String,
    fromPosition: Int,
    toPosition: Int,
    decode: (ChatMessageEntity) -> T,
): List<T> {
    require(fromPosition in 0..toPosition)
    val result = ArrayList<T>()
    for (start in fromPosition until toPosition step ChatHistoryMessageReadBatchSize) {
        val end = minOf(toPosition, start + ChatHistoryMessageReadBatchSize)
        val rows = getBoundedMessageRows(sessionId, start, end, InlineMessageBytes)
        check(rows.size == end - start) { "Incomplete chat history." }
        rows.forEachIndexed { index, row ->
            currentCoroutineContext().ensureActive()
            check(row.position == start + index && row.sessionId == sessionId) { "Invalid message position." }
            result.add(decode(if (row.messageJson.isEmpty()) row.copy(messageJson = readMessageJson(sessionId, row.id)) else row))
        }
    }
    return result
}

suspend fun ChatHistoryDao.readMessageJson(sessionId: String, messageId: String): String {
    val length = checkNotNull(getMessageJsonByteLength(sessionId, messageId))
    return readMessageJsonInChunks(length) { offset, size ->
        getMessageJsonBytes(sessionId, messageId, offset + 1, size)
    }
}

internal suspend fun readMessageJsonInChunks(
    length: Int,
    chunkBytes: Int = InlineMessageBytes,
    read: suspend (offset: Int, size: Int) -> ByteArray?,
): String {
    check(length > 0 && chunkBytes > 0) { "Missing stored message." }
    val filter = SelectedTailFilter()
    for (offset in 0 until length step chunkBytes) {
        currentCoroutineContext().ensureActive()
        val size = minOf(chunkBytes, length - offset)
        val bytes = read(offset, size)
        check(bytes != null && bytes.size == size) { "Incomplete stored message." }
        filter.append(bytes)
    }
    return filter.finish()
}

/**
 * Older writers embedded the entire live suffix in each selected branch. Avoid
 * materializing those copies, even as a String. Both writers put the selected
 * index before the branch array. Unknown fields and other orders pass through
 * unchanged. Only message objects and their branch containers are inspected.
 * The regular platform decoder still parses and validates the resulting JSON.
 */
private class SelectedTailFilter {
    private enum class Kind { Message, Group, Branches, Branch, Opaque }

    private class Frame(val kind: Kind, val closing: Char, var selected: Int = -1) {
        var index = 0
        var key = ""
        var readingKey = closing == '}'
        var readingIndex = false
    }

    private val output = Buffer()
    private val stack = mutableListOf<Frame>()
    private val key = StringBuilder()
    private var quoted = false
    private var escaped = false
    private var droppingAt = -1

    fun append(bytes: ByteArray) {
        var start = if (droppingAt < 0) 0 else -1
        for (i in bytes.indices) {
            val ch = bytes[i].toInt().toChar()
            val parent = stack.lastOrNull()
            if (quoted) {
                when {
                    escaped -> escaped = false
                    ch == '\\' -> escaped = true
                    ch == '"' -> {
                        quoted = false
                        if (parent?.readingKey == true) {
                            parent.key = key.toString()
                            parent.readingKey = false
                        }
                    }
                    parent?.readingKey == true && key.length < 32 -> key.append(ch)
                }
                continue
            }
            when (ch) {
                '"' -> {
                    quoted = true
                    if (parent?.readingKey == true) key.clear()
                }
                '{', '[' -> {
                    val kind = when {
                        droppingAt >= 0 -> Kind.Opaque
                        ch == '{' && (parent == null || parent.kind == Kind.Branch) -> Kind.Message
                        ch == '{' && parent?.kind == Kind.Message && parent.key == "branchGroup" -> Kind.Group
                        ch == '[' && parent?.kind == Kind.Group && parent.key == "branches" -> Kind.Branches
                        ch == '[' && parent?.kind == Kind.Message && parent.key == "userBranches" -> Kind.Branches
                        ch == '[' && parent?.kind == Kind.Branches -> Kind.Branch
                        else -> Kind.Opaque
                    }
                    val selected = when (kind) {
                        Kind.Branches -> parent!!.selected
                        Kind.Branch -> if (parent!!.index == parent.selected) 0 else -1
                        else -> -1
                    }
                    stack.add(Frame(kind, if (ch == '[') ']' else '}', selected))
                }
                '}', ']' -> {
                    check(parent?.closing == ch) { "Unbalanced stored message." }
                    if (droppingAt == stack.size) {
                        start = i
                        droppingAt = -1
                    }
                    stack.removeAt(stack.lastIndex)
                }
                ':' -> if (parent != null) {
                    parent.readingIndex = (parent.kind == Kind.Group && parent.key == "selectedIndex") ||
                        (parent.kind == Kind.Message && parent.key == "selectedUserBranchIndex")
                }
                in '0'..'9' -> if (parent?.readingIndex == true) {
                    val next = parent.selected.coerceAtLeast(0).toLong() * 10 + ch.digitToInt()
                    check(next <= Int.MAX_VALUE)
                    parent.selected = next.toInt()
                }
                ',' -> if (parent != null) {
                    if (parent.kind == Kind.Branch && parent.selected == 0 && droppingAt < 0) {
                        output.write(bytes, start, i - start)
                        start = -1
                        droppingAt = stack.size
                    }
                    parent.index++
                    parent.readingKey = parent.closing == '}'
                    parent.readingIndex = false
                }
                '-' -> parent?.readingIndex = false
            }
        }
        if (start >= 0) output.write(bytes, start, bytes.size - start)
    }

    fun finish(): String {
        check(!quoted && stack.isEmpty() && droppingAt < 0) { "Truncated stored message." }
        return output.readByteArray().decodeToString(throwOnInvalidSequence = true)
    }
}
