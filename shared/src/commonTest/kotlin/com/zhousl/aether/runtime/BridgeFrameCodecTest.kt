package com.zhousl.aether.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BridgeFrameCodecTest {
    @Test
    fun decodesFramesSplitAcrossChunks() {
        val codec = BridgeFrameCodec()
        assertEquals(emptyList(), codec.append("{\"id\":\"one".encodeToByteArray()))
        val frames = codec.append("\"}\n{\"id\":\"two\"}\n".encodeToByteArray())
        assertEquals(listOf("one", "two"), frames.map { it["id"].toString().trim('"') })
    }

    @Test
    fun encodesOneJsonLine() {
        val encoded = BridgeFrameCodec().encode(buildJsonObject { put("ok", true) }).decodeToString()
        assertEquals("{\"ok\":true}\n", encoded)
    }

    @Test
    fun skipsMalformedLinesWithoutDiscardingFollowingFrames() {
        val malformedLines = mutableListOf<String>()
        val codec = BridgeFrameCodec { line, _ -> malformedLines += line }

        val frames = codec.append(
            "added 1 package in 7s\n{\"id\":\"install\"}\n".encodeToByteArray(),
        )

        assertEquals(listOf("added 1 package in 7s"), malformedLines)
        assertEquals(listOf("install"), frames.map { it["id"].toString().trim('"') })
    }

    @Test
    fun dropsOversizedFramesAndContinuesParsingAtNextLine() {
        val malformedLines = mutableListOf<String>()
        val codec = BridgeFrameCodec { line, _ -> malformedLines += line }
        val input = "x".repeat(4 * 1024 * 1024 + 1) + "\n{\"id\":\"next\"}\n"

        val frames = codec.append(input.encodeToByteArray())

        assertEquals(1, malformedLines.size)
        assertEquals(listOf("next"), frames.map { it["id"].toString().trim('"') })
    }

    @Test
    fun rejectsOversizedOutboundFrames() {
        val frame = buildJsonObject { put("payload", "x".repeat(4 * 1024 * 1024)) }

        assertFailsWith<IllegalArgumentException> { BridgeFrameCodec().encode(frame) }
    }
}
