package com.zhousl.aether.data.pi

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SharedPiUsageCacheHitRateTest {
    @Test
    fun dividesCachedReadsByTheFullPrompt() {
        val usage = SharedPiUsage(
            inputTokens = 10,
            cachedInputTokens = 7,
            cacheWriteTokens = 3,
        )

        assertEquals(0.35, usage.cacheHitRate!!, 0.0000001)
    }

    @Test
    fun isUnavailableWhenCacheReadsOrInputAreNotReported() {
        assertNull(SharedPiUsage(inputTokens = 10, cachedInputTokensAvailable = false).cacheHitRate)
        assertNull(SharedPiUsage(inputTokensAvailable = false, cachedInputTokens = 7).cacheHitRate)
    }

    @Test
    fun isUnavailableWithoutPromptTokens() {
        assertNull(SharedPiUsage().cacheHitRate)
    }
}
