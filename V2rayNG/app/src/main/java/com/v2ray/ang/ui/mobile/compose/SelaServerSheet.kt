package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import kotlinx.coroutines.delay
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
    val pingUntested: String = "تست نشده",
    val deletedPrefix: String = "سرور حذف شد:",
    val undoDelete: String = "بازگردانی",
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
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showAddMenu by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SelaServerItem?>(null) }
    val currentOnDeleteServer by rememberUpdatedState(onDeleteServer)
    val currentPendingDelete by rememberUpdatedState(pendingDelete)

    fun commitPendingDelete() {
        val item = pendingDelete ?: return
        pendingDelete = null
        currentOnDeleteServer(item)
    }

    LaunchedEffect(pendingDelete) {
        val item = pendingDelete ?: return@LaunchedEffect
        delay(4000L)
        if (pendingDelete?.guid == item.guid) {
            pendingDelete = null
            currentOnDeleteServer(item)
        }
    }

    LaunchedEffect(visible) {
        if (!visible) {
            commitPendingDelete()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            currentPendingDelete?.let { item ->
                currentOnDeleteServer(item)
            }
        }
    }

    val visibleServers = remember(servers, pendingDelete) {
        val hiddenGuid = pendingDelete?.guid
        if (hiddenGuid == null) servers else servers.filterNot { it.guid == hiddenGuid }
    }
    val sortedServers = remember(visibleServers) {
        visibleServers.sortedWith(
            compareBy<SelaServerItem>(
                { server ->
                    when {
                        server.pingMs > 0L -> 0
                        server.pingMs == 0L -> 1
                        else -> 2
                    }
                },
                { server ->
                    if (server.pingMs > 0L) server.pingMs else Long.MAX_VALUE
                },
            ),
        )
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
                            .padding(top = 10.dp, bottom = 10.dp),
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ToolbarChip(
                            iconRes = R.drawable.ic_stopwatch_24dp,
                            label = labels.testPing,
                            enabled = visibleServers.isNotEmpty() && !isTestingPing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("server_test_ping_button"),
                            onClick = {
                                commitPendingDelete()
                                onTestPing()
                            },
                        )

                        ToolbarChip(
                            iconRes = R.drawable.ic_refresh_24dp,
                            label = labels.refresh,
                            enabled = !isRefreshing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("server_refresh_button"),
                            onClick = {
                                commitPendingDelete()
                                onRefresh()
                            },
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            ToolbarChip(
                                iconRes = R.drawable.ic_add_24dp,
                                label = labels.add,
                                enabled = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("server_add_button"),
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
                                    modifier = Modifier.testTag("add_qr_item"),
                                    onClick = { showAddMenu = false; onAddQr() },
                                )
                                DropdownMenuItem(
                                    text = { Text(labels.addClipboard, color = p.textPrimary) },
                                    leadingIcon = {
                                        Icon(painterResource(R.drawable.ic_copy), null, tint = p.primary, modifier = Modifier.size(20.dp))
                                    },
                                    modifier = Modifier.testTag("add_clipboard_item"),
                                    onClick = { showAddMenu = false; onAddClipboard() },
                                )
                                DropdownMenuItem(
                                    text = { Text(labels.addFile, color = p.textPrimary) },
                                    leadingIcon = {
                                        Icon(painterResource(R.drawable.ic_file_24dp), null, tint = p.primary, modifier = Modifier.size(20.dp))
                                    },
                                    modifier = Modifier.testTag("add_file_item"),
                                    onClick = { showAddMenu = false; onAddFile() },
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = p.divider)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        if (visibleServers.isEmpty()) {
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
                                    SignalBarsGlyph(pingMs = 0L, modifier = Modifier.size(26.dp))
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
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    top = 12.dp,
                                    end = 16.dp,
                                    bottom = if (pendingDelete != null) 76.dp else 28.dp,
                                ),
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
                                            .testTag("auto_server_row")
                                            .clickable {
                                                commitPendingDelete()
                                                onSelectAuto()
                                            }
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

                                items(sortedServers, key = { it.guid }) { server ->
                                    val isSelected = !autoSelected && selectedServerId == server.guid
                                    val isLocked = inUseServerId == server.guid
                                    val pingColor = when {
                                        server.pingMs == 0L -> p.textSecondary
                                        server.pingMs in 1..250 -> p.success
                                        server.pingMs in 251..600 -> p.warning
                                        else -> p.error
                                    }
                                    val pingLabel = when {
                                        server.pingMs > 0L -> "${server.pingMs} ms"
                                        server.pingMs == 0L -> labels.pingUntested
                                        else -> labels.pingTimeout
                                    }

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
                                            .clickable {
                                                commitPendingDelete()
                                                onSelectServer(server)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(p.surface),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            SignalBarsGlyph(
                                                pingMs = server.pingMs,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = server.title,
                                                color = p.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                textAlign = TextAlign.Start,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides if (server.pingMs > 0L) LayoutDirection.Ltr else LocalLayoutDirection.current
                                            ) {
                                                Text(
                                                    text = pingLabel,
                                                    color = pingColor,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            }
                                        }
                                        if (server.isDeletable) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .alpha(if (isLocked) 0.3f else 0.72f)
                                                    .clickable {
                                                        if (isLocked) {
                                                            onLockedDeleteAttempt()
                                                        } else {
                                                            commitPendingDelete()
                                                            pendingDelete = server
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_delete_24dp),
                                                    contentDescription = "حذف",
                                                    tint = p.textSecondary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Spacer(Modifier.width(6.dp))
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

                        if (listState.canScrollForward && pendingDelete == null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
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

                        androidx.compose.animation.AnimatedVisibility(
                            visible = pendingDelete != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            val deletedItem = pendingDelete
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(p.surface)
                                    .border(1.dp, p.border, RoundedCornerShape(14.dp))
                                    .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${labels.deletedPrefix} ${deletedItem?.title.orEmpty()}",
                                    color = p.textPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("undo_delete_server_button")
                                        .clickable { pendingDelete = null }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = labels.undoDelete,
                                        color = p.primary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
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
            .minimumInteractiveComponentSize()
            .height(40.dp)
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
private fun SignalBarsGlyph(
    pingMs: Long,
    modifier: Modifier = Modifier,
) {
    val p = SelaThemeTokens.palette
    val activeBars = when {
        pingMs <= 0L -> 0
        pingMs <= 250L -> 3
        pingMs <= 600L -> 2
        else -> 1
    }
    val activeColor = when {
        pingMs == 0L -> p.textSecondary
        pingMs < 0L -> p.error
        pingMs <= 250L -> p.success
        pingMs <= 600L -> p.warning
        else -> p.error
    }
    val inactiveColor = (if (pingMs < 0L) p.error else p.textSecondary).copy(alpha = 0.25f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.2f
        val gap = w * 0.116f
        val startX = (w - (barW * 3f + gap * 2f)) / 2f
        val bottomY = h * 0.916f
        val corner = CornerRadius(barW * 0.33f, barW * 0.33f)

        val h1 = h * 0.36f
        val h2 = h * 0.58f
        val h3 = h * 0.83f

        drawRoundRect(
            color = if (activeBars >= 1) activeColor else inactiveColor,
            topLeft = Offset(startX, bottomY - h1),
            size = Size(barW, h1),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = if (activeBars >= 2) activeColor else inactiveColor,
            topLeft = Offset(startX + barW + gap, bottomY - h2),
            size = Size(barW, h2),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = if (activeBars >= 3) activeColor else inactiveColor,
            topLeft = Offset(startX + (barW + gap) * 2f, bottomY - h3),
            size = Size(barW, h3),
            cornerRadius = corner,
        )
    }
}
