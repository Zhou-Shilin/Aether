package com.zhousl.aether.data.chatdb

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ChatMessageReaderTest {
    private suspend fun String.readInChunks(size: Int): String {
        val input = encodeToByteArray()
        return readMessageJsonInChunks(input.size, size) { start, count ->
            input.copyOfRange(start, start + count)
        }
    }

    @Test
    fun androidAndIosKeepEveryInactiveTailAcrossByteBoundaries() = runTest {
        val first = """{"id":"a","text":"🌙 你好 \" , ] } \\ {","fromUser":true}"""
        val next = """{"id":"b","text":"另一条","fromUser":true}"""
        val reply = """{"id":"keep","fromUser":false,"attachments":[{"workspacePath":"保留"}]}"""
        val duplicate = """{"id":"discard","fromUser":false}"""
        val android = """{"id":"b","branchGroup":{"selectedIndex":1,"branches":[[$first,$reply],[$next,$duplicate]]}}"""
        val ios = """{"id":"a","fromUser":true,"selectedUserBranchIndex":0,"userBranches":[[$first,$duplicate],[$next,$reply]]}"""
        for (size in listOf(1, 2, 3, 7, 64, 256, 1024)) {
            assertEquals(android.replace(",$duplicate", ""), android.readInChunks(size))
            assertEquals(ios.replace(",$duplicate", ""), ios.readInChunks(size))
        }
    }

    @Test
    fun compactsInactiveNestedControllersButNeverTouchesOpaqueObjects() = runTest {
        val nested = """{"id":"b","branchGroup":{"selectedIndex":0,"branches":[[{"id":"b"},{"id":"duplicate"}],[{"id":"c"},{"id":"keep"}]]}}"""
        val opaque = """{"selectedIndex":0,"branches":[[1,2]],"selectedUserBranchIndex":0,"userBranches":[[3,4]]}"""
        val json = """{"id":"a","other":$opaque,"branchGroup":{"selectedIndex":1,"branches":[[$nested],[{"id":"a"}]]}}"""
        assertEquals(json.replace(""",{"id":"duplicate"}""", ""), json.readInChunks(5))
        val unknownOrder = """{"branchGroup":{"branches":[[{"id":"a"},{"id":"keep"}]],"selectedIndex":0}}"""
        assertEquals(unknownOrder, unknownOrder.readInChunks(11))
    }

    @Test
    fun skipsMultiMegabyteSelectedCopiesBeforeDecoding() = runTest {
        val anchor = """{"id":"a","text":"hello","fromUser":true}"""
        val blob = "x".repeat(2_100_000)
        val reply = """{"text":"$blob"}"""
        val json = """{"id":"a","fromUser":true,"selectedUserBranchIndex":0,"userBranches":[[$anchor,$reply],[$anchor]]}"""
        val compact = json.readInChunks(InlineMessageBytes)
        assertTrue(compact.length < 300)
        val row = ChatMessageEntity("s", "a", 0, compact)
        assertEquals(listOf("a", "a"), row.decodePersistedChatMessage().userBranches.map { it.single().id })
    }

    @Test
    fun partialReadsAndInvalidPayloadsNeverBecomeWritableMessages() = runTest {
        assertFailsWith<IllegalStateException> { readMessageJsonInChunks(8, 4) { _, _ -> null } }
        assertFailsWith<IllegalStateException> { readMessageJsonInChunks(8, 4) { _, _ -> byteArrayOf(1) } }
        assertFailsWith<CancellationException> {
            readMessageJsonInChunks(8, 4) { _, _ -> throw CancellationException("obsolete") }
        }
        assertFailsWith<IllegalStateException> { """{"id":"a"""".readInChunks(2) }
        assertFailsWith<IllegalStateException> { ChatMessageEntity("s", "a", 0, "{}").decodePersistedChatMessage() }
        assertFailsWith<IllegalStateException> {
            ChatMessageEntity("s", "a", 0, """{"id":"other","fromUser":true}""").decodePersistedChatMessage()
        }
    }
}
