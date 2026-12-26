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

internal enum class SettingsPage {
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

internal const val SettingsAutoRefreshIntervalMillis = 5_000L

internal fun SettingsPage.depth(): Int = when (this) {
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

internal fun formatTaskMinute(minuteOfDay: Int): String {
    val normalized = minuteOfDay.coerceIn(0, 1_439)
    return "%02d:%02d".format(Locale.US, normalized / 60, normalized % 60)
}

internal fun parseTaskMinute(value: String): Int? {
    val parts = value.trim().split(':')
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

internal fun parseTaskTimes(value: String): List<Int> =
    value.split(',', ';', '\n')
        .mapNotNull(::parseTaskMinute)
        .distinct()
        .sorted()

internal fun parseTaskDays(value: String): List<Int> =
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

internal const val PageTransitionDuration = 320
internal val PageTransitionEasing = CubicBezierEasing(0.22f, 0.84f, 0.18f, 1f)
internal val SettingsTopFadeHeight = 40.dp
internal val StatisticsInputColor = Color(0xFF5D7CFF)
internal val StatisticsOutputColor = Color(0xFF7B68EE)
internal val StatisticsReasoningColor = Color(0xFFA9B8FF)
internal val StatisticsNeutralChartColor = Color(0xFFDCE4FF)



@Composable
internal fun settingsLanguageDisplayName(language: AppLanguage): String = when (language) {
    AppLanguage.English -> stringResource(R.string.language_english)
    AppLanguage.SimplifiedChinese -> stringResource(R.string.language_simplified_chinese)
    AppLanguage.Persian -> stringResource(R.string.language_persian)
    AppLanguage.Russian -> stringResource(R.string.language_russian)
}

@Composable
internal fun settingsLanguageSubtitle(language: AppLanguage): String = when (language) {
    AppLanguage.English -> stringResource(R.string.settings_language_english_interface)
    AppLanguage.SimplifiedChinese -> stringResource(R.string.settings_language_simplified_chinese_interface)
    AppLanguage.Persian -> stringResource(R.string.settings_language_persian_interface)
    AppLanguage.Russian -> stringResource(R.string.settings_language_russian_interface)
}

@Composable
internal fun settingsThemeDisplayName(themeMode: AppThemeMode): String = when (themeMode) {
    AppThemeMode.System -> stringResource(R.string.theme_system)
    AppThemeMode.Light -> stringResource(R.string.theme_light)
    AppThemeMode.Dark -> stringResource(R.string.theme_dark)
}

@Composable
internal fun settingsThemeSubtitle(themeMode: AppThemeMode): String = when (themeMode) {
    AppThemeMode.System -> stringResource(R.string.settings_system_theme_subtitle)
    AppThemeMode.Light -> stringResource(R.string.settings_light_theme_subtitle)
    AppThemeMode.Dark -> stringResource(R.string.settings_dark_theme_subtitle)
}

@Composable
internal fun settingsGeneralSummary(language: AppLanguage, themeMode: AppThemeMode): String =
    stringResource(
        R.string.settings_general_summary,
        settingsLanguageDisplayName(language),
        settingsThemeDisplayName(themeMode),
    )

@Composable
internal fun settingsEnabledProvidersSummary(enabledCount: Int): String =
    stringResource(R.string.settings_enabled_providers_count, enabledCount)

@Composable
internal fun settingsReleaseSummary(versionName: String): String =
    stringResource(R.string.settings_release_summary, versionName)

internal fun settingsTopOverlayBodyGradient(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to AetherSettingsBackground.copy(alpha = 0.96f),
        0.18f to AetherSettingsBackground.copy(alpha = 0.86f),
        0.42f to AetherSettingsBackground.copy(alpha = 0.48f),
        0.72f to AetherSettingsBackground.copy(alpha = 0.22f),
        1.0f to AetherSettingsBackground.copy(alpha = 0.12f),
    )
)

internal fun settingsTopOverlayTailGradient(): Brush = Brush.verticalGradient(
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
    showChatSessionStats: Boolean = true,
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
    onUpdateShowChatSessionStats: (Boolean) -> Unit = {},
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
    var showChatSessionStatsValue by rememberSaveable {
        mutableStateOf(showChatSessionStats)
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
    LaunchedEffect(showChatSessionStats) {
        showChatSessionStatsValue = showChatSessionStats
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
                showChatSessionStats = showChatSessionStatsValue,
                onShowChatSessionStatsChanged = {
                    showChatSessionStatsValue = it
                    onUpdateShowChatSessionStats(it)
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
internal fun SettingsHub(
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
