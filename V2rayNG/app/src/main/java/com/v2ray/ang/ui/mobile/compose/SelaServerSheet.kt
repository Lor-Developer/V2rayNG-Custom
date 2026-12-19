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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.v2ray.ang.R
import kotlinx.coroutines.launch

data class SelaServerItem(
    val guid: String,
    val title: String,
    val pingMs: Long,
    val isDeletable: Boolean = false,
)

data class SelaServerSheetLabels(
    val add: String = "افزودن",
    val addQr: String = "اسکن کد کیوآر",
    val addClipboard: String = "وارد کردن از کلیپ‌بورد",
    val addFile: String = "انتخاب از فایل",
    val refresh: String = "به‌روزرسانی",
    val testPing: String = "تست پینگ",
    val autoServerTitle: String = "انتخاب خودکار",
    val autoServerSubtitle: String = "سریع‌ترین سرور در دسترس",
    val emptyTitle: String = "سروری در دسترس نیست",
    val emptyHint: String = "از دکمه افزودن یا به‌روزرسانی بالا استفاده کنید.",
    val allFailedTitle: String = "همه‌ی سرورها پاسخ نمی‌دهند",
    val allFailedHint: String = "اینترنت را بررسی کنید، دکمه به‌روزرسانی را بزنید یا سرور جدید اضافه کنید.",
    val pingTimeout: String = "ناموفق",
)

@Composable
fun SelaServerSheet(
    visible: Boolean,
    servers: List<SelaServerItem>,
    selectedServerId: String?,
    autoSelected: Boolean,
    inUseServerId: String?,
    allUnreachable: Boolean,
    isRefreshing: Boolean,
    isTestingPing: Boolean,
    onDismiss: () -> Unit,
    onSelectAuto: () -> Unit,
    onSelectServer: (SelaServerItem) -> Unit,
    onDeleteServer: (SelaServerItem) -> Unit,
    onLockedDeleteAttempt: () -> Unit,
    onAddQr: () -> Unit,
    onAddClipboard: () -> Unit,
    onAddFile: () -> Unit,
    onRefresh: () -> Unit,
    onTestPing: () -> Unit,
    labels: SelaServerSheetLabels = SelaServerSheetLabels(),
) {
    val p = SelaThemeTokens.palette
    val screenH = LocalConfiguration.current.screenHeightDp
    val sheetHeight = (screenH * 0.68f).dp.coerceIn(430.dp, 540.dp)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showAddMenu by remember { mutableStateOf(false) }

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
                    // Header: drag handle + close button only
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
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
                            CloseGlyph(color = p.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Always-pinned toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            ToolbarChip(
                                iconRes = R.drawable.ic_add_24dp,
                                label = labels.add,
                                enabled = true,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { showAddMenu = true },
                            )
                            DropdownMenu(
                                expanded = showAddMenu,
                                onDismissRequest = { showAddMenu = false },
                                containerColor = p.surface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(labels.addQr, color = p.textPrimary) },
                                    leadingIcon = {
                                        Icon(painterResource(R.drawable.ic_scan_24dp), null, tint = p.primary, modifier = Modifier.size(20.dp))
                                    },
                                    onClick = { showAddMenu = false; onAddQr() },
                                )
                                DropdownMenuItem(
                                    text = { Text(labels.addClipboard, color = p.textPrimary) },
                                    leadingIcon = {
                                        Icon(painterResource(R.drawable.ic_copy), null, tint = p.primary, modifier = Modifier.size(20.dp))
                                    },
                                    onClick = { showAddMenu = false; onAddClipboard() },
                                )
                                DropdownMenuItem(
                                    text = { Text(labels.addFile, color = p.textPrimary) },
                                    leadingIcon = {
                                        Icon(painterResource(R.drawable.ic_file_24dp), null, tint = p.primary, modifier = Modifier.size(20.dp))
                                    },
                                    onClick = { showAddMenu = false; onAddFile() },
                                )
                            }
                        }

                        ToolbarChip(
                            iconRes = R.drawable.ic_refresh_24dp,
                            label = labels.refresh,
                            enabled = !isRefreshing,
                            modifier = Modifier.weight(1f),
                            onClick = onRefresh,
                        )

                        ToolbarChip(
                            iconRes = R.drawable.ic_stopwatch_24dp,
                            label = labels.testPing,
                            enabled = servers.isNotEmpty() && !isTestingPing,
                            modifier = Modifier.weight(1f),
                            onClick = onTestPing,
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = p.divider)

                    // Scrollable server list area
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (servers.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 32.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(p.surfaceSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ServerGlyph(color = p.textSecondary, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = labels.emptyTitle,
                                    color = p.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = labels.emptyHint,
                                    color = p.textSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                if (allUnreachable) {
                                    item(key = "all_failed_banner") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(p.errorBg)
                                                .border(1.dp, p.errorBorder, RoundedCornerShape(14.dp))
                                                .padding(12.dp),
                                        ) {
                                            Text(
                                                text = labels.allFailedTitle,
                                                color = p.error,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = labels.allFailedHint,
                                                color = p.textSecondary,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    }
                                }

                                item(key = "auto_server_row") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (autoSelected) p.primaryTint else p.surfaceSoft)
                                            .border(
                                                width = 1.dp,
                                                color = if (autoSelected) p.primary else Color.Transparent,
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                            .clickable(onClick = onSelectAuto)
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(p.primary.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_stopwatch_24dp),
                                                contentDescription = null,
                                                tint = p.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = labels.autoServerTitle,
                                                color = p.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = labels.autoServerSubtitle,
                                                color = p.textSecondary,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (autoSelected) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_action_done),
                                                contentDescription = null,
                                                tint = p.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }

                                items(servers, key = { it.guid }) { server ->
                                    val isSelected = !autoSelected && selectedServerId == server.guid
                                    val isLocked = inUseServerId == server.guid
                                    val pingColor = when {
                                        server.pingMs in 1..50 -> p.success
                                        server.pingMs in 51..85 -> p.warning
                                        else -> p.error
                                    }
                                    val pingLabel = if (server.pingMs > 0) "${server.pingMs} ms" else labels.pingTimeout

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isSelected) p.primaryTint else p.surfaceSoft)
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) p.primary else Color.Transparent,
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                            .clickable { onSelectServer(server) }
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(p.surface),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            ServerGlyph(color = p.textSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = server.title,
                                                color = p.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = pingLabel,
                                                color = pingColor,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                        if (server.isDeletable) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .alpha(if (isLocked) 0.38f else 1f)
                                                    .clickable {
                                                        if (isLocked) onLockedDeleteAttempt()
                                                        else onDeleteServer(server)
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_delete_24dp),
                                                    contentDescription = null,
                                                    tint = p.error,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                painter = painterResource(R.drawable.ic_action_done),
                                                contentDescription = null,
                                                tint = p.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Flat floating scroll cue
                        if (listState.canScrollForward) {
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
                                            val next = (listState.firstVisibleItemIndex + 3)
                                                .coerceAtMost((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
                                            listState.animateScrollToItem(next)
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
private fun ToolbarChip(
    iconRes: Int,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val p = SelaThemeTokens.palette
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(p.surfaceSoft)
            .border(1.dp, p.border, RoundedCornerShape(12.dp))
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = p.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = p.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CloseGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.14f, cap = StrokeCap.Round)
        val pad = size.minDimension * 0.18f
        drawLine(color, Offset(pad, pad), Offset(size.width - pad, size.height - pad), strokeWidth = stroke.width, cap = stroke.cap)
        drawLine(color, Offset(size.width - pad, pad), Offset(pad, size.height - pad), strokeWidth = stroke.width, cap = stroke.cap)
    }
}

@Composable
private fun ServerGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = Stroke(width = size.minDimension * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val boxH = h * 0.3f
        val r = CornerRadius(w * 0.12f, w * 0.12f)
        drawRoundRect(color, Offset(w * 0.12f, h * 0.15f), Size(w * 0.76f, boxH), r, style = s)
        drawRoundRect(color, Offset(w * 0.12f, h * 0.55f), Size(w * 0.76f, boxH), r, style = s)
        drawCircle(color, radius = w * 0.05f, center = Offset(w * 0.28f, h * 0.30f))
        drawCircle(color, radius = w * 0.05f, center = Offset(w * 0.28f, h * 0.70f))
    }
}
