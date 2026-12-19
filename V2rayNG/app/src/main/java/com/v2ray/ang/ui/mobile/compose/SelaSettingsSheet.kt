package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.*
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
)

data class SelaSettingsSheetLabels(
    val routingTitle: String = "مسیر اتصال",
    val routingForeignOnly: String = "سایت‌های خارجی",
    val routingAllSites: String = "همه سایت‌ها",
    val routingExpandedHint: String = "ترافیک سایت‌های داخلی بدون وی‌پی‌ان عبور می‌کند.",
    val languageTitle: String = "زبان برنامه",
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
    isDark: Boolean,
    routingMode: SelaRoutingMode,
    selectedLanguageCode: String,
    languages: List<SelaLanguageOption>,
    perAppSummary: String,
    autoConnectEnabled: Boolean,
    appVersionName: String,
    updateState: SelaUpdateState,
    updateVersionName: String?,
    updateProgress: Float,
    onDismiss: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectRouting: (SelaRoutingMode) -> Unit,
    onSelectLanguage: (String) -> Unit,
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
    val sheetHeight = (screenH * 0.68f).dp.coerceIn(430.dp, 540.dp)
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var routingExpanded by remember { mutableStateOf(false) }
    var languageExpanded by remember { mutableStateOf(false) }

    val routingSubtitle = when (routingMode) {
        SelaRoutingMode.BYPASS_DOMESTIC -> labels.routingForeignOnly
        SelaRoutingMode.GLOBAL -> labels.routingAllSites
    }
    val selectedLangLabel = languages.firstOrNull { it.code == selectedLanguageCode }?.label
        ?: languages.firstOrNull()?.label.orEmpty()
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
                    // Header: theme toggle on start, handle centered, close on end
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.surfaceSoft)
                                .clickable(onClick = onToggleTheme),
                            contentAlignment = Alignment.Center,
                        ) {
                            ThemeGlyph(isDark = isDark, color = p.primary, modifier = Modifier.size(17.dp))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(p.border),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.surfaceSoft)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            SheetCloseGlyph(color = p.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = p.divider)

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                                        onClick = { onSelectRouting(SelaRoutingMode.BYPASS_DOMESTIC) },
                                    )
                                    InlineRadioItem(
                                        label = labels.routingAllSites,
                                        selected = routingMode == SelaRoutingMode.GLOBAL,
                                        onClick = { onSelectRouting(SelaRoutingMode.GLOBAL) },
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

                            // 2. Language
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
                                            .rotate(if (languageExpanded) 180f else 0f),
                                    )
                                },
                                onClick = { languageExpanded = !languageExpanded },
                            )
                            AnimatedVisibility(visible = languageExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 48.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    languages.forEach { lang ->
                                        InlineRadioItem(
                                            label = lang.label,
                                            selected = lang.code == selectedLanguageCode,
                                            onClick = { onSelectLanguage(lang.code) },
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = p.divider)

                            // 3. Per-app proxy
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

                            // 4. Support & channel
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

                            // 5. Auto-connect on launch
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

                            // 6. Check for updates (entire row clickable)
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

                            Spacer(Modifier.height(20.dp))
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
private fun SettingsRow(
    iconRes: Int,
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
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = p.primary,
                modifier = Modifier.size(19.dp),
            )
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

@Composable
private fun ThemeGlyph(isDark: Boolean, color: Color, modifier: Modifier = Modifier) {
    val cutoutColor = SelaThemeTokens.palette.surfaceSoft
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.24f
        if (isDark) {
            drawCircle(color = color, radius = r, center = c, style = Stroke(width = size.minDimension * 0.1f))
            for (i in 0 until 8) {
                val a = Math.toRadians((i * 45).toDouble())
                val start = Offset(c.x + (r * 1.45f * cos(a)).toFloat(), c.y + (r * 1.45f * sin(a)).toFloat())
                val end = Offset(c.x + (r * 1.9f * cos(a)).toFloat(), c.y + (r * 1.9f * sin(a)).toFloat())
                drawLine(color, start, end, strokeWidth = size.minDimension * 0.09f, cap = StrokeCap.Round)
            }
        } else {
            val moonR = size.minDimension * 0.34f
            drawCircle(color = color, radius = moonR, center = c)
            drawCircle(
                color = cutoutColor,
                radius = moonR * 0.8f,
                center = Offset(c.x + moonR * 0.42f, c.y - moonR * 0.22f),
            )
        }
    }
}

@Composable
private fun SheetCloseGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.minDimension * 0.14f
        val pad = size.minDimension * 0.18f
        drawLine(color, Offset(pad, pad), Offset(size.width - pad, size.height - pad), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(color, Offset(size.width - pad, pad), Offset(pad, size.height - pad), strokeWidth = w, cap = StrokeCap.Round)
    }
}
