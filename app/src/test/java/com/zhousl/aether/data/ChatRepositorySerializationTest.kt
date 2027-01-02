package com.zhousl.aether.data

import com.zhousl.aether.data.chatdb.ChatMessageEntity
import com.zhousl.aether.data.chatdb.ChatMessageSummaryEntity
import com.zhousl.aether.ui.AttachmentKind
import com.zhousl.aether.ui.ChatAttachment
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import com.zhousl.aether.ui.ChatToolInvocation
import com.zhousl.aether.ui.MessageAuthor
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatRepositorySerializationTest {
    @Test
    fun replacingHistoryRequiresCompleteSessionsAndAcceptsExplicitEmptyBackups() {
        val session = """{"id":"s","title":"Title","preview":"","messages":[]}"""
        val invalid = listOf(
            "{}",
            """{"sessions":[{"id":"s"}]}""",
            """{"sessions":[{"id":"s","messages":[false]}]}""",
            """{"sessions":[{"id":"s","messages":[{}]}]}""",
            """{"sessions":[$session,$session]}""",
        )
        invalid.forEach { json ->
            assertTrue(runCatching { parseChatSessionsForRestore(JSONObject(json)) }.isFailure)
        }
        assertTrue(parseChatSessionsForRestore(JSONObject("""{"sessions":[]}""")).isEmpty())
        val original = ChatSession("s", "Title", "", messages = listOf(ChatMessage("user", MessageAuthor.User, "hello")))
        val backup = JSONObject().put("sessions", JSONArray(serializeChatSessions(listOf(original))))
        assertEquals(original.messages, parseChatSessionsForRestore(backup).single().messages)
    }

    @Test
    fun invalidNestedItemsCannotBeSavedAsACompleteHistory() {
        val valid = """{"id":"m","author":"User","text":"ok"}"""
        val broken = """{"id":"n","author":"User","text":"bad","attachments":[42]}"""
        val group = """{"selectedIndex":0,"branches":[[$valid],[$broken]]}"""
        val payload = JSONObject(valid).put("branchGroup", JSONObject(group)).toString()
        val row = ChatMessageEntity("s", "m", 0, payload)
        assertTrue(runCatching { ChatMessageEntityMapper.decodeStoredMessage(row) }.isFailure)
        val backup = JSONObject("""{"sessions":[{"id":"s","messages":[$payload]}]}""")
        assertTrue(runCatching { parseChatSessionsForRestore(backup) }.isFailure)
    }

    @Test
    fun completedSummariesRetainEachRawExcerptAfterSavingAndReloading() {
        val trace = com.zhousl.aether.ui.ReasoningTrace(
            id = "reasoning",
            rawText = "first excerpt\nsecond excerpt",
            completedAtMillis = 100L,
            chunks = listOf(
                com.zhousl.aether.ui.ReasoningSummaryChunk("first", "First", "First summary", "first excerpt"),
                com.zhousl.aether.ui.ReasoningSummaryChunk("second", "Second", "Second summary", "second excerpt"),
            ),
        )
        val message = ChatMessage(id = "assistant", author = MessageAuthor.Agent, text = "Answer", reasoningTrace = trace)
        val restored = parseMessage(message.toJson(), 0)
        assertEquals(trace, restored.reasoningTrace)
    }

    @Test
    fun serializationKeepsInlineImageBytesAndWorkspacePath() {
        val serialized = serializeChatSessions(
            listOf(
                ChatSession(
                    id = "session-1",
                    title = "Image",
                    preview = "Image",
                    messages = listOf(
                        ChatMessage(
                            id = "user-1",
                            author = MessageAuthor.User,
                            text = "see attached",
                            attachments = listOf(
                                ChatAttachment(
                                    id = "attachment-1",
                                    uri = "content://image",
                                    name = "image.png",
                                    mimeType = "image/png",
                                    sizeBytes = 1_024,
                                    kind = AttachmentKind.Image,
                                    workspacePath = "/workspace/image.png",
                                    inlineBase64 = "a".repeat(120_000),
                                )
                            ),
                        )
                    ),
                )
            )
        )

        val attachment = JSONArray(serialized)
            .getJSONObject(0)
            .getJSONArray("messages")
            .getJSONObject(0)
            .getJSONArray("attachments")
            .getJSONObject(0)

        assertEquals("a".repeat(120_000), attachment.getString("inlineBase64"))
        assertEquals("/workspace/image.png", attachment.getString("workspacePath"))
    }

    @Test
    fun serializationKeepsLargeToolOutputJson() {
        val serialized = serializeChatSessions(
            listOf(
                ChatSession(
                    id = "session-1",
                    title = "Tool",
                    preview = "Tool",
                    messages = listOf(
                        ChatMessage(
                            id = "agent-1",
                            author = MessageAuthor.Agent,
                            text = "",
                            toolInvocations = listOf(
                                ChatToolInvocation(
                                    id = "tool-1",
                                    toolName = "bash",
                                    argumentsJson = JSONObject()
                                        .put("command", "yes")
                                        .toString(),
                                    outputJson = JSONObject()
                                        .put("ok", true)
                                        .put("stdout", "x".repeat(140_000))
                                        .toString(),
                                )
                            ),
                        )
                    ),
                )
            )
        )

        val outputJson = JSONArray(serialized)
            .getJSONObject(0)
            .getJSONArray("messages")
            .getJSONObject(0)
            .getJSONArray("toolInvocations")
            .getJSONObject(0)
            .getString("outputJson")
        val output = JSONObject(outputJson)

        assertTrue(output.getBoolean("ok"))
        assertEquals("x".repeat(140_000), output.getString("stdout"))
    }

    @Test
    fun summaryMappingDoesNotReadLegacyMessageJsonPayload() {
        val message = ChatMessageEntityMapper.summaryToChatMessage(
            ChatMessageSummaryEntity(
                sessionId = "session-1",
                id = "agent-1",
                position = 0,
                author = MessageAuthor.Agent.name,
                text = "Recovered from typed columns",
                createdAtMillis = 123L,
                isIncomplete = true,
            )
        )

        assertEquals("agent-1", message.id)
        assertEquals(MessageAuthor.Agent, message.author)
        assertEquals("Recovered from typed columns", message.text)
        assertEquals(123L, message.createdAtMillis)
        assertTrue(message.isIncomplete)
        assertTrue(message.toolInvocations.isEmpty())
        assertTrue(message.providerPayloadJson.isNullOrBlank())
    }

    @Test
    fun entityFallbackPreservesStoredIncompleteFlag() {
        val message = ChatMessageEntityMapper.toChatMessage(
            ChatMessageEntity(
                sessionId = "session-1",
                id = "agent-1",
                position = 0,
                messageJson = "{not-valid-json",
                author = MessageAuthor.Agent.name,
                text = "Partial response",
                isIncomplete = true,
            ),
            messageIndex = 0,
        )

        assertEquals("agent-1", message.id)
        assertEquals("Partial response", message.text)
        assertTrue(message.isIncomplete)
    }

    @Test
    fun entityMappingUsesStoredIncompleteColumnAsAuthority() {
        val message = ChatMessageEntityMapper.toChatMessage(
            ChatMessageEntity(
                sessionId = "session-1",
                id = "agent-1",
                position = 0,
                messageJson = "{\"id\":\"agent-1\",\"isIncomplete\":true}",
                author = MessageAuthor.Agent.name,
                text = "Complete response",
                isIncomplete = false,
            ),
            messageIndex = 0,
        )

        assertFalse(message.isIncomplete)
    }

    @Test
    fun messageJsonBatchFlushesBeforeJsonByteBudgetIsExceeded() {
        val limit = MessageJsonBatchByteLimit.toLong()

        assertFalse(shouldStartNewMessageJsonBatch(0L, limit + 1L))
        assertFalse(shouldStartNewMessageJsonBatch(limit - 1L, 1L))
        assertTrue(shouldStartNewMessageJsonBatch(limit - 1L, 2L))
        assertTrue(shouldStartNewMessageJsonBatch(limit, 1L))
    }

    @Test
    fun migrationParseResultMarksCorruptedJsonAsRecoverable() {
        val result = parseChatSessionsForMigration("{not-valid-json")

        assertTrue(result.recoveredFromCorruption)
        assertEquals(1, result.sessions.size)
        assertTrue(result.sessions.first().id.startsWith("corrupt-chat-state-"))
    }

    @Test
    fun migrationParseResultKeepsValidJsonSuccessful() {
        val result = parseChatSessionsForMigration(
            """
                [{"id":"session-1","title":"First","preview":"First","messages":[]}]
            """.trimIndent()
        )

        assertFalse(result.recoveredFromCorruption)
        assertEquals("session-1", result.sessions.single().id)
    }

    @Test
    fun sessionRoundTripPreservesIncompleteStreamingCheckpoint() {
        val serialized = serializeChatSessions(
            listOf(
                ChatSession(
                    id = "session-checkpoint",
                    title = "Checkpoint",
                    preview = "partial",
                    messages = listOf(
                        ChatMessage(
                            id = "agent-checkpoint",
                            author = MessageAuthor.Agent,
                            text = "partial output",
                            isIncomplete = true,
                            responseGroupId = "agent-group-turn-1",
                        )
                    ),
                )
            )
        )

        val restored = parseChatSessions(serialized).single().messages.single()

        assertTrue(restored.isIncomplete)
        assertEquals("partial output", restored.text)
        assertEquals("agent-group-turn-1", restored.responseGroupId)
    }

    @Test
    fun sessionRoundTripPreservesStoppedReconnectStatus() {
        val serialized = serializeChatSessions(
            listOf(
                ChatSession(
                    id = "session-reconnect",
                    title = "Reconnect",
                    preview = "Reconnect",
                    messages = listOf(
                        ChatMessage(
                            id = "agent-reconnect",
                            author = MessageAuthor.Agent,
                            text = "partial output",
                            statusText = "Reconnecting... 2/5",
                            statusDetail = "fetch failed: connect timed out (ETIMEDOUT)",
                        )
                    ),
                )
            )
        )

        val restored = parseChatSessions(serialized).single().messages.single()

        assertEquals("Reconnecting... 2/5", restored.statusText)
        assertEquals("fetch failed: connect timed out (ETIMEDOUT)", restored.statusDetail)
    }

    @Test
    fun sessionRoundTripPreservesChromeSelection() {
        val serialized = serializeChatSessions(
            listOf(
                ChatSession(
                    id = "session-chrome",
                    title = "Chrome",
                    preview = "Chrome",
                    messages = emptyList(),
                    chromeEnabled = true,
                )
            )
        )

        val reparsed = parseChatSessions(serialized)

        assertTrue(reparsed.single().chromeEnabled)
    }

    @Test
    fun migrationKeepsLegacyCurrentSessionWhenItExists() {
        val sessions = listOf(
            ChatSession(id = "session-1", title = "First", preview = "First", messages = emptyList()),
            ChatSession(id = "session-2", title = "Second", preview = "Second", messages = emptyList()),
        )

        val currentSessionId = resolveLegacyCurrentSessionIdForMigration(
            legacyCurrentSessionId = "session-2",
            legacySessions = sessions,
        )

        assertEquals("session-2", currentSessionId)
    }

    @Test
    fun migrationFallsBackToFirstSessionWhenLegacyCurrentSessionIsAbsent() {
        val sessions = listOf(
            ChatSession(id = "session-1", title = "First", preview = "First", messages = emptyList()),
            ChatSession(id = "session-2", title = "Second", preview = "Second", messages = emptyList()),
        )

        val currentSessionId = resolveLegacyCurrentSessionIdForMigration(
            legacyCurrentSessionId = null,
            legacySessions = sessions,
        )

        assertEquals("session-1", currentSessionId)
    }

    @Test
    fun migrationFallsBackToFirstSessionWhenLegacyCurrentSessionIsMissing() {
        val sessions = listOf(
            ChatSession(id = "session-1", title = "First", preview = "First", messages = emptyList()),
            ChatSession(id = "session-2", title = "Second", preview = "Second", messages = emptyList()),
        )

        val currentSessionId = resolveLegacyCurrentSessionIdForMigration(
            legacyCurrentSessionId = "missing-session",
            legacySessions = sessions,
        )

        assertEquals("session-1", currentSessionId)
    }
}
