package com.zhousl.aether.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SharedModServiceRegistryTest {
    @Test
    fun listsDescribesAndInvokesDynamicallyRegisteredServices() = runTest {
        val registry = SharedModServiceRegistry()
        val release = registry.register(
            id = "state",
            owner = "extension-a",
            priority = 10,
            methods = listOf(SharedModServiceMethod("get")),
        ) { method, _ -> buildJsonObject { put("method", method); put("source", "extension-a") } }
        val releaseHigherPriority = registry.register(
            id = "state",
            owner = "extension-b",
            priority = 20,
            methods = listOf(SharedModServiceMethod("get"), SharedModServiceMethod("set", mutatesState = true)),
        ) { method, _ -> buildJsonObject { put("method", method); put("source", "extension-b") } }

        assertEquals("extension-b", registry.invoke("state", "get", JsonObject(emptyMap()))["source"]?.jsonPrimitive?.contentOrNull)
        assertEquals("state", registry.describeJson("state")["id"]?.jsonPrimitive?.contentOrNull)
        assertTrue(registry.listJson()["services"]?.jsonArray?.isNotEmpty() == true)
        val unknownMethod = runCatching {
            registry.invoke("state", "unknown", JsonObject(emptyMap()))
        }
        assertTrue(unknownMethod.isFailure)

        releaseHigherPriority()
        assertEquals("extension-a", registry.invoke("state", "get", JsonObject(emptyMap()))["source"]?.jsonPrimitive?.contentOrNull)
        release()
    }
}
