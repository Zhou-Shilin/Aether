package com.zhousl.aether.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatUsageStatisticsCacheHitRateTest {
    @Test
    fun dividesCachedReadsByTheFullPrompt() {
        val statistics = ChatUsageStatistics(
            inputTokens = 10,
            cachedInputTokens = 7,
            cacheWriteTokens = 3,
        )

        assertEquals(0.35, statistics.cacheHitRate!!, 0.0000001)
    }

    @Test
    fun isUnavailableWhenCacheReadsOrInputAreMissing() {
        assertNull(ChatUsageStatistics(inputTokens = 10).cacheHitRate)
        assertNull(ChatUsageStatistics(cachedInputTokens = 7).cacheHitRate)
    }

    @Test
    fun isUnavailableWithoutPromptTokens() {
        assertNull(
            ChatUsageStatistics(
                inputTokens = 0,
                cachedInputTokens = 0,
                cacheWriteTokens = 0,
            ).cacheHitRate,
        )
    }
}
