package com.zhousl.aether.runtime

import com.zhousl.aether.data.AgentWorkspaceMode
import com.zhousl.aether.data.AppLanguage
import com.zhousl.aether.data.AppSettings
import com.zhousl.aether.data.AppThemeMode
import com.zhousl.aether.data.normalizeReasoningEffort
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

internal fun AppSettings.withSharedExtensionSettingsPatch(
    patch: JsonObject,
    enabledSkillIds: Set<String>,
): AppSettings {
    var updated = this
    patch["system_prompt"]?.jsonPrimitive?.contentOrNull?.let {
        updated = updated.copy(systemPrompt = it)
    }
    patch["reasoning_effort"]?.jsonPrimitive?.contentOrNull?.let {
        updated = updated.copy(reasoningEffort = normalizeReasoningEffort(it))
    }
    patch["keep_tasks_running_in_background"]?.jsonPrimitive?.booleanOrNull?.let {
        updated = updated.copy(keepTasksRunningInBackground = it)
    }
    patch["notify_on_task_completion"]?.jsonPrimitive?.booleanOrNull?.let {
        updated = updated.copy(notifyOnTaskCompletion = it)
    }
    patch["theme"]?.jsonPrimitive?.contentOrNull?.let {
        updated = updated.copy(themeMode = AppThemeMode.fromStorage(it))
    }
    patch["language"]?.jsonPrimitive?.contentOrNull?.let {
        updated = updated.copy(language = AppLanguage.fromStorage(it, updated.language))
    }
    patch["workspace_mode"]?.jsonPrimitive?.contentOrNull?.let {
        updated = updated.copy(agentWorkspaceMode = AgentWorkspaceMode.fromStorage(it))
    }
    (patch["default_skill_ids"] as? JsonArray)?.let { requested ->
        updated = updated.copy(
            defaultSelectedSkillIds = requested.mapNotNull { it.jsonPrimitive.contentOrNull }
                .filter(enabledSkillIds::contains)
                .distinct(),
        )
    }
    return updated
}
