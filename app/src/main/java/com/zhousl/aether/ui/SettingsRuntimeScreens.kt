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
internal fun ScheduledTasksPage(
    tasks: List<ScheduledTask>,
    onToggleEnabled: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onEdit: (String) -> Unit,
    onAddNew: () -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(
        title = stringResource(R.string.settings_scheduled_tasks),
        onBack = onBack,
        trailingIcon = Icons.Rounded.Add,
        onTrailingAction = onAddNew,
    ) {
        Text(
            text = stringResource(R.string.settings_scheduled_tasks_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(16.dp))

        if (tasks.isEmpty()) {
            SettingsCardGroup {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.settings_no_scheduled_tasks),
                        style = MaterialTheme.typography.titleMedium,
                        color = AetherOnSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_create_scheduled_task_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherOnSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    SettingsActionButton(
                        label = stringResource(R.string.settings_add_task),
                        onClick = onAddNew,
                    )
                }
            }
        } else {
            tasks.sortedWith(compareBy<ScheduledTask> { it.nextRunAtMillis ?: Long.MAX_VALUE }.thenBy { it.name })
                .forEach { task ->
                    ScheduledTaskCard(
                        task = task,
                        onToggleEnabled = { enabled -> onToggleEnabled(task.id, enabled) },
                        onEdit = { onEdit(task.id) },
                        onRemove = { onRemove(task.id) },
                    )
                    Spacer(Modifier.height(12.dp))
                }
        }
    }
}

@Composable
internal fun ScheduledTaskCard(
    task: ScheduledTask,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AetherSurfaceHigh)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = task.schedule.summary(),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                    tint = AetherOnSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = Color(0xFFD25757),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = task.prompt.take(160),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurface,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.nextRunAtMillis?.formatScheduledTaskTime()
                        ?.let { stringResource(R.string.settings_next_run, it) }
                        ?: stringResource(R.string.settings_no_next_run_scheduled),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Text(
                    text = if (task.createdBy == ScheduledTaskCreator.Agent) {
                        stringResource(R.string.settings_created_by_agent)
                    } else {
                        stringResource(R.string.settings_created_manually)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherOnSurfaceVariant,
                )
            }
            Switch(
                checked = task.isEnabled,
                onCheckedChange = onToggleEnabled,
            )
        }
    }
}

@Composable
internal fun ScheduledTaskEditPage(
    existingTask: ScheduledTask?,
    onSave: (String, String, ScheduledTaskSchedule, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val existingInterval = existingTask?.schedule as? ScheduledTaskSchedule.Interval
    val existingDaily = existingTask?.schedule as? ScheduledTaskSchedule.Daily
    val existingWeekly = existingTask?.schedule as? ScheduledTaskSchedule.Weekly
    var nameValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(existingTask?.name.orEmpty()))
    }
    var promptValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(existingTask?.prompt.orEmpty()))
    }
    var enabledValue by rememberSaveable(existingTask?.id) {
        mutableStateOf(existingTask?.isEnabled ?: true)
    }
    var scheduleMode by rememberSaveable(existingTask?.id) {
        mutableIntStateOf(
            when (existingTask?.schedule) {
                is ScheduledTaskSchedule.Daily -> 1
                is ScheduledTaskSchedule.Weekly -> 2
                else -> 0
            }
        )
    }
    var intervalMinutesValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(((existingInterval?.intervalMillis ?: 60L * 60L * 1000L) / 60_000L).toString()))
    }
    var activeStartValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(existingInterval?.activeStartMinuteOfDay?.let(::formatTaskMinute).orEmpty()))
    }
    var activeEndValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(existingInterval?.activeEndMinuteOfDay?.let(::formatTaskMinute).orEmpty()))
    }
    var dailyTimesValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(existingDaily?.timesMinutesOfDay?.joinToString(",") { formatTaskMinute(it) } ?: "09:00"))
    }
    var weeklyDaysValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(existingWeekly?.daysOfWeek?.joinToString(",") ?: "1"))
    }
    var weeklyTimeValue by rememberSaveable(existingTask?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(existingWeekly?.minuteOfDay?.let(::formatTaskMinute) ?: "09:00"))
    }

    fun buildSchedule(): ScheduledTaskSchedule? = when (scheduleMode) {
        0 -> ScheduledTaskSchedule.Interval(
            intervalMillis = (intervalMinutesValue.text.trim().toLongOrNull() ?: 60L).coerceAtLeast(1L) * 60_000L,
            activeStartMinuteOfDay = parseTaskMinute(activeStartValue.text),
            activeEndMinuteOfDay = parseTaskMinute(activeEndValue.text),
        )
        1 -> parseTaskTimes(dailyTimesValue.text).takeIf { it.isNotEmpty() }?.let { times ->
            ScheduledTaskSchedule.Daily(timesMinutesOfDay = times)
        }
        else -> {
            val days = parseTaskDays(weeklyDaysValue.text)
            val time = parseTaskMinute(weeklyTimeValue.text)
            if (days.isEmpty() || time == null) null else ScheduledTaskSchedule.Weekly(days, time)
        }
    }

    SubPageScaffold(
        title = if (existingTask == null) {
            stringResource(R.string.settings_add_scheduled_task)
        } else {
            stringResource(R.string.settings_edit_scheduled_task)
        },
        onBack = onBack,
        trailingIcon = Icons.Rounded.Check,
        trailingEnabled = nameValue.text.isNotBlank() && promptValue.text.isNotBlank(),
        onTrailingAction = {
            buildSchedule()?.let { schedule ->
                onSave(nameValue.text, promptValue.text, schedule, enabledValue)
            }
        },
    ) {
        SettingsCardGroup {
            ChatGptTextField(
                label = stringResource(R.string.settings_name),
                value = nameValue,
                onValueChange = { nameValue = it },
            )
            CardDivider()
            ChatGptTextField(
                label = stringResource(R.string.settings_prompt),
                value = promptValue,
                minLines = 4,
                onValueChange = { promptValue = it },
            )
        }
        Spacer(Modifier.height(16.dp))
        SettingsCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_enabled),
                    subtitle = stringResource(R.string.settings_disabled_tasks_saved_subtitle),
                    checked = enabledValue,
                    onCheckedChange = { enabledValue = it },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(
                stringResource(R.string.settings_schedule_interval),
                stringResource(R.string.settings_schedule_daily),
                stringResource(R.string.settings_schedule_weekly),
            ).forEachIndexed { index, label ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    onClick = { scheduleMode = index },
                    selected = scheduleMode == index,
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
        Spacer(Modifier.height(16.dp))
        SettingsCardGroup {
            when (scheduleMode) {
                0 -> {
                    ChatGptTextField(
                        label = stringResource(R.string.settings_every_n_minutes),
                        value = intervalMinutesValue,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        onValueChange = { intervalMinutesValue = it.copy(text = it.text.filter(Char::isDigit)) },
                    )
                    CardDivider()
                    ChatGptTextField(
                        label = stringResource(R.string.settings_active_start_time),
                        value = activeStartValue,
                        onValueChange = { activeStartValue = it },
                    )
                    CardDivider()
                    ChatGptTextField(
                        label = stringResource(R.string.settings_active_end_time),
                        value = activeEndValue,
                        onValueChange = { activeEndValue = it },
                    )
                }
                1 -> ChatGptTextField(
                    label = stringResource(R.string.settings_times_comma_separated),
                    value = dailyTimesValue,
                    onValueChange = { dailyTimesValue = it },
                )
                else -> {
                    ChatGptTextField(
                        label = stringResource(R.string.settings_days_of_week_input),
                        value = weeklyDaysValue,
                        onValueChange = { weeklyDaysValue = it },
                    )
                    CardDivider()
                    ChatGptTextField(
                        label = stringResource(R.string.settings_time_hhmm),
                        value = weeklyTimeValue,
                        onValueChange = { weeklyTimeValue = it },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_interval_window_hint),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

// -----------------------------------------------------------------------------
// Termux sub-page
// -----------------------------------------------------------------------------

@Composable
internal fun TermuxSettingsPage(
    title: String,
    termuxSetupState: TermuxSetupState,
    selectedWorkspaceMode: AgentWorkspaceMode,
    environmentVariables: List<TermuxEnvironmentVariable>,
    onWorkspaceModeSelected: (AgentWorkspaceMode) -> Unit,
    onEnvironmentVariablesChanged: (List<TermuxEnvironmentVariable>) -> Unit,
    onRequestTermuxPermission: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenTermuxSettings: () -> Unit,
    onOpenTermux: () -> Unit,
    onInstallTermux: () -> Unit,
    onRefreshTermuxSetup: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) {
        onRefreshTermuxSetup()
        while (true) {
            delay(SettingsAutoRefreshIntervalMillis)
            onRefreshTermuxSetup()
        }
    }
    SubPageScaffold(
        title = title,
        onBack = onBack,
        trailingIcon = Icons.Rounded.Refresh,
        onTrailingAction = onRefreshTermuxSetup,
    ) {
        Text(
            text = stringResource(R.string.settings_termux_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(16.dp))

        WorkspaceModeSettingsSection(
            selectedWorkspaceMode = selectedWorkspaceMode,
            onWorkspaceModeSelected = onWorkspaceModeSelected,
        )

        Spacer(Modifier.height(16.dp))

        TermuxEnvironmentVariablesSection(
            variables = environmentVariables,
            onVariablesChanged = onEnvironmentVariablesChanged,
        )

        Spacer(Modifier.height(16.dp))

        if (termuxSetupState.isReady) {
            SettingsCardGroup {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_termux_connected), style = MaterialTheme.typography.labelLarge, color = AetherOnSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.settings_termux_connected_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                    )
                }
            }
        } else {
            TermuxSetupNotice(
                setupState = termuxSetupState,
                onRequestPermission = onRequestTermuxPermission,
                onOpenAppPermissions = onOpenAppPermissions,
                onOpenTermuxSettings = onOpenTermuxSettings,
                onOpenTermux = onOpenTermux,
                onInstallTermux = onInstallTermux,
                onRefresh = onRefreshTermuxSetup,
                showRefreshAction = false,
            )
        }
    }
}

@Composable
internal fun RuntimeCleanupDeveloperSettingsSection(
    autoCleanOldCommandHistory: Boolean,
    oldCommandHistoryRetentionHours: TextFieldValue,
    onAutoCleanOldCommandHistoryChanged: (Boolean) -> Unit,
    onOldCommandHistoryRetentionHoursChanged: (TextFieldValue) -> Unit,
) {
    SettingsCardGroup {
        Column(modifier = Modifier.padding(16.dp)) {
            SettingsToggleRow(
                title = stringResource(R.string.settings_old_command_history_retention_hours),
                subtitle = stringResource(R.string.settings_old_command_history_retention_hours_description),
                checked = autoCleanOldCommandHistory,
                onCheckedChange = onAutoCleanOldCommandHistoryChanged,
            )
            AnimatedVisibility(visible = autoCleanOldCommandHistory) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    ChatGptTextField(
                        value = oldCommandHistoryRetentionHours,
                        onValueChange = { value ->
                            onOldCommandHistoryRetentionHoursChanged(
                                value.copy(text = value.text.filter(Char::isDigit)),
                            )
                        },
                        label = stringResource(R.string.settings_old_command_history_retention_hours_value),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.settings_old_command_history_retention_hours_value_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AlpineSettingsPage(
    title: String,
    setupState: LocalRuntimeSetupState,
    packageProfiles: Map<String, PackageProfileState>,
    installProgress: Map<String, AlpineSetupProgress>,
    isDefaultRuntime: Boolean,
    onInitialize: () -> Unit,
    onReset: () -> Unit,
    onRefresh: () -> Unit,
    onInstallPackageProfile: (String) -> Unit,
    onSetDefault: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenChrome: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) {
        onRefresh()
    }
    SubPageScaffold(
        title = title,
        onBack = onBack,
        trailingIcon = Icons.Rounded.Terminal,
        trailingEnabled = setupState.isReady,
        trailingContentDescription = stringResource(R.string.settings_open_terminal),
        onTrailingAction = onOpenTerminal,
        secondaryTrailingIcon = Icons.Rounded.Folder,
        secondaryTrailingEnabled = setupState.isReady,
        secondaryTrailingContentDescription = "Open files",
        onSecondaryTrailingAction = onOpenFiles,
        tertiaryTrailingIcon = Icons.Rounded.Public,
        tertiaryTrailingEnabled = packageProfiles["chrome"]?.installed == true,
        tertiaryTrailingContentDescription = stringResource(R.string.settings_open_chrome),
        onTertiaryTrailingAction = onOpenChrome,
    ) {
        Text(
            text = stringResource(R.string.settings_alpine_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_runtime_status),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = alpineSetupStatusText(setupState),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                if (setupState.detail.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = setupState.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionButton(
                        label = when (setupState.issue) {
                            LocalRuntimeIssue.Ready -> stringResource(R.string.settings_ready)
                            else -> stringResource(R.string.settings_initialize)
                        },
                        onClick = onInitialize,
                        modifier = Modifier.weight(1f),
                        enabled = !setupState.isReady,
                    )
                    SettingsSubtleActionButton(
                        label = stringResource(R.string.common_refresh),
                        onClick = onRefresh,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                SettingsSubtleActionButton(
                    label = stringResource(R.string.settings_reset_alpine_data),
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (setupState.isReady && !isDefaultRuntime) {
                    Spacer(Modifier.height(10.dp))
                    SettingsActionButton(
                        label = stringResource(R.string.settings_use_as_default_runtime),
                        onClick = onSetDefault,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_environment_presets),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_environment_presets_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                AlpineProfileRow(
                    title = stringResource(R.string.settings_python_environment),
                    subtitle = "python3, pip, virtualenv",
                    profileState = packageProfiles["python"],
                    installProgress = installProgress["python"],
                    enabled = setupState.isReady,
                    onInstall = { onInstallPackageProfile("python") },
                )
                CardDivider()
                AlpineProfileRow(
                    title = stringResource(R.string.settings_node_environment),
                    subtitle = "nodejs, npm",
                    profileState = packageProfiles["node"],
                    installProgress = installProgress["node"],
                    enabled = setupState.isReady,
                    onInstall = { onInstallPackageProfile("node") },
                )
                CardDivider()
                AlpineProfileRow(
                    title = stringResource(R.string.settings_git_ripgrep_tools),
                    subtitle = "git, ripgrep",
                    profileState = packageProfiles["git_search"],
                    installProgress = installProgress["git_search"],
                    enabled = setupState.isReady,
                    onInstall = { onInstallPackageProfile("git_search") },
                )
                CardDivider()
                AlpineProfileRow(
                    title = stringResource(R.string.settings_ssh_tools),
                    subtitle = "openssh-client",
                    profileState = packageProfiles["ssh"],
                    installProgress = installProgress["ssh"],
                    enabled = setupState.isReady,
                    onInstall = { onInstallPackageProfile("ssh") },
                )
                CardDivider()
                AlpineProfileRow(
                    title = stringResource(R.string.settings_chrome_environment),
                    subtitle = "chromium, noVNC, Noto fonts",
                    profileState = packageProfiles["chrome"],
                    installProgress = installProgress["chrome"],
                    enabled = setupState.isReady,
                    onInstall = { onInstallPackageProfile("chrome") },
                )
            }
        }
    }
}

@Composable
internal fun AlpineProfileRow(
    title: String,
    subtitle: String,
    profileState: PackageProfileState?,
    installProgress: AlpineSetupProgress?,
    enabled: Boolean,
    onInstall: () -> Unit,
) {
    val isInstalling = installProgress != null
    val progressText = installProgress?.let { alpinePackageProgressText(it) }
    val progressButtonText = installProgress?.let { alpinePackageProgressValue(it) }
    val persistedError = profileState?.lastError
        ?.takeUnless { it == "Installing..." }
        .orEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = AetherOnSurface)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
            if (progressText != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (persistedError.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = persistedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SettingsSubtleActionButton(
            label = when {
                isInstalling -> progressButtonText.orEmpty()
                profileState?.installed == true -> stringResource(R.string.settings_installed)
                else -> stringResource(R.string.common_install)
            },
            onClick = onInstall,
            enabled = enabled && profileState?.installed != true && !isInstalling,
        )
    }
}

@Composable
internal fun RuntimeDefaultsPage(
    title: String,
    termuxReady: Boolean,
    alpineReady: Boolean,
    enabledRuntimeIds: Set<LocalRuntimeId>,
    defaultRuntimeId: LocalRuntimeId?,
    onSetDefaultRuntime: (LocalRuntimeId) -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(title = title, onBack = onBack) {
        Text(
            text = stringResource(R.string.settings_runtime_defaults_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(16.dp))
        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsChoiceRow(
                    title = "Termux",
                    subtitle = if (termuxReady) {
                        stringResource(R.string.settings_runtime_termux_ready_subtitle)
                    } else {
                        stringResource(R.string.settings_runtime_termux_unavailable_subtitle)
                    },
                    selected = defaultRuntimeId == LocalRuntimeId.Termux,
                    onClick = {
                        if (termuxReady || LocalRuntimeId.Termux in enabledRuntimeIds) {
                            onSetDefaultRuntime(LocalRuntimeId.Termux)
                        }
                    },
                )
                SettingsChoiceRow(
                    title = "Alpine",
                    subtitle = if (alpineReady) {
                        stringResource(R.string.settings_runtime_alpine_ready_subtitle)
                    } else {
                        stringResource(R.string.settings_runtime_alpine_unavailable_subtitle)
                    },
                    selected = defaultRuntimeId == LocalRuntimeId.Alpine,
                    onClick = {
                        if (alpineReady || LocalRuntimeId.Alpine in enabledRuntimeIds) {
                            onSetDefaultRuntime(LocalRuntimeId.Alpine)
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun alpineSetupStatusText(
    setupState: LocalRuntimeSetupState,
): String = when (setupState.issue) {
    LocalRuntimeIssue.Ready -> stringResource(R.string.settings_alpine_status_ready)
    LocalRuntimeIssue.NotConfigured,
    LocalRuntimeIssue.NotInstalled -> stringResource(R.string.settings_alpine_status_not_installed)
    LocalRuntimeIssue.UnsupportedAbi -> stringResource(R.string.settings_alpine_status_unsupported_abi)
    LocalRuntimeIssue.MissingAssets -> stringResource(R.string.settings_alpine_status_missing_assets)
    LocalRuntimeIssue.Failed -> stringResource(R.string.settings_alpine_status_failed)
    LocalRuntimeIssue.PermissionMissing,
    LocalRuntimeIssue.ExternalAppsDisabled,
    LocalRuntimeIssue.DispatchFailed -> stringResource(R.string.settings_alpine_status_not_ready)
}

@Composable
internal fun WorkspaceModeSettingsSection(
    selectedWorkspaceMode: AgentWorkspaceMode,
    onWorkspaceModeSelected: (AgentWorkspaceMode) -> Unit,
) {
    SettingsCardGroup {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_workspace_mode),
                style = MaterialTheme.typography.titleMedium,
                color = AetherOnSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_workspace_mode_description),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsChoiceRow(
                    title = stringResource(R.string.settings_single_workspace),
                    subtitle = stringResource(R.string.settings_single_workspace_description),
                    selected = selectedWorkspaceMode == AgentWorkspaceMode.Shared,
                    onClick = { onWorkspaceModeSelected(AgentWorkspaceMode.Shared) },
                )
                SettingsChoiceRow(
                    title = stringResource(R.string.settings_independent_workspaces),
                    subtitle = stringResource(R.string.settings_independent_workspaces_description),
                    selected = selectedWorkspaceMode == AgentWorkspaceMode.PerSession,
                    onClick = { onWorkspaceModeSelected(AgentWorkspaceMode.PerSession) },
                )
            }
        }
    }
}

@Composable
internal fun PhoneUseSettingsPage(
    settings: AppSettings,
    onDisplayOrientationChanged: (AgentModeDisplayOrientation) -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    onOptionsChanged: (PhoneUseInputStrategy, PhoneUseOutputStrategy, Boolean) -> Unit,
    onVirtualDisplayChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val inputLabels = mapOf(
        PhoneUseInputStrategy.ElementTreeFirst to stringResource(R.string.phone_use_tree_first),
        PhoneUseInputStrategy.ScreenshotFirst to stringResource(R.string.phone_use_screenshot_first),
    )
    val outputLabels = mapOf(
        PhoneUseOutputStrategy.ElementFirst to stringResource(R.string.phone_use_element_first),
        PhoneUseOutputStrategy.GestureFirst to stringResource(R.string.phone_use_gesture_first),
    )
    SubPageScaffold(title = stringResource(R.string.settings_agent_mode), onBack = onBack) {
        SettingsCardGroup {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                SettingsToggleRow(
                    verticalAlignment = Alignment.CenterVertically,
                    title = stringResource(R.string.phone_use_enabled), subtitle = "",
                    checked = settings.agentModeAuthorizationEnabled, onCheckedChange = onEnabledChanged,
                )
            }
            CardDivider()
            SelectionDropdownField(
                label = stringResource(R.string.phone_use_input_strategy), supportingText = "",
                selectedLabel = inputLabels.getValue(settings.phoneUseInputStrategy),
                options = PhoneUseInputStrategy.entries.map { strategy ->
                    SelectionOption(strategy.storageValue, inputLabels.getValue(strategy), "",
                        strategy == settings.phoneUseInputStrategy) {
                        onOptionsChanged(strategy, settings.phoneUseOutputStrategy, settings.phoneUseAllowStrategySwitch)
                    }
                },
            )
            CardDivider()
            SelectionDropdownField(
                label = stringResource(R.string.phone_use_output_strategy), supportingText = "",
                selectedLabel = outputLabels.getValue(settings.phoneUseOutputStrategy),
                options = PhoneUseOutputStrategy.entries.map { strategy ->
                    SelectionOption(strategy.storageValue, outputLabels.getValue(strategy), "",
                        strategy == settings.phoneUseOutputStrategy) {
                        onOptionsChanged(settings.phoneUseInputStrategy, strategy, settings.phoneUseAllowStrategySwitch)
                    }
                },
            )
            CardDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                SettingsToggleRow(
                    verticalAlignment = Alignment.CenterVertically,
                    title = stringResource(R.string.phone_use_allow_strategy_switch), subtitle = "",
                    checked = settings.phoneUseAllowStrategySwitch,
                    onCheckedChange = { onOptionsChanged(settings.phoneUseInputStrategy, settings.phoneUseOutputStrategy, it) },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        SettingsCardGroup {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                SettingsToggleRow(
                    verticalAlignment = Alignment.CenterVertically,
                    title = stringResource(R.string.phone_use_virtual_enabled), subtitle = "",
                    checked = settings.phoneUseVirtualDisplayEnabled, onCheckedChange = onVirtualDisplayChanged,
                )
            }
            if (settings.phoneUseVirtualDisplayEnabled) {
                CardDivider()
                val orientationLabels = mapOf(
                    AgentModeDisplayOrientation.Device to stringResource(R.string.settings_agent_mode_orientation_device),
                    AgentModeDisplayOrientation.Portrait to stringResource(R.string.settings_agent_mode_orientation_portrait),
                    AgentModeDisplayOrientation.Landscape to stringResource(R.string.settings_agent_mode_orientation_landscape),
                )
                SelectionDropdownField(
                    label = stringResource(R.string.settings_agent_mode_orientation),
                    supportingText = stringResource(R.string.settings_agent_mode_orientation_hint),
                    selectedLabel = orientationLabels.getValue(settings.agentModeDisplayOrientation),
                    options = AgentModeDisplayOrientation.entries.map { orientation ->
                        SelectionOption(orientation.storageValue, orientationLabels.getValue(orientation), "",
                            orientation == settings.agentModeDisplayOrientation) {
                            onDisplayOrientationChanged(orientation)
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun VirtualDisplayAuthorizationPage(
    selectedMethod: AgentModeAuthorizationMethod,
    enabled: Boolean,
    state: AgentModeAuthorizationState,
    isAuthorizing: Boolean,
    onAuthorize: (AgentModeAuthorizationMethod) -> Unit,
    onCancelAuthorization: () -> Unit,
    onOpenShizuku: () -> Unit,
    onInstallShizuku: () -> Unit,
    onBack: () -> Unit,
) {
    var method by rememberSaveable { mutableStateOf(
        selectedMethod.takeIf { it != AgentModeAuthorizationMethod.Accessibility } ?: AgentModeAuthorizationMethod.Shizuku
    ) }
    var requested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(enabled) { if (enabled) onBack() }
    SubPageScaffold(title = stringResource(R.string.settings_virtual_display), onBack = onBack) {
        Text(stringResource(R.string.phone_use_virtual_grant), style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(16.dp))
        SettingsCardGroup {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(AgentModeAuthorizationMethod.Root, AgentModeAuthorizationMethod.Shizuku).forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(if (method == option) MaterialTheme.colorScheme.primaryContainer else AetherSettingsBackground)
                            .clickable(enabled = !isAuthorizing) { onCancelAuthorization(); method = option; requested = false }
                            .padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(if (option == AgentModeAuthorizationMethod.Root) R.drawable.root_mark else R.drawable.shizuku_mark),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(7.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(option.displayName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (method == option) Icon(Icons.Rounded.Check, contentDescription = null, tint = AetherPrimary)
                    }
                }
                if (requested && !state.isReady && state.detail.isNotBlank()) {
                    Text(state.detail, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
                }
                if (requested && method == AgentModeAuthorizationMethod.Shizuku) {
                    when (state.issue) {
                        AgentModeAuthorizationIssue.ShizukuNotInstalled -> SettingsSubtleActionButton(
                            label = stringResource(R.string.settings_install_shizuku), onClick = onInstallShizuku,
                            modifier = Modifier.fillMaxWidth())
                        AgentModeAuthorizationIssue.ShizukuNotRunning -> SettingsSubtleActionButton(
                            label = stringResource(R.string.settings_open_shizuku), onClick = onOpenShizuku,
                            modifier = Modifier.fillMaxWidth())
                        else -> Unit
                    }
                }
                SettingsActionButton(
                    label = stringResource(if (isAuthorizing) R.string.phone_use_authorizing else R.string.settings_grant_access),
                    enabled = !isAuthorizing, modifier = Modifier.fillMaxWidth(),
                    onClick = { requested = true; onAuthorize(method) },
                )
            }
        }
    }
}

@Composable
internal fun DeveloperSettingsPage(
    title: String,
    onReplayFollowUpOnboarding: () -> Unit,
    onReplayAlpineSetupPreview: () -> Unit,
    onImportAppData: () -> Unit,
    onExportAppData: () -> Unit,
    onExportLogs: () -> Unit,
    onForceUpdateCheckForTesting: () -> Unit,
    developerRoleFallbackProviders: List<LlmProviderConfig>,
    onClearDeveloperRoleFallback: (String) -> Unit,
    autoCleanOldCommandHistory: Boolean,
    oldCommandHistoryRetentionHours: TextFieldValue,
    onAutoCleanOldCommandHistoryChanged: (Boolean) -> Unit,
    onOldCommandHistoryRetentionHoursChanged: (TextFieldValue) -> Unit,
    termuxReadyForTesting: Boolean,
    onTermuxReadyForTestingChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(title = title, onBack = onBack) {
        Text(
            text = stringResource(R.string.settings_developer_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_app_data),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_app_data_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                SettingsSubtleActionButton(
                    label = stringResource(R.string.settings_import_app_data),
                    onClick = onImportAppData,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                SettingsSubtleActionButton(
                    label = stringResource(R.string.settings_export_app_data),
                    onClick = onExportAppData,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_replay_alpine_setup_preview),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_replay_alpine_setup_preview_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                SettingsSubtleActionButton(
                    label = stringResource(R.string.settings_replay_setup_preview),
                    onClick = onReplayAlpineSetupPreview,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_logs),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_logs_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                SettingsSubtleActionButton(
                    label = stringResource(R.string.settings_export_logs),
                    onClick = onExportLogs,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_update_testing),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_update_testing_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                SettingsSubtleActionButton(
                    label = stringResource(R.string.settings_force_update_prompt),
                    onClick = onForceUpdateCheckForTesting,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (developerRoleFallbackProviders.isNotEmpty()) {
            SettingsCardGroup {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_developer_role_fallbacks),
                        style = MaterialTheme.typography.labelLarge,
                        color = AetherOnSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.settings_developer_role_fallbacks_description,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherOnSurfaceVariant,
                    )
                    developerRoleFallbackProviders.forEach { config ->
                        Spacer(Modifier.height(16.dp))
                        SettingsToggleRow(
                            title = config.name,
                            subtitle = config.providerId,
                            checked = true,
                            onCheckedChange = { enabled ->
                                if (!enabled) onClearDeveloperRoleFallback(config.id)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }

        RuntimeCleanupDeveloperSettingsSection(
            autoCleanOldCommandHistory = autoCleanOldCommandHistory,
            oldCommandHistoryRetentionHours = oldCommandHistoryRetentionHours,
            onAutoCleanOldCommandHistoryChanged = onAutoCleanOldCommandHistoryChanged,
            onOldCommandHistoryRetentionHoursChanged = onOldCommandHistoryRetentionHoursChanged,
        )

        Spacer(Modifier.height(14.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_termux_readiness_override),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_termux_readiness_override_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_treat_termux_as_ready),
                    subtitle = stringResource(R.string.settings_termux_ready_toggle_subtitle),
                    checked = termuxReadyForTesting,
                    onCheckedChange = onTermuxReadyForTestingChanged,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        SettingsCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_replay_follow_up_tour),
                    style = MaterialTheme.typography.labelLarge,
                    color = AetherOnSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_replay_follow_up_tour_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                SettingsSubtleActionButton(
                    label = stringResource(R.string.settings_replay_second_part),
                    onClick = onReplayFollowUpOnboarding,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Shared building blocks
// -----------------------------------------------------------------------------

// Sub-page scaffold

@Composable
internal fun AboutPage(
    title: String,
    appUpdate: AppUpdateUiState,
    onOpenWebsite: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val updateSubtitle = when {
        appUpdate.isDownloading -> appUpdate.downloadProgress?.let { progress ->
            stringResource(R.string.settings_update_downloading_percent, (progress * 100).toInt())
        } ?: stringResource(R.string.settings_update_downloading)
        appUpdate.isChecking -> stringResource(R.string.settings_update_checking_github_releases)
        appUpdate.availableRelease != null -> stringResource(R.string.settings_update_available, appUpdate.availableRelease.versionName)
        else -> stringResource(R.string.settings_update_check_newer_apk)
    }
    val releaseLabel = stringResource(R.string.settings_release_summary, BuildConfig.VERSION_NAME)
    SubPageScaffold(title = title, onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.aether_mark),
                contentDescription = stringResource(R.string.settings_aether_logo),
                modifier = Modifier.size(112.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Aether",
                style = MaterialTheme.typography.titleLarge,
                color = AetherOnSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = releaseLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
            )
        }

        Spacer(Modifier.height(24.dp))

        SettingsCardGroup {
            AboutInfoRow(label = stringResource(R.string.settings_author), value = "Zhou-Shilin")
            CardDivider()
            AboutInfoRow(label = stringResource(R.string.settings_version), value = releaseLabel)
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.Refresh,
                title = stringResource(R.string.settings_check_for_updates),
                subtitle = updateSubtitle,
                onClick = onCheckForUpdates,
            )
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.Link,
                title = stringResource(R.string.settings_website),
                subtitle = "",
                onClick = onOpenWebsite,
            )
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.Link,
                title = stringResource(R.string.settings_github),
                subtitle = "",
                onClick = onOpenGitHub,
            )
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.Link,
                title = stringResource(R.string.settings_privacy_policy),
                subtitle = "",
                onClick = onOpenPrivacyPolicy,
            )
        }

        if (appUpdate.availableRelease != null) {
            Spacer(Modifier.height(16.dp))
            SettingsActionButton(
                label = if (appUpdate.isDownloading) {
                    updateSubtitle
                } else {
                    stringResource(R.string.settings_download_and_install)
                },
                onClick = onDownloadAndInstallUpdate,
                enabled = !appUpdate.isDownloading,
                isLoading = appUpdate.isDownloading,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun AboutInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = AetherOnSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun SubPageScaffold(
    title: String,
    onBack: () -> Unit,
    trailingIcon: ImageVector? = null,
    trailingEnabled: Boolean = true,
    trailingLoading: Boolean = false,
    trailingContentDescription: String = title,
    onTrailingAction: (() -> Unit)? = null,
    secondaryTrailingIcon: ImageVector? = null,
    secondaryTrailingEnabled: Boolean = true,
    secondaryTrailingContentDescription: String = title,
    onSecondaryTrailingAction: (() -> Unit)? = null,
    tertiaryTrailingIcon: ImageVector? = null,
    tertiaryTrailingEnabled: Boolean = true,
    tertiaryTrailingContentDescription: String = title,
    onTertiaryTrailingAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var topBarBodyHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val fallbackTopBarBodyHeight = with(density) {
        WindowInsets.statusBars.getTop(this).toDp() + 68.dp
    }
    val topBarBodyHeight = with(density) {
        if (topBarBodyHeightPx > 0) topBarBodyHeightPx.toDp() else fallbackTopBarBodyHeight
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AetherSettingsBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = topBarBodyHeight)
                    .padding(horizontal = 20.dp)
                    .imePadding()
                    .navigationBarsPadding(),
            ) {
                Spacer(Modifier.height(6.dp))
                content()
                Spacer(Modifier.height(32.dp))
            }

            SettingsTopBarOverlay(
                modifier = Modifier.align(Alignment.TopCenter),
                title = title,
                onBack = onBack,
                trailingIcon = trailingIcon,
                trailingEnabled = trailingEnabled,
                trailingLoading = trailingLoading,
                trailingContentDescription = trailingContentDescription,
                onTrailingAction = onTrailingAction,
                secondaryTrailingIcon = secondaryTrailingIcon,
                secondaryTrailingEnabled = secondaryTrailingEnabled,
                secondaryTrailingContentDescription = secondaryTrailingContentDescription,
                onSecondaryTrailingAction = onSecondaryTrailingAction,
                tertiaryTrailingIcon = tertiaryTrailingIcon,
                tertiaryTrailingEnabled = tertiaryTrailingEnabled,
                tertiaryTrailingContentDescription = tertiaryTrailingContentDescription,
                onTertiaryTrailingAction = onTertiaryTrailingAction,
                onBodyHeightChanged = { topBarBodyHeightPx = it },
            )
        }
    }
}

// Top bar

@Composable
internal fun SettingsTopBarOverlay(
    modifier: Modifier = Modifier,
    title: String,
    onBack: () -> Unit,
    trailingIcon: ImageVector? = null,
    trailingEnabled: Boolean = true,
    trailingLoading: Boolean = false,
    trailingContentDescription: String = title,
    onTrailingAction: (() -> Unit)? = null,
    secondaryTrailingIcon: ImageVector? = null,
    secondaryTrailingEnabled: Boolean = true,
    secondaryTrailingContentDescription: String = title,
    onSecondaryTrailingAction: (() -> Unit)? = null,
    tertiaryTrailingIcon: ImageVector? = null,
    tertiaryTrailingEnabled: Boolean = true,
    tertiaryTrailingContentDescription: String = title,
    onTertiaryTrailingAction: (() -> Unit)? = null,
    onBodyHeightChanged: (Int) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(settingsTopOverlayBodyGradient())
                .onSizeChanged { onBodyHeightChanged(it.height) },
        ) {
            SettingsTopBar(
                title = title,
                onBack = onBack,
                trailingIcon = trailingIcon,
                trailingEnabled = trailingEnabled,
                trailingLoading = trailingLoading,
                trailingContentDescription = trailingContentDescription,
                onTrailingAction = onTrailingAction,
                secondaryTrailingIcon = secondaryTrailingIcon,
                secondaryTrailingEnabled = secondaryTrailingEnabled,
                secondaryTrailingContentDescription = secondaryTrailingContentDescription,
                onSecondaryTrailingAction = onSecondaryTrailingAction,
                tertiaryTrailingIcon = tertiaryTrailingIcon,
                tertiaryTrailingEnabled = tertiaryTrailingEnabled,
                tertiaryTrailingContentDescription = tertiaryTrailingContentDescription,
                onTertiaryTrailingAction = onTertiaryTrailingAction,
            )
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(SettingsTopFadeHeight)
                .background(settingsTopOverlayTailGradient())
        )
    }
}

@Composable
internal fun SettingsTopBar(
    title: String,
    onBack: () -> Unit,
    trailingIcon: ImageVector? = null,
    trailingEnabled: Boolean = true,
    trailingLoading: Boolean = false,
    trailingContentDescription: String = title,
    onTrailingAction: (() -> Unit)? = null,
    secondaryTrailingIcon: ImageVector? = null,
    secondaryTrailingEnabled: Boolean = true,
    secondaryTrailingContentDescription: String = title,
    onSecondaryTrailingAction: (() -> Unit)? = null,
    tertiaryTrailingIcon: ImageVector? = null,
    tertiaryTrailingEnabled: Boolean = true,
    tertiaryTrailingContentDescription: String = title,
    onTertiaryTrailingAction: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        SettingsCircleButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.common_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AetherOnSurface,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = if (tertiaryTrailingIcon != null) (-48).dp else 0.dp),
        )
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tertiaryTrailingIcon != null && onTertiaryTrailingAction != null) {
                SettingsCircleButton(
                    icon = tertiaryTrailingIcon,
                    contentDescription = tertiaryTrailingContentDescription,
                    enabled = tertiaryTrailingEnabled,
                    onClick = onTertiaryTrailingAction,
                )
            }
            if (secondaryTrailingIcon != null && onSecondaryTrailingAction != null) {
                SettingsCircleButton(
                    icon = secondaryTrailingIcon,
                    contentDescription = secondaryTrailingContentDescription,
                    enabled = secondaryTrailingEnabled,
                    onClick = onSecondaryTrailingAction,
                )
            }
            if (trailingLoading) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = AetherPrimary,
                    )
                }
            } else if (trailingIcon != null && onTrailingAction != null) {
                SettingsCircleButton(
                    icon = trailingIcon,
                    contentDescription = trailingContentDescription,
                    enabled = trailingEnabled,
                    onClick = onTrailingAction,
                )
            } else if (secondaryTrailingIcon == null) {
                Spacer(Modifier.size(44.dp))
            }
        }
    }
}

@Composable
internal fun alpinePackageProgressText(progress: AlpineSetupProgress): String {
    val value = alpinePackageProgressValue(progress)
    return when (progress.activity) {
        AlpineSetupActivity.Extracting ->
            stringResource(R.string.settings_profile_extracting_rate, value)
        AlpineSetupActivity.Downloading ->
            stringResource(R.string.settings_profile_downloading_rate, value)
        AlpineSetupActivity.Installing ->
            stringResource(R.string.settings_profile_installing_percent, value)
        AlpineSetupActivity.None ->
            stringResource(R.string.settings_profile_processing_rate, value)
    }
}

internal fun alpinePackageProgressValue(progress: AlpineSetupProgress): String =
    if (progress.activity == AlpineSetupActivity.Installing) {
        "${progress.progressPercent ?: 0}%"
    } else {
        formatTransferRate(progress.bytesPerSecond)
    }

internal fun formatTransferRate(bytesPerSecond: Long): String {
    val rate = bytesPerSecond.coerceAtLeast(0L).toDouble()
    return when {
        rate >= 1024.0 * 1024.0 ->
            String.format(Locale.US, "%.1f MB/s", rate / (1024.0 * 1024.0))
        rate >= 1024.0 ->
            String.format(Locale.US, "%.0f KB/s", rate / 1024.0)
        else -> String.format(Locale.US, "%.0f B/s", rate)
    }
}

@Composable
internal fun SettingsCircleButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .shadow(10.dp, RoundedCornerShape(50), ambientColor = AetherScrim, spotColor = AetherScrim)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) AetherSurface else AetherSurface.copy(alpha = 0.55f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (enabled) AetherOnSurface else AetherOnSurface.copy(alpha = 0.45f),
        )
    }
}

@Composable
internal fun PiExtensionProgress(
    phase: String,
    label: String = "",
    onCancel: (() -> Unit)? = null,
) {
    var elapsedSeconds by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        val startedAt = android.os.SystemClock.elapsedRealtime()
        while (true) {
            elapsedSeconds = (android.os.SystemClock.elapsedRealtime() - startedAt) / 1000
            delay(1000)
        }
    }
    val stepFraction = when (phase) {
        "preparing" -> 0.18f
        "saving" -> 0.35f
        "installing" -> 0.52f
        "reloading" -> 0.78f
        "refreshing" -> 0.94f
        else -> 0.2f
    }
    val phaseText = stringResource(
        when (phase) {
            "installing" -> R.string.settings_extension_phase_installing
            "saving" -> R.string.settings_extension_phase_saving
            "reloading" -> R.string.settings_extension_phase_reloading
            "refreshing" -> R.string.settings_extension_phase_refreshing
            else -> R.string.settings_extension_phase_preparing
        }
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AetherSurfaceHigh)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = AetherPrimary,
            )
            Column(modifier = Modifier.weight(1f)) {
                if (label.isNotBlank()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AetherOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${elapsedSeconds}s",
                style = MaterialTheme.typography.labelMedium,
                color = AetherOnSurfaceVariant,
            )
            if (onCancel != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AetherSurfaceHigher)
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AetherOnSurface,
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { stepFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = AetherPrimary,
            trackColor = AetherSurfaceHigher,
        )
        if (elapsedSeconds >= 8L) {
            Text(
                text = stringResource(R.string.settings_extension_operation_slow_hint),
                style = MaterialTheme.typography.labelSmall,
                color = AetherOnSurfaceVariant,
            )
        }
    }
}
