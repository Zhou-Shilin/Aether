package com.zhousl.aether.runtime

import com.zhousl.aether.data.AgentWorkspaceMode
import com.zhousl.aether.data.AppLanguage
import com.zhousl.aether.data.AppSettings
import com.zhousl.aether.data.AppThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class SharedExtensionSettingsPatchTest {
    @Test
    fun appliesSupportedSettingsAndFiltersDefaultSkills() {
        val original = AppSettings(defaultSelectedSkillIds = listOf("old"))
        val updated = original.withSharedExtensionSettingsPatch(
            patch = buildJsonObject {
                put("system_prompt", "Use tools")
                put("reasoning_effort", "high")
                put("keep_tasks_running_in_background", false)
                put("notify_on_task_completion", false)
                put("theme", "dark")
                put("language", "zh-CN")
                put("workspace_mode", "per_session")
                putJsonArray("default_skill_ids") {
                    add(JsonPrimitive("enabled"))
                    add(JsonPrimitive("disabled"))
                    add(JsonPrimitive("enabled"))
                }
            },
            enabledSkillIds = setOf("enabled"),
        )

        assertEquals("Use tools", updated.systemPrompt)
        assertEquals("high", updated.reasoningEffort)
        assertEquals(false, updated.keepTasksRunningInBackground)
        assertEquals(false, updated.notifyOnTaskCompletion)
        assertEquals(AppThemeMode.Dark, updated.themeMode)
        assertEquals(AppLanguage.SimplifiedChinese, updated.language)
        assertEquals(AgentWorkspaceMode.PerSession, updated.agentWorkspaceMode)
        assertEquals(listOf("enabled"), updated.defaultSelectedSkillIds)
    }

    @Test
    fun absentFieldsPreserveTheCurrentSettings() {
        val original = AppSettings(defaultSelectedSkillIds = listOf("skill"))

        assertEquals(original, original.withSharedExtensionSettingsPatch(buildJsonObject {}, emptySet()))
    }
}
