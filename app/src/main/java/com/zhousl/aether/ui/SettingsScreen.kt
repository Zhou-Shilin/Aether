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

// -----------------------------------------------------------------------------
// Page enum - drives the local in-composable navigation
// -----------------------------------------------------------------------------

private enum class SettingsPage {
    Hub,
    General,
    Providers,
    DefaultModels,
    DefaultChatModel,
    DefaultTitleModel,
    DefaultSummarizingModel,
    DefaultNamingModel,
    DefaultCompactingModel,
    AddProvider,
    EditProvider,
    Personalization,
    Reliability,
    ExtensionSettings,
    ExtensionSettingsCategory,
    Skills,
    AddSkill,
    Extensions,
    PackageDetail,
    ScheduledTasks,
    AddScheduledTask,
    EditScheduledTask,
    Termux,
    Alpine,
    AlpineTerminal,
    AlpineFiles,
    AlpineChrome,
    RuntimeDefaults,
    AgentMode,
    Statistics,
    VirtualDisplayAuthorization,
    Developer,
    About,
}

private const val SettingsAutoRefreshIntervalMillis = 5_000L

private fun SettingsPage.depth(): Int = when (this) {
    SettingsPage.Hub -> 0
    SettingsPage.General,
    SettingsPage.Providers,
    SettingsPage.Personalization,
    SettingsPage.Reliability,
    SettingsPage.ExtensionSettings,
    SettingsPage.Skills,
    SettingsPage.Extensions,
    SettingsPage.ScheduledTasks,
    SettingsPage.Termux,
    SettingsPage.Alpine,
    SettingsPage.RuntimeDefaults,
    SettingsPage.AgentMode,
    SettingsPage.Statistics,
    SettingsPage.Developer,
    SettingsPage.About -> 1
    SettingsPage.DefaultModels,
    SettingsPage.AddProvider,
    SettingsPage.EditProvider,
    SettingsPage.AddSkill,
    SettingsPage.PackageDetail,
    SettingsPage.AddScheduledTask,
    SettingsPage.EditScheduledTask,
    SettingsPage.AlpineTerminal,
    SettingsPage.AlpineFiles,
    SettingsPage.AlpineChrome,
    SettingsPage.VirtualDisplayAuthorization -> 2
    SettingsPage.ExtensionSettingsCategory -> 2
    SettingsPage.DefaultChatModel,
    SettingsPage.DefaultTitleModel,
    SettingsPage.DefaultSummarizingModel,
    SettingsPage.DefaultNamingModel,
    SettingsPage.DefaultCompactingModel -> 3
}

private fun formatTaskMinute(minuteOfDay: Int): String {
    val normalized = minuteOfDay.coerceIn(0, 1_439)
    return "%02d:%02d".format(Locale.US, normalized / 60, normalized % 60)
}

private fun parseTaskMinute(value: String): Int? {
    val parts = value.trim().split(':')
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

private fun parseTaskTimes(value: String): List<Int> =
    value.split(',', ';', '\n')
        .mapNotNull(::parseTaskMinute)
        .distinct()
        .sorted()

private fun parseTaskDays(value: String): List<Int> =
    value.split(',', ';', ' ')
        .mapNotNull { raw ->
            val normalized = raw.trim().lowercase(Locale.US)
            when (normalized.take(3)) {
                "mon" -> 1
                "tue" -> 2
                "wed" -> 3
                "thu" -> 4
                "fri" -> 5
                "sat" -> 6
                "sun" -> 7
                else -> normalized.toIntOrNull()
            }?.takeIf { it in 1..7 }
        }
        .distinct()
        .sorted()

// -----------------------------------------------------------------------------
// Animation constants
// -----------------------------------------------------------------------------

private const val PageTransitionDuration = 320
private val PageTransitionEasing = CubicBezierEasing(0.22f, 0.84f, 0.18f, 1f)
private val SettingsTopFadeHeight = 40.dp
private val StatisticsInputColor = Color(0xFF5D7CFF)
private val StatisticsOutputColor = Color(0xFF7B68EE)
private val StatisticsReasoningColor = Color(0xFFA9B8FF)
private val StatisticsNeutralChartColor = Color(0xFFDCE4FF)



@Composable
private fun settingsLanguageDisplayName(language: AppLanguage): String = when (language) {
    AppLanguage.English -> stringResource(R.string.language_english)
    AppLanguage.SimplifiedChinese -> stringResource(R.string.language_simplified_chinese)
    AppLanguage.Persian -> stringResource(R.string.language_persian)
    AppLanguage.Russian -> stringResource(R.string.language_russian)
}

@Composable
private fun settingsLanguageSubtitle(language: AppLanguage): String = when (language) {
    AppLanguage.English -> stringResource(R.string.settings_language_english_interface)
    AppLanguage.SimplifiedChinese -> stringResource(R.string.settings_language_simplified_chinese_interface)
    AppLanguage.Persian -> stringResource(R.string.settings_language_persian_interface)
    AppLanguage.Russian -> stringResource(R.string.settings_language_russian_interface)
}

@Composable
private fun settingsThemeDisplayName(themeMode: AppThemeMode): String = when (themeMode) {
    AppThemeMode.System -> stringResource(R.string.theme_system)
    AppThemeMode.Light -> stringResource(R.string.theme_light)
    AppThemeMode.Dark -> stringResource(R.string.theme_dark)
}

@Composable
private fun settingsThemeSubtitle(themeMode: AppThemeMode): String = when (themeMode) {
    AppThemeMode.System -> stringResource(R.string.settings_system_theme_subtitle)
    AppThemeMode.Light -> stringResource(R.string.settings_light_theme_subtitle)
    AppThemeMode.Dark -> stringResource(R.string.settings_dark_theme_subtitle)
}

@Composable
private fun settingsGeneralSummary(language: AppLanguage, themeMode: AppThemeMode): String =
    stringResource(
        R.string.settings_general_summary,
        settingsLanguageDisplayName(language),
        settingsThemeDisplayName(themeMode),
    )

@Composable
private fun settingsEnabledProvidersSummary(enabledCount: Int): String =
    stringResource(R.string.settings_enabled_providers_count, enabledCount)

@Composable
private fun settingsReleaseSummary(versionName: String): String =
    stringResource(R.string.settings_release_summary, versionName)

private fun settingsTopOverlayBodyGradient(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to AetherSettingsBackground.copy(alpha = 0.96f),
        0.18f to AetherSettingsBackground.copy(alpha = 0.86f),
        0.42f to AetherSettingsBackground.copy(alpha = 0.48f),
        0.72f to AetherSettingsBackground.copy(alpha = 0.22f),
        1.0f to AetherSettingsBackground.copy(alpha = 0.12f),
    )
)

private fun settingsTopOverlayTailGradient(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to AetherSettingsBackground.copy(alpha = 0.12f),
        0.42f to AetherSettingsBackground.copy(alpha = 0.05f),
        1.0f to Color.Transparent,
    )
)

// -----------------------------------------------------------------------------
// Root composable - drop-in replacement for the old SettingsScreen in AetherApp
// -----------------------------------------------------------------------------

@Composable
fun SettingsScreen(
    systemPrompt: String,
    llmInactivityReconnectTimeoutSeconds: Int,
    keepTasksRunningInBackground: Boolean,
    notifyOnTaskCompletion: Boolean,
    agentWorkspaceMode: AgentWorkspaceMode,
    autoCleanOldCommandHistory: Boolean,
    oldCommandHistoryRetentionHours: Int,
    termuxEnvironmentVariables: List<TermuxEnvironmentVariable>,
    phoneUseSettings: AppSettings,
    virtualDisplayAuthorizationState: AgentModeAuthorizationState,
    isAuthorizingVirtualDisplay: Boolean,
    onSaveAgentModeDisplayOrientation: (AgentModeDisplayOrientation) -> Unit,
    onSavePhoneUseOptions: (PhoneUseInputStrategy, PhoneUseOutputStrategy, Boolean) -> Unit,
    onDisableVirtualDisplay: () -> Unit,
    onAuthorizeVirtualDisplay: (AgentModeAuthorizationMethod) -> Unit,
    onCancelVirtualDisplayAuthorization: () -> Unit,
    language: AppLanguage,
    themeMode: AppThemeMode,
    defaultChatModelKey: String,
    defaultTitleModelKey: String,
    defaultSummarizingModelKey: String,
    defaultNamingModelKey: String,
    defaultCompactingModelKey: String,
    providerConfigs: List<LlmProviderConfig>,
    usageStatisticsSnapshots: List<ChatUsageStatisticsSnapshot>,
    scheduledTasks: List<ScheduledTask>,
    termuxSetupState: TermuxSetupState,
    alpineSetupState: LocalRuntimeSetupState,
    enabledRuntimeIds: Set<LocalRuntimeId>,
    defaultRuntimeId: LocalRuntimeId?,
    alpinePackageProfiles: Map<String, PackageProfileState>,
    alpinePackageInstallProgress: Map<String, AlpineSetupProgress>,
    alpineFileManagerRuntime: AndroidAlpineFileManagerRuntime,
    developerTermuxReadyOverride: Boolean?,
    installedSkills: List<com.zhousl.aether.data.InstalledSkill>,
    installedPiExtensions: List<InstalledPiExtension>,
    hasLoadedInstalledPiExtensions: Boolean,
    nativeModState: AetherNativeModState,
    piExtensionCatalog: List<PiExtensionCatalogEntry>,
    isLoadingPiExtensions: Boolean,
    isLoadingPiExtensionCatalog: Boolean = false,
    piExtensionCatalogError: String,
    piExtensionInstalledError: String,
    piExtensionOperationSource: String,
    piExtensionOperationLabel: String = "",
    piExtensionOperationPhase: String,
    selectedPiPackageDetails: PiPackageDetails?,
    selectedPiPackageSource: String,
    isLoadingPiPackageDetails: Boolean,
    piPackageDetailsError: String,
    isFetchingModels: Boolean,
    providerAuthState: PiProviderAuthState,
    appUpdate: AppUpdateUiState,
    onSave: (
        String,
        Int,
        Boolean,
        Boolean,
        AgentWorkspaceMode,
        Boolean,
        Int,
        List<TermuxEnvironmentVariable>,
    ) -> Unit,
    onSaveDefaultModelKeys: (String, String, String, String, String) -> Unit,
    onSaveAgentModeAuthorization: (Boolean, AgentModeAuthorizationMethod) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpsertProviderConfig: (LlmProviderConfig) -> Unit,
    onRemoveProviderConfig: (String) -> Unit,
    onSetProviderEnabled: (String, Boolean) -> Unit,
    onFetchModels: (LlmProviderConfig, (List<String>) -> Unit) -> Unit,
    onStartProviderLogin: (String, String, ProviderAuthMethod, String) -> Unit,
    onSubmitProviderAuthPrompt: (String, String, Boolean) -> Unit,
    onClearProviderAuthState: () -> Unit,
    onImportSkillFolder: () -> Unit,
    onImportSkillZip: ((Boolean) -> Unit) -> Unit,
    onInstallSkillUrl: (String, (Boolean) -> Unit) -> Unit,
    onToggleSkillEnabled: (String, Boolean) -> Unit,
    onRemoveSkill: (String) -> Unit,
    onRefreshPiExtensions: () -> Unit,
    onRefreshPiExtensionCatalog: () -> Unit = onRefreshPiExtensions,
    onCancelPiExtensionOperation: () -> Unit = {},
    onInstallPiExtensionPackage: (String) -> Unit,
    onLoadPiPackageDetails: (PiExtensionCatalogEntry) -> Unit,
    onUpdatePiExtensionPackage: (String) -> Unit,
    onRemovePiExtension: (InstalledPiExtension) -> Unit,
    onSetPiExtensionEnabled: (InstalledPiExtension, Boolean) -> Unit,
    onOpenHostedApp: (String) -> Unit = {},
    onPinHostedApp: (String) -> Unit = {},
    onUninstallHostedApp: (String) -> Unit = {},
    onSetHostedAppsEnabled: (Boolean) -> Unit = {},
    onImportPiExtension: () -> Unit,
    onAllowNativeModsOnNextStart: () -> Unit,
    onDisableNativeModsOnNextStart: () -> Unit,
    onSaveScheduledTask: (String?, String, String, ScheduledTaskSchedule, Boolean) -> Unit,
    onToggleScheduledTaskEnabled: (String, Boolean) -> Unit,
    onRemoveScheduledTask: (String) -> Unit,
    onRequestTermuxPermission: () -> Unit,
    onImportAppData: () -> Unit,
    onExportAppData: () -> Unit,
    onExportLogs: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenTermuxSettings: () -> Unit,
    onOpenTermux: () -> Unit,
    onInstallTermux: () -> Unit,
    onRefreshTermuxSetup: () -> Unit,
    onInitializeAlpineRuntime: () -> Unit,
    onResetAlpineRuntime: () -> Unit,
    onRefreshAlpineSetup: () -> Unit,
    onInstallAlpinePackageProfile: (String) -> Unit,
    onCreateAlpineTerminalLaunchSpec: suspend () -> Result<AlpineTerminalLaunchSpec>,
    onStartAlpineChrome: suspend () -> Result<Unit>,
    onShouldShowAlpineChromeKeyboard: suspend (Int, Int) -> Result<Boolean>,
    onSetDefaultRuntime: (LocalRuntimeId) -> Unit,
    onOpenShizuku: () -> Unit,
    onInstallShizuku: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onReplayFollowUpOnboarding: () -> Unit,
    onReplayAlpineSetupPreview: () -> Unit,
    onOpenWebsite: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onForceUpdateCheckForTesting: () -> Unit,
    onSetDeveloperTermuxReadyOverride: (Boolean) -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    // Mutable field values - survive recomposition & config changes
    var systemPromptValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(systemPrompt))
    }
    var llmInactivityReconnectTimeoutValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(llmInactivityReconnectTimeoutSeconds.toString()))
    }
    var keepTasksRunningInBackgroundValue by rememberSaveable {
        mutableStateOf(keepTasksRunningInBackground)
    }
    var notifyOnTaskCompletionValue by rememberSaveable {
        mutableStateOf(notifyOnTaskCompletion)
    }
    var agentWorkspaceModeValue by rememberSaveable {
        mutableStateOf(agentWorkspaceMode)
    }
    var autoCleanOldCommandHistoryValue by rememberSaveable {
        mutableStateOf(autoCleanOldCommandHistory)
    }
    var oldCommandHistoryRetentionHoursValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(oldCommandHistoryRetentionHours.toString()))
    }
    // TermuxEnvironmentVariable is not Parcelable; saving this list crashes during state save.
    var termuxEnvironmentVariablesValue by remember {
        mutableStateOf(termuxEnvironmentVariables)
    }
    var languageValue by rememberSaveable {
        mutableStateOf(language)
    }
    var themeModeValue by rememberSaveable {
        mutableStateOf(themeMode)
    }
    LaunchedEffect(
        autoCleanOldCommandHistory,
        oldCommandHistoryRetentionHours,
    ) {
        autoCleanOldCommandHistoryValue = autoCleanOldCommandHistory
        oldCommandHistoryRetentionHoursValue = TextFieldValue(oldCommandHistoryRetentionHours.toString())
    }
    LaunchedEffect(language) {
        languageValue = language
    }
    LaunchedEffect(themeMode) {
        themeModeValue = themeMode
    }
    var defaultChatModelKeyValue by rememberSaveable { mutableStateOf(defaultChatModelKey) }
    var defaultTitleModelKeyValue by rememberSaveable { mutableStateOf(defaultTitleModelKey) }
    var defaultSummarizingModelKeyValue by rememberSaveable { mutableStateOf(defaultSummarizingModelKey) }
    var defaultNamingModelKeyValue by rememberSaveable { mutableStateOf(defaultNamingModelKey) }
    var defaultCompactingModelKeyValue by rememberSaveable { mutableStateOf(defaultCompactingModelKey) }

    val enabledModelOptions = remember(providerConfigs) { providerConfigs.availableModelOptions() }

    // Track which provider is being edited
    var editingProviderId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingScheduledTaskId by rememberSaveable { mutableStateOf<String?>(null) }

    fun persistSettings() {
        onSave(
            systemPromptValue.text,
            normalizeLlmInactivityReconnectTimeoutSeconds(
                llmInactivityReconnectTimeoutValue.text.trim().toIntOrNull()
            ),
            keepTasksRunningInBackgroundValue,
            notifyOnTaskCompletionValue,
            agentWorkspaceModeValue,
            autoCleanOldCommandHistoryValue,
            normalizeOldCommandHistoryRetentionHours(
                oldCommandHistoryRetentionHoursValue.text.trim().toIntOrNull()
            ),
            termuxEnvironmentVariablesValue,
        )
    }

    fun persistAndExit() {
        persistSettings()
        onBack()
    }

    fun persistAndReplayOnboarding() {
        persistSettings()
        onReplayOnboarding()
    }

    fun persistAndReplayFollowUpOnboarding() {
        persistSettings()
        onReplayFollowUpOnboarding()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        persistSettings()
    }

    // Local page navigation
    var currentPage by rememberSaveable { mutableStateOf(SettingsPage.Hub.name) }
    val page = SettingsPage.valueOf(currentPage)
    var selectedPiPackageSourceValue by rememberSaveable { mutableStateOf("") }
    var selectedExtensionSettingsId by rememberSaveable { mutableStateOf("") }
    var selectedExtensionSettingsCategoryId by rememberSaveable { mutableStateOf("") }
    val extensionSettings = LocalAetherExtensionUiController.current
        ?.snapshot
        ?.settings
        .orEmpty()

    // Determine parent page for back navigation
    fun parentPage(): SettingsPage = when (page) {
        SettingsPage.DefaultModels -> SettingsPage.Providers
        SettingsPage.DefaultChatModel,
        SettingsPage.DefaultTitleModel,
        SettingsPage.DefaultSummarizingModel,
        SettingsPage.DefaultNamingModel,
        SettingsPage.DefaultCompactingModel -> SettingsPage.DefaultModels
        SettingsPage.AddProvider, SettingsPage.EditProvider -> SettingsPage.Providers
        SettingsPage.AddSkill -> SettingsPage.Skills
        SettingsPage.PackageDetail -> SettingsPage.Extensions
        SettingsPage.ExtensionSettings -> SettingsPage.Hub
        SettingsPage.ExtensionSettingsCategory -> SettingsPage.ExtensionSettings
        SettingsPage.AddScheduledTask, SettingsPage.EditScheduledTask -> SettingsPage.ScheduledTasks
        SettingsPage.AlpineTerminal,
        SettingsPage.AlpineFiles,
        SettingsPage.AlpineChrome -> SettingsPage.Alpine
        SettingsPage.VirtualDisplayAuthorization -> SettingsPage.AgentMode
        else -> SettingsPage.Hub
    }

    BackHandler {
        when (page) {
            SettingsPage.Hub -> persistAndExit()
            SettingsPage.VirtualDisplayAuthorization -> {
                onCancelVirtualDisplayAuthorization()
                currentPage = SettingsPage.AgentMode.name
            }
            else -> currentPage = parentPage().name
        }
    }

    val pageStateHolder = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val isForward = targetState.depth() > initialState.depth()
            val enterSlide = slideInHorizontally(
                animationSpec = tween(PageTransitionDuration, easing = PageTransitionEasing),
                initialOffsetX = { if (isForward) it / 3 else -it / 3 },
            ) + fadeIn(tween(PageTransitionDuration, easing = PageTransitionEasing))
            val exitSlide = slideOutHorizontally(
                animationSpec = tween(PageTransitionDuration, easing = PageTransitionEasing),
                targetOffsetX = { if (isForward) -it / 3 else it / 3 },
            ) + fadeOut(tween(PageTransitionDuration, easing = PageTransitionEasing))
            enterSlide togetherWith exitSlide
        },
        label = "settings_page_transition",
    ) { targetPage ->
        // Extension settings pages and categories all render under one SettingsPage, so key their saved
        // state by the selected extension page and category. A shared key would restore one category's
        // positional state (typed text, scroll offset, expanded cards) into another category's controls.
        val pageStateKey = when (targetPage) {
            SettingsPage.ExtensionSettings -> "${targetPage.name}:$selectedExtensionSettingsId"
            SettingsPage.ExtensionSettingsCategory ->
                "${targetPage.name}:$selectedExtensionSettingsId:$selectedExtensionSettingsCategoryId"
            else -> targetPage.name
        }
        pageStateHolder.SaveableStateProvider(pageStateKey) {
            when (targetPage) {
            SettingsPage.Hub -> SettingsHub(
                generalSettingsSummary = settingsGeneralSummary(
                    language = languageValue,
                    themeMode = themeModeValue,
                ),
                activeProviderName = providerConfigs.count { it.isEnabled }.let { enabledCount ->
                    when {
                        enabledCount > 1 -> settingsEnabledProvidersSummary(enabledCount)
                        enabledCount == 1 -> providerConfigs.firstOrNull { it.isEnabled }?.name.orEmpty()
                        enabledModelOptions.isNotEmpty() -> enabledModelOptions.first().fullLabel
                        else -> stringResource(R.string.settings_no_providers_configured)
                    }
                },
                systemPromptSnippet = systemPromptValue.text.take(60),
                reliabilitySummary = buildString {
                    append(
                        stringResource(
                            R.string.settings_reconnect_after_seconds,
                            normalizeLlmInactivityReconnectTimeoutSeconds(
                                llmInactivityReconnectTimeoutValue.text.trim().toIntOrNull()
                            ),
                        )
                    )
                    append(" · ")
                    append(
                        stringResource(
                            if (keepTasksRunningInBackgroundValue) {
                                R.string.settings_background_runs_on
                            } else {
                                R.string.settings_background_runs_off
                            },
                        )
                    )
                },
                termuxReady = termuxSetupState.isReady,
                alpineReady = alpineSetupState.isReady,
                defaultRuntimeId = defaultRuntimeId,
                showRuntimeDefaults = termuxSetupState.isReady && alpineSetupState.isReady,
                skillCount = installedSkills.size,
                piExtensionCount = installedPiExtensions.size,
                piExtensionsLoaded = hasLoadedInstalledPiExtensions,
                extensionSettings = extensionSettings,
                onOpenExtensionSettings = { id ->
                    selectedExtensionSettingsId = id
                    selectedExtensionSettingsCategoryId = ""
                    currentPage = SettingsPage.ExtensionSettings.name
                },
                scheduledTaskCount = scheduledTasks.size,
                statisticsSummary = buildSettingsStatisticsSummary(usageStatisticsSnapshots),
                onReplayOnboarding = ::persistAndReplayOnboarding,
                onNavigate = { page ->
                    currentPage = page.name
                },
                onBack = ::persistAndExit,
            )

            SettingsPage.General -> GeneralSettingsPageV2(
                selectedLanguage = languageValue,
                onLanguageSelected = {
                    languageValue = it
                    onUpdateLanguage(it)
                    persistSettings()
                },
                selectedThemeMode = themeModeValue,
                onThemeModeSelected = {
                    themeModeValue = it
                    onUpdateThemeMode(it)
                    persistSettings()
                },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.Providers -> ProvidersListPage(
                providerConfigs = providerConfigs,
                onSetProviderEnabled = onSetProviderEnabled,
                onOpenDefaultModels = { currentPage = SettingsPage.DefaultModels.name },
                onEdit = { id ->
                    editingProviderId = id
                    currentPage = SettingsPage.EditProvider.name
                },
                onRemove = onRemoveProviderConfig,
                onAddNew = { currentPage = SettingsPage.AddProvider.name },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.DefaultModels -> DefaultModelsPage(
                modelOptions = enabledModelOptions,
                defaultChatModelKey = defaultChatModelKeyValue,
                defaultTitleModelKey = defaultTitleModelKeyValue,
                defaultSummarizingModelKey = defaultSummarizingModelKeyValue,
                defaultNamingModelKey = defaultNamingModelKeyValue,
                defaultCompactingModelKey = defaultCompactingModelKeyValue,
                onOpenDefaultChatModel = { currentPage = SettingsPage.DefaultChatModel.name },
                onOpenDefaultTitleModel = { currentPage = SettingsPage.DefaultTitleModel.name },
                onOpenDefaultSummarizingModel = { currentPage = SettingsPage.DefaultSummarizingModel.name },
                onOpenDefaultNamingModel = { currentPage = SettingsPage.DefaultNamingModel.name },
                onOpenDefaultCompactingModel = { currentPage = SettingsPage.DefaultCompactingModel.name },
                onBack = { currentPage = SettingsPage.Providers.name },
            )

            SettingsPage.DefaultChatModel -> ModelSelectionListPage(
                title = stringResource(R.string.settings_default_chat_model),
                subtitle = stringResource(R.string.settings_default_chat_model_subtitle),
                selectedKey = defaultChatModelKeyValue,
                options = enabledModelOptions,
                purpose = AutomaticModelPurpose.Chat,
                automaticLabel = enabledModelOptions.findModelOption(
                    enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat)
                )?.fullLabel?.let { stringResource(R.string.settings_automatic_model_with_name, it) }
                    ?: stringResource(R.string.settings_automatic_model),
                automaticSubtitle = stringResource(R.string.settings_prioritize_sota_models),
                onSelected = {
                    defaultChatModelKeyValue = it
                    onSaveDefaultModelKeys(
                        defaultChatModelKeyValue,
                        defaultTitleModelKeyValue,
                        defaultSummarizingModelKeyValue,
                        defaultNamingModelKeyValue,
                        defaultCompactingModelKeyValue,
                    )
                },
                onBack = { currentPage = SettingsPage.DefaultModels.name },
            )

            SettingsPage.DefaultTitleModel -> ModelSelectionListPage(
                title = stringResource(R.string.settings_default_title_model),
                subtitle = stringResource(R.string.settings_default_title_model_subtitle),
                selectedKey = defaultTitleModelKeyValue,
                options = enabledModelOptions,
                purpose = AutomaticModelPurpose.Title,
                allowNone = true,
                automaticLabel = stringResource(R.string.settings_automatic_model),
                automaticSubtitle = enabledModelOptions.findModelOption(
                    enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Title)
                        .ifBlank { enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat) }
                )?.fullLabel.orEmpty(),
                onSelected = {
                    val syncAutomaticPair = it.isNotBlank() &&
                        it != DisabledAuxiliaryModelKey &&
                        defaultTitleModelKeyValue.isBlank() &&
                        defaultNamingModelKeyValue.isBlank()
                    defaultTitleModelKeyValue = it
                    if (syncAutomaticPair) defaultNamingModelKeyValue = it
                    onSaveDefaultModelKeys(
                        defaultChatModelKeyValue,
                        defaultTitleModelKeyValue,
                        defaultSummarizingModelKeyValue,
                        defaultNamingModelKeyValue,
                        defaultCompactingModelKeyValue,
                    )
                },
                onBack = { currentPage = SettingsPage.DefaultModels.name },
            )

            SettingsPage.DefaultSummarizingModel -> ModelSelectionListPage(
                title = stringResource(R.string.settings_default_summarizing_model),
                subtitle = stringResource(R.string.settings_default_summarizing_model_subtitle),
                selectedKey = defaultSummarizingModelKeyValue,
                options = enabledModelOptions,
                purpose = AutomaticModelPurpose.Title,
                allowNone = true,
                automaticLabel = stringResource(R.string.settings_automatic_model),
                automaticSubtitle = enabledModelOptions.findModelOption(
                    enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Title)
                        .ifBlank { enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat) }
                )?.fullLabel.orEmpty(),
                onSelected = {
                    defaultSummarizingModelKeyValue = it
                    onSaveDefaultModelKeys(
                        defaultChatModelKeyValue,
                        defaultTitleModelKeyValue,
                        defaultSummarizingModelKeyValue,
                        defaultNamingModelKeyValue,
                        defaultCompactingModelKeyValue,
                    )
                },
                onBack = { currentPage = SettingsPage.DefaultModels.name },
            )

            SettingsPage.DefaultNamingModel -> ModelSelectionListPage(
                title = stringResource(R.string.settings_default_naming_model),
                subtitle = stringResource(R.string.settings_default_naming_model_subtitle),
                selectedKey = defaultNamingModelKeyValue,
                options = enabledModelOptions,
                purpose = AutomaticModelPurpose.Naming,
                allowNone = true,
                automaticLabel = stringResource(R.string.settings_automatic_model),
                automaticSubtitle = enabledModelOptions.findModelOption(
                    enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Naming)
                        .ifBlank { enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat) }
                )?.fullLabel.orEmpty(),
                onSelected = {
                    val syncAutomaticPair = it.isNotBlank() &&
                        it != DisabledAuxiliaryModelKey &&
                        defaultTitleModelKeyValue.isBlank() &&
                        defaultNamingModelKeyValue.isBlank()
                    defaultNamingModelKeyValue = it
                    if (syncAutomaticPair) defaultTitleModelKeyValue = it
                    onSaveDefaultModelKeys(
                        defaultChatModelKeyValue,
                        defaultTitleModelKeyValue,
                        defaultSummarizingModelKeyValue,
                        defaultNamingModelKeyValue,
                        defaultCompactingModelKeyValue,
                    )
                },
                onBack = { currentPage = SettingsPage.DefaultModels.name },
            )

            SettingsPage.DefaultCompactingModel -> ModelSelectionListPage(
                title = stringResource(R.string.settings_default_compacting_model),
                subtitle = stringResource(R.string.settings_default_compacting_model_subtitle),
                selectedKey = defaultCompactingModelKeyValue,
                options = enabledModelOptions,
                purpose = AutomaticModelPurpose.Compacting,
                automaticLabel = enabledModelOptions.findModelOption(
                    enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Compacting)
                        .ifBlank { enabledModelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat) }
                )?.fullLabel?.let { stringResource(R.string.settings_automatic_model_with_name, it) }
                    ?: stringResource(R.string.settings_automatic_model),
                automaticSubtitle = stringResource(R.string.settings_prioritize_efficient_summary_models),
                onSelected = {
                    defaultCompactingModelKeyValue = it
                    onSaveDefaultModelKeys(
                        defaultChatModelKeyValue,
                        defaultTitleModelKeyValue,
                        defaultSummarizingModelKeyValue,
                        defaultNamingModelKeyValue,
                        defaultCompactingModelKeyValue,
                    )
                },
                onBack = { currentPage = SettingsPage.DefaultModels.name },
            )

            SettingsPage.AddProvider -> ProviderEditPage(
                existingConfig = null,
                existingProviderIds = providerConfigs.map { it.providerId }.toSet(),
                isFetchingModels = isFetchingModels,
                onSave = { config ->
                    onUpsertProviderConfig(config)
                    currentPage = SettingsPage.Providers.name
                },
                onModelEnabledChange = {},
                onFetchModels = onFetchModels,
                authState = providerAuthState,
                onStartProviderLogin = onStartProviderLogin,
                onSubmitAuthPrompt = onSubmitProviderAuthPrompt,
                onClearAuthState = onClearProviderAuthState,
                onBack = { currentPage = SettingsPage.Providers.name },
            )

            SettingsPage.EditProvider -> {
                val configToEdit = providerConfigs.firstOrNull { it.id == editingProviderId }
                ProviderEditPage(
                    existingConfig = configToEdit,
                    existingProviderIds = providerConfigs.map { it.providerId }.toSet(),
                    isFetchingModels = isFetchingModels,
                    onSave = { config ->
                        onUpsertProviderConfig(config)
                        currentPage = SettingsPage.Providers.name
                    },
                    onModelEnabledChange = onUpsertProviderConfig,
                    onFetchModels = onFetchModels,
                    authState = providerAuthState,
                    onStartProviderLogin = onStartProviderLogin,
                    onSubmitAuthPrompt = onSubmitProviderAuthPrompt,
                    onClearAuthState = onClearProviderAuthState,
                    onBack = { currentPage = SettingsPage.Providers.name },
                )
            }

            SettingsPage.Personalization -> PersonalizationPage(
                title = stringResource(R.string.settings_personalization),
                systemPromptValue = systemPromptValue,
                onSystemPromptChanged = {
                    systemPromptValue = it
                    persistSettings()
                },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.Reliability -> ReliabilityPage(
                title = stringResource(R.string.settings_reliability),
                llmInactivityReconnectTimeoutValue = llmInactivityReconnectTimeoutValue,
                onLlmInactivityReconnectTimeoutChanged = {
                    llmInactivityReconnectTimeoutValue = it
                    persistSettings()
                },
                keepTasksRunningInBackground = keepTasksRunningInBackgroundValue,
                onKeepTasksRunningInBackgroundChanged = {
                    keepTasksRunningInBackgroundValue = it
                    persistSettings()
                },
                notifyOnTaskCompletion = notifyOnTaskCompletionValue,
                onNotifyOnTaskCompletionChanged = {
                    notifyOnTaskCompletionValue = it
                    persistSettings()
                },
                onBack = { currentPage = SettingsPage.Hub.name },
            )
            SettingsPage.ExtensionSettings -> {
                val selected = extensionSettings.firstOrNull { it.id == selectedExtensionSettingsId }
                if (selected == null) {
                    currentPage = SettingsPage.Hub.name
                } else if (selected.categories.isNotEmpty()) {
                    AetherExtensionSettingsCategoriesPage(
                        page = selected,
                        onCategorySelected = { categoryId ->
                            selectedExtensionSettingsCategoryId = categoryId
                            currentPage = SettingsPage.ExtensionSettingsCategory.name
                        },
                        onBack = { currentPage = SettingsPage.Hub.name },
                    )
                } else {
                    AetherExtensionSettingsPage(
                        page = selected,
                        category = null,
                        onBack = { currentPage = SettingsPage.Hub.name },
                    )
                }
            }

            SettingsPage.ExtensionSettingsCategory -> {
                val selectedPage = extensionSettings.firstOrNull { it.id == selectedExtensionSettingsId }
                val selectedCategory = selectedPage?.categories?.firstOrNull { it.id == selectedExtensionSettingsCategoryId }
                if (selectedPage == null || selectedCategory == null) {
                    currentPage = SettingsPage.ExtensionSettings.name
                } else {
                    AetherExtensionSettingsPage(
                        page = selectedPage,
                        category = selectedCategory,
                        onCategorySelected = { categoryId ->
                            selectedExtensionSettingsCategoryId = categoryId
                            currentPage = SettingsPage.ExtensionSettingsCategory.name
                        },
                        onBack = { currentPage = SettingsPage.ExtensionSettings.name },
                    )
                }
            }

            SettingsPage.Skills -> SkillsListPage(
                title = stringResource(R.string.settings_agent_skills),
                installedSkills = installedSkills,
                onToggleSkillEnabled = onToggleSkillEnabled,
                onRemoveSkill = onRemoveSkill,
                onAddNew = { currentPage = SettingsPage.AddSkill.name },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.AddSkill -> AddSkillPage(
                title = stringResource(R.string.settings_agent_skills),
                onImportSkillFolder = onImportSkillFolder,
                onImportSkillZip = { callback ->
                    onImportSkillZip { success ->
                        callback(success)
                        if (success) currentPage = SettingsPage.Skills.name
                    }
                },
                onInstallSkillUrl = { url, callback ->
                    onInstallSkillUrl(url) { success ->
                        callback(success)
                        if (success) currentPage = SettingsPage.Skills.name
                    }
                },
                onBack = { currentPage = SettingsPage.Skills.name },
            )

            SettingsPage.Extensions -> PiExtensionsPage(
                installedExtensions = installedPiExtensions,
                hasLoadedInstalledExtensions = hasLoadedInstalledPiExtensions,
                extensionSettingsPages = extensionSettings,
                nativeModState = nativeModState,
                catalog = piExtensionCatalog,
                isLoadingInstalled = isLoadingPiExtensions,
                isLoadingCatalog = isLoadingPiExtensionCatalog,
                catalogError = piExtensionCatalogError,
                operationSource = piExtensionOperationSource,
                operationLabel = piExtensionOperationLabel,
                operationPhase = piExtensionOperationPhase,
                installedError = piExtensionInstalledError,
                onRefreshInstalled = onRefreshPiExtensions,
                onRefreshCatalog = onRefreshPiExtensionCatalog,
                onCancelOperation = onCancelPiExtensionOperation,
                onUpdate = onUpdatePiExtensionPackage,
                onRemove = onRemovePiExtension,
                onSetEnabled = onSetPiExtensionEnabled,
                onOpenExtensionSettings = { pageId ->
                    selectedExtensionSettingsId = pageId
                    selectedExtensionSettingsCategoryId = ""
                    currentPage = SettingsPage.ExtensionSettings.name
                },
                onOpenHostedApp = onOpenHostedApp,
                onPinHostedApp = onPinHostedApp,
                onUninstallHostedApp = onUninstallHostedApp,
                onSetHostedAppsEnabled = onSetHostedAppsEnabled,
                onImport = onImportPiExtension,
                onAllowNativeModsOnNextStart = onAllowNativeModsOnNextStart,
                onDisableNativeModsOnNextStart = onDisableNativeModsOnNextStart,
                onSelectPackage = { entry ->
                    selectedPiPackageSourceValue = entry.source
                    onLoadPiPackageDetails(entry)
                    currentPage = SettingsPage.PackageDetail.name
                },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.PackageDetail -> {
                val entry = piExtensionCatalog.firstOrNull {
                    it.source == selectedPiPackageSourceValue
                }
                if (entry == null) {
                    LaunchedEffect(Unit) {
                        currentPage = SettingsPage.Extensions.name
                    }
                } else {
                    LaunchedEffect(entry.source) {
                        if (
                            selectedPiPackageSource != entry.source ||
                            (
                                selectedPiPackageDetails == null &&
                                    !isLoadingPiPackageDetails &&
                                    piPackageDetailsError.isBlank()
                                )
                        ) {
                            onLoadPiPackageDetails(entry)
                        }
                    }
                    PiPackageDetailPage(
                        entry = entry,
                        details = selectedPiPackageDetails
                            ?.takeIf { selectedPiPackageSource == entry.source },
                        installed = isCatalogEntryInstalled(entry, installedPiExtensions),
                        isLoading = isLoadingPiPackageDetails,
                        error = piPackageDetailsError,
                        isOperating = piExtensionOperationSource == entry.source,
                        operationLabel = piExtensionOperationLabel.ifBlank { entry.name },
                        operationPhase = piExtensionOperationPhase,
                        onCancelOperation = onCancelPiExtensionOperation,
                        onRetry = { onLoadPiPackageDetails(entry) },
                        onInstall = { onInstallPiExtensionPackage(entry.source) },
                        onBack = { currentPage = SettingsPage.Extensions.name },
                    )
                }
            }

            SettingsPage.ScheduledTasks -> ScheduledTasksPage(
                tasks = scheduledTasks,
                onToggleEnabled = onToggleScheduledTaskEnabled,
                onRemove = onRemoveScheduledTask,
                onEdit = { taskId ->
                    editingScheduledTaskId = taskId
                    currentPage = SettingsPage.EditScheduledTask.name
                },
                onAddNew = { currentPage = SettingsPage.AddScheduledTask.name },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.AddScheduledTask -> ScheduledTaskEditPage(
                existingTask = null,
                onSave = { name, prompt, schedule, enabled ->
                    onSaveScheduledTask(null, name, prompt, schedule, enabled)
                    currentPage = SettingsPage.ScheduledTasks.name
                },
                onBack = { currentPage = SettingsPage.ScheduledTasks.name },
            )

            SettingsPage.EditScheduledTask -> ScheduledTaskEditPage(
                existingTask = scheduledTasks.firstOrNull { it.id == editingScheduledTaskId },
                onSave = { name, prompt, schedule, enabled ->
                    onSaveScheduledTask(editingScheduledTaskId, name, prompt, schedule, enabled)
                    currentPage = SettingsPage.ScheduledTasks.name
                },
                onBack = { currentPage = SettingsPage.ScheduledTasks.name },
            )

            SettingsPage.Termux -> TermuxSettingsPage(
                title = stringResource(R.string.settings_termux),
                termuxSetupState = termuxSetupState,
                selectedWorkspaceMode = agentWorkspaceModeValue,
                environmentVariables = termuxEnvironmentVariablesValue,
                onWorkspaceModeSelected = {
                    agentWorkspaceModeValue = it
                    persistSettings()
                },
                onEnvironmentVariablesChanged = {
                    termuxEnvironmentVariablesValue = it
                    persistSettings()
                },
                onRequestTermuxPermission = onRequestTermuxPermission,
                onOpenAppPermissions = onOpenAppPermissions,
                onOpenTermuxSettings = onOpenTermuxSettings,
                onOpenTermux = onOpenTermux,
                onInstallTermux = onInstallTermux,
                onRefreshTermuxSetup = onRefreshTermuxSetup,
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.Alpine -> AlpineSettingsPage(
                title = "Alpine",
                setupState = alpineSetupState,
                packageProfiles = alpinePackageProfiles,
                installProgress = alpinePackageInstallProgress,
                isDefaultRuntime = defaultRuntimeId == LocalRuntimeId.Alpine,
                onInitialize = onInitializeAlpineRuntime,
                onReset = onResetAlpineRuntime,
                onRefresh = onRefreshAlpineSetup,
                onInstallPackageProfile = onInstallAlpinePackageProfile,
                onSetDefault = { onSetDefaultRuntime(LocalRuntimeId.Alpine) },
                onOpenTerminal = { currentPage = SettingsPage.AlpineTerminal.name },
                onOpenFiles = { currentPage = SettingsPage.AlpineFiles.name },
                onOpenChrome = { currentPage = SettingsPage.AlpineChrome.name },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.AlpineTerminal -> AlpineTerminalScreen(
                createLaunchSpec = onCreateAlpineTerminalLaunchSpec,
                onBack = { currentPage = SettingsPage.Alpine.name },
            )

            SettingsPage.AlpineFiles -> {
                AndroidAlpineFileManagerScreen(
                    runtime = alpineFileManagerRuntime,
                    onBack = { currentPage = SettingsPage.Alpine.name },
                )
            }

            SettingsPage.AlpineChrome -> AlpineChromeScreen(
                onStart = onStartAlpineChrome,
                onShouldShowKeyboard = onShouldShowAlpineChromeKeyboard,
                onBack = { currentPage = SettingsPage.Alpine.name },
            )

            SettingsPage.RuntimeDefaults -> RuntimeDefaultsPage(
                title = stringResource(R.string.settings_runtime_defaults),
                termuxReady = termuxSetupState.isReady,
                alpineReady = alpineSetupState.isReady,
                enabledRuntimeIds = enabledRuntimeIds,
                defaultRuntimeId = defaultRuntimeId,
                onSetDefaultRuntime = onSetDefaultRuntime,
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.AgentMode -> PhoneUseSettingsPage(
                settings = phoneUseSettings,
                onEnabledChanged = {
                    onSaveAgentModeAuthorization(it, phoneUseSettings.agentModeAuthorizationMethod)
                },
                onOptionsChanged = onSavePhoneUseOptions,
                onDisplayOrientationChanged = onSaveAgentModeDisplayOrientation,
                onVirtualDisplayChanged = { enabled ->
                    if (enabled) currentPage = SettingsPage.VirtualDisplayAuthorization.name
                    else onDisableVirtualDisplay()
                },
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.VirtualDisplayAuthorization -> VirtualDisplayAuthorizationPage(
                selectedMethod = phoneUseSettings.agentModeAuthorizationMethod,
                enabled = phoneUseSettings.phoneUseVirtualDisplayEnabled,
                state = virtualDisplayAuthorizationState,
                isAuthorizing = isAuthorizingVirtualDisplay,
                onAuthorize = onAuthorizeVirtualDisplay,
                onOpenShizuku = onOpenShizuku,
                onInstallShizuku = onInstallShizuku,
                onCancelAuthorization = onCancelVirtualDisplayAuthorization,
                onBack = {
                    onCancelVirtualDisplayAuthorization()
                    currentPage = SettingsPage.AgentMode.name
                },
            )

            SettingsPage.Statistics -> StatisticsSettingsPage(
                title = stringResource(R.string.settings_statistics),
                usageStatisticsSnapshots = usageStatisticsSnapshots,
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.Developer -> DeveloperSettingsPage(
                title = stringResource(R.string.settings_developer),
                onReplayFollowUpOnboarding = ::persistAndReplayFollowUpOnboarding,
                onReplayAlpineSetupPreview = onReplayAlpineSetupPreview,
                onImportAppData = onImportAppData,
                onExportAppData = onExportAppData,
                onExportLogs = onExportLogs,
                onForceUpdateCheckForTesting = onForceUpdateCheckForTesting,
                developerRoleFallbackProviders = providerConfigs.filter {
                    it.developerRoleUnsupported
                },
                onClearDeveloperRoleFallback = { configId ->
                    providerConfigs.firstOrNull { it.id == configId }?.let { config ->
                        onUpsertProviderConfig(
                            config.copy(developerRoleUnsupported = false),
                        )
                    }
                },
                autoCleanOldCommandHistory = autoCleanOldCommandHistoryValue,
                oldCommandHistoryRetentionHours = oldCommandHistoryRetentionHoursValue,
                onAutoCleanOldCommandHistoryChanged = {
                    autoCleanOldCommandHistoryValue = it
                    persistSettings()
                },
                onOldCommandHistoryRetentionHoursChanged = {
                    oldCommandHistoryRetentionHoursValue = it
                    persistSettings()
                },
                termuxReadyForTesting = developerTermuxReadyOverride ?: termuxSetupState.isReady,
                onTermuxReadyForTestingChanged = onSetDeveloperTermuxReadyOverride,
                onBack = { currentPage = SettingsPage.Hub.name },
            )

            SettingsPage.About -> AboutPage(
                title = stringResource(R.string.settings_about),
                appUpdate = appUpdate,
                onOpenWebsite = onOpenWebsite,
                onOpenGitHub = onOpenGitHub,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onCheckForUpdates = onCheckForUpdates,
                onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                onBack = { currentPage = SettingsPage.Hub.name },
            )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Hub
// -----------------------------------------------------------------------------

@Composable
private fun SettingsHub(
    generalSettingsSummary: String,
    activeProviderName: String,
    systemPromptSnippet: String,
    reliabilitySummary: String,
    termuxReady: Boolean,
    alpineReady: Boolean,
    defaultRuntimeId: LocalRuntimeId?,
    showRuntimeDefaults: Boolean,
    skillCount: Int,
    piExtensionCount: Int,
    piExtensionsLoaded: Boolean,
    extensionSettings: List<com.zhousl.aether.data.AetherAppExtensionSettingsPage>,
    onOpenExtensionSettings: (String) -> Unit,
    scheduledTaskCount: Int,
    statisticsSummary: String,
    onReplayOnboarding: () -> Unit,
    onNavigate: (SettingsPage) -> Unit,
    onBack: () -> Unit,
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
                AetherExtensionSlot(AetherExtensionSlotSettingsHub)
                if (
                    LocalAetherExtensionUiController.current
                        ?.snapshot
                        ?.surfacesAt(AetherExtensionSlotSettingsHub)
                        .orEmpty()
                        .isNotEmpty()
                ) {
                    Spacer(Modifier.height(16.dp))
                }
                SettingsCardGroup {
                    SettingsNavRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.settings_general),
                        subtitle = generalSettingsSummary.ifBlank { stringResource(R.string.settings_general_hint) },
                        onClick = { onNavigate(SettingsPage.General) },
                    )
                }

                Spacer(Modifier.height(16.dp))

            // Configuration card
            SettingsCardGroup {
                SettingsNavRow(
                    icon = Icons.Rounded.Cloud,
                    title = stringResource(R.string.settings_model_providers),
                    subtitle = activeProviderName,
                    onClick = { onNavigate(SettingsPage.Providers) },
                )
                CardDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Person,
                    title = stringResource(R.string.settings_personalization),
                    subtitle = systemPromptSnippet.ifBlank { stringResource(R.string.settings_custom_instructions) },
                    onClick = { onNavigate(SettingsPage.Personalization) },
                )
                CardDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.settings_reliability),
                    subtitle = reliabilitySummary,
                    onClick = { onNavigate(SettingsPage.Reliability) },
                )
            }

            if (extensionSettings.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SettingsCardGroup {
                    extensionSettings.forEachIndexed { index, settingPage ->
                        if (index > 0) CardDivider()
                        SettingsNavRow(
                            icon = extensionIcon(settingPage.icon),
                            title = settingPage.title,
                            subtitle = settingPage.subtitle.ifBlank { settingPage.extensionName },
                            onClick = { onOpenExtensionSettings(settingPage.id) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Extensions card
            SettingsCardGroup {
                SettingsNavRow(
                    icon = Icons.Rounded.Extension,
                    title = stringResource(R.string.settings_agent_skills),
                    subtitle = stringResource(R.string.settings_skills_count_configured, skillCount),
                    onClick = { onNavigate(SettingsPage.Skills) },
                )
                CardDivider()
                SettingsNavRow(
                    iconPainter = painterResource(R.drawable.pi_logo_on_light),
                    title = stringResource(R.string.settings_pi_extensions),
                    subtitle = if (piExtensionsLoaded) {
                        stringResource(
                            R.string.settings_pi_extensions_count_configured,
                            piExtensionCount,
                        )
                    } else {
                        stringResource(R.string.settings_loading_installed_extensions)
                    },
                    onClick = { onNavigate(SettingsPage.Extensions) },
                )
                CardDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Schedule,
                    title = stringResource(R.string.settings_scheduled_tasks),
                    subtitle = stringResource(R.string.settings_scheduled_tasks_count_configured, scheduledTaskCount),
                    onClick = { onNavigate(SettingsPage.ScheduledTasks) },
                )
                CardDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Code,
                    title = "Alpine",
                    subtitle = if (alpineReady) { stringResource(R.string.settings_alpine_subtitle_ready) } else { stringResource(R.string.settings_alpine_subtitle_setup) },
                    onClick = { onNavigate(SettingsPage.Alpine) },
                )
                CardDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Terminal,
                    title = stringResource(R.string.settings_termux),
                    subtitle = if (termuxReady) stringResource(R.string.settings_connected) else stringResource(R.string.settings_setup_required),
                    onClick = { onNavigate(SettingsPage.Termux) },
                )
                if (showRuntimeDefaults) {
                    CardDivider()
                    SettingsNavRow(
                        icon = Icons.Rounded.Check,
                        title = stringResource(R.string.settings_runtime_defaults),
                        subtitle = defaultRuntimeId?.displayName ?: stringResource(R.string.settings_runtime_defaults_hint),
                        onClick = { onNavigate(SettingsPage.RuntimeDefaults) },
                    )
                }
                CardDivider()
                SettingsNavRow(
                    icon = LucideIcons.MousePointer2,
                    title = stringResource(R.string.settings_agent_mode),
                    subtitle = if (termuxReady || alpineReady) {
                        stringResource(R.string.settings_agent_mode_subtitle)
                    } else {
                        stringResource(R.string.settings_requires_runtime_setup)
                    },
                    enabled = termuxReady || alpineReady,
                    onClick = { onNavigate(SettingsPage.AgentMode) },
                )
            }

            Spacer(Modifier.height(16.dp))

            SettingsCardGroup {
                SettingsNavRow(
                    icon = LucideIcons.ChartNoAxesColumn,
                    title = stringResource(R.string.settings_statistics),
                    subtitle = statisticsSummary.ifBlank { stringResource(R.string.settings_statistics_empty) },
                    onClick = { onNavigate(SettingsPage.Statistics) },
                )
            }

            Spacer(Modifier.height(16.dp))

            // About card
            SettingsCardGroup {
                SettingsNavRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.settings_get_started_tour),
                    subtitle = stringResource(R.string.settings_get_started_tour_subtitle),
                    onClick = onReplayOnboarding,
                )
                CardDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Code,
                    title = stringResource(R.string.settings_developer),
                    subtitle = stringResource(R.string.settings_developer_subtitle),
                    onClick = { onNavigate(SettingsPage.Developer) },
                )
            }

            Spacer(Modifier.height(16.dp))

            SettingsCardGroup {
                SettingsNavRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.settings_about),
                    subtitle = settingsReleaseSummary(BuildConfig.VERSION_NAME),
                    onClick = { onNavigate(SettingsPage.About) },
                )
            }

            Spacer(Modifier.height(32.dp))
            }

            SettingsTopBarOverlay(
                modifier = Modifier.align(Alignment.TopCenter),
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                onBodyHeightChanged = { topBarBodyHeightPx = it },
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Statistics
// -----------------------------------------------------------------------------

@Composable
private fun StatisticsSettingsPage(
    title: String,
    usageStatisticsSnapshots: List<ChatUsageStatisticsSnapshot>,
    onBack: () -> Unit,
) {
    val report = remember(usageStatisticsSnapshots) { buildUsageStatisticsReport(usageStatisticsSnapshots) }
    SubPageScaffold(title = title, onBack = onBack) {
        SettingsCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.statistics_overview),
                    style = MaterialTheme.typography.titleMedium,
                    color = AetherOnSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatisticsMetricTile(
                        label = stringResource(R.string.statistics_total_tokens),
                        value = formatSettingsTokenCount(report.totalTokens),
                        modifier = Modifier.weight(1f),
                    )
                    StatisticsMetricTile(
                        label = stringResource(R.string.statistics_sessions),
                        value = report.sessionCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatisticsMetricTile(
                        label = stringResource(R.string.statistics_average_speed),
                        value = report.averageOutputTokensPerSecond?.let(::formatSettingsTokenRate)
                            ?: stringResource(R.string.statistics_unavailable),
                        modifier = Modifier.weight(1f),
                    )
                    StatisticsMetricTile(
                        label = stringResource(R.string.statistics_average_latency),
                        value = report.averageFirstTokenLatencyMillis?.let(::formatSettingsDuration)
                            ?: stringResource(R.string.statistics_unavailable),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            StatisticsChartSection(
                title = stringResource(R.string.statistics_daily_token_usage),
                subtitle = stringResource(R.string.statistics_recent_7_days),
            ) {
                TokenBarChart(points = report.dailyTokenUsage.takeLast(7))
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            StatisticsChartSection(
                title = stringResource(R.string.statistics_recent_token_usage),
                subtitle = stringResource(R.string.statistics_recent_14_days),
            ) {
                TokenLineChart(points = report.dailyTokenUsage.takeLast(14))
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.statistics_historical_token_usage),
                    style = MaterialTheme.typography.titleMedium,
                    color = AetherOnSurface,
                )
                HistoryPeakRow(
                    label = stringResource(R.string.statistics_peak_day),
                    value = report.peakDay?.let { "${it.label} · ${formatSettingsTokenCount(it.tokens)}" }
                        ?: stringResource(R.string.statistics_unavailable),
                )
                HistoryPeakRow(
                    label = stringResource(R.string.statistics_largest_turn),
                    value = report.largestTurnTokens?.let(::formatSettingsTokenCount)
                        ?: stringResource(R.string.statistics_unavailable),
                )
                HistoryPeakRow(
                    label = stringResource(R.string.statistics_recorded_turns),
                    value = report.turnCount.toString(),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.statistics_token_mix),
                    style = MaterialTheme.typography.titleMedium,
                    color = AetherOnSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                ) {
                    TokenMixPieChart(
                        inputTokens = report.inputTokens,
                        outputTokens = report.outputTokens,
                        reasoningTokens = report.reasoningTokens,
                        modifier = Modifier.size(112.dp),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TokenMixLegend(stringResource(R.string.statistics_input), StatisticsInputColor, report.inputTokens)
                        TokenMixLegend(stringResource(R.string.statistics_output), StatisticsOutputColor, report.outputTokens)
                        TokenMixLegend(stringResource(R.string.statistics_reasoning), StatisticsReasoningColor, report.reasoningTokens)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.statistics_cache_tokens),
                    style = MaterialTheme.typography.titleMedium,
                    color = AetherOnSurface,
                )
                HistoryPeakRow(
                    label = stringResource(R.string.statistics_cached_input),
                    value = formatSettingsTokenCount(report.cachedInputTokens),
                )
                HistoryPeakRow(
                    label = stringResource(R.string.statistics_cache_write),
                    value = formatSettingsTokenCount(report.cacheWriteTokens),
                )
                HistoryPeakRow(
                    label = stringResource(R.string.statistics_cache_hit_rate),
                    value = report.cacheHitRate?.let(::formatSettingsPercent)
                        ?: stringResource(R.string.statistics_unavailable),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            StatisticsChartSection(
                title = stringResource(R.string.statistics_speed),
                subtitle = stringResource(R.string.statistics_speed_subtitle),
            ) {
                SpeedBarChart(points = report.recentSpeedSamples.takeLast(12))
            }
        }
    }
}

@Composable
private fun StatisticsMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(AetherSurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AetherOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AetherOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatisticsChartSection(
    title: String,
    subtitle: String,
    chart: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AetherOnSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
        )
        chart()
    }
}

@Composable
private fun TokenBarChart(points: List<DailyTokenUsage>) {
    val maxTokens = points.maxOfOrNull { it.tokens }?.coerceAtLeast(1L) ?: 1L
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        points.forEach { point ->
            val fraction = point.tokens.toFloat() / maxTokens
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = formatSettingsTokenCount(point.tokens),
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((18 + 96 * fraction).dp)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(AetherPrimary.copy(alpha = 0.18f + 0.44f * fraction)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = point.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TokenLineChart(points: List<DailyTokenUsage>) {
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val selectedPoint = selectedIndex?.let(points::getOrNull)
    val lineColor = StatisticsInputColor
    val fillColor = StatisticsInputColor.copy(alpha = 0.12f)
    val labelColor = AetherOnSurfaceVariant
    val maxTokens = points.maxOfOrNull { it.tokens }?.coerceAtLeast(1L) ?: 1L
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(AetherSurfaceHigh)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val horizontalPadding = 24f
                        val chartWidth = (size.width - horizontalPadding * 2f).coerceAtLeast(1f)
                        val progress = ((offset.x - horizontalPadding) / chartWidth).coerceIn(0f, 1f)
                        selectedIndex = (progress * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    }
                },
        ) {
            val chartPadding = 12.dp
            val chartHeight = 126.dp
            val chartWidth = maxWidth - chartPadding * 2
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
            ) {
                if (points.isEmpty()) return@Canvas
                val step = if (points.size <= 1) 0f else size.width / (points.size - 1)
                val coordinates = points.mapIndexed { index, point ->
                    val x = if (points.size <= 1) size.width / 2f else step * index
                    val y = size.height - (point.tokens.toFloat() / maxTokens) * size.height
                    androidx.compose.ui.geometry.Offset(x, y)
                }
                for (index in 0 until coordinates.lastIndex) {
                    drawLine(
                        color = lineColor,
                        start = coordinates[index],
                        end = coordinates[index + 1],
                        strokeWidth = 5f,
                        cap = StrokeCap.Round,
                    )
                }
                coordinates.forEachIndexed { index, point ->
                    val selected = selectedIndex == index
                    drawCircle(color = fillColor, radius = if (selected) 17f else 12f, center = point)
                    drawCircle(color = if (selected) StatisticsOutputColor else lineColor, radius = if (selected) 7f else 5f, center = point)
                }
            }
            selectedPoint?.let { point ->
                val selectedX = if (points.size <= 1) {
                    maxWidth / 2
                } else {
                    chartPadding + chartWidth * (selectedIndex!!.toFloat() / points.lastIndex)
                }
                val selectedY = chartPadding + chartHeight * (1f - point.tokens.toFloat() / maxTokens)
                val tooltipWidth = 116.dp
                val tooltipX = (selectedX - tooltipWidth / 2)
                    .coerceIn(4.dp, (maxWidth - tooltipWidth - 4.dp).coerceAtLeast(4.dp))
                val tooltipY = (selectedY - 34.dp).coerceAtLeast(4.dp)
                Box(
                    modifier = Modifier
                        .offset(x = tooltipX, y = tooltipY)
                        .width(tooltipWidth)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AetherSurface.copy(alpha = 0.96f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            R.string.statistics_selected_day_tokens,
                            point.label,
                            formatSettingsTokenCount(point.tokens),
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = AetherOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.firstOrNull()?.let {
                Text(it.shortLabel, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
            points.lastOrNull()?.let {
                Text(it.shortLabel, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}

@Composable
private fun TokenMixPieChart(
    inputTokens: Long,
    outputTokens: Long,
    reasoningTokens: Long,
    modifier: Modifier = Modifier,
) {
    val values = listOf(inputTokens, outputTokens, reasoningTokens)
    val colors = listOf(StatisticsInputColor, StatisticsOutputColor, StatisticsReasoningColor)
    val total = values.sum()
    Canvas(modifier = modifier) {
        if (total <= 0L) {
            drawArc(
                color = StatisticsNeutralChartColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = size.minDimension * 0.20f, cap = StrokeCap.Butt),
            )
            return@Canvas
        }
        var startAngle = -90f
        values.forEachIndexed { index, value ->
            if (value <= 0L) return@forEachIndexed
            val sweep = 360f * value / total
            drawArc(
                color = colors[index],
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = size.minDimension * 0.20f, cap = StrokeCap.Butt),
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun SpeedBarChart(points: List<SpeedSample>) {
    val visiblePoints = points.takeLast(7)
    if (visiblePoints.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(AetherSurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.statistics_no_speed_samples),
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
            )
        }
        return
    }
    val maxSpeed = visiblePoints.maxOfOrNull { it.tokensPerSecond }?.coerceAtLeast(1.0) ?: 1.0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        visiblePoints.forEach { sample ->
            val speed = sample.tokensPerSecond
            val fraction = (speed / maxSpeed).toFloat()
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = formatSettingsTokenRate(speed),
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((18 + 96 * fraction).dp)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(AetherPrimary.copy(alpha = 0.18f + 0.44f * fraction)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = sample.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = AetherOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

@Composable
private fun TokenMixLegend(
    label: String,
    color: Color,
    tokens: Long,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
        )
        Text(
            text = formatSettingsTokenCount(tokens),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = AetherOnSurface,
        )
    }
}

@Composable
private fun HistoryPeakRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AetherSurfaceHigh)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = AetherOnSurface,
        )
    }
}

@Composable
private fun buildSettingsStatisticsSummary(
    usageStatisticsSnapshots: List<ChatUsageStatisticsSnapshot>,
): String {
    val report = buildUsageStatisticsReport(usageStatisticsSnapshots)
    return if (report.turnCount == 0) {
        ""
    } else {
        stringResource(
            R.string.settings_statistics_summary,
            formatSettingsTokenCount(report.totalTokens),
            report.turnCount,
        )
    }
}

private fun buildUsageStatisticsReport(
    usageStatisticsSnapshots: List<ChatUsageStatisticsSnapshot>,
): UsageStatisticsReport {
    val stats = usageStatisticsSnapshots.map { it.statistics }
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val daily = (13 downTo 0).map { daysAgo ->
        val date = today.minusDays(daysAgo.toLong())
        DailyTokenUsage(
            date = date,
            label = "${date.monthValue}/${date.dayOfMonth}",
            shortLabel = date.dayOfMonth.toString(),
            tokens = stats
                .filter { stat ->
                    val millis = stat.completedAtMillis.takeIf { it > 0L } ?: stat.startedAtMillis
                    millis > 0L && Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() == date
                }
                .sumOf { it.totalTokens ?: 0L },
        )
    }
    val speedSamples = stats.mapNotNull { stat ->
        val speed = stat.outputTokensPerSecond ?: return@mapNotNull null
        val millis = stat.completedAtMillis.takeIf { it > 0L } ?: stat.startedAtMillis
        if (millis <= 0L) return@mapNotNull null
        val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        SpeedSample(
            date = date,
            label = "${date.monthValue}/${date.dayOfMonth}",
            shortLabel = "${date.monthValue}/${date.dayOfMonth}",
            tokensPerSecond = speed,
            timestampMillis = millis,
        )
    }.sortedBy { it.timestampMillis }
    val speeds = speedSamples.map { it.tokensPerSecond }
    val latencies = stats.mapNotNull { it.firstTokenLatencyMillis }
    return UsageStatisticsReport(
        totalTokens = stats.sumOf { it.totalTokens ?: 0L },
        inputTokens = stats.sumOf { it.inputTokens ?: 0L },
        outputTokens = stats.sumOf { it.outputTokens ?: 0L },
        reasoningTokens = stats.sumOf { it.reasoningTokens ?: 0L },
        cachedInputTokens = stats.sumOf { it.cachedInputTokens ?: 0L },
        cacheWriteTokens = stats.sumOf { it.cacheWriteTokens ?: 0L },
        sessionCount = usageStatisticsSnapshots.map { it.sessionId }.distinct().size,
        turnCount = stats.size,
        dailyTokenUsage = daily,
        peakDay = daily.maxByOrNull { it.tokens }?.takeIf { it.tokens > 0L },
        largestTurnTokens = stats.mapNotNull { it.totalTokens }.maxOrNull(),
        averageOutputTokensPerSecond = speeds.takeIf { it.isNotEmpty() }?.average(),
        averageFirstTokenLatencyMillis = latencies.takeIf { it.isNotEmpty() }?.average()?.roundToInt()?.toLong(),
        recentSpeedSamples = speedSamples,
    )
}

private fun formatSettingsTokenCount(tokens: Long): String = when {
    tokens >= 1_000_000L -> String.format(Locale.US, "%.1fM", tokens / 1_000_000.0)
    tokens >= 1_000L -> String.format(Locale.US, "%.1fK", tokens / 1_000.0)
    else -> tokens.toString()
}

private fun formatSettingsTokenRate(tokensPerSecond: Double): String =
    String.format(Locale.US, "%.1f tok/s", tokensPerSecond)

private fun formatSettingsPercent(rate: Double): String =
    String.format(Locale.US, "%.1f%%", rate * 100.0)

private fun formatSettingsDuration(millis: Long): String =
    if (millis >= 1_000L) {
        String.format(Locale.US, "%.2fs", millis / 1000.0)
    } else {
        "${millis}ms"
    }

private data class UsageStatisticsReport(
    val totalTokens: Long,
    val inputTokens: Long,
    val outputTokens: Long,
    val reasoningTokens: Long,
    val cachedInputTokens: Long,
    val cacheWriteTokens: Long,
    val sessionCount: Int,
    val turnCount: Int,
    val dailyTokenUsage: List<DailyTokenUsage>,
    val peakDay: DailyTokenUsage?,
    val largestTurnTokens: Long?,
    val averageOutputTokensPerSecond: Double?,
    val averageFirstTokenLatencyMillis: Long?,
    val recentSpeedSamples: List<SpeedSample>,
) {
    val cacheHitRate: Double?
        get() {
            val promptTokens = inputTokens + cachedInputTokens + cacheWriteTokens
            return if (promptTokens > 0L) cachedInputTokens.toDouble() / promptTokens else null
        }
}

private data class DailyTokenUsage(
    val date: LocalDate,
    val label: String,
    val shortLabel: String,
    val tokens: Long,
)

private data class SpeedSample(
    val date: LocalDate,
    val label: String,
    val shortLabel: String,
    val tokensPerSecond: Double,
    val timestampMillis: Long,
)

// -----------------------------------------------------------------------------
// Providers List Page (Multi-Provider)
// -----------------------------------------------------------------------------

@Composable
private fun GeneralSettingsPage(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    selectedThemeMode: AppThemeMode,
    onThemeModeSelected: (AppThemeMode) -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(title = stringResource(R.string.settings_general), onBack = onBack) {
        SettingsCardGroup {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleMedium,
                color = AetherOnSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_language_description),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppLanguage.entries.forEach { option ->
                    SettingsChoiceRow(
                        title = settingsLanguageDisplayName(option),
                        subtitle = settingsLanguageSubtitle(option),
                        selected = option == selectedLanguage,
                        onClick = { onLanguageSelected(option) },
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleMedium,
                color = AetherOnSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_theme_description),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppThemeMode.entries.forEach { option ->
                    SettingsChoiceRow(
                        title = settingsThemeDisplayName(option),
                        subtitle = if (option == AppThemeMode.Light) {
                            stringResource(R.string.settings_light_theme_subtitle)
                        } else {
                            stringResource(R.string.settings_dark_theme_subtitle)
                        },
                        selected = option == selectedThemeMode,
                        onClick = { onThemeModeSelected(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneralSettingsPageV2(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    selectedThemeMode: AppThemeMode,
    onThemeModeSelected: (AppThemeMode) -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(title = stringResource(R.string.settings_general), onBack = onBack) {
        SettingsCardGroup {
            SelectionDropdownField(
                label = stringResource(R.string.settings_language),
                supportingText = stringResource(R.string.settings_language_description),
                selectedLabel = settingsLanguageDisplayName(selectedLanguage),
                options = AppLanguage.entries.map { option ->
                    SelectionOption(
                        key = option.storageValue,
                        title = settingsLanguageDisplayName(option),
                        subtitle = settingsLanguageSubtitle(option),
                        selected = option == selectedLanguage,
                        onClick = { onLanguageSelected(option) },
                    )
                },
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingsCardGroup {
            SelectionDropdownField(
                label = stringResource(R.string.settings_theme),
                supportingText = stringResource(R.string.settings_theme_description),
                selectedLabel = settingsThemeDisplayName(selectedThemeMode),
                options = AppThemeMode.entries.map { option ->
                    SelectionOption(
                        key = option.storageValue,
                        title = settingsThemeDisplayName(option),
                        subtitle = settingsThemeSubtitle(option),
                        selected = option == selectedThemeMode,
                        onClick = { onThemeModeSelected(option) },
                    )
                },
            )
        }
    }
}

@Composable
private fun TermuxEnvironmentVariablesSection(
    variables: List<TermuxEnvironmentVariable>,
    onVariablesChanged: (List<TermuxEnvironmentVariable>) -> Unit,
) {
    SettingsCardGroup {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_environment_variables),
                style = MaterialTheme.typography.titleMedium,
                color = AetherOnSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_environment_variables_description),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            val rows = if (variables.isEmpty()) {
                listOf(TermuxEnvironmentVariable("", ""))
            } else {
                variables
            }
            fun commitRows(updatedRows: List<TermuxEnvironmentVariable>) {
                onVariablesChanged(
                    updatedRows.filter { it.name.isNotBlank() || it.value.isNotBlank() }
                )
            }
            rows.forEachIndexed { index, variable ->
                var nameValue by rememberSaveable(index, stateSaver = TextFieldValue.Saver) {
                    mutableStateOf(TextFieldValue(variable.name))
                }
                var valueValue by rememberSaveable(index, stateSaver = TextFieldValue.Saver) {
                    mutableStateOf(TextFieldValue(variable.value))
                }
                LaunchedEffect(variable.name) {
                    if (variable.name != nameValue.text) {
                        nameValue = TextFieldValue(
                            text = variable.name,
                            selection = androidx.compose.ui.text.TextRange(variable.name.length),
                        )
                    }
                }
                LaunchedEffect(variable.value) {
                    if (variable.value != valueValue.text) {
                        valueValue = TextFieldValue(
                            text = variable.value,
                            selection = androidx.compose.ui.text.TextRange(variable.value.length),
                        )
                    }
                }
                fun commitRow(name: String = nameValue.text, value: String = valueValue.text) {
                    val updated = rows.toMutableList()
                    updated[index] = TermuxEnvironmentVariable(name, value)
                    commitRows(updated)
                }

                ChatGptTextField(
                    label = stringResource(R.string.settings_variable_name),
                    value = nameValue,
                    onValueChange = {
                        nameValue = it
                        commitRow(name = it.text)
                    },
                )
                ChatGptTextField(
                    label = stringResource(R.string.settings_variable_value),
                    value = valueValue,
                    onValueChange = {
                        valueValue = it
                        commitRow(value = it.text)
                    },
                )
                if (variable.name.isNotBlank() || variable.value.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    SettingsSubtleActionButton(
                        label = stringResource(R.string.settings_remove_variable),
                        onClick = {
                            commitRows(rows.filterIndexed { rowIndex, _ -> rowIndex != index })
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            SettingsSubtleActionButton(
                label = stringResource(R.string.settings_add_variable),
                onClick = { onVariablesChanged(variables + TermuxEnvironmentVariable("", "")) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ProvidersListPage(
    providerConfigs: List<LlmProviderConfig>,
    onSetProviderEnabled: (String, Boolean) -> Unit,
    onOpenDefaultModels: () -> Unit,
    onEdit: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAddNew: () -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(
        title = stringResource(R.string.settings_model_providers),
        onBack = onBack,
        trailingIcon = Icons.Rounded.Add,
        onTrailingAction = onAddNew,
    ) {
        if (providerConfigs.isEmpty()) {
            SettingsCardGroup {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.settings_no_providers_configured),
                        style = MaterialTheme.typography.titleMedium,
                        color = AetherOnSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.settings_add_provider_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherOnSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    SettingsActionButton(
                        label = stringResource(R.string.settings_add_provider),
                        onClick = onAddNew,
                    )
                }
            }
        } else {
            providerConfigs.forEach { config ->
                ProviderCard(
                    config = config,
                    onEnabledChange = { enabled -> onSetProviderEnabled(config.id, enabled) },
                    onEdit = { onEdit(config.id) },
                    onRemove = { onRemove(config.id) },
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        SettingsCardGroup {
            SettingsNavRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.settings_default_models),
                subtitle = stringResource(R.string.settings_default_models_subtitle),
                onClick = onOpenDefaultModels,
            )
        }
    }
}

@Composable
private fun DefaultModelsPage(
    modelOptions: List<ProviderModelOption>,
    defaultChatModelKey: String,
    defaultTitleModelKey: String,
    defaultSummarizingModelKey: String,
    defaultNamingModelKey: String,
    defaultCompactingModelKey: String,
    onOpenDefaultChatModel: () -> Unit,
    onOpenDefaultTitleModel: () -> Unit,
    onOpenDefaultSummarizingModel: () -> Unit,
    onOpenDefaultNamingModel: () -> Unit,
    onOpenDefaultCompactingModel: () -> Unit,
    onBack: () -> Unit,
) {
    val automaticChatLabel = modelOptions.findModelOption(
        modelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat)
    )?.fullLabel
    val automaticTitleLabel = modelOptions.findModelOption(
        modelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Title)
            .ifBlank { modelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat) }
    )?.fullLabel
    val automaticNamingLabel = modelOptions.findModelOption(
        modelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Naming)
            .ifBlank { modelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat) }
    )?.fullLabel
    val automaticCompactingLabel = modelOptions.findModelOption(
        modelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Compacting)
            .ifBlank { modelOptions.resolveAutomaticModelKey(AutomaticModelPurpose.Chat) }
    )?.fullLabel
    SubPageScaffold(
        title = stringResource(R.string.settings_default_models),
        onBack = onBack,
    ) {
        SettingsCardGroup {
            SettingsNavRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.settings_default_chat_model),
                subtitle = if (defaultChatModelKey.isBlank()) {
                    automaticChatLabel?.let { stringResource(R.string.settings_automatic_model_with_name, it) }
                        ?: stringResource(R.string.settings_automatic_model)
                } else {
                    modelOptions.findModelOption(defaultChatModelKey)?.fullLabel.orEmpty()
                },
                onClick = onOpenDefaultChatModel,
            )
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.Edit,
                title = stringResource(R.string.settings_default_title_model),
                subtitle = if (defaultTitleModelKey.isBlank()) {
                    automaticTitleLabel?.let { stringResource(R.string.settings_automatic_model_with_name, it) }
                        ?: stringResource(R.string.settings_automatic_model)
                } else if (defaultTitleModelKey == DisabledAuxiliaryModelKey) {
                    stringResource(R.string.settings_none)
                } else {
                    modelOptions.findModelOption(defaultTitleModelKey)?.fullLabel.orEmpty()
                },
                onClick = onOpenDefaultTitleModel,
            )
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.settings_default_summarizing_model),
                subtitle = if (defaultSummarizingModelKey.isBlank()) {
                    automaticTitleLabel?.let { stringResource(R.string.settings_automatic_model_with_name, it) }
                        ?: stringResource(R.string.settings_automatic_model)
                } else if (defaultSummarizingModelKey == DisabledAuxiliaryModelKey) {
                    stringResource(R.string.settings_none)
                } else {
                    modelOptions.findModelOption(defaultSummarizingModelKey)?.fullLabel.orEmpty()
                },
                onClick = onOpenDefaultSummarizingModel,
            )
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.Person,
                title = stringResource(R.string.settings_default_naming_model),
                subtitle = if (defaultNamingModelKey.isBlank()) {
                    automaticNamingLabel?.let { stringResource(R.string.settings_automatic_model_with_name, it) }
                        ?: stringResource(R.string.settings_automatic_model)
                } else if (defaultNamingModelKey == DisabledAuxiliaryModelKey) {
                    stringResource(R.string.settings_none)
                } else {
                    modelOptions.findModelOption(defaultNamingModelKey)?.fullLabel.orEmpty()
                },
                onClick = onOpenDefaultNamingModel,
            )
            CardDivider()
            SettingsNavRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.settings_default_compacting_model),
                subtitle = if (defaultCompactingModelKey.isBlank()) {
                    automaticCompactingLabel?.let { stringResource(R.string.settings_automatic_model_with_name, it) }
                        ?: stringResource(R.string.settings_automatic_model)
                } else {
                    modelOptions.findModelOption(defaultCompactingModelKey)?.fullLabel.orEmpty()
                },
                onClick = onOpenDefaultCompactingModel,
            )
        }
    }
}

@Composable
private fun ProviderCard(
    config: LlmProviderConfig,
    onEnabledChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    val availableModels = config.availableModels()
    val enabledModels = config.enabledModels()
    val provider = PiProviderCatalog.resolve(config.piProviderId)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AetherSurface)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = config.isEnabled,
            onCheckedChange = { enabled -> onEnabledChange(enabled) },
        )

        Spacer(Modifier.width(10.dp))
        ProviderBrandIconBadge(
            provider = provider,
            badgeSize = 40.dp,
            iconSize = 25.dp,
            cornerRadius = 8.dp,
        )
        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = config.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AetherOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${provider.displayName} · ${config.providerId}",
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_provider_models_enabled_count, enabledModels.size, availableModels.size),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(onClick = onEdit) {
            Icon(
                Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.action_edit),
                tint = AetherOnSurfaceVariant,
            )
        }

        IconButton(onClick = onRemove) {
            Icon(
                Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.action_remove),
                tint = Color(0xFFD25757),
            )
        }
    }
}

@Composable
private fun ModelSelectionListPage(
    title: String,
    subtitle: String,
    selectedKey: String,
    options: List<ProviderModelOption>,
    purpose: AutomaticModelPurpose,
    allowNone: Boolean = false,
    automaticLabel: String,
    automaticSubtitle: String,
    onSelected: (String) -> Unit,
    onBack: () -> Unit,
) {
    val selectedOption = options.findModelOption(selectedKey)
    val sortedOptions = remember(options, purpose) {
        options.sortedForAutomaticModelPurpose(purpose)
    }
    var searchQuery by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val trimmedSearchQuery = searchQuery.text.trim()
    val filteredOptions = remember(sortedOptions, trimmedSearchQuery) {
        if (trimmedSearchQuery.isBlank()) {
            sortedOptions
        } else {
            val needle = trimmedSearchQuery.lowercase()
            sortedOptions.filter { option ->
                option.fullLabel.contains(needle, ignoreCase = true) ||
                    option.modelId.contains(needle, ignoreCase = true) ||
                    option.providerName.contains(needle, ignoreCase = true) ||
                    option.providerId.contains(needle, ignoreCase = true) ||
                    PiProviderCatalog.resolve(option.piProviderId).displayName
                        .contains(needle, ignoreCase = true)
            }
        }
    }

    SubPageScaffold(
        title = title,
        onBack = onBack,
    ) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))

        if (options.isEmpty()) {
            SettingsCardGroup {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_no_enabled_models_available),
                        style = MaterialTheme.typography.titleMedium,
                        color = AetherOnSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_enable_provider_model_first),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherOnSurfaceVariant,
                    )
                }
            }
            if (allowNone) {
                Spacer(Modifier.height(12.dp))
                SettingsCardGroup {
                    ModelSelectionListRow(
                        title = stringResource(R.string.settings_none),
                        subtitle = stringResource(R.string.settings_do_not_summarize),
                        selected = selectedKey == DisabledAuxiliaryModelKey,
                        onClick = { onSelected(DisabledAuxiliaryModelKey) },
                    )
                }
            }
            return@SubPageScaffold
        }

        SettingsCardGroup {
            ModelSelectionSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
            )
        }
        Spacer(Modifier.height(12.dp))

        SettingsCardGroup {
            if (allowNone) {
                ModelSelectionListRow(
                    title = stringResource(R.string.settings_none),
                    subtitle = stringResource(R.string.settings_do_not_summarize),
                    selected = selectedKey == DisabledAuxiliaryModelKey,
                    onClick = { onSelected(DisabledAuxiliaryModelKey) },
                )
                CardDivider()
            }
            ModelSelectionListRow(
                title = automaticLabel,
                subtitle = automaticSubtitle,
                selected = selectedKey.isBlank(),
                onClick = { onSelected("") },
            )
            filteredOptions.forEach { option ->
                CardDivider()
                ModelSelectionListRow(
                    title = option.fullLabel,
                    subtitle = option.providerName,
                    selected = option.key == selectedOption?.key,
                    onClick = { onSelected(option.key) },
                )
            }
            if (filteredOptions.isEmpty()) {
                CardDivider()
                Text(
                    text = stringResource(R.string.settings_no_models_match_search),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                )
            }
        }
    }
}

@Composable
private fun ModelSelectionSearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = AetherOnSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .settingsBringIntoViewOnFocus(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = AetherOnSurface),
            cursorBrush = SolidColor(AetherPrimary),
            singleLine = true,
            decorationBox = { innerTextField ->
                Box {
                    if (value.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_search_models),
                            style = MaterialTheme.typography.bodyLarge,
                            color = AetherOnSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
private fun ModelSelectionListRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) AetherSettingsBackground.copy(alpha = 0.9f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AetherOnSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(14.dp))
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = if (selected) AetherPrimary else Color.Transparent,
            modifier = Modifier.size(22.dp),
        )
    }
}

// -----------------------------------------------------------------------------
// Provider Edit Page (Add/Edit)
// -----------------------------------------------------------------------------

@Composable
private fun ProviderEditPage(
    existingConfig: LlmProviderConfig?,
    existingProviderIds: Set<String>,
    isFetchingModels: Boolean,
    onSave: (LlmProviderConfig) -> Unit,
    onModelEnabledChange: (LlmProviderConfig) -> Unit,
    onFetchModels: (LlmProviderConfig, (List<String>) -> Unit) -> Unit,
    authState: PiProviderAuthState,
    onStartProviderLogin: (String, String, ProviderAuthMethod, String) -> Unit,
    onSubmitAuthPrompt: (String, String, Boolean) -> Unit,
    onClearAuthState: () -> Unit,
    onBack: () -> Unit,
) {
    val isNew = existingConfig == null
    val formState = rememberProviderFormState(existingConfig)

    if (isNew) {
        SubPageScaffold(
            title = stringResource(R.string.settings_add_provider),
            onBack = onBack,
        ) {
            AddProviderWizard(
                state = formState,
                existingProviderIds = existingProviderIds,
                isFetchingModels = isFetchingModels,
                onFetchModels = onFetchModels,
                authState = authState,
                onStartProviderLogin = onStartProviderLogin,
                onSubmitAuthPrompt = onSubmitAuthPrompt,
                onClearAuthState = onClearAuthState,
                onSave = onSave,
            )
        }
        return
    }

    SubPageScaffold(
        title = stringResource(R.string.settings_edit_provider),
        onBack = onBack,
        trailingIcon = Icons.Rounded.Check,
        trailingEnabled = formState.isValid(existingProviderIds),
        onTrailingAction = {
            onSave(formState.buildConfig())
            onBack()
        },
    ) {
        ProviderConfigurationForm(
            state = formState,
            existingProviderIds = existingProviderIds,
            isFetchingModels = isFetchingModels,
            onFetchModels = onFetchModels,
            onModelEnabledChange = onModelEnabledChange,
            authState = authState,
            onStartProviderLogin = onStartProviderLogin,
            onSubmitAuthPrompt = onSubmitAuthPrompt,
            onClearAuthState = onClearAuthState,
        )
    }
}
// -----------------------------------------------------------------------------
// Personalization sub-page
// -----------------------------------------------------------------------------

@Composable
private fun PersonalizationPage(
    title: String,
    systemPromptValue: TextFieldValue,
    onSystemPromptChanged: (TextFieldValue) -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(
        title = title,
        onBack = onBack,
        trailingIcon = Icons.Rounded.Check,
        onTrailingAction = onBack,
    ) {
        SettingsCardGroup {
            ChatGptTextField(
                label = stringResource(R.string.settings_custom_instructions),
                value = systemPromptValue,
                onValueChange = onSystemPromptChanged,
                minLines = 8,
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_custom_instructions_variables_hint),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

// -----------------------------------------------------------------------------
// Skills List Page (Refactored)
// -----------------------------------------------------------------------------

@Composable
private fun ReliabilityPage(
    title: String,
    llmInactivityReconnectTimeoutValue: TextFieldValue,
    onLlmInactivityReconnectTimeoutChanged: (TextFieldValue) -> Unit,
    keepTasksRunningInBackground: Boolean,
    onKeepTasksRunningInBackgroundChanged: (Boolean) -> Unit,
    notifyOnTaskCompletion: Boolean,
    onNotifyOnTaskCompletionChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SubPageScaffold(
        title = title,
        onBack = onBack,
        trailingIcon = Icons.Rounded.Check,
        onTrailingAction = onBack,
    ) {
        Text(
            text = stringResource(R.string.settings_multitasking),
            style = MaterialTheme.typography.labelLarge,
            color = AetherOnSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))

        SettingsCardGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_keep_tasks_running_background),
                    subtitle = stringResource(R.string.settings_keep_tasks_running_background_subtitle),
                    checked = keepTasksRunningInBackground,
                    onCheckedChange = onKeepTasksRunningInBackgroundChanged,
                )
                Spacer(Modifier.height(4.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_notify_background_tasks_finish),
                    subtitle = stringResource(R.string.settings_notify_background_tasks_finish_subtitle),
                    checked = notifyOnTaskCompletion,
                    onCheckedChange = onNotifyOnTaskCompletionChanged,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.settings_reconnect),
            style = MaterialTheme.typography.labelLarge,
            color = AetherOnSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))

        SettingsCardGroup {
            ChatGptTextField(
                label = stringResource(R.string.settings_reconnect_after_idle_seconds),
                value = llmInactivityReconnectTimeoutValue,
                onValueChange = {
                    val digitsOnly = it.text.filter(Char::isDigit)
                    onLlmInactivityReconnectTimeoutChanged(
                        it.copy(
                            text = digitsOnly,
                            selection = androidx.compose.ui.text.TextRange(digitsOnly.length),
                        )
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_reconnect_after_idle_description),
            style = MaterialTheme.typography.bodySmall,
            color = AetherOnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun AetherExtensionSettingsCategoriesPage(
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
private fun AetherExtensionSettingsSections(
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
private fun AetherExtensionControlRow(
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
private fun AetherExtensionItemCard(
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
private fun AetherExtensionEmptyState(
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
private fun AetherExtensionSettingsPage(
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

private fun settingsTrailingIcon(name: String): ImageVector? {
    if (name.isBlank()) return null
    return when (name.lowercase()) {
        "none", "hidden", "false" -> null
        else -> extensionIcon(name)
    }
}


@Composable
private fun SkillsListPage(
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
private fun SkillCard(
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
private fun AddSkillPage(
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
private fun NativeModStatusCard(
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
private fun ScriptExtensionStatusCard(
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
private fun PiExtensionsPage(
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
private fun HostedAppsCategorySection(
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
private fun HostedAppCard(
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
private fun ExtensionCompatibilityPill(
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
private fun PiExtensionCatalogCard(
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
private fun ExtensionConfirmDialog(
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
private fun PiPackageDetailPage(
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
private fun PackageDetailLine(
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
private fun piPackageCompatibilityMessage(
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
private fun PiPackageInstallWarningDialog(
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
private fun InstalledPiExtensionCard(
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

private fun formatExtensionDownloads(downloads: Long): String = when {
    downloads >= 1_000_000 -> String.format(Locale.US, "%.1fM", downloads / 1_000_000.0)
    downloads >= 1_000 -> String.format(Locale.US, "%.1fK", downloads / 1_000.0)
    else -> downloads.toString()
}

// -----------------------------------------------------------------------------
// Scheduled Tasks
// -----------------------------------------------------------------------------

@Composable
private fun ScheduledTasksPage(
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
private fun ScheduledTaskCard(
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
private fun ScheduledTaskEditPage(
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
private fun TermuxSettingsPage(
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
private fun RuntimeCleanupDeveloperSettingsSection(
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
private fun AlpineSettingsPage(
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
private fun AlpineProfileRow(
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
private fun RuntimeDefaultsPage(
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
private fun alpineSetupStatusText(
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
private fun WorkspaceModeSettingsSection(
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
private fun PhoneUseSettingsPage(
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
private fun VirtualDisplayAuthorizationPage(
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
private fun DeveloperSettingsPage(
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
private fun AboutPage(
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
private fun AboutInfoRow(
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
private fun SubPageScaffold(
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
private fun SettingsTopBarOverlay(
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
private fun SettingsTopBar(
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
private fun alpinePackageProgressText(progress: AlpineSetupProgress): String {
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

private fun alpinePackageProgressValue(progress: AlpineSetupProgress): String =
    if (progress.activity == AlpineSetupActivity.Installing) {
        "${progress.progressPercent ?: 0}%"
    } else {
        formatTransferRate(progress.bytesPerSecond)
    }

private fun formatTransferRate(bytesPerSecond: Long): String {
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
private fun SettingsCircleButton(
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
private fun PiExtensionProgress(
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
