package com.zhousl.aether.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConversationSessionStatsTest {
    @Test
    fun aggregatesTurnsStepsSpeedTokensAndCacheHitRate() {
        val messages = listOf(
            ChatMessage(id = "u1", author = MessageAuthor.User, text = "hello"),
            ChatMessage(
                id = "a1",
                author = MessageAuthor.Agent,
                text = "done",
                toolInvocations = listOf(
                    ChatToolInvocation("t1", "bash", "{}"),
                    ChatToolInvocation("t2", "read", "{}"),
                ),
                usageStatistics = ChatUsageStatistics(
                    inputTokens = 10,
                    outputTokens = 5,
                    totalTokens = 20,
                    cachedInputTokens = 7,
                    cacheWriteTokens = 3,
                    outputDurationMillis = 1_000,
                ),
            ),
            ChatMessage(
                id = "hidden",
                author = MessageAuthor.Agent,
                text = "hidden",
                displayKind = MessageDisplayKind.HiddenContext,
                usageStatistics = ChatUsageStatistics(totalTokens = 999),
            ),
        )

        val stats = buildConversationSessionStats(messages, contextPercent = 38)

        assertEquals(1, stats.turns)
        assertEquals(2, stats.steps)
        assertEquals(5.0, stats.tokensPerSecond!!, 0.0000001)
        assertEquals(20L, stats.totalTokens)
        assertEquals(0.35, stats.cacheHitRate!!, 0.0000001)
        assertEquals(38, stats.contextPercent)
    }

    @Test
    fun keepsLatestSpeedAndWeightsOnlyKnownCacheReads() {
        fun reply(id: String, usage: ChatUsageStatistics) =
            ChatMessage(id = id, author = MessageAuthor.Agent, text = id, usageStatistics = usage)

        val messages = listOf(
            reply("first", ChatUsageStatistics(
                inputTokens = 60, cachedInputTokens = 0, totalTokens = 65,
                outputTokens = 5, outputDurationMillis = 1_000,
            )),
            reply("second", ChatUsageStatistics(
                inputTokens = 10, cachedInputTokens = 30, totalTokens = 50,
                outputTokens = 10, outputDurationMillis = 1_000,
            )),
            reply("estimated", ChatUsageStatistics(inputTokens = 1_000, totalTokens = 1_000)),
            reply("compact", ChatUsageStatistics(totalTokens = 999)).copy(displayKind = MessageDisplayKind.CompactStatus),
        )

        val stats = buildConversationSessionStats(messages, contextPercent = null)

        assertEquals(10.0, stats.tokensPerSecond!!, 0.0000001)
        assertEquals(1_115L, stats.totalTokens)
        assertEquals(0.3, stats.cacheHitRate!!, 0.0000001)
    }

    @Test
    fun hidesUnavailableValues() {
        val stats = buildConversationSessionStats(
            listOf(ChatMessage(id = "u1", author = MessageAuthor.User, text = "hello")),
            contextPercent = null,
        )

        assertEquals(1, stats.turns)
        assertNull(stats.tokensPerSecond)
        assertNull(stats.totalTokens)
        assertNull(stats.cacheHitRate)
        assertNull(stats.contextPercent)
    }
}
