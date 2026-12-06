package com.zhousl.aether.runtime

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class SharedModServiceMethod(
    val name: String,
    val description: String = "",
    val mutatesState: Boolean = false,
)

data class SharedModServiceDescriptor(
    val id: String,
    val description: String,
    val owner: String,
    val priority: Int,
    val methods: List<SharedModServiceMethod>,
)

fun interface SharedModServiceHandler {
    suspend fun invoke(method: String, arguments: JsonObject): JsonObject
}

/** Dynamic service registry used by platform extension hosts. */
class SharedModServiceRegistry {
    private data class Registration(
        val descriptor: SharedModServiceDescriptor,
        val handler: SharedModServiceHandler,
    )

    private val registrations = MutableStateFlow<List<Registration>>(emptyList())

    fun register(
        id: String,
        owner: String,
        description: String = "",
        priority: Int = 0,
        methods: List<SharedModServiceMethod>,
        handler: SharedModServiceHandler,
    ): () -> Unit {
        val normalizedId = id.trim()
        require(normalizedId.isNotBlank()) { "Aether mod services require an id." }
        require(methods.isNotEmpty()) { "Aether mod services require at least one method." }
        val registration = Registration(
            descriptor = SharedModServiceDescriptor(
                id = normalizedId,
                description = description,
                owner = owner.trim().ifBlank { "unknown" },
                priority = priority,
                methods = methods.distinctBy(SharedModServiceMethod::name),
            ),
            handler = handler,
        )
        registrations.update { it + registration }
        return { registrations.update { current -> current - registration } }
    }

    fun unregisterOwner(owner: String) {
        registrations.update { current -> current.filterNot { it.descriptor.owner == owner } }
    }

    fun list(): List<SharedModServiceDescriptor> = registrations.value
        .groupBy { it.descriptor.id }
        .values
        .mapNotNull(::activeRegistration)
        .map(Registration::descriptor)

    fun describe(id: String): SharedModServiceDescriptor? = activeRegistration(
        registrations.value.filter { it.descriptor.id == id.trim() },
    )?.descriptor

    suspend fun invoke(id: String, method: String, arguments: JsonObject): JsonObject {
        val registration = activeRegistration(
            registrations.value.filter { it.descriptor.id == id.trim() },
        ) ?: error("Unknown Aether mod service: $id")
        require(registration.descriptor.methods.any { it.name == method }) {
            "Unknown method $method on Aether mod service ${registration.descriptor.id}."
        }
        return registration.handler.invoke(method, arguments)
    }

    fun listJson(): JsonObject = buildJsonObject {
        put("services", buildJsonArray {
            list().sortedBy(SharedModServiceDescriptor::id).forEach { descriptor ->
                add(descriptor.toJson())
            }
        })
    }

    fun describeJson(id: String): JsonObject = describe(id)?.toJson()
        ?: error("Unknown Aether mod service: $id")

    private fun activeRegistration(entries: List<Registration>): Registration? = entries
        .withIndex()
        .maxWithOrNull(compareBy<IndexedValue<Registration>> { it.value.descriptor.priority }.thenBy { it.index })
        ?.value
}

private fun SharedModServiceDescriptor.toJson(): JsonObject = buildJsonObject {
    put("id", id)
    put("description", description)
    put("owner", owner)
    put("priority", priority)
    put("methods", buildJsonArray {
        methods.forEach { method ->
            add(buildJsonObject {
                put("name", method.name)
                put("description", method.description)
                put("mutates_state", method.mutatesState)
            })
        }
    })
}
