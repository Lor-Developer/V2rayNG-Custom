package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val disabledMode: String = "غیرفعال",
    val bypassMode: String = "عبور مستقیم",
    val includeMode: String = "فقط انتخاب‌شده‌ها",
    val disabledHint: String = "تفکیک برنامه‌ها خاموش است و تمام برنامه‌ها از وی‌پی‌ان عبور می‌کنند.",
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
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) }
    }

    val activeHint = when {
        !enabled -> labels.disabledHint
        mode == SelaPerAppMode.BYPASS -> labels.bypassHint
        else -> labels.includeHint
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        BoxWithConstraints(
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
            val sheetHeight = (maxHeight * 0.65f).coerceIn(390.dp, 540.dp)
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
                            .padding(top = 10.dp, bottom = 8.dp),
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

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "per_app_mode") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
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
                                        label = labels.disabledMode,
                                        selected = !enabled,
                                        horizontalPadding = 12,
                                        onClick = { onToggleEnabled(false) },
                                    )
                                    ModeTab(
                                        label = labels.bypassMode,
                                        selected = enabled && mode == SelaPerAppMode.BYPASS,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (!enabled) onToggleEnabled(true)
                                            onChangeMode(SelaPerAppMode.BYPASS)
                                        },
                                    )
                                    ModeTab(
                                        label = labels.includeMode,
                                        selected = enabled && mode == SelaPerAppMode.INCLUDE,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (!enabled) onToggleEnabled(true)
                                            onChangeMode(SelaPerAppMode.INCLUDE)
                                        },
                                    )
                                }
                                Text(
                                    text = activeHint,
                                    color = p.textSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                        }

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

                        item(key = "per_app_search") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.surfaceSoft)
                                    .border(1.dp, p.border, RoundedCornerShape(12.dp))
                                    .alpha(if (enabled) 1f else 0.55f)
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("per_app_search_input"),
                                    )
                                }
                            }
                        }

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
                                        .alpha(if (enabled) 1f else 0.48f)
                                        .clickable(enabled = enabled) { onToggleApp(app.packageName) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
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
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = selectedPackages.isNotEmpty() && enabled, onClick = onClearAll)
                                    .padding(vertical = 4.dp),
                            )
                        }
                        Button(
                            onClick = onConfirm,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.primary),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("per_app_confirm_button"),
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
    horizontalPadding: Int = 8,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val p = SelaThemeTokens.palette
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) p.surface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding.dp),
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
