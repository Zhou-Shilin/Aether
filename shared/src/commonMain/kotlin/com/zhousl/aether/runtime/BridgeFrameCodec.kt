package com.zhousl.aether.runtime

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class BridgeFrameCodec(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    },
    private val onMalformedLine: (line: String, error: Throwable) -> Unit = { _, _ -> },
) {
    private var pending = ByteArray(4 * 1024)
    private var pendingSize = 0
    private var discardingOversizedFrame = false

    fun append(bytes: ByteArray): List<JsonObject> {
        if (bytes.isEmpty()) return emptyList()
        val frames = mutableListOf<JsonObject>()
        var start = 0
        bytes.indices.forEach { index ->
            if (bytes[index] != '\n'.code.toByte()) return@forEach
            append(bytes, start, index - start)
            if (discardingOversizedFrame) {
                onMalformedLine("<frame exceeded $MaxFrameBytes bytes>", IllegalArgumentException("Bridge frame is too large"))
            } else {
                val line = pending.decodeToString(0, pendingSize).trim()
                if (line.isNotEmpty()) {
                    try {
                        frames += json.parseToJsonElement(line).jsonObject
                    } catch (error: Exception) {
                        onMalformedLine(line, error)
                    }
                }
            }
            pendingSize = 0
            discardingOversizedFrame = false
            start = index + 1
        }
        append(bytes, start, bytes.size - start)
        return frames
    }

    private fun append(bytes: ByteArray, start: Int, count: Int) {
        if (count <= 0 || discardingOversizedFrame) return
        if (pendingSize.toLong() + count > MaxFrameBytes) {
            pendingSize = 0
            discardingOversizedFrame = true
            return
        }
        val requiredSize = pendingSize + count
        if (requiredSize > pending.size) {
            var capacity = pending.size
            while (capacity < requiredSize) capacity = minOf(MaxFrameBytes, capacity * 2)
            pending = pending.copyOf(capacity)
        }
        bytes.copyInto(pending, pendingSize, start, start + count)
        pendingSize = requiredSize
    }

    fun encode(frame: JsonObject): ByteArray {
        val payload = json.encodeToString(JsonObject.serializer(), frame).encodeToByteArray()
        require(payload.size <= MaxFrameBytes) { "Bridge frame exceeds $MaxFrameBytes bytes." }
        return payload + '\n'.code.toByte()
    }
}

private const val MaxFrameBytes = 4 * 1024 * 1024
