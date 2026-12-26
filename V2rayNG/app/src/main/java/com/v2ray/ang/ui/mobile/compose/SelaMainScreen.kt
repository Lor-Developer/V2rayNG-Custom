package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.Language
import com.v2ray.ang.enums.RoutingType
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.handler.UpdateCheckerManager
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.component.MainDestination
import com.v2ray.ang.util.AppManagerUtil
import com.v2ray.ang.util.Utils
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.TimeZone

private const val KEY_SELA_ROUTING = "sela_routing_mode"
private const val KEY_SELA_AUTO_CONNECT = "sela_auto_connect"
private const val KEY_SELA_AUTO_SERVER = "sela_auto_server"
private const val RECONNECT_TOAST = "برای اعمال تغییرات، یک بار قطع و وصل کنید."
private const val ROUTING_SAVED_TOAST = "مسیر اتصال ذخیره شد."
private const val ROUTING_ERROR_TOAST = "ذخیره مسیر اتصال ناموفق بود."
private const val LOCKED_DELETE_TOAST = "برای حذف این سرور، ابتدا اتصال را قطع کنید."
private const val DUPLICATE_SERVER_TOAST = "این سرور قبلاً اضافه شده است."
private const val UPDATE_UNSET_TOAST = "نشانی به‌روزرسانی هنوز تنظیم نشده است."

@Composable
fun SelaMainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    @Suppress("UNUSED_PARAMETER") onNavigate: (MainDestination) -> Unit,
) {
    val context = LocalContext.current
    val palette = SelaThemeTokens.palette
    val themeMode by ThemeManager.themeMode.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val isLoading by mainViewModel.isLoading.collectAsStateWithLifecycle()
    val rawServers by mainViewModel.serversForGroup(uiState.selectedGroupId).collectAsStateWithLifecycle()

    val serverItems = remember(rawServers) {
        rawServers.map { cache ->
            SelaServerItem(
                guid = cache.guid,
                title = cache.profile.remarks.ifBlank { cache.profile.server.orEmpty().ifBlank { "Server" } },
                pingMs = cache.testDelayMillis,
                isDeletable = cache.profile.subscriptionId.isEmpty() ||
                    cache.profile.subscriptionId == AppConfig.DEFAULT_SUBSCRIPTION_ID,
            )
        }
    }

    val isRunning = uiState.isRunning
    val isConnecting = uiState.status is MainStatus.Testing && !isRunning
    val allUnreachable = serverItems.isNotEmpty() && serverItems.all { it.pingMs < 0L }
    val currentServerItems by rememberUpdatedState(serverItems)
    val currentIsRunning by rememberUpdatedState(isRunning)

    var showServerSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showPerAppSheet by remember { mutableStateOf(false) }
    var dialError by remember { mutableStateOf(false) }
    var offlineError by remember { mutableStateOf(false) }
    var pendingAutoConnect by remember { mutableStateOf(false) }
    var autoConnectTestStarted by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    // Close the top-most open sheet on phone Back instead of exiting the app
    BackHandler(enabled = showPerAppSheet || showLanguageSheet || showSettingsSheet || showServerSheet) {
        when {
            showPerAppSheet -> showPerAppSheet = false
            showLanguageSheet -> showLanguageSheet = false
            showSettingsSheet -> showSettingsSheet = false
            showServerSheet -> showServerSheet = false
        }
    }

    var autoSelected by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool(KEY_SELA_AUTO_SERVER, true))
    }
    var routingMode by remember {
        val saved = MmkvManager.decodeSettingsString(KEY_SELA_ROUTING, null)
        mutableStateOf(if (saved == "global") SelaRoutingMode.GLOBAL else SelaRoutingMode.BYPASS_DOMESTIC)
    }
    var autoConnectEnabled by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool(KEY_SELA_AUTO_CONNECT, false))
    }
    var selectedLangCode by remember {
        mutableStateOf(Language.PERSIAN.code)
    }

    // Per-app proxy state
    var perAppEnabled by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool(AppConfig.PREF_PER_APP_PROXY, false))
    }
    var perAppMode by remember {
        val bypass = MmkvManager.decodeSettingsBool(AppConfig.PREF_BYPASS_APPS, true)
        mutableStateOf(if (bypass) SelaPerAppMode.BYPASS else SelaPerAppMode.INCLUDE)
    }
    var perAppSelected by remember {
        mutableStateOf(MmkvManager.decodeSettingsStringSet(AppConfig.PREF_PER_APP_PROXY_SET)?.toSet() ?: emptySet())
    }
    var draftPerAppEnabled by remember { mutableStateOf(perAppEnabled) }
    var draftPerAppMode by remember { mutableStateOf(perAppMode) }
    var draftPerAppSelected by remember { mutableStateOf(perAppSelected) }
    var installedApps by remember { mutableStateOf<List<SelaAppEntry>>(emptyList()) }
    var appsLoaded by remember { mutableStateOf(false) }

    // Update state (disabled safely while APP_API_URL is blank)
    var updateState by remember { mutableStateOf(SelaUpdateState.IDLE) }
    var updateVersion by remember { mutableStateOf<String?>(null) }
    var updateUrl by remember { mutableStateOf<String?>(null) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    // Only Persian is active right now; system default and others dimmed as coming soon
    val languageOptions = remember {
        Language.entries.map { lang ->
            SelaLanguageOption(
                code = lang.code,
                label = if (lang == Language.AUTO) "پیش‌فرض سیستم" else lang.nativeName,
                enabled = lang == Language.PERSIAN,
            )
        }
    }

    fun showToast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    fun applyRoutingToCore(mode: SelaRoutingMode): Boolean {
        val isGlobal = mode == SelaRoutingMode.GLOBAL
        MmkvManager.encodeSettings(KEY_SELA_ROUTING, if (isGlobal) "global" else "bypass")
        MmkvManager.encodeSettings(
            AppConfig.PREF_ROUTING_DOMAIN_STRATEGY,
            if (isGlobal) "AsIs" else "IPOnDemand",
        )
        val preset = if (isGlobal) RoutingType.GLOBAL else resolveDomesticRoutingPreset(context)
        return SettingsManager.resetRoutingRulesetsFromPresets(context, preset) != null
    }

    // Ensure routing preset and domainStrategy match the active UI mode on launch
    LaunchedEffect(Unit) {
        val savedMode = MmkvManager.decodeSettingsString(KEY_SELA_ROUTING, null)
        val existingRules = MmkvManager.decodeRoutingRulesets()
        val expectedStrategy = if (savedMode == "global") "AsIs" else "IPOnDemand"
        val currentStrategy = MmkvManager.decodeSettingsString(AppConfig.PREF_ROUTING_DOMAIN_STRATEGY)

        if (savedMode == null || existingRules.isNullOrEmpty()) {
            val initialMode = if (savedMode == "global") SelaRoutingMode.GLOBAL else SelaRoutingMode.BYPASS_DOMESTIC
            routingMode = initialMode
            applyRoutingToCore(initialMode)
        } else if (currentStrategy != expectedStrategy) {
            MmkvManager.encodeSettings(AppConfig.PREF_ROUTING_DOMAIN_STRATEGY, expectedStrategy)
        }
    }

    // Auto-remove duplicate non-complex configs right after import
    var handledDupCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(rawServers) {
        val seen = HashSet<ProfileItem>()
        val duplicates = mutableListOf<String>()
        rawServers
            .sortedByDescending { it.guid == uiState.selectedGuid }
            .forEach { cache ->
                if (!cache.profile.configType.isComplexType()) {
                    val identity = cache.profile.duplicateIdentity()
                    if (!seen.add(identity)) duplicates += cache.guid
                }
            }
        if (duplicates.isNotEmpty()) {
            duplicates.forEach { guid -> onAction(MainAction.RemoveServer(guid)) }
            if (handledDupCount == 0) {
                showToast(DUPLICATE_SERVER_TOAST)
            }
            handledDupCount = duplicates.size
        } else {
            handledDupCount = 0
        }
    }

    LaunchedEffect(isRunning) {
        if (isRunning) {
            pendingAutoConnect = false
            autoConnectTestStarted = false
            dialError = false
            offlineError = false
            elapsedSeconds = 0L
            while (true) {
                delay(1000L)
                elapsedSeconds += 1L
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    // Wait for real-delay ping test before connecting in auto-select mode
    LaunchedEffect(pendingAutoConnect, uiState.isTesting) {
        if (!pendingAutoConnect) {
            autoConnectTestStarted = false
            return@LaunchedEffect
        }
        if (uiState.isTesting) {
            autoConnectTestStarted = true
            return@LaunchedEffect
        }
        if (!autoConnectTestStarted) {
            delay(250L)
            if (uiState.isTesting || !pendingAutoConnect) return@LaunchedEffect
        }
        if (currentServerItems.none { it.pingMs > 0L }) {
            delay(350L)
        }
        if (!pendingAutoConnect) return@LaunchedEffect
        pendingAutoConnect = false
        autoConnectTestStarted = false
        if (currentIsRunning) return@LaunchedEffect

        val best = currentServerItems.filter { it.pingMs > 0L }.minByOrNull { it.pingMs }
        if (best != null) {
            mainViewModel.updateSelectedGuid(best.guid)
            delay(150L)
            if (hasInternetConnection(context)) {
                onAction(MainAction.ToggleService)
            } else {
                offlineError = true
                dialError = true
            }
        } else {
            dialError = true
        }
    }

    LaunchedEffect(showPerAppSheet) {
        if (showPerAppSheet && !appsLoaded) {
            val loaded = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                AppManagerUtil.loadNetworkAppList(context)
                    .map { info ->
                        val bmp = runCatching {
                            pm.getApplicationIcon(info.packageName).toBitmap(72, 72).asImageBitmap()
                        }.getOrNull()
                        SelaAppEntry(info.packageName, info.appName, bmp)
                    }
                    .sortedBy { it.label.lowercase() }
            }
            installedApps = loaded
            appsLoaded = true
        }
    }

    // Reliable auto-connect on launch: wait for network/state to settle and retry briefly
    var autoConnectDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autoConnectEnabled, serverItems.isNotEmpty()) {
        if (!autoConnectEnabled || autoConnectDone || isRunning || serverItems.isEmpty()) return@LaunchedEffect
        delay(450L)
        if (isRunning) {
            autoConnectDone = true
            return@LaunchedEffect
        }
        var hasNet = hasInternetConnection(context)
        var attempts = 0
        while (!hasNet && attempts < 3) {
            delay(650L)
            hasNet = hasInternetConnection(context)
            attempts += 1
        }
        autoConnectDone = true
        if (!hasNet) {
            offlineError = true
            dialError = true
        } else if (!isRunning) {
            if (autoSelected) {
                val best = serverItems.filter { it.pingMs > 0L }.minByOrNull { it.pingMs }
                if (best != null) {
                    mainViewModel.updateSelectedGuid(best.guid)
                    delay(150L)
                    onAction(MainAction.ToggleService)
                } else if (uiState.isTesting) {
                    autoConnectTestStarted = true
                    pendingAutoConnect = true
                } else {
                    autoConnectTestStarted = false
                    pendingAutoConnect = true
                    onAction(MainAction.TestRealAllServers)
                }
            } else {
                onAction(MainAction.ToggleService)
            }
        }
    }

    val dialState = when {
        isRunning -> SelaDialState.CONNECTED
        isConnecting || pendingAutoConnect -> SelaDialState.CONNECTING
        dialError -> SelaDialState.ERROR
        else -> SelaDialState.READY
    }

    val activeServer = serverItems.firstOrNull { it.guid == uiState.selectedGuid }
    val barTitle = when {
        autoSelected -> "انتخاب خودکار"
        activeServer != null -> activeServer.title
        else -> "انتخاب سرور"
    }
    val barSubtitle = when {
        isRunning -> "متصل"
        routingMode == SelaRoutingMode.GLOBAL -> "همه سایت‌ها"
        else -> "سایت‌های خارجی"
    }
    val barPing: Long? = when {
        autoSelected -> serverItems.filter { it.pingMs > 0L }.minByOrNull { it.pingMs }?.pingMs
            ?: if (allUnreachable) -1L else null
        activeServer != null && activeServer.pingMs != 0L -> activeServer.pingMs
        else -> null
    }

    val dialStatusText = when (dialState) {
        SelaDialState.CONNECTED -> "متصل"
        SelaDialState.CONNECTING -> "در حال اتصال..."
        SelaDialState.ERROR -> when {
            offlineError -> "اینترنت قطع است"
            allUnreachable -> "همه‌ی سرورها پاسخ نمی‌دهند"
            else -> "اتصال برقرار نشد"
        }
        SelaDialState.READY -> "آماده اتصال"
    }

    val dialButtonLabel = when (dialState) {
        SelaDialState.CONNECTED -> "قطع اتصال"
        SelaDialState.CONNECTING -> "لغو"
        SelaDialState.ERROR -> "تلاش مجدد"
        SelaDialState.READY -> "اتصال"
    }

    val perAppSummary = when {
        !perAppEnabled -> "غیرفعال"
        perAppMode == SelaPerAppMode.BYPASS -> "عبور مستقیم (${perAppSelected.size})"
        else -> "فقط انتخاب‌شده‌ها (${perAppSelected.size})"
    }

    fun cancelConnecting() {
        pendingAutoConnect = false
        autoConnectTestStarted = false
        mainViewModel.cancelAllPing()
    }

    fun startConnection() {
        if (serverItems.isEmpty()) {
            showServerSheet = true
            return
        }
        if (!hasInternetConnection(context)) {
            offlineError = true
            dialError = true
            return
        }
        if (allUnreachable) {
            offlineError = false
            dialError = true
            return
        }
        offlineError = false
        dialError = false
        if (autoSelected) {
            val fastest = serverItems.filter { it.pingMs > 0L }.minByOrNull { it.pingMs }
            if (fastest != null) {
                mainViewModel.updateSelectedGuid(fastest.guid)
                onAction(MainAction.ToggleService)
            } else if (uiState.isTesting) {
                autoConnectTestStarted = true
                pendingAutoConnect = true
            } else {
                autoConnectTestStarted = false
                pendingAutoConnect = true
                onAction(MainAction.TestRealAllServers)
            }
            return
        }
        onAction(MainAction.ToggleService)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Responsive ad banner slot
            SelaAdBannerSlot(
                adLabel = "تبلیغات",
                adSizeLabel = "حمایت از سرویس",
                title = "کانال تلگرام سِلا",
                hint = "آخرین اخبار و اطلاع‌رسانی‌ها",
                ctaText = "مشاهده",
                onClick = {
                    if (AppConfig.TG_CHANNEL_URL.isNotBlank()) {
                        Utils.openUri(context, AppConfig.TG_CHANNEL_URL)
                    }
                },
            )

            Spacer(Modifier.weight(1f))

            // Lower thumb-zone power dial
            SelaPowerDial(
                state = dialState,
                elapsedSeconds = elapsedSeconds,
                statusText = dialStatusText,
                buttonLabel = dialButtonLabel,
                onToggle = {
                    when {
                        isRunning -> onAction(MainAction.ToggleService)
                        isConnecting || pendingAutoConnect -> cancelConnecting()
                        else -> startConnection()
                    }
                },
                errorHint = if (dialError) {
                    when {
                        offlineError -> "اتصال اینترنت برقرار نیست؛ اینترنت را بررسی کنید."
                        allUnreachable -> "اینترنت را بررسی کنید، دکمه به‌روزرسانی را بزنید یا سرور جدید اضافه کنید."
                        else -> "سرور انتخاب‌شده پاسخ نداد."
                    }
                } else null,
                errorActionLabel = if (dialError && !offlineError) {
                    if (allUnreachable) "به‌روزرسانی" else "استفاده از سریع‌ترین سرور"
                } else null,
                onErrorAction = if (dialError && !offlineError) {
                    {
                        if (allUnreachable) {
                            dialError = false
                            onAction(MainAction.UpdateSubscriptions)
                        } else {
                            autoSelected = true
                            MmkvManager.encodeSettings(KEY_SELA_AUTO_SERVER, true)
                            startConnection()
                        }
                    }
                } else null,
            )

            Spacer(Modifier.height(14.dp))

            // Thumb-zone bottom bar (Settings + Server selector)
            SelaBottomBar(
                serverTitle = barTitle,
                subtitle = barSubtitle,
                pingMs = barPing,
                pingFailedLabel = "ناموفق",
                settingsDescription = "تنظیمات",
                onOpenSettings = { showSettingsSheet = true },
                onOpenServers = { showServerSheet = true },
            )
        }

        // Server selection sheet
        SelaServerSheet(
            visible = showServerSheet,
            servers = serverItems,
            selectedServerId = uiState.selectedGuid,
            autoSelected = autoSelected,
            inUseServerId = if (isRunning || isConnecting) uiState.selectedGuid else null,
            allUnreachable = allUnreachable,
            isRefreshing = isLoading,
            isTestingPing = uiState.isTesting,
            onDismiss = { showServerSheet = false },
            onSelectAuto = {
                autoSelected = true
                MmkvManager.encodeSettings(KEY_SELA_AUTO_SERVER, true)
                dialError = false
                offlineError = false
                showServerSheet = false
                if (!allUnreachable && serverItems.isNotEmpty()) {
                    val fastest = serverItems.filter { it.pingMs > 0L }.minByOrNull { it.pingMs }
                    if (fastest != null) {
                        onAction(MainAction.SelectServer(fastest.guid))
                    } else if (!isRunning) {
                        if (hasInternetConnection(context)) {
                            if (uiState.isTesting) {
                                autoConnectTestStarted = true
                                pendingAutoConnect = true
                            } else {
                                autoConnectTestStarted = false
                                pendingAutoConnect = true
                                onAction(MainAction.TestRealAllServers)
                            }
                        } else {
                            offlineError = true
                            dialError = true
                        }
                    }
                }
            },
            onSelectServer = { item ->
                val wasAutoConnecting = pendingAutoConnect
                pendingAutoConnect = false
                autoConnectTestStarted = false
                if (wasAutoConnecting && uiState.isTesting) {
                    mainViewModel.cancelAllPing()
                }
                autoSelected = false
                MmkvManager.encodeSettings(KEY_SELA_AUTO_SERVER, false)
                dialError = false
                offlineError = false
                showServerSheet = false
                onAction(MainAction.SelectServer(item.guid))
                if (!isRunning) {
                    if (hasInternetConnection(context)) {
                        onAction(MainAction.ToggleService)
                    } else {
                        offlineError = true
                        dialError = true
                    }
                }
            },
            onDeleteServer = { item -> onAction(MainAction.RemoveServer(item.guid)) },
            onLockedDeleteAttempt = { showToast(LOCKED_DELETE_TOAST) },
            onAddQr = { onAction(MainAction.ImportQRcode) },
            onAddClipboard = { onAction(MainAction.ImportClipboard) },
            onAddFile = { onAction(MainAction.ImportConfigLocal) },
            onRefresh = { onAction(MainAction.UpdateSubscriptions) },
            onTestPing = {
                pendingAutoConnect = false
                autoConnectTestStarted = false
                onAction(MainAction.TestRealAllServers)
            },
        )

        // Settings sheet
        SelaSettingsSheet(
            visible = showSettingsSheet,
            routingMode = routingMode,
            selectedLanguageCode = selectedLangCode,
            languages = languageOptions,
            themeMode = themeMode,
            perAppSummary = perAppSummary,
            autoConnectEnabled = autoConnectEnabled,
            appVersionName = BuildConfig.VERSION_NAME,
            updateState = updateState,
            updateVersionName = updateVersion,
            updateProgress = updateProgress,
            onDismiss = { showSettingsSheet = false },
            onSelectRouting = { mode ->
                val changed = mode != routingMode
                routingMode = mode
                val applied = applyRoutingToCore(mode)
                if (!applied) {
                    showToast(ROUTING_ERROR_TOAST)
                } else if (isRunning && changed) {
                    showToast(RECONNECT_TOAST)
                } else {
                    showToast(ROUTING_SAVED_TOAST)
                }
            },
            onOpenLanguage = { showLanguageSheet = true },
            onSelectThemeMode = { mode -> ThemeManager.setThemeMode(mode) },
            onOpenPerApp = {
                draftPerAppEnabled = perAppEnabled
                draftPerAppMode = perAppMode
                draftPerAppSelected = perAppSelected
                showPerAppSheet = true
            },
            onOpenSupport = {
                if (AppConfig.TG_CHANNEL_URL.isNotBlank()) {
                    Utils.openUri(context, AppConfig.TG_CHANNEL_URL)
                }
            },
            onToggleAutoConnect = { enabled ->
                autoConnectEnabled = enabled
                MmkvManager.encodeSettings(KEY_SELA_AUTO_CONNECT, enabled)
            },
            onCheckUpdate = {
                if (AppConfig.APP_API_URL.isBlank()) {
                    showToast(UPDATE_UNSET_TOAST)
                    return@SelaSettingsSheet
                }
                updateState = SelaUpdateState.CHECKING
                scope.launch {
                    val result = runCatching { UpdateCheckerManager.checkForUpdate(false) }.getOrNull()
                    if (result == null || !result.error.isNullOrBlank()) {
                        updateState = SelaUpdateState.ERROR
                    } else if (result.hasUpdate && !result.downloadUrl.isNullOrBlank()) {
                        updateVersion = result.latestVersion
                        updateUrl = result.downloadUrl
                        updateState = SelaUpdateState.AVAILABLE
                    } else {
                        updateState = SelaUpdateState.UP_TO_DATE
                    }
                }
            },
            onStartDownloadUpdate = {
                val url = updateUrl ?: return@SelaSettingsSheet
                updateProgress = 0f
                updateState = SelaUpdateState.DOWNLOADING
                downloadJob = scope.launch {
                    try {
                        val file = SelaApkDownloader.download(context, url) { p -> updateProgress = p }
                        downloadedApk = file
                        updateState = SelaUpdateState.READY_TO_INSTALL
                    } catch (_: Exception) {
                        updateState = SelaUpdateState.ERROR
                    }
                }
            },
            onCancelDownloadUpdate = {
                SelaApkDownloader.cancel()
                downloadJob?.cancel()
                downloadJob = null
                updateState = SelaUpdateState.AVAILABLE
            },
            onInstallUpdate = {
                val file = downloadedApk ?: return@SelaSettingsSheet
                SelaApkDownloader.installApk(context, file)
            },
        )

        // Dedicated language sheet
        SelaLanguageSheet(
            visible = showLanguageSheet,
            languages = languageOptions,
            selectedLanguageCode = selectedLangCode,
            onDismiss = { showLanguageSheet = false },
            onSelectLanguage = { code ->
                showLanguageSheet = false
                if (code != selectedLangCode) {
                    selectedLangCode = code
                    AppLocaleManager.setApplicationLanguage(code)
                    context.findActivity()?.recreate()
                }
            },
        )

        // Per-app proxy sheet
        SelaPerAppSheet(
            visible = showPerAppSheet,
            enabled = draftPerAppEnabled,
            mode = draftPerAppMode,
            apps = installedApps,
            selectedPackages = draftPerAppSelected,
            onDismiss = { showPerAppSheet = false },
            onToggleEnabled = { draftPerAppEnabled = it },
            onChangeMode = { draftPerAppMode = it },
            onToggleApp = { pkg ->
                draftPerAppSelected = if (pkg in draftPerAppSelected) draftPerAppSelected - pkg
                else draftPerAppSelected + pkg
            },
            onClearAll = { draftPerAppSelected = emptySet() },
            onConfirm = {
                val changed = draftPerAppEnabled != perAppEnabled ||
                    draftPerAppMode != perAppMode ||
                    draftPerAppSelected != perAppSelected
                perAppEnabled = draftPerAppEnabled
                perAppMode = draftPerAppMode
                perAppSelected = draftPerAppSelected
                MmkvManager.encodeSettings(AppConfig.PREF_PER_APP_PROXY, perAppEnabled)
                MmkvManager.encodeSettings(AppConfig.PREF_BYPASS_APPS, perAppMode == SelaPerAppMode.BYPASS)
                MmkvManager.encodeSettings(AppConfig.PREF_PER_APP_PROXY_SET, perAppSelected.toMutableSet())
                showPerAppSheet = false
                if (changed && isRunning) showToast(RECONNECT_TOAST)
            },
        )
    }
}

private fun resolveDomesticRoutingPreset(context: Context): RoutingType {
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    val simCountry = tm?.simCountryIso?.trim()?.lowercase(Locale.ROOT).orEmpty()
    val netCountry = tm?.networkCountryIso?.trim()?.lowercase(Locale.ROOT).orEmpty()
    val carrierCountry = simCountry.ifEmpty { netCountry }

    when (carrierCountry) {
        "ir" -> return RoutingType.WHITE_IRAN
        "cn" -> return RoutingType.WHITE
        "ru" -> return RoutingType.WHITE_RUSSIA
    }

    val tzId = TimeZone.getDefault().id
    when {
        tzId == "Asia/Tehran" -> return RoutingType.WHITE_IRAN
        tzId in setOf("Asia/Shanghai", "Asia/Urumqi", "Asia/Chongqing", "Asia/Harbin") -> return RoutingType.WHITE
        tzId.startsWith("Europe/Moscow") || tzId == "Asia/Yekaterinburg" || tzId == "Asia/Novosibirsk" -> return RoutingType.WHITE_RUSSIA
    }

    val locale = Locale.getDefault()
    val country = locale.country.trim().lowercase(Locale.ROOT)
    val language = locale.language.trim().lowercase(Locale.ROOT)
    return when {
        country == "ir" || language == "fa" -> RoutingType.WHITE_IRAN
        country == "cn" || language == "zh" -> RoutingType.WHITE
        country == "ru" || language == "ru" -> RoutingType.WHITE_RUSSIA
        else -> RoutingType.WHITE_IRAN
    }
}

private fun hasInternetConnection(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
