package com.zhousl.aether.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class SharedCompactionMessagesTest {
    @Test
    fun keepsRecentConversationMessagesWithinTheCharacterBudget() {
        val request = buildSharedCompactionMessages(
            messages = listOf(
                SharedChatMessage(id = "old", text = "old context", fromUser = true),
                SharedChatMessage(id = "middle", text = "middle context", fromUser = false),
                SharedChatMessage(id = "latest", text = "latest context", fromUser = true),
            ),
            maxCharacters = 28,
        )

        assertEquals(listOf("middle context", "latest context"), request.map { it.text })
        assertEquals(listOf("assistant", "user"), request.map { it.role })
    }

    @Test
    fun omitsInactiveAndCompactionStatusMessages() {
        val request = buildSharedCompactionMessages(
            listOf(
                SharedChatMessage(id = "inactive", text = "old branch", fromUser = true, isActiveBranch = false),
                SharedChatMessage(
                    id = "status",
                    text = "Context compacted",
                    fromUser = false,
                    displayKind = SharedMessageDisplayKind.CompactStatus,
                ),
                SharedChatMessage(id = "active", text = "keep me", fromUser = true),
            ),
        )

        assertEquals(listOf("keep me"), request.map { it.text })
    }
}
