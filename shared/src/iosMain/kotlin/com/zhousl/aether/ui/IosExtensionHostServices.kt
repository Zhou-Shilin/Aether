package com.zhousl.aether.ui

import com.zhousl.aether.runtime.SharedModServiceMethod
import com.zhousl.aether.runtime.SharedModServiceRegistry
import kotlinx.serialization.json.JsonObject

internal fun registerIosExtensionHostServices(
    registry: SharedModServiceRegistry,
    hostCall: suspend (method: String, arguments: JsonObject) -> JsonObject,
    skillsCall: suspend (method: String, arguments: JsonObject) -> JsonObject,
): List<() -> Unit> = listOf(
    registry.register(
        id = "app",
        owner = "aether-core",
        description = "Interact with the active Aether app session.",
        priority = -10_000,
        methods = listOf(
            "getState", "setDraftInput", "appendDraftInput", "sendMessage",
            "appendCustomMessage", "newChat", "selectSession", "pauseGeneration",
            "setReasoningEffort", "setModel", "openScreen", "notify",
        ).map { SharedModServiceMethod(it, mutatesState = it != "getState") },
    ) { method, arguments -> hostCall("app.$method", arguments) },
    registry.register(
        id = "settings",
        owner = "aether-core",
        description = "Read and patch supported Aether app settings.",
        priority = -10_000,
        methods = listOf(
            SharedModServiceMethod("get"),
            SharedModServiceMethod("patch", mutatesState = true),
        ),
    ) { method, arguments -> hostCall("settings.$method", arguments) },
    registry.register(
        id = "state",
        owner = "aether-core",
        description = "Read the public Aether state tree and apply ordered state transactions.",
        priority = -10_000,
        methods = listOf(
            SharedModServiceMethod("get"),
            SharedModServiceMethod("transaction", mutatesState = true),
        ),
    ) { method, arguments -> hostCall("state.$method", arguments) },
    registry.register(
        id = "runtime",
        owner = "aether-core",
        description = "Execute a command in the configured local runtime.",
        priority = -10_000,
        methods = listOf(SharedModServiceMethod("execute", mutatesState = true)),
    ) { method, arguments -> hostCall("runtime.$method", arguments) },
    registry.register(
        id = "skills",
        owner = "aether-core",
        description = "Inspect and mutate installed skills, current selection, and new-chat defaults.",
        priority = -10_000,
        methods = listOf(
            SharedModServiceMethod("list"),
            SharedModServiceMethod("getSelection"),
            SharedModServiceMethod("setSelection", mutatesState = true),
            SharedModServiceMethod("setSelected", mutatesState = true),
        ),
    ) { method, arguments -> skillsCall(method, arguments) },
)
