package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

enum class SelaDialState {
    READY,
    CONNECTING,
    CONNECTED,
    ERROR,
}

@Composable
fun SelaPowerDial(
    state: SelaDialState,
    elapsedSeconds: Long,
    statusText: String,
    buttonLabel: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    errorHint: String? = null,
    errorActionLabel: String? = null,
    onErrorAction: (() -> Unit)? = null,
) {
    val palette = SelaThemeTokens.palette
    val connected = state == SelaDialState.CONNECTED
    val connecting = state == SelaDialState.CONNECTING
    val failed = state ==
