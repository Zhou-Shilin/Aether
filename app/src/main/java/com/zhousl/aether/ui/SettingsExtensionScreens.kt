package com.zhousl.aether.ui

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zhousl.aether.AetherApplication
import com.zhousl.aether.data.HostedApp
import com.zhousl.aether.data.isCatalogEntryInstalled
import com.zhousl.aether.data.normalizePiPackageName
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.zhousl.aether.BuildConfig

import com.zhousl.aether.R
import java.util.Locale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import com.zhousl.aether.data.AetherAppExtensionError
import com.zhousl.aether.data.AgentModeAuthorizationIssue
import com.zhousl.aether.phoneuse.PhoneUseAccessibilityService
import com.zhousl.aether.data.AppSettings
import com.zhousl.aether.data.PhoneUseInputStrategy
import com.zhousl.aether.data.PhoneUseOutputStrategy
import com.zhousl.aether.data.AgentModeDisplayOrientation
import com.zhousl.aether.data.AgentModeAuthorizationMethod
import com.zhousl.aether.data.AgentModeAuthorizationState
import com.zhousl.aether.data.AgentModeDisplayState
import com.zhousl.aether.data.AgentWorkspaceMode
import com.zhousl.aether.data.AutomaticModelPurpose
import com.zhousl.aether.data.DisabledAuxiliaryModelKey
import com.zhousl.aether.data.ChatUsageStatisticsSnapshot
import com.zhousl.aether.data.AppLanguage
import com.zhousl.aether.data.AppThemeMode
import com.zhousl.aether.data.LlmProviderConfig
import com.zhousl.aether.data.PiProviderCatalog
import com.zhousl.aether.data.LocalRuntimeId
import com.zhousl.aether.data.InstalledPiExtension
import com.zhousl.aether.data.PiExtensionCatalogEntry
import com.zhousl.aether.data.PiExtensionInstallKind
import com.zhousl.aether.data.PiPackageCompatibilityIssue
import com.zhousl.aether.data.PiPackageDetails
import com.zhousl.aether.data.PackageProfileState
import com.zhousl.aether.data.ProviderModelOption
import com.zhousl.aether.data.ScheduledTask
import com.zhousl.aether.data.ScheduledTaskCreator
import com.zhousl.aether.data.ScheduledTaskSchedule
import com.zhousl.aether.data.TermuxEnvironmentVariable
import com.zhousl.aether.data.formatScheduledTaskTime
import com.zhousl.aether.data.summary
import com.zhousl.aether.data.availableModelOptions
import com.zhousl.aether.data.availableModels
import com.zhousl.aether.data.enabledModels
import com.zhousl.aether.data.ProviderAuthMethod
import com.zhousl.aether.data.pi.PiProviderAuthState
import com.zhousl.aether.data.findModelOption
import com.zhousl.aether.data.normalizeLlmInactivityReconnectTimeoutSeconds
import com.zhousl.aether.data.normalizeOldCommandHistoryRetentionHours
import com.zhousl.aether.data.quickActionLabel
import com.zhousl.aether.data.resolveAutomaticModelKey
import com.zhousl.aether.data.sortedForAutomaticModelPurpose
import com.zhousl.aether.mod.AetherNativeModState
import com.zhousl.aether.runtime.LocalRuntimeIssue
import org.json.JSONArray
import org.json.JSONObject
import com.zhousl.aether.runtime.LocalRuntimeSetupState
import com.zhousl.aether.runtime.AlpineSetupActivity
import com.zhousl.aether.runtime.AlpineSetupProgress
import com.zhousl.aether.runtime.AlpineTerminalLaunchSpec
import com.zhousl.aether.runtime.AndroidAlpineFileManagerRuntime
import com.zhousl.aether.termux.TermuxSetupState
import com.zhousl.aether.ui.theme.AetherOnSurface
import com.zhousl.aether.ui.theme.AetherOnPrimary
import com.zhousl.aether.ui.theme.AetherOnPrimaryContainer
import com.zhousl.aether.ui.theme.AetherOnSurfaceVariant
import com.zhousl.aether.ui.theme.AetherOutline
import com.zhousl.aether.ui.theme.AetherPrimaryContainer
import com.zhousl.aether.ui.theme.AetherSurfaceHigher
import com.zhousl.aether.ui.theme.AetherPrimary
import com.zhousl.aether.ui.theme.AetherScrim
import com.zhousl.aether.ui.theme.AetherSettingsBackground
import com.zhousl.aether.ui.theme.AetherSurface
import com.zhousl.aether.ui.theme.AetherSurfaceHigh
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun AetherExtensionSettingsCategoriesPage(
    page: com.zhousl.aether.data.AetherAppExtensionSettingsPage,
    onCategorySelected: (String) -> Unit,
    onBack: () -> Unit,
) {
    val controller = LocalAetherExtensionUiController.current
    val trailingIcon = settingsTrailingIcon(page.trailingIcon)
    SubPageScaffold(
        title = page.title,
        onBack = onBack,
        trailingIcon = trailingIcon,
        onTrailingAction = {
            if (page.trailingCategory.isNotBlank()) {
                onCategorySelected(page.trailingCategory)
            } else if (page.trailingAction.isNotBlank()) {
                controller?.onAction?.invoke(page.extensionId, page.trailingAction, page.trailingArgs)
            } else {
                onBack()
            }
        },
    ) {
        if (page.subtitle.isNotBlank()) {
            Text(page.subtitle, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(12.dp))
        }
        if (page.sections.isNotEmpty()) {
            AetherExtensionSettingsSections(page.sections, page, controller, onCategorySelected)
            Spacer(Modifier.height(16.dp))
        }
        val visibleCategories = page.categories.filterNot(com.zhousl.aether.data.AetherAppExtensionSettingsCategory::hidden)
        SettingsCardGroup {
            visibleCategories.forEachIndexed { index, category ->
                SettingsNavRow(
                    icon = extensionIcon(category.icon),
                    title = category.title,
                    subtitle = category.subtitle,
                ) { onCategorySelected(category.id) }
                if (index < visibleCategories.lastIndex) CardDivider()
            }
        }
    }
}

@Composable
internal fun AetherExtensionSettingsSections(
    sections: List<JSONObject>,
    page: com.zhousl.aether.data.AetherAppExtensionSettingsPage,
    controller: AetherExtensionUiController?,
    onCategorySelected: (String) -> Unit = {},
) {
    sections.forEachIndexed { sectionIndex, section ->
        val sectionTitle = section.optString("title")
        val sectionDescription = section.optString("description")
        if (sectionIndex > 0) Spacer(Modifier.height(16.dp))
        if (sectionTitle.isNotBlank() || sectionDescription.isNotBlank()) {
            if (sectionTitle.isNotBlank()) {
                Text(
                    sectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (sectionDescription.isNotBlank()) {
                if (sectionTitle.isNotBlank()) Spacer(Modifier.height(4.dp))
                Text(
                    sectionDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        val settings = section.optJSONArray("settings") ?: JSONArray()
        var index = 0
        while (index < settings.length()) {
            val setting = settings.optJSONObject(index) ?: run { index += 1; continue }
            val type = setting.optString("type").ifBlank { "text" }
            when (type) {
                "item-card", "card" -> {
                    AetherExtensionItemCard(
                        setting = setting,
                        page = page,
                        controller = controller,
                        onCategorySelected = onCategorySelected,
                    )
                    Spacer(Modifier.height(12.dp))
                    index += 1
                }
                "empty-state" -> {
                    AetherExtensionEmptyState(
                        setting = setting,
                        page = page,
                        controller = controller,
                        onCategorySelected = onCategorySelected,
                    )
                    Spacer(Modifier.height(12.dp))
                    index += 1
                }
                else -> {
                    val group = mutableListOf<JSONObject>()
                    while (index < settings.length()) {
                        val next = settings.optJSONObject(index) ?: break
                        val nextType = next.optString("type").ifBlank { "text" }
                        if (nextType == "item-card" || nextType == "card" || nextType == "empty-state") break
                        group.add(next)
                        index += 1
                    }
                    SettingsCardGroup {
                        Column {
                            group.forEachIndexed { groupIndex, itemSetting ->
                                AetherExtensionControlRow(
                                    setting = itemSetting,
                                    page = page,
                                    controller = controller,
                                    onCategorySelected = onCategorySelected,
                                )
                                val itemType = itemSetting.optString("type").ifBlank { "text" }
                                if (groupIndex < group.size - 1 && itemType !in setOf("divider", "spacer")) CardDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AetherExtensionControlRow(
    setting: JSONObject,
    page: com.zhousl.aether.data.AetherAppExtensionSettingsPage,
    controller: AetherExtensionUiController?,
    onCategorySelected: (String) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val id = "${page.id}:${setting.optString("id")}"
    val type = setting.optString("type").ifBlank { "text" }
    val label = setting.optString("label").ifBlank { setting.optString("title") }
    val description = setting.optString("description").ifBlank { setting.optString("subtitle") }
    val action = setting.optString("action").ifBlank {
        "settings:${page.localId}:${setting.optString("id")}"
    }

    fun update(value: Any?) {
        controller?.onAction?.invoke(
            page.extensionId,
            "settings:${page.localId}:${setting.optString("id")}",
            JSONObject().put("setting", setting.optString("id")).put("value", value),
        )
    }

    when (type) {
        "toggle" -> {
            var checked by remember(id, setting.optBoolean("value")) {
                mutableStateOf(setting.optBoolean("value"))
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                SettingsToggleRow(label, description, checked) {
                    checked = it
                    update(it)
                }
            }
        }
        "select", "dropdown", "segmented", "tab", "tabs" -> {
            val options = setting.optJSONArray("options") ?: JSONArray()
            var selected by remember(id, setting.optString("value")) {
                mutableStateOf(setting.optString("value"))
            }
            if (type == "segmented" || type == "tab" || type == "tabs") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = AetherOnSurface)
                    if (description.isNotBlank()) Text(description, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        for (optionIndex in 0 until options.length()) {
                            val option = options.optJSONObject(optionIndex) ?: continue
                            val value = option.optString("value")
                            SegmentedButton(
                                selected = selected == value,
                                onClick = { selected = value; update(value) },
                                shape = SegmentedButtonDefaults.itemShape(optionIndex, options.length()),
                            ) { Text(option.optString("label").ifBlank { value }) }
                        }
                    }
                }
            } else {
                val selectedLabel = (0 until options.length())
                    .mapNotNull(options::optJSONObject)
                    .firstOrNull { it.optString("value") == selected }
                    ?.optString("label")
                    .orEmpty()
                SelectionDropdownField(
                    label = label,
                    supportingText = description,
                    selectedLabel = selectedLabel.ifBlank { selected },
                    options = (0 until options.length()).mapNotNull { optionIndex ->
                        val option = options.optJSONObject(optionIndex) ?: return@mapNotNull null
                        val value = option.optString("value")
                        SelectionOption(
                            key = value,
                            title = option.optString("label").ifBlank { value },
                            subtitle = option.optString("description"),
                            selected = selected == value,
                            onClick = { selected = value; update(value) },
                        )
                    },
                )
            }
        }
        "slider" -> {
            val minimum = setting.optDouble("min", 0.0).toFloat()
            val maximum = setting.optDouble("max", 1.0).toFloat().coerceAtLeast(minimum + 0.0001f)
            val step = setting.optDouble("step", 0.01).toFloat().takeIf { it > 0f } ?: 0.01f
            val discreteSteps = (((maximum - minimum) / step).roundToInt() - 1).coerceAtLeast(0)
            var value by remember(id, setting.optDouble("value", minimum.toDouble())) {
                mutableStateOf(setting.optDouble("value", minimum.toDouble()).toFloat().coerceIn(minimum, maximum))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = AetherOnSurface)
                if (description.isNotBlank()) {
                    Text(description, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
                }
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    onValueChangeFinished = { update(value) },
                    valueRange = minimum..maximum,
                    steps = discreteSteps.takeIf { it in 1..20 } ?: 0,
                )
            }
        }
        "button" -> {
            val buttonIcon = setting.optString("icon")
                .takeIf(String::isNotBlank)
                ?.let(::extensionIcon)
            val buttonModifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            val onClick: () -> Unit = {
                controller?.onAction?.invoke(
                    page.extensionId,
                    action,
                    setting.optJSONObject("args") ?: JSONObject(),
                )
            }
            when (setting.optString("tone").lowercase()) {
                "neutral", "secondary", "danger", "error" -> SettingsSubtleActionButton(
                    label = label,
                    onClick = onClick,
                    modifier = buttonModifier,
                    enabled = setting.optBoolean("enabled", true),
                    icon = buttonIcon,
                )
                else -> SettingsActionButton(
                    label = label,
                    onClick = onClick,
                    modifier = buttonModifier,
                    enabled = setting.optBoolean("enabled", true),
                    icon = buttonIcon,
                )
            }
        }
        "link" -> SettingsNavRow(
            icon = Icons.Rounded.Link,
            title = label,
            subtitle = description,
            enabled = setting.optBoolean("enabled", true),
        ) {
            val category = setting.optString("category")
            val url = setting.optString("url")
            when {
                category.isNotBlank() -> onCategorySelected(category)
                url.isNotBlank() -> runCatching { uriHandler.openUri(url) }
                else -> controller?.onAction?.invoke(
                    page.extensionId,
                    action,
                    setting.optJSONObject("args") ?: JSONObject(),
                )
            }
        }
        "action-row", "chips" -> {
            val actions = setting.optJSONArray("actions") ?: JSONArray()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (actionIndex in 0 until actions.length()) {
                    val item = actions.optJSONObject(actionIndex) ?: continue
                    val itemLabel = item.optString("label")
                    val itemAction = item.optString("action")
                    val itemCategory = item.optString("category")
                    val itemArgs = item.optJSONObject("args") ?: JSONObject()
                    SettingsSubtleActionButton(
                        label = itemLabel,
                        enabled = item.optBoolean("enabled", true),
                        onClick = {
                            when {
                                itemCategory.isNotBlank() -> onCategorySelected(itemCategory)
                                itemAction.isNotBlank() -> controller?.onAction?.invoke(page.extensionId, itemAction, itemArgs)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        "detail-line", "key-value" -> {
            val value = setting.optString("value").ifBlank { description }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = AetherOnSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodySmall, color = AetherOnSurface)
            }
        }
        "pill", "badge" -> {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                ActionPreviewPill(label)
            }
        }
        "result-card", "callout" -> {
            val value = setting.optString("text").ifBlank { setting.optString("value").ifBlank { label } }
            val title = setting.optString("title")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (title.isNotBlank()) {
                    Text(title, style = MaterialTheme.typography.labelMedium, color = AetherOnSurface)
                    Spacer(Modifier.height(4.dp))
                }
                Text(value, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
            }
        }
        "divider" -> CardDivider()
        "spacer" -> Spacer(Modifier.height(setting.optInt("size", 8).coerceAtLeast(1).dp))
        "label" -> Text(label, color = AetherOnSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        else -> {
            // `id` as an input only resets the state when it changes; restored state is still matched by
            // composition position unless `key` is set, so a layout change would hand this field another
            // setting's saved text.
            var value by rememberSaveable(id, stateSaver = TextFieldValue.Saver, key = "aether-extension-setting:$id") {
                mutableStateOf(TextFieldValue(setting.optString("value")))
            }
            ChatGptTextField(
                label = label,
                value = value,
                minLines = if (type == "textarea" || setting.optBoolean("multiline")) 4 else 1,
                isSecret = type == "password" || setting.optBoolean("secret"),
                placeholder = setting.optString("placeholder").ifBlank { label },
                supportingText = description,
                keyboardOptions = if (type == "number") KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
                onValueChange = { value = it; update(it.text) },
            )
        }
    }
}

@Composable
internal fun AetherExtensionItemCard(
    setting: JSONObject,
    page: com.zhousl.aether.data.AetherAppExtensionSettingsPage,
    controller: AetherExtensionUiController?,
    onCategorySelected: (String) -> Unit,
) {
    val id = "${page.id}:${setting.optString("id")}"
    val title = setting.optString("title").ifBlank { setting.optString("label") }
    val subtitle = setting.optString("subtitle").ifBlank { setting.optString("tag") }
    val pill = setting.optString("pill").ifBlank { setting.optString("badge") }
    val editAction = setting.optString("editAction")
    val editCategory = setting.optString("editCategory")
    val editArgs = setting.optJSONObject("editArgs") ?: JSONObject()
    val deleteAction = setting.optString("deleteAction")
    val deleteArgs = setting.optJSONObject("deleteArgs") ?: JSONObject()
    val toggleAction = setting.optString("toggleAction")
    val hasToggle = setting.has("checked") || setting.has("value") || toggleAction.isNotBlank()
    var expanded by rememberSaveable(id, key = "aether-extension-card-expanded:$id") { mutableStateOf(setting.optBoolean("expanded", false)) }
    var checked by remember(id, setting.optBoolean("checked", setting.optBoolean("value", true))) {
        mutableStateOf(setting.optBoolean("checked", setting.optBoolean("value", true)))
    }
    val actions = setting.optJSONArray("actions") ?: JSONArray()
    val details = setting.optJSONArray("details") ?: JSONArray()
    val resultText = setting.optString("resultText").ifBlank { setting.optString("result").ifBlank { setting.optString("status") } }
    val subSettings = setting.optJSONArray("settings") ?: JSONArray()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AetherSurfaceHigh)
            .animateContentSize()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherOnSurfaceVariant,
                    )
                }
                if (pill.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    ActionPreviewPill(label = pill)
                }
            }
            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (expanded) Icons.Rounded.ArrowDropDown else Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = if (expanded) stringResource(R.string.action_collapse) else stringResource(R.string.action_expand),
                    tint = AetherOnSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (editAction.isNotBlank() || editCategory.isNotBlank()) {
                IconButton(
                    onClick = {
                        if (editCategory.isNotBlank()) {
                            onCategorySelected(editCategory)
                        } else if (editAction.isNotBlank()) {
                            controller?.onAction?.invoke(page.extensionId, editAction, editArgs)
                        }
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        tint = AetherOnSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (deleteAction.isNotBlank()) {
                IconButton(
                    onClick = {
                        controller?.onAction?.invoke(page.extensionId, deleteAction, deleteArgs)
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.action_remove),
                        tint = Color(0xFFD25757),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (hasToggle) {
            Spacer(Modifier.height(12.dp))
            SettingsToggleRow(
                title = "",
                subtitle = "",
                checked = checked,
                onCheckedChange = {
                    checked = it
                    if (toggleAction.isNotBlank()) {
                        controller?.onAction?.invoke(
                            page.extensionId,
                            toggleAction,
                            JSONObject()
                                .put("setting", setting.optString("id"))
                                .put("value", it)
                                .put("checked", it),
                        )
                    }
                },
            )
        }

        if (expanded) {
            if (actions.length() > 0) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (actionIndex in 0 until actions.length()) {
                        val item = actions.optJSONObject(actionIndex) ?: continue
                        val itemLabel = item.optString("label")
                        val itemAction = item.optString("action")
                        val itemCategory = item.optString("category")
                        val itemArgs = item.optJSONObject("args") ?: JSONObject()
                        SettingsSubtleActionButton(
                            label = itemLabel,
                            enabled = item.optBoolean("enabled", true),
                            onClick = {
                                if (itemCategory.isNotBlank()) {
                                    onCategorySelected(itemCategory)
                                } else if (itemAction.isNotBlank()) {
                                    controller?.onAction?.invoke(page.extensionId, itemAction, itemArgs)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (details.length() > 0) {
                Spacer(Modifier.height(14.dp))
                for (detailIndex in 0 until details.length()) {
                    val detail = details.optJSONObject(detailIndex) ?: continue
                    val detailLabel = detail.optString("label")
                    val detailValue = detail.optString("value")
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Text(detailLabel, style = MaterialTheme.typography.labelSmall, color = AetherOnSurfaceVariant)
                        Text(detailValue, style = MaterialTheme.typography.bodySmall, color = AetherOnSurface)
                    }
                }
            }

            if (resultText.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                SettingsCardGroup {
                    Text(
                        text = resultText,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                    )
                }
            }

            if (subSettings.length() > 0) {
                Spacer(Modifier.height(14.dp))
                SettingsCardGroup {
                    Column {
                        for (subIndex in 0 until subSettings.length()) {
                            val subSetting = subSettings.optJSONObject(subIndex) ?: continue
                            AetherExtensionControlRow(
                                setting = subSetting,
                                page = page,
                                controller = controller,
                                onCategorySelected = onCategorySelected,
                            )
                            val subType = subSetting.optString("type").ifBlank { "text" }
                            if (subIndex < subSettings.length() - 1 && subType !in setOf("divider", "spacer")) CardDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AetherExtensionEmptyState(
    setting: JSONObject,
    page: com.zhousl.aether.data.AetherAppExtensionSettingsPage,
    controller: AetherExtensionUiController?,
    onCategorySelected: (String) -> Unit,
) {
    val title = setting.optString("title").ifBlank { setting.optString("label") }
    val description = setting.optString("description").ifBlank { setting.optString("subtitle") }
    val buttonLabel = setting.optString("buttonLabel").ifBlank { "Add" }
    val action = setting.optString("action")
    val category = setting.optString("category")
    val args = setting.optJSONObject("args") ?: JSONObject()

    SettingsCardGroup {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(8.dp))
            }
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
            }
            if (buttonLabel.isNotBlank()) {
                SettingsActionButton(
                    label = buttonLabel,
                    onClick = {
                        if (category.isNotBlank()) {
                            onCategorySelected(category)
                        } else if (action.isNotBlank()) {
                            controller?.onAction?.invoke(page.extensionId, action, args)
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun AetherExtensionSettingsPage(
    page: com.zhousl.aether.data.AetherAppExtensionSettingsPage,
    category: com.zhousl.aether.data.AetherAppExtensionSettingsCategory?,
    onBack: () -> Unit,
    onCategorySelected: (String) -> Unit = {},
) {
    val controller = LocalAetherExtensionUiController.current
    val trailingIcon = settingsTrailingIcon(category?.trailingIcon?.ifBlank { null } ?: page.trailingIcon)
    val trailingAction = category?.trailingAction?.ifBlank { null } ?: page.trailingAction
    val trailingCategory = category?.trailingCategory?.ifBlank { null } ?: page.trailingCategory
    val trailingArgs = category?.trailingArgs?.takeIf { it.length() > 0 } ?: page.trailingArgs
    SubPageScaffold(
        title = category?.title ?: page.title,
        onBack = onBack,
        trailingIcon = trailingIcon,
        onTrailingAction = {
            if (!trailingCategory.isNullOrBlank()) {
                onCategorySelected(trailingCategory)
            } else if (trailingAction.isNotBlank()) {
                controller?.onAction?.invoke(page.extensionId, trailingAction, trailingArgs)
            } else {
                onBack()
            }
        },
    ) {
        if (category != null && category.subtitle.isNotBlank()) {
            Text(category.subtitle, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(12.dp))
        }
        AetherExtensionSettingsSections(category?.sections ?: page.sections, page, controller)
    }
}

internal fun settingsTrailingIcon(name: String): ImageVector? {
    if (name.isBlank()) return null
    return when (name.lowercase()) {
        "none", "hidden", "false" -> null
        else -> extensionIcon(name)
    }
}


@Composable
internal fun SkillsListPage(
    title: String,
    installedSkills: List<com.zhousl.aether.data.InstalledSkill>,
    onToggleSkillEnabled: (String, Boolean) -> Unit,
    onRemoveSkill: (String) -> Unit,
    onAddNew: () -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(
        title = title,
        onBack = onBack,
        trailingIcon = Icons.Rounded.Add,
        onTrailingAction = onAddNew,
    ) {
        Text(
            text = stringResource(R.string.settings_skills_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(16.dp))

        if (installedSkills.isEmpty()) {
            SettingsCardGroup {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.settings_no_skills_installed),
                        style = MaterialTheme.typography.titleMedium,
                        color = AetherOnSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.settings_import_skills_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherOnSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    SettingsActionButton(
                        label = stringResource(R.string.settings_add_skill),
                        onClick = onAddNew,
                    )
                }
            }
        } else {
            installedSkills.forEach { skill ->
                SkillCard(
                    skill = skill,
                    onToggleEnabled = { enabled -> onToggleSkillEnabled(skill.id, enabled) },
                    onRemove = { onRemoveSkill(skill.id) },
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
internal fun SkillCard(
    skill: com.zhousl.aether.data.InstalledSkill,
    onToggleEnabled: (Boolean) -> Unit,
    onRemove: () -> Unit,
) {
    var expanded by rememberSaveable(skill.id) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AetherSurface)
            .animateContentSize()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = skill.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                )
                if (skill.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = skill.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                ActionPreviewPill(label = skill.quickActionLabel())
            }
            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (expanded) Icons.Rounded.ArrowDropDown else Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = if (expanded) stringResource(R.string.action_collapse) else stringResource(R.string.action_expand),
                    tint = AetherOnSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.action_remove),
                    tint = Color(0xFFD25757),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SettingsToggleRow(
            title = "",
            subtitle = "",
            checked = skill.isEnabled,
            onCheckedChange = onToggleEnabled,
        )
        if (expanded) {
            Spacer(Modifier.height(14.dp))
            Spacer(Modifier.height(14.dp))
            DetailLine(stringResource(R.string.settings_skill_id), skill.id)
            DetailLine(stringResource(R.string.settings_skill_files), "${skill.resourceEntries.size}")
            DetailLine(stringResource(R.string.settings_skill_allowed_tools), skill.allowedTools.ifEmpty { listOf(stringResource(R.string.settings_any)) }.joinToString(", "))
            if (skill.compatibility.isNotBlank()) {
                DetailLine(stringResource(R.string.settings_skill_compatibility), skill.compatibility)
            }
            if (skill.source.label.isNotBlank()) {
                DetailLine(stringResource(R.string.settings_skill_source), skill.source.label)
            }
            DetailLine(stringResource(R.string.settings_skill_path), skill.skillRootPath)
        }
    }
}

// -----------------------------------------------------------------------------
// Add Skill Page
// -----------------------------------------------------------------------------

@Composable
internal fun AddSkillPage(
    title: String,
    onImportSkillFolder: () -> Unit,
    onImportSkillZip: ((Boolean) -> Unit) -> Unit,
    onInstallSkillUrl: (String, (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var skillUrlValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var isInstalling by remember { mutableStateOf(false) }

    val tabOptions = listOf(
        stringResource(R.string.settings_skill_source_folder),
        "Zip",
        "URL",
    )

    SubPageScaffold(title = title, onBack = onBack) {
        Text(
            text = stringResource(R.string.settings_add_skill_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(16.dp))

        // Segmented button row
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            tabOptions.forEachIndexed { index, label ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabOptions.size),
                    onClick = { selectedTab = index },
                    selected = selectedTab == index,
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = AetherPrimary,
                        activeContentColor = Color.White,
                        inactiveContainerColor = AetherSurfaceHigh,
                        inactiveContentColor = AetherOnSurface,
                    ),
                ) {
                    Text(label)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        when (selectedTab) {
            0 -> {
                // Folder import
                SettingsCardGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = AetherOnSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.settings_select_skill_folder_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherOnSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        SettingsActionButton(
                            label = stringResource(R.string.settings_choose_folder),
                            onClick = {
                                onImportSkillFolder()
                                // Will navigate back via callback on success
                            },
                        )
                    }
                }
            }

            1 -> {
                // Zip import
                SettingsCardGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = AetherOnSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.settings_select_skill_zip_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherOnSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        SettingsActionButton(
                            label = stringResource(R.string.settings_choose_zip),
                            onClick = {
                                onImportSkillZip {}
                            },
                        )
                    }
                }
            }

            2 -> {
                // URL import
                SettingsCardGroup {
                    ChatGptTextField(
                        label = stringResource(R.string.settings_remote_skill_url),
                        value = skillUrlValue,
                        onValueChange = { skillUrlValue = it },
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_remote_skill_url_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Spacer(Modifier.height(16.dp))

                if (isInstalling) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = AetherPrimary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.settings_installing), color = AetherOnSurfaceVariant)
                    }
                } else {
                    SettingsActionButton(
                        label = stringResource(R.string.settings_install_from_url),
                        onClick = {
                            if (skillUrlValue.text.isNotBlank()) {
                                isInstalling = true
                                onInstallSkillUrl(skillUrlValue.text) { success ->
                                    isInstalling = false
                                    if (success) {
                                        skillUrlValue = TextFieldValue("")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun NativeModStatusCard(
    state: AetherNativeModState,
    onAllowNativeModsOnNextStart: () -> Unit,
    onDisableNativeModsOnNextStart: () -> Unit,
) {
    val safeMode = state.safeModeActive
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (safeMode) {
                    Color(0xFFFFB020).copy(alpha = 0.14f)
                } else {
                    AetherSurfaceHigh
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (safeMode) {
                    Icons.Rounded.WarningAmber
                } else {
                    Icons.Rounded.Code
                },
                contentDescription = null,
                tint = if (safeMode) Color(0xFFFFB020) else AetherPrimary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(
                    if (safeMode) {
                        R.string.settings_native_mod_safe_mode_title
                    } else {
                        R.string.settings_native_mod_active_title
                    }
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AetherOnSurface,
            )
        }
        Text(
            text = if (safeMode) {
                stringResource(R.string.settings_native_mod_safe_mode_body)
            } else {
                stringResource(
                    R.string.settings_native_mod_active_summary,
                    state.loaded.size,
                    state.discovered.size,
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurfaceVariant,
        )
        if (state.suspectedCrashModId.isNotBlank()) {
            Text(
                text = stringResource(
                    R.string.settings_native_mod_suspected,
                    state.suspectedCrashModId,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
        }
        state.failures.take(4).forEach { failure ->
            Text(
                text = stringResource(
                    R.string.settings_native_mod_failure,
                    failure.id,
                    failure.message,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFFB020),
            )
        }
        if (state.restartRequired) {
            Text(
                text = stringResource(R.string.settings_native_mod_restart_required),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurface,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(2.dp))
        if (safeMode) {
            SettingsActionButton(
                label = stringResource(R.string.settings_native_mod_enable_next_start),
                onClick = onAllowNativeModsOnNextStart,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            SettingsSubtleActionButton(
                label = stringResource(R.string.settings_native_mod_disable_next_start),
                onClick = onDisableNativeModsOnNextStart,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun ScriptExtensionStatusCard(
    runtimeError: String,
    errors: List<AetherAppExtensionError>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(R.string.settings_script_extension_errors_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AetherOnSurface,
            )
        }
        runtimeError.takeIf(String::isNotBlank)?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurface,
            )
        }
        errors.takeLast(5).forEach { error ->
            Text(
                text = stringResource(
                    R.string.settings_script_extension_error_item,
                    error.phase,
                    error.extensionId.ifBlank { error.path },
                    error.message,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PiExtensionsPage(
    installedExtensions: List<InstalledPiExtension>,
    hasLoadedInstalledExtensions: Boolean,
    extensionSettingsPages: List<com.zhousl.aether.data.AetherAppExtensionSettingsPage>,
    nativeModState: AetherNativeModState,
    catalog: List<PiExtensionCatalogEntry>,
    isLoadingInstalled: Boolean,
    isLoadingCatalog: Boolean,
    catalogError: String,
    operationSource: String,
    operationLabel: String,
    operationPhase: String,
    installedError: String,
    onRefreshInstalled: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onCancelOperation: () -> Unit,
    onUpdate: (String) -> Unit,
    onRemove: (InstalledPiExtension) -> Unit,
    onSetEnabled: (InstalledPiExtension, Boolean) -> Unit,
    onOpenExtensionSettings: (String) -> Unit,
    onOpenHostedApp: (String) -> Unit,
    onPinHostedApp: (String) -> Unit,
    onUninstallHostedApp: (String) -> Unit,
    onSetHostedAppsEnabled: (Boolean) -> Unit,
    onImport: () -> Unit,
    onAllowNativeModsOnNextStart: () -> Unit,
    onDisableNativeModsOnNextStart: () -> Unit,
    onSelectPackage: (PiExtensionCatalogEntry) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val appRuntime = remember(context) {
        (context.applicationContext as AetherApplication).runtime
    }
    val hostedAppsManager = appRuntime.hostedApps
    val hostedRevision by hostedAppsManager.revision.collectAsStateWithLifecycle()
    val hostedAppsList = remember(hostedRevision) { hostedAppsManager.installedApps() }
    val hostingEnabled = remember(hostedRevision) { hostedAppsManager.isHostingEnabled() }

    val scriptExtensionController = LocalAetherExtensionUiController.current
    val scriptExtensionErrors = scriptExtensionController?.snapshot?.errors.orEmpty()
    val scriptExtensionRuntimeError = scriptExtensionController?.runtimeError.orEmpty()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Installed, 1=Apps, 2=Discover
    var discoverFilter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Compatible, 2=Extensions, 3=Skills
    var searchValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var pendingRemoveExtension by remember { mutableStateOf<InstalledPiExtension?>(null) }
    var pendingRemoveApp by remember { mutableStateOf<HostedApp?>(null) }

    LaunchedEffect(Unit) {
        onRefreshInstalled()
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && catalog.isEmpty() && !isLoadingCatalog && catalogError.isBlank()) {
            onRefreshCatalog()
        }
    }

    val query = searchValue.text.trim()
    val visibleCatalog = remember(catalog, query, discoverFilter) {
        catalog
            .asSequence()
            .filter { entry ->
                when (discoverFilter) {
                    1 -> entry.compatibilityIssue == null
                    2 -> entry.types.any { it.equals("extension", ignoreCase = true) } || entry.types.isEmpty()
                    3 -> entry.types.any { it.equals("skill", ignoreCase = true) }
                    else -> true
                }
            }
            .filter { entry ->
                query.isBlank() || listOf(
                    entry.name,
                    entry.description,
                    entry.author,
                    entry.source,
                ).any { it.contains(query, ignoreCase = true) }
            }
            .take(50)
            .toList()
    }

    // Resolve the aether-apps extension ID for invoking library / model / demo / ZIP actions
    val appsExtensionId = remember(scriptExtensionController?.snapshot?.extensions) {
        scriptExtensionController?.snapshot?.extensions
            ?.firstOrNull { it.name.equals("aether-apps", ignoreCase = true) || it.path.contains("/aether-apps/") }
            ?.id
            .orEmpty()
    }
    val appsInstalledExtension = remember(installedExtensions) {
        installedExtensions.firstOrNull {
            it.name.equals("aether-apps", ignoreCase = true) ||
                it.installedPath.endsWith("/aether-apps")
        }
    }

    pendingRemoveExtension?.let { target ->
        ExtensionConfirmDialog(
            title = stringResource(R.string.settings_extension_remove_confirm_title, target.name),
            body = stringResource(R.string.settings_extension_remove_confirm_body),
            confirmLabel = stringResource(R.string.action_remove),
            onDismiss = { pendingRemoveExtension = null },
            onConfirm = {
                pendingRemoveExtension = null
                onRemove(target)
            },
        )
    }

    pendingRemoveApp?.let { target ->
        ExtensionConfirmDialog(
            title = stringResource(R.string.settings_hosted_app_remove_confirm_title, target.label),
            body = stringResource(R.string.settings_hosted_app_remove_confirm_body),
            confirmLabel = stringResource(R.string.action_remove),
            onDismiss = { pendingRemoveApp = null },
            onConfirm = {
                pendingRemoveApp = null
                onUninstallHostedApp(target.id)
            },
        )
    }

    SubPageScaffold(
        title = stringResource(R.string.settings_pi_extensions),
        onBack = onBack,
        trailingIcon = Icons.Rounded.FileUpload,
        trailingEnabled = operationSource.isBlank(),
        trailingLoading = operationSource == "import",
        trailingContentDescription = stringResource(R.string.settings_import_extension),
        onTrailingAction = onImport,
    ) {
        if (operationSource.isNotBlank()) {
            PiExtensionProgress(
                phase = operationPhase,
                label = operationLabel,
                onCancel = onCancelOperation,
            )
            Spacer(Modifier.height(14.dp))
        }

        val tabs = listOf(
            if (hasLoadedInstalledExtensions) {
                "${stringResource(R.string.settings_extension_installed)} · ${installedExtensions.size}"
            } else {
                stringResource(R.string.settings_extension_installed)
            },
            if (hostedAppsList.isNotEmpty()) {
                "${stringResource(R.string.settings_extension_tab_apps)} · ${hostedAppsList.size}"
            } else {
                stringResource(R.string.settings_extension_tab_apps)
            },
            stringResource(R.string.settings_extension_discover),
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { index, label ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                    onClick = { selectedTab = index },
                    selected = selectedTab == index,
                    icon = {},
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = AetherPrimary,
                        activeContentColor = AetherOnPrimary,
                        inactiveContainerColor = AetherSurfaceHigh,
                        inactiveContentColor = AetherOnSurface,
                        activeBorderColor = Color.Transparent,
                        inactiveBorderColor = AetherOutline.copy(alpha = 0.35f),
                    ),
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        when (selectedTab) {
            0 -> {
                if (scriptExtensionRuntimeError.isNotBlank() || scriptExtensionErrors.isNotEmpty()) {
                    ScriptExtensionStatusCard(
                        runtimeError = scriptExtensionRuntimeError,
                        errors = scriptExtensionErrors,
                    )
                    Spacer(Modifier.height(12.dp))
                }

                if (
                    nativeModState.safeModeActive ||
                    nativeModState.discovered.isNotEmpty() ||
                    nativeModState.loaded.isNotEmpty() ||
                    nativeModState.failures.isNotEmpty()
                ) {
                    NativeModStatusCard(
                        state = nativeModState,
                        onAllowNativeModsOnNextStart = onAllowNativeModsOnNextStart,
                        onDisableNativeModsOnNextStart = onDisableNativeModsOnNextStart,
                    )
                    Spacer(Modifier.height(12.dp))
                }

                if (installedError.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = installedError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        SettingsSubtleActionButton(
                            label = stringResource(R.string.common_retry),
                            onClick = onRefreshInstalled,
                            enabled = operationSource.isBlank() && !isLoadingInstalled,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (!hasLoadedInstalledExtensions && installedExtensions.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = AetherPrimary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            stringResource(R.string.settings_loading_installed_extensions),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherOnSurfaceVariant,
                        )
                    }
                } else if (installedExtensions.isEmpty() && installedError.isBlank()) {
                    SettingsCardGroup {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                stringResource(R.string.settings_no_extensions_installed),
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherOnSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                stringResource(R.string.settings_install_or_import_extension),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherOnSurfaceVariant,
                            )
                            Spacer(Modifier.height(16.dp))
                            SettingsActionButton(
                                label = stringResource(R.string.settings_import_extension),
                                onClick = onImport,
                                enabled = operationSource.isBlank(),
                                isLoading = operationSource == "import",
                            )
                        }
                    }
                } else {
                    installedExtensions.forEach { extension ->
                        val matchingSettingsPage = extensionSettingsPages.firstOrNull { page ->
                            normalizePiPackageName(page.extensionName) == normalizePiPackageName(extension.name)
                        }
                        InstalledPiExtensionCard(
                            extension = extension,
                            isOperating = operationSource == extension.id ||
                                operationSource == extension.source,
                            actionsEnabled = operationSource.isBlank(),
                            hasSettingsPage = matchingSettingsPage != null && extension.isEnabled,
                            onOpenSettings = {
                                matchingSettingsPage?.let { onOpenExtensionSettings(it.id) }
                            },
                            onUpdate = { onUpdate(extension.source) },
                            onRemove = { pendingRemoveExtension = extension },
                            onSetEnabled = { enabled -> onSetEnabled(extension, enabled) },
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = AetherOnSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.settings_extension_trusted_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = AetherOnSurfaceVariant,
                        )
                    }
                }
            }

            1 -> {
                HostedAppsCategorySection(
                    apps = hostedAppsList,
                    hostingEnabled = hostingEnabled,
                    appsExtension = appsInstalledExtension,
                    appsExtensionId = appsExtensionId,
                    actionsEnabled = operationSource.isBlank(),
                    onSetHostingEnabled = onSetHostedAppsEnabled,
                    onEnableAppsExtension = { ext -> onSetEnabled(ext, true) },
                    onOpenApp = onOpenHostedApp,
                    onPinApp = onPinHostedApp,
                    onUninstallApp = { app -> pendingRemoveApp = app },
                    onInvokeAppsAction = { action, args ->
                        if (appsExtensionId.isNotBlank()) {
                            scriptExtensionController?.onAction?.invoke(appsExtensionId, action, args)
                        }
                    },
                )
            }

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AetherSurfaceHigh)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = AetherOnSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchValue.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.settings_search_extensions),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AetherOnSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchValue,
                                onValueChange = { searchValue = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AetherOnSurface),
                                cursorBrush = SolidColor(AetherPrimary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (searchValue.text.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = AetherOnSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { searchValue = TextFieldValue("") },
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefreshCatalog,
                        enabled = !isLoadingCatalog,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AetherSurfaceHigh),
                    ) {
                        if (isLoadingCatalog) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = AetherPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.common_retry),
                                tint = AetherOnSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                val filterLabels = listOf(
                    stringResource(R.string.settings_extension_filter_all),
                    stringResource(R.string.settings_extension_filter_compatible),
                    stringResource(R.string.settings_extension_filter_extensions),
                    stringResource(R.string.settings_extension_filter_skills),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filterLabels.forEachIndexed { index, label ->
                        val selected = discoverFilter == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) AetherPrimary else AetherSurfaceHigh)
                                .clickable { discoverFilter = index }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) AetherOnPrimary else AetherOnSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                when {
                    isLoadingCatalog && catalog.isEmpty() -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = AetherPrimary,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                stringResource(R.string.settings_loading_extensions),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherOnSurfaceVariant,
                            )
                        }
                    }

                    catalogError.isNotBlank() && catalog.isEmpty() -> {
                        SettingsCardGroup {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = catalogError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AetherOnSurfaceVariant,
                                )
                                Spacer(Modifier.height(14.dp))
                                SettingsActionButton(
                                    label = stringResource(R.string.action_retry),
                                    onClick = onRefreshCatalog,
                                )
                            }
                        }
                    }

                    visibleCatalog.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.settings_no_extensions_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherOnSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp, horizontal = 4.dp),
                        )
                    }

                    else -> visibleCatalog.forEach { entry ->
                        val isInstalled = isCatalogEntryInstalled(entry, installedExtensions)
                        val isBuiltIn = isInstalled && installedExtensions.any {
                            it.kind == PiExtensionInstallKind.Imported &&
                                normalizePiPackageName(it.name) == normalizePiPackageName(entry.name)
                        }
                        PiExtensionCatalogCard(
                            entry = entry,
                            installed = isInstalled,
                            builtIn = isBuiltIn,
                            onClick = { onSelectPackage(entry) },
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HostedAppsCategorySection(
    apps: List<HostedApp>,
    hostingEnabled: Boolean,
    appsExtension: InstalledPiExtension?,
    appsExtensionId: String,
    actionsEnabled: Boolean,
    onSetHostingEnabled: (Boolean) -> Unit,
    onEnableAppsExtension: (InstalledPiExtension) -> Unit,
    onOpenApp: (String) -> Unit,
    onPinApp: (String) -> Unit,
    onUninstallApp: (HostedApp) -> Unit,
    onInvokeAppsAction: (String, org.json.JSONObject) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Unified header card for Hosted Web Apps
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AetherSurfaceHigh)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AetherPrimaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = AetherOnPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_hosted_apps_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AetherOnSurface,
                    )
                    Text(
                        text = if (hostingEnabled) {
                            stringResource(R.string.settings_hosted_apps_subtitle_enabled, apps.size)
                        } else {
                            stringResource(R.string.settings_hosted_apps_subtitle_disabled)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                    )
                }
                Switch(
                    checked = hostingEnabled,
                    onCheckedChange = onSetHostingEnabled,
                    enabled = actionsEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AetherOnPrimary,
                        checkedTrackColor = AetherPrimary,
                    ),
                )
            }

            if (appsExtensionId.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallChipButton(
                        label = stringResource(R.string.settings_hosted_apps_import_zip),
                        onClick = { onInvokeAppsAction("import-zip", org.json.JSONObject()) },
                        enabled = actionsEnabled && hostingEnabled,
                    )
                    SmallChipButton(
                        label = stringResource(R.string.settings_hosted_apps_open_library),
                        onClick = { onInvokeAppsAction("open-apps", org.json.JSONObject()) },
                        enabled = actionsEnabled,
                    )
                }
            }
        }

        if (appsExtension != null && !appsExtension.isEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFB020).copy(alpha = 0.14f))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFFFB020),
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_hosted_apps_extension_disabled_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AetherOnSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_hosted_apps_extension_disabled_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                    )
                }
                SmallChipButton(
                    label = stringResource(R.string.settings_hosted_apps_enable_extension),
                    onClick = { onEnableAppsExtension(appsExtension) },
                    enabled = actionsEnabled,
                )
            }
        }

        if (apps.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AetherSurfaceHigh)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_hosted_apps_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                )
                Text(
                    text = stringResource(R.string.settings_hosted_apps_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherOnSurfaceVariant,
                )
                if (appsExtensionId.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    SettingsActionButton(
                        label = stringResource(R.string.settings_hosted_apps_launch_demo),
                        onClick = { onInvokeAppsAction("launch-demo", org.json.JSONObject()) },
                        enabled = actionsEnabled,
                    )
                }
            }
        } else {
            apps.forEach { app ->
                HostedAppCard(
                    app = app,
                    hostingEnabled = hostingEnabled,
                    canConfigureModel = appsExtensionId.isNotBlank(),
                    actionsEnabled = actionsEnabled,
                    onOpen = { onOpenApp(app.id) },
                    onPin = { onPinApp(app.id) },
                    onConfigureModel = {
                        onInvokeAppsAction(
                            "open-ai-settings",
                            org.json.JSONObject().put("id", app.id),
                        )
                    },
                    onUninstall = { onUninstallApp(app) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HostedAppCard(
    app: HostedApp,
    hostingEnabled: Boolean,
    canConfigureModel: Boolean,
    actionsEnabled: Boolean,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onConfigureModel: () -> Unit,
    onUninstall: () -> Unit,
) {
    val iconBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = app.assets.path,
        key2 = app.version,
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(app.assets, "icon-192.png")
                if (file.isFile && file.length() <= 1024 * 1024) {
                    BitmapFactory.decodeFile(file.path)?.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AetherSurfaceHigh)
            .clickable(enabled = hostingEnabled && actionsEnabled, onClick = onOpen)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AetherPrimaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AetherOnPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "v${app.version} · ${app.id}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = onOpen,
                enabled = hostingEnabled && actionsEnabled,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AetherPrimary,
                    contentColor = AetherOnPrimary,
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.settings_hosted_apps_open),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallChipButton(
                label = stringResource(R.string.settings_hosted_apps_pin),
                onClick = onPin,
                enabled = hostingEnabled && actionsEnabled,
            )
            if (canConfigureModel) {
                SmallChipButton(
                    label = stringResource(R.string.settings_hosted_apps_model),
                    onClick = onConfigureModel,
                    enabled = actionsEnabled,
                )
            }
            SmallChipButton(
                label = stringResource(R.string.action_remove),
                onClick = onUninstall,
                isDestructive = true,
                enabled = actionsEnabled,
            )
        }
    }
}

@Composable
internal fun ExtensionCompatibilityPill(
    issue: PiPackageCompatibilityIssue?,
    installed: Boolean,
    builtIn: Boolean,
) {
    val (label, containerColor, contentColor) = when {
        builtIn -> Triple(
            stringResource(R.string.settings_extension_compat_builtin),
            AetherPrimaryContainer,
            AetherOnPrimaryContainer,
        )
        installed -> Triple(
            stringResource(R.string.settings_extension_installed),
            AetherPrimaryContainer,
            AetherOnPrimaryContainer,
        )
        issue == null -> Triple(
            stringResource(R.string.settings_extension_compat_compatible),
            Color(0xFF10B981).copy(alpha = 0.14f),
            Color(0xFF10B981),
        )
        issue == PiPackageCompatibilityIssue.InteractiveUi -> Triple(
            stringResource(R.string.settings_extension_compat_tui),
            Color(0xFFFFB020).copy(alpha = 0.16f),
            Color(0xFFD97706),
        )
        issue == PiPackageCompatibilityIssue.Theme -> Triple(
            stringResource(R.string.settings_extension_compat_theme),
            Color(0xFFFFB020).copy(alpha = 0.16f),
            Color(0xFFD97706),
        )
        issue == PiPackageCompatibilityIssue.Prompt -> Triple(
            stringResource(R.string.settings_extension_compat_prompt),
            Color(0xFFFFB020).copy(alpha = 0.16f),
            Color(0xFFD97706),
        )
        else -> Triple(
            stringResource(R.string.settings_extension_compat_platform),
            Color(0xFFFFB020).copy(alpha = 0.16f),
            Color(0xFFD97706),
        )
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (issue != null && !installed) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
        } else if (installed || issue == null) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PiExtensionCatalogCard(
    entry: PiExtensionCatalogEntry,
    installed: Boolean,
    builtIn: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AetherSurfaceHigh)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        if (entry.author.isNotBlank()) append(entry.author)
                        if (entry.author.isNotBlank() && entry.monthlyDownloads > 0) append(" · ")
                        if (entry.monthlyDownloads > 0) {
                            append(formatExtensionDownloads(entry.monthlyDownloads))
                            append("/mo")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ExtensionCompatibilityPill(
                issue = entry.compatibilityIssue,
                installed = installed,
                builtIn = builtIn,
            )
        }
        if (entry.description.isNotBlank()) {
            Text(
                text = entry.description,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (entry.compatibilityIssue != null && !installed) {
            Text(
                text = piPackageCompatibilityMessage(entry.compatibilityIssue),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD97706),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (entry.types.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entry.types.take(4).forEach { type ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AetherSurfaceHigher)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = type,
                            style = MaterialTheme.typography.labelSmall,
                            color = AetherOnSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExtensionConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                .clip(RoundedCornerShape(28.dp))
                .background(AetherSurfaceHigh)
                .padding(20.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AetherOnSurface,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsSubtleActionButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(confirmLabel)
                }
            }
        }
    }
}

@Composable
internal fun PiPackageDetailPage(
    entry: PiExtensionCatalogEntry,
    details: PiPackageDetails?,
    installed: Boolean,
    isLoading: Boolean,
    error: String,
    isOperating: Boolean,
    operationLabel: String = entry.name,
    operationPhase: String,
    onCancelOperation: () -> Unit = {},
    onRetry: () -> Unit,
    onInstall: () -> Unit,
    onBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val compatibilityIssue = details?.compatibilityIssue ?: entry.compatibilityIssue
    var showInstallWarning by rememberSaveable(entry.source) { mutableStateOf(false) }

    if (showInstallWarning && compatibilityIssue != null) {
        PiPackageInstallWarningDialog(
            packageName = entry.name,
            warning = piPackageCompatibilityMessage(compatibilityIssue),
            onDismiss = { showInstallWarning = false },
            onContinue = {
                showInstallWarning = false
                onInstall()
            },
        )
    }

    SubPageScaffold(
        title = entry.name,
        onBack = onBack,
    ) {
        if (isOperating) {
            PiExtensionProgress(
                phase = operationPhase,
                label = operationLabel,
                onCancel = onCancelOperation,
            )
            Spacer(Modifier.height(14.dp))
        }
        when {
            isLoading && details == null -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = AetherPrimary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_loading_package_details),
                        color = AetherOnSurfaceVariant,
                    )
                }
            }

            details == null -> {
                SettingsCardGroup {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = error.ifBlank {
                                stringResource(R.string.settings_package_details_unavailable)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherOnSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        SettingsActionButton(
                            label = stringResource(R.string.action_retry),
                            onClick = onRetry,
                        )
                        if (!installed) {
                            Spacer(Modifier.height(10.dp))
                            if (isOperating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = AetherPrimary,
                                )
                            } else {
                                SettingsActionButton(
                                    label = stringResource(R.string.settings_install_package),
                                    onClick = {
                                        if (compatibilityIssue == null) {
                                            onInstall()
                                        } else {
                                            showInstallWarning = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                Text(
                    text = details.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                )
                if (details.description.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = details.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AetherOnSurfaceVariant,
                    )
                }

                if (compatibilityIssue != null) {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFB020).copy(alpha = 0.14f))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFFFB020),
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = piPackageCompatibilityMessage(compatibilityIssue),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherOnSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                when {
                    isOperating -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = AetherPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.settings_installing),
                                color = AetherOnSurfaceVariant,
                            )
                        }
                    }

                    installed -> {
                        ActionPreviewPill(
                            label = stringResource(R.string.settings_extension_installed),
                        )
                    }

                    else -> {
                        SettingsActionButton(
                            label = stringResource(R.string.settings_install_package),
                            onClick = {
                                if (compatibilityIssue == null) {
                                    onInstall()
                                } else {
                                    showInstallWarning = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                SettingsCardGroup {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        PackageDetailLine(stringResource(R.string.settings_package_source), details.source)
                        PackageDetailLine(stringResource(R.string.settings_package_version), details.version)
                        PackageDetailLine(stringResource(R.string.settings_package_published), details.published)
                        PackageDetailLine(stringResource(R.string.settings_package_downloads), details.downloads)
                        PackageDetailLine(stringResource(R.string.settings_package_author), details.author)
                        PackageDetailLine(stringResource(R.string.settings_package_license), details.license)
                        PackageDetailLine(stringResource(R.string.settings_package_types), details.types.joinToString(", "))
                        PackageDetailLine(stringResource(R.string.settings_package_size), details.size)
                        PackageDetailLine(stringResource(R.string.settings_package_dependencies), details.dependencies)
                    }
                }

                val links = listOf(
                    stringResource(R.string.settings_package_npm) to details.npmUrl,
                    stringResource(R.string.settings_package_repository) to details.repositoryUrl,
                ).filter { it.second.isNotBlank() }
                if (links.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        links.forEach { (label, url) ->
                            SmallChipButton(
                                label = label,
                                onClick = { runCatching { uriHandler.openUri(url) } },
                            )
                        }
                    }
                }

                if (details.readmeMarkdown.isNotBlank()) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.settings_package_readme),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AetherOnSurface,
                    )
                    Spacer(Modifier.height(12.dp))
                    MarkdownContent(
                        markdown = details.readmeMarkdown,
                        onLinkClick = { url -> runCatching { uriHandler.openUri(url) } },
                    )
                }
            }
        }
    }
}

@Composable
internal fun PackageDetailLine(
    label: String,
    value: String,
) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun piPackageCompatibilityMessage(
    issue: PiPackageCompatibilityIssue,
): String = when (issue) {
    PiPackageCompatibilityIssue.InteractiveUi ->
        stringResource(R.string.settings_package_incompatible_interactive_ui)
    PiPackageCompatibilityIssue.Theme ->
        stringResource(R.string.settings_package_incompatible_theme)
    PiPackageCompatibilityIssue.Prompt ->
        stringResource(R.string.settings_package_incompatible_prompt)
    PiPackageCompatibilityIssue.Platform ->
        stringResource(R.string.settings_package_incompatible_platform)
}

@Composable
internal fun PiPackageInstallWarningDialog(
    packageName: String,
    warning: String,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                .clip(RoundedCornerShape(28.dp))
                .background(AetherSurfaceHigh)
                .padding(20.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFFFB020),
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = stringResource(R.string.settings_package_install_warning_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = AetherOnSurface,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(
                    R.string.settings_package_install_warning_body,
                    packageName,
                    warning,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsSubtleActionButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                SettingsActionButton(
                    label = stringResource(R.string.settings_install_anyway),
                    onClick = onContinue,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InstalledPiExtensionCard(
    extension: InstalledPiExtension,
    isOperating: Boolean,
    actionsEnabled: Boolean,
    hasSettingsPage: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onUpdate: () -> Unit,
    onRemove: () -> Unit,
    onSetEnabled: (Boolean) -> Unit,
) {
    val resources = listOfNotNull(
        if (extension.extensionCount > 0) stringResource(R.string.settings_package_extensions_count, extension.extensionCount) else null,
        if (extension.aetherExtensionCount > 0) stringResource(R.string.settings_package_aether_extensions_count, extension.aetherExtensionCount) else null,
        if (extension.nativeEntrypointCount > 0) stringResource(R.string.settings_package_native_mods_count, extension.nativeEntrypointCount) else null,
        if (extension.skillCount > 0) stringResource(R.string.settings_package_skills_count, extension.skillCount) else null,
        if (extension.promptCount > 0) stringResource(R.string.settings_package_prompts_count, extension.promptCount) else null,
        if (extension.themeCount > 0) stringResource(R.string.settings_package_themes_count, extension.themeCount) else null,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AetherSurfaceHigh)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (extension.isEnabled) AetherPrimaryContainer else AetherSurfaceHigher),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = if (extension.isEnabled) AetherOnPrimaryContainer else AetherOnSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = extension.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildString {
                    if (extension.version.isNotBlank()) append("v${extension.version}")
                    if (extension.version.isNotBlank() && extension.source.isNotBlank()) append(" · ")
                    if (extension.source.isNotBlank()) append(extension.source)
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isOperating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = AetherPrimary,
                    )
                }
                Switch(
                    checked = extension.isEnabled,
                    onCheckedChange = onSetEnabled,
                    enabled = actionsEnabled && !isOperating,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AetherOnPrimary,
                        checkedTrackColor = AetherPrimary,
                    ),
                )
            }
        }
        if (extension.description.isNotBlank()) {
            Text(
                text = extension.description,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (resources.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                resources.forEach { badge ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(AetherSurfaceHigher)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = AetherOnSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (!isOperating) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasSettingsPage) {
                    SmallChipButton(
                        label = stringResource(R.string.settings_extension_configure),
                        onClick = onOpenSettings,
                        enabled = actionsEnabled,
                    )
                }
                if (extension.kind == PiExtensionInstallKind.Package) {
                    SmallChipButton(
                        label = stringResource(R.string.settings_update),
                        onClick = onUpdate,
                        enabled = actionsEnabled,
                    )
                }
                SmallChipButton(
                    label = stringResource(R.string.action_remove),
                    onClick = onRemove,
                    isDestructive = true,
                    enabled = actionsEnabled,
                )
            }
        }
    }
}

internal fun formatExtensionDownloads(downloads: Long): String = when {
    downloads >= 1_000_000 -> String.format(Locale.US, "%.1fM", downloads / 1_000_000.0)
    downloads >= 1_000 -> String.format(Locale.US, "%.1fK", downloads / 1_000.0)
    else -> downloads.toString()
}

// -----------------------------------------------------------------------------
// Scheduled Tasks
// -----------------------------------------------------------------------------
