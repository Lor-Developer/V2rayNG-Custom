package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.v2ray.ang.R

enum class SelaPerAppMode {
    BYPASS,
    INCLUDE,
}

data class SelaAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap? = null,
)

data class SelaPerAppSheetLabels(
    val title: String = "تفکیک برنامه‌ها",
    val enableTitle: String = "فعال‌سازی تفکیک برنامه‌ها",
    val bypassMode: String = "عبور بدون وی‌پی‌ان",
    val includeMode: String = "فقط برنامه‌های انتخاب‌شده",
    val bypassHint: String = "برنامه‌های انتخاب‌شده مستقیم و بدون وی‌پی‌ان متصل می‌شوند.",
    val includeHint: String = "تنها برنامه‌های انتخاب‌شده از وی‌پی‌ان عبور می‌کنند.",
    val emptyIncludeWarning: String = "هیچ برنامه‌ای انتخاب نشده است؛ در این حالت ترافیک از وی‌پی‌ان عبور نمی‌کند.",
    val searchHint: String = "جستجوی نام برنامه...",
    val emptySearch: String = "برنامه‌ای پیدا نشد",
    val selectedSuffix: String = "برنامه انتخاب شده",
    val clearAll: String = "پاک کردن همه",
    val confirm: String = "تایید",
)

@Composable
fun SelaPerAppSheet(
    visible: Boolean,
    enabled: Boolean,
    mode: SelaPerAppMode,
    apps: List<SelaAppEntry>,
    selectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onChangeMode: (SelaPerAppMode) -> Unit,
    onToggleApp: (String) -> Unit,
    onClearAll: () -> Unit,
    onConfirm: () -> Unit,
    labels: SelaPerAppSheetLabels = SelaPerAppSheetLabels(),
) {
    val p = SelaThemeTokens.palette
    val screenH = LocalConfiguration.current.screenHeightDp
    val sheetHeight = (screenH * 0.68f).dp.coerceIn(430.dp, 540.dp)
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) }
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
                    // Pinned header: title + close button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = labels.title,
                            color = p.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.surfaceSoft)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            PerAppCloseGlyph(color = p.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = p.divider)

                    // Scrollable middle (controls + app list)
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Enable switch row
                        item(key = "per_app_enable") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(p.surfaceSoft)
                                    .clickable { onToggleEnabled(!enabled) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = labels.enableTitle,
                                    color = p.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = onToggleEnabled,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = p.primary,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = p.switchOff,
                                        uncheckedBorderColor = Color.Transparent,
                                    ),
                                )
                            }
                        }

                        // Mode switcher + hint
                        item(key = "per_app_mode") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (enabled) 1f else 0.5f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(p.surfaceSoft)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    ModeTab(
                                        label = labels.bypassMode,
                                        selected = mode == SelaPerAppMode.BYPASS,
                                        enabled = enabled,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onChangeMode(SelaPerAppMode.BYPASS) },
                                    )
                                    ModeTab(
                                        label = labels.includeMode,
                                        selected = mode == SelaPerAppMode.INCLUDE,
                                        enabled = enabled,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onChangeMode(SelaPerAppMode.INCLUDE) },
                                    )
                                }
                                Text(
                                    text = if (mode == SelaPerAppMode.BYPASS) labels.bypassHint else labels.includeHint,
                                    color = p.textSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                        }

                        // Empty-include amber warning
                        if (enabled && mode == SelaPerAppMode.INCLUDE && selectedPackages.isEmpty()) {
                            item(key = "per_app_empty_warning") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(p.warningBg)
                                        .border(1.dp, p.warningBorder, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = labels.emptyIncludeWarning,
                                        color = p.warning,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        // Search bar
                        item(key = "per_app_search") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.surfaceSoft)
                                    .border(1.dp, p.border, RoundedCornerShape(12.dp))
                                    .alpha(if (enabled) 1f else 0.5f)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_search_24dp),
                                    contentDescription = null,
                                    tint = p.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (query.isEmpty()) {
                                        Text(labels.searchHint, color = p.textSecondary, fontSize = 13.sp)
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        enabled = enabled,
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                        cursorBrush = SolidColor(p.primary),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        // App list or empty search state
                        if (filteredApps.isEmpty()) {
                            item(key = "per_app_no_results") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(labels.emptySearch, color = p.textSecondary, fontSize = 13.sp)
                                }
                            }
                        } else {
                            items(filteredApps, key = { it.packageName }) { app ->
                                val isChecked = selectedPackages.contains(app.packageName)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isChecked && enabled) p.primaryTint else p.surfaceSoft)
                                        .alpha(if (enabled) 1f else 0.5f)
                                        .clickable(enabled = enabled) { onToggleApp(app.packageName) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(9.dp)),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(p.surface),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = app.label.take(1),
                                                color = p.primary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = app.label,
                                        color = p.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (isChecked) p.primary else Color.Transparent)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isChecked) p.primary else p.border,
                                                shape = RoundedCornerShape(7.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isChecked) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_action_done),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = p.divider)

                    // Pinned footer: count + clear all + confirm
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedPackages.size} ${labels.selectedSuffix}",
                                color = p.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = labels.clearAll,
                                color = if (selectedPackages.isNotEmpty() && enabled) p.textSecondary else p.border,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = selectedPackages.isNotEmpty() && enabled, onClick = onClearAll)
                                    .padding(vertical = 2.dp),
                            )
                        }
                        Button(
                            onClick = onConfirm,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = labels.confirm,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val p = SelaThemeTokens.palette
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) p.surface else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) p.primary else p.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PerAppCloseGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.minDimension * 0.14f
        val pad = size.minDimension * 0.18f
        drawLine(color, Offset(pad, pad), Offset(size.width - pad, size.height - pad), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(color, Offset(size.width - pad, pad), Offset(pad, size.height - pad), strokeWidth = w, cap = StrokeCap.Round)
    }
}
