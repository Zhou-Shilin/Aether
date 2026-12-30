package com.zhousl.aether.data.chatdb

/**
 * A selected branch is [controller without its branches, ...the enclosing list's suffix].
 * Persist that suffix by position: the non-empty head keeps old readers compatible.
 * Reconnect the suffix only after decoding the complete enclosing list, never per row.
 * Inactive branches each have their own scope. IDs alone cannot identify a snapshot.
 */
class SelectedBranchCodec<M : Any>(
    private val branches: (M) -> List<List<M>>,
    private val selectedIndex: (M) -> Int,
    private val withoutBranches: (M) -> M,
    private val replaceBranches: (M, List<List<M>>) -> M,
) {
    fun encode(messages: List<M>): List<M> = transform(messages, restore = false)

    fun decode(messages: List<M>): List<M> = transform(messages, restore = true)

    private fun transform(messages: List<M>, restore: Boolean): List<M> {
        if (messages.none { branches(it).isNotEmpty() }) return messages
        val result = messages.toMutableList()
        // Later controllers must already be reconnected when an earlier tail refers to them.
        for (index in messages.indices.reversed()) {
            val message = messages[index]
            val variants = branches(message)
            if (variants.isEmpty()) continue
            val selected = selectedIndex(message)
            val mapped = variants.mapIndexed { slot, branch ->
                if (slot != selected || !matches(branch, messages, index)) {
                    transform(branch, restore)
                } else if (restore) {
                    buildList(messages.size - index) {
                        add(branch.first())
                        for (i in index + 1 until result.size) add(result[i])
                    }
                } else {
                    listOf(branch.first())
                }
            }
            result[index] = replaceBranches(message, mapped)
        }
        return result
    }

    private fun matches(branch: List<M>, messages: List<M>, index: Int): Boolean {
        if (branch.isEmpty() || branch.first() != withoutBranches(messages[index])) return false
        if (branch.size == 1) return true
        // Older snapshots include the entire tail. Preserve any divergent payload verbatim.
        if (branch.size != messages.size - index) return false
        for (offset in 1 until branch.size) {
            val stored = branch[offset]
            val current = messages[index + offset]
            if (stored !== current && stored != current) return false
        }
        return true
    }
}
