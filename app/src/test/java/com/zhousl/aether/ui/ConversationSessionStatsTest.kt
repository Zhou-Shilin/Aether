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
    fun hidesUnavailableValues() {
        val stats = buildConversationSessionStats(
            listOf(ChatMessage(id = "u1", author = MessageAuthor.User, text = "hello")),
            contextPercent = null,
        )

        assertEquals(1, stats.turns)
        assertEquals(null, stats.tokensPerSecond)
        assertEquals(null, stats.totalTokens)
        assertEquals(null, stats.cacheHitRate)
        assertEquals(null, stats.contextPercent)
    }
}
