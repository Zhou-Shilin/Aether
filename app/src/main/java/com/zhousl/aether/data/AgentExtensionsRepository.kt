package com.zhousl.aether.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.agentExtensionsDataStore by preferencesDataStore(
    name = "aether_agent_extensions",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class AgentExtensionsRepository(
    private val context: Context,
) {
    val extensionState: Flow<AgentExtensionsState> = context.agentExtensionsDataStore.data.map { preferences ->
        AgentExtensionsState(
            installedSkills = parseInstalledSkills(preferences[INSTALLED_SKILLS_JSON].orEmpty()),
            // MCP is no longer an Aether persistence/runtime feature. Keep the
            // state slot empty for callers compiled against the old UI model.
            mcpServers = emptyList(),
        )
    }

    suspend fun updateInstalledSkills(skills: List<InstalledSkill>) {
        context.agentExtensionsDataStore.edit {
            it[INSTALLED_SKILLS_JSON] = serializeInstalledSkills(skills)
        }
    }

    suspend fun upsertInstalledSkill(skill: InstalledSkill) {
        val updatedSkills = extensionState.firstValue()
            .installedSkills
            .filterNot { it.id == skill.id } + skill
        updateInstalledSkills(updatedSkills.sortedBy { it.name.lowercase() })
    }

    suspend fun removeInstalledSkill(skillId: String) {
        val updatedSkills = extensionState.firstValue()
            .installedSkills
            .filterNot { it.id == skillId }
        updateInstalledSkills(updatedSkills)
    }

    suspend fun setSkillEnabled(
        skillId: String,
        enabled: Boolean,
    ) {
        mutateSkills { skill ->
            if (skill.id == skillId) {
                skill.copy(
                    isEnabled = enabled,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            } else {
                skill
            }
        }
    }

    private suspend fun mutateSkills(transform: (InstalledSkill) -> InstalledSkill) {
        updateInstalledSkills(
            extensionState.firstValue().installedSkills.map(transform)
        )
    }

    private suspend fun <T> Flow<T>.firstValue(): T = first()

    private companion object {
        val INSTALLED_SKILLS_JSON = stringPreferencesKey("installed_skills_json")
    }
}
