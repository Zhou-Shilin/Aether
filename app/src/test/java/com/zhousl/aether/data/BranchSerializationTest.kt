package com.zhousl.aether.data

import com.zhousl.aether.ui.AttachmentKind
import com.zhousl.aether.ui.ChatAttachment
import com.zhousl.aether.ui.ChatBranchGroup
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import com.zhousl.aether.ui.ChatToolInvocation
import com.zhousl.aether.ui.MessageAuthor
import com.zhousl.aether.ui.createEditedMessageBranch
import com.zhousl.aether.ui.switchMessageBranch
import com.zhousl.aether.ui.syncActiveBranches
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class BranchSerializationTest {
    private fun user(id: String) = ChatMessage(id, MessageAuthor.User, "same prompt", createdAtMillis = 1)
    private fun reply(id: String) = ChatMessage(id, MessageAuthor.Agent, id, createdAtMillis = 2)
    private fun List<ChatMessage>.json(): String =
        serializeChatSessions(listOf(ChatSession("test", "title", "", messages = this)))

    private fun ChatMessage.selected(): List<ChatMessage> =
        requireNotNull(branchGroup).let { it.branches[it.selectedIndex] }

    @Test
    fun nestedBranchesWriteThePayloadOnceAndRestoreObjectIdentity() {
        var messages = emptyList<ChatMessage>()
        repeat(7) { i ->
            val original = messages + user("old$i") + reply("original$i")
            messages = requireNotNull(createEditedMessageBranch(original, "old$i", user("new$i"))) +
                reply("answer$i")
        }
        val last = reply("last").copy(
            attachments = listOf(
                ChatAttachment("image", "content://test", "test.jpg", "image/jpeg", 3, AttachmentKind.Image,
                    workspacePath = "/test", inlineBase64 = "YWJj"),
            ),
            toolInvocations = listOf(ChatToolInvocation("step", "example", "{}", "one-tool-output")),
        )
        val original = syncActiveBranches(messages + last)
        val encoded = original.json()
        assertEquals(1, Regex("one-tool-output").findAll(encoded).count())
        assertEquals(1, Regex("YWJj").findAll(encoded).count())
        assertSame(last, original.first().selected().last())

        val restored = parseChatSessions(encoded).single().messages
        assertEquals(original, restored)
        for ((index, message) in restored.withIndex()) {
            if (message.branchGroup == null) continue
            val selected = message.selected()
            assertNull(selected.first().branchGroup)
            assertNotSame(message, selected.first())
            for (offset in 1 until selected.size) {
                assertSame(restored[index + offset], selected[offset])
            }
        }
    }

    @Test
    fun legacySnapshotSwitchAndSecondSaveKeepBothTails() {
        val a = listOf(user("a"), reply("A"))
        val b = listOf(user("b"), reply("B"))
        val oldRows = listOf(b.first().copy(branchGroup = ChatBranchGroup(listOf(a, b), 1)), b.last())
        val legacy = JSONObject().put("id", "test")
            .put("messages", JSONArray().apply { oldRows.forEach { put(it.toJson()) } })
        val loaded = parseChatSessions(JSONArray().put(legacy).toString()).single().messages
        assertSame(loaded.last(), loaded.first().selected().last())
        val extended = loaded + user("next") + reply("next-answer")
        val other = requireNotNull(switchMessageBranch(extended, "b", -1))
        val reloaded = parseChatSessions(other.json()).single().messages
        assertEquals("A", reloaded.last().text)
        val back = requireNotNull(switchMessageBranch(reloaded, "a", 1))
        assertEquals(extended.map { it.id }, back.map { it.id })
        assertSame(back.last(), back.first().selected().last())
    }

    @Test
    fun divergentTailWithTheSameIdsIsNotAliasedByTheCodec() {
        val head = user("head")
        val old = reply("answer")
        val group = ChatBranchGroup(listOf(listOf(user("other")), listOf(head, old)), 1)
        val input = listOf(head.copy(branchGroup = group), old.copy(text = "different"))
        val result = chatBranchCodec.decode(chatBranchCodec.encode(input))
        assertEquals(input, result)
        assertNotSame(result.last(), result.first().selected().last())
    }

    @Test
    fun inactiveNestedBranchesUseTheirOwnEnclosingList() {
        val inner = user("inner")
        val nested = ChatBranchGroup(listOf(listOf(user("other")), listOf(inner, reply("archived"))), 1)
        val active = user("active")
        val archived = listOf(user("previous"), inner.copy(branchGroup = nested), reply("archived"))
        val outer = ChatBranchGroup(listOf(archived, listOf(active, reply("current"))), 1)
        val input = listOf(active.copy(branchGroup = outer), reply("current"))
        val restored = parseChatSessions(input.json()).single().messages
        val branch = requireNotNull(restored.first().branchGroup).branches.first()
        assertSame(branch.last(), branch[1].selected().last())
        assertNotSame(restored.last(), branch[1].selected().last())
    }
}
