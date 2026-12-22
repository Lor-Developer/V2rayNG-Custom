package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.v2ray.ang.R
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

enum class SelaRoutingMode {
    BYPASS_DOMESTIC,
    GLOBAL,
}

enum class SelaUpdateState {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    ERROR,
}

data class SelaLanguageOption(
    val code: String,
    val label: String,
    val enabled: Boolean = true,
)

data class SelaSettingsSheetLabels(
    val routingTitle: String = "مسیر اتصال",
    val routingForeignOnly: String = "سایت‌های خارجی",
    val routingAllSites: String = "همه سایت‌ها",
    val routingExpandedHint: String = "ترافیک سایت‌های داخلی بدون وی‌پی‌ان عبور می‌کند.",
    val languageTitle: String = "زبان برنامه",
    val languageComingSoon: String = "به‌زودی",
    val themeTitle: String = "پوسته برنامه",
    val themeSystem: String = "پیروی از سیستم",
    val themeLight: String = "روشن",
    val themeDark: String = "تاریک",
    val perAppTitle: String = "تفکیک برنامه‌ها",
    val supportTitle: String = "پشتیبانی و کانال ما",
    val supportSubtitle: String = "تلگرام پشتیبانی و اطلاعیه‌ها",
    val autoConnectTitle: String = "اتصال خودکار هنگام اجرا",
    val autoConnectSubtitle: String = "با باز شدن برنامه، اتصال به صورت خودکار برقرار شود.",
    val checkUpdateTitle: String = "بررسی به‌روزرسانی",
    val checkUpdateIdle: String = "نسخه فعلی",
    val updateChecking: String = "در حال بررسی...",
    val updateLatest: String = "برنامه به‌روز است",
    val updateAvailablePrefix: String = "نسخه جدید آماده است:",
    val updateDownloadBtn: String = "دانلود و نصب",
    val updateDownloading: String = "در حال دانلود...",
    val updateCancelBtn: String = "لغو",
    val updateReady: String = "فایل آماده نصب است",
    val updateInstallBtn: String = "نصب نسخه جدید",
    val updateError: String = "خطا در بررسی یا دانلود به‌روزرسانی",
)

@Composable
fun SelaSettingsSheet(
    visible: Boolean,
    routingMode: SelaRoutingMode,
    selectedLanguageCode: String,
    languages: List<SelaLanguageOption>,
    themeMode: String,
    perAppSummary: String,
    autoConnectEnabled: Boolean,
    appVersionName: String,
    updateState: SelaUpdateState,
    updateVersionName: String?,
    updateProgress: Float,
    onDismiss: () -> Unit,
    onSelectRouting: (SelaRoutingMode) -> Unit,
    onOpenLanguage: () -> Unit,
    onSelectThemeMode: (String) -> Unit,
    onOpenPerApp: () -> Unit,
    onOpenSupport: () -> Unit,
    onToggleAutoConnect: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onStartDownloadUpdate: () -> Unit,
    onCancelDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    labels: SelaSettingsSheetLabels = SelaSettingsSheetLabels(),
) {
    val p = SelaThemeTokens.palette
    val screenH = LocalConfiguration.current.screenHeightDp
    val sheetHeight = (screenH * 0.65f).dp.coerceIn(410.dp, 520.dp)
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var routingExpanded by remember { mutableStateOf(false) }
    var themeExpanded by remember { mutableStateOf(false) }

    val routingSubtitle = when (routingMode) {
        SelaRoutingMode.BYPASS_DOMESTIC -> labels.routingForeignOnly
        SelaRoutingMode.GLOBAL -> labels.routingAllSites
    }
    val selectedLangLabel = languages.firstOrNull { it.code == selectedLanguageCode }?.label
        ?: languages.firstOrNull()?.label.orEmpty()
    val themeSubtitle = when (themeMode) {
        "1" -> labels.themeLight
        "2" -> labels.themeDark
        else -> labels.themeSystem
    }
    val updateSubtitle = when (updateState) {
        SelaUpdateState.IDLE -> "${labels.checkUpdateIdle} $appVersionName"
        SelaUpdateState.CHECKING -> labels.updateChecking
        SelaUpdateState.UP_TO_DATE -> labels.updateLatest
        SelaUpdateState.AVAILABLE -> "${labels.updateAvailablePrefix} ${updateVersionName.orEmpty()}"
        SelaUpdateState.DOWNLOADING -> "${labels.updateDownloading} ${(updateProgress * 100).toInt()}%"
        SelaUpdateState.READY_TO_INSTALL -> labels.updateReady
        SelaUpdateState.ERROR -> labels.updateError
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = p.surfaceSheet,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Minimal drag handle only
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(p.border),
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            // 1. Routing mode
                            SettingsRow(
                                iconRes = R.drawable.ic_routing_24dp,
                                title = labels.routingTitle,
                                subtitle = routingSubtitle,
                                trailing = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                                        contentDescription = null,
                                        tint = p.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(if (routingExpanded) 180f else 0f),
                                    )
                                },
                                onClick = { routingExpanded = !routingExpanded },
                            )
                            AnimatedVisibility(visible = routingExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 48.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    InlineRadioItem(
                                        label = labels.routingForeignOnly,
                                        selected = routingMode == SelaRoutingMode.BYPASS_DOMESTIC,
                                        onClick = {
                                            routingExpanded = false
                                            onSelectRouting(SelaRoutingMode.BYPASS_DOMESTIC)
                                        },
                                    )
                                    InlineRadioItem(
                                        label = labels.routingAllSites,
                                        selected = routingMode == SelaRoutingMode.GLOBAL,
                                        onClick = {
                                            routingExpanded = false
                                            onSelectRouting(SelaRoutingMode.GLOBAL)
                                        },
                                    )
                                    Text(
                                        text = labels.routingExpandedHint,
                                        color = p.textSecondary,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = p.divider)

                            // 2. Language (opens clean dedicated sheet)
                            SettingsRow(
                                iconRes = R.drawable.ic_translate_24dp,
                                title = labels.languageTitle,
                                subtitle = selectedLangLabel,
                                trailing = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                                        contentDescription = null,
                                        tint = p.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(if (isRtl) 90f else -90f),
                                    )
                                },
                                onClick = onOpenLanguage,
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.divider)

                            // 3. App theme (System / Light / Dark)
                            SettingsRow(
                                iconContent = {
                                    SelaThemeGlyph(
                                        mode = themeMode,
                                        color = p.primary,
                                        cutoutColor = p.surfaceSoft,
                                        modifier = Modifier.size(19.dp),
                                    )
                                },
                                title = labels.themeTitle,
                                subtitle = themeSubtitle,
                                trailing = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                                        contentDescription = null,
                                        tint = p.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(if (themeExpanded) 180f else 0f),
                                    )
                                },
                                onClick = { themeExpanded = !themeExpanded },
                            )
                            AnimatedVisibility(visible = themeExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 48.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    InlineRadioItem(
                                        label = labels.themeSystem,
                                        selected = themeMode != "1" && themeMode != "2",
                                        onClick = {
                                            themeExpanded = false
                                            onSelectThemeMode("0")
                                        },
                                    )
                                    InlineRadioItem(
                                        label = labels.themeLight,
                                        selected = themeMode == "1",
                                        onClick = {
                                            themeExpanded = false
                                            onSelectThemeMode("1")
                                        },
                                    )
                                    InlineRadioItem(
                                        label = labels.themeDark,
                                        selected = themeMode == "2",
                                        onClick = {
                                            themeExpanded = false
                                            onSelectThemeMode("2")
                                        },
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = p.divider)

                            // 4. Per-app proxy
                            SettingsRow(
                                iconRes = R.drawable.ic_per_apps_24dp,
                                title = labels.perAppTitle,
                                subtitle = perAppSummary,
                                trailing = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                                        contentDescription = null,
                                        tint = p.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(if (isRtl) 90f else -90f),
                                    )
                                },
                                onClick = onOpenPerApp,
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.divider)

                            // 5. Support & channel
                            SettingsRow(
                                iconRes = R.drawable.ic_telegram_24dp,
                                title = labels.supportTitle,
                                subtitle = labels.supportSubtitle,
                                trailing = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                                        contentDescription = null,
                                        tint = p.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(if (isRtl) 90f else -90f),
                                    )
                                },
                                onClick = onOpenSupport,
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.divider)

                            // 6. Auto-connect on launch
                            SettingsRow(
                                iconRes = R.drawable.ic_play_24dp,
                                title = labels.autoConnectTitle,
                                subtitle = labels.autoConnectSubtitle,
                                maxSubtitleLines = 2,
                                trailing = {
                                    Switch(
                                        checked = autoConnectEnabled,
                                        onCheckedChange = onToggleAutoConnect,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = p.primary,
                                            uncheckedThumbColor = Color.White,
                                            uncheckedTrackColor = p.switchOff,
                                            uncheckedBorderColor = Color.Transparent,
                                        ),
                                    )
                                },
                                onClick = { onToggleAutoConnect(!autoConnectEnabled) },
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.divider)

                            // 7. Check for updates (entire row clickable)
                            SettingsRow(
                                iconRes = R.drawable.ic_check_update_24dp,
                                title = labels.checkUpdateTitle,
                                subtitle = updateSubtitle,
                                onClick = {
                                    when (updateState) {
                                        SelaUpdateState.IDLE, SelaUpdateState.UP_TO_DATE, SelaUpdateState.ERROR -> onCheckUpdate()
                                        SelaUpdateState.AVAILABLE -> onStartDownloadUpdate()
                                        SelaUpdateState.READY_TO_INSTALL -> onInstallUpdate()
                                        else -> Unit
                                    }
                                },
                            )

                            if (updateState == SelaUpdateState.AVAILABLE ||
                                updateState == SelaUpdateState.DOWNLOADING ||
                                updateState == SelaUpdateState.READY_TO_INSTALL
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 48.dp, bottom = 12.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(p.surfaceSoft)
                                        .border(1.dp, p.border, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    when (updateState) {
                                        SelaUpdateState.AVAILABLE -> {
                                            Button(
                                                onClick = onStartDownloadUpdate,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                                                modifier = Modifier.fillMaxWidth().height(40.dp),
                                            ) {
                                                Text(labels.updateDownloadBtn, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        SelaUpdateState.DOWNLOADING -> {
                                            LinearProgressIndicator(
                                                progress = { updateProgress.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                                color = p.primary,
                                                trackColor = p.border,
                                            )
                                            OutlinedButton(
                                                onClick = onCancelDownloadUpdate,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, p.border),
                                                modifier = Modifier.fillMaxWidth().height(38.dp),
                                            ) {
                                                Text(labels.updateCancelBtn, color = p.error, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                        SelaUpdateState.READY_TO_INSTALL -> {
                                            Button(
                                                onClick = onInstallUpdate,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = p.success),
                                                modifier = Modifier.fillMaxWidth().height(40.dp),
                                            ) {
                                                Text(labels.updateInstallBtn, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                        }

                        if (scrollState.canScrollForward) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(p.surface)
                                    .border(1.dp, p.border, CircleShape)
                                    .clickable {
                                        scope.launch {
                                            scrollState.animateScrollTo((scrollState.value + 220).coerceAtMost(scrollState.maxValue))
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_expand_more_24dp),
                                    contentDescription = null,
                                    tint = p.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelaLanguageSheet(
    visible: Boolean,
    languages: List<SelaLanguageOption>,
    selectedLanguageCode: String,
    title: String = "زبان برنامه",
    comingSoonLabel: String = "به‌زودی",
    onDismiss: () -> Unit,
    onSelectLanguage: (String) -> Unit,
) {
    val p = SelaThemeTokens.palette
    val screenH = LocalConfiguration.current.screenHeightDp
    val sheetHeight = (screenH * 0.62f).dp.coerceIn(360.dp, 500.dp)

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = p.surfaceSheet,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(p.border),
                        )
                    }
                    Text(
                        text = title,
                        color = p.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.divider)
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(languages, key = { it.code }) { lang ->
                            val selected = lang.code == selectedLanguageCode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected && lang.enabled) p.primaryTint else p.surfaceSoft)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected && lang.enabled) p.primary else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .alpha(if (lang.enabled) 1f else 0.45f)
                                    .clickable(enabled = lang.enabled) { onSelectLanguage(lang.code) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = lang.label,
                                    color = p.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!lang.enabled) {
                                    Text(
                                        text = comingSoonLabel,
                                        color = p.textSecondary,
                                        fontSize = 11.sp,
                                    )
                                } else if (selected) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_action_done),
                                        contentDescription = null,
                                        tint = p.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    iconRes: Int? = null,
    iconContent: (@Composable () -> Unit)? = null,
    title: String,
    subtitle: String,
    maxSubtitleLines: Int = 1,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val p = SelaThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(p.surfaceSoft),
            contentAlignment = Alignment.Center,
        ) {
            if (iconContent != null) {
                iconContent()
            } else if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = p.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = p.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = p.textSecondary,
                fontSize = 12.sp,
                maxLines = maxSubtitleLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun SelaThemeGlyph(
    mode: String,
    color: Color,
    cutoutColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        when (mode) {
            "1" -> {
                val r = size.minDimension * 0.24f
                drawCircle(color = color, radius = r, center = c, style = Stroke(width = size.minDimension * 0.1f))
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val start = Offset(c.x + (r * 1.45f * cos(a)).toFloat(), c.y + (r * 1.45f * sin(a)).toFloat())
                    val end = Offset(c.x + (r * 1.9f * cos(a)).toFloat(), c.y + (r * 1.9f * sin(a)).toFloat())
                    drawLine(color, start, end, strokeWidth = size.minDimension * 0.09f, cap = StrokeCap.Round)
                }
            }
            "2" -> {
                val moonR = size.minDimension * 0.34f
                drawCircle(color = color, radius = moonR, center = c)
                drawCircle(
                    color = cutoutColor,
                    radius = moonR * 0.8f,
                    center = Offset(c.x + moonR * 0.42f, c.y - moonR * 0.22f),
                )
            }
            else -> {
                val outerR = size.minDimension * 0.36f
                val stroke = size.minDimension * 0.1f
                drawCircle(color = color, radius = outerR, center = c, style = Stroke(width = stroke))
                drawArc(
                    color = color,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(c.x - outerR, c.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                )
            }
        }
    }
}

@Composable
private fun InlineRadioItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val p = SelaThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) p.primaryTint else p.surfaceSoft)
            .border(1.dp, if (selected) p.primary else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = p.textPrimary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_action_done),
                contentDescription = null,
                tint = p.primary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}
