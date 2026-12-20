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
    val failed = state == SelaDialState.ERROR

    val transition = rememberInfiniteTransition(label = "selaDial")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )

    val ringColor = when {
        connected -> palette.primary
        connecting -> palette.primary
        failed -> palette.error
        else -> palette.primary.copy(alpha = 0.24f)
    }

    val coreBg = when {
        connected -> palette.primary
        else -> palette.surface
    }

    val coreBorder = when {
        connected -> Color(0xFF3D6BFF)
        connecting -> palette.primary.copy(alpha = 0.8f)
        failed -> palette.error
        else -> palette.primary
    }

    val glyphColor = when {
        connected -> Color.White
        failed -> palette.error
        else -> palette.primary
    }

    val statusColor = when {
        connected -> palette.success
        failed -> palette.error
        else -> palette.textPrimary
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Status dot + label ABOVE the power dial
        Row(
            modifier = Modifier.heightIn(min = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (connected || connecting || failed) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                connected -> palette.success
                                failed -> palette.error
                                else -> palette.primary
                            }
                        ),
                )
            }
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }

        // Concentric power dial
        Box(
            modifier = Modifier.size(216.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.36f

                if (connected) {
                    val r1 = baseRadius + pulse * (size.minDimension * 0.13f)
                    drawCircle(
                        color = palette.primary.copy(alpha = (1f - pulse) * 0.24f),
                        radius = r1,
                        center = center,
                    )
                    val p2 = (pulse + 0.5f) % 1f
                    val r2 = baseRadius + p2 * (size.minDimension * 0.13f)
                    drawCircle(
                        color = palette.primary.copy(alpha = (1f - p2) * 0.18f),
                        radius = r2,
                        center = center,
                    )
                }

                drawCircle(
                    color = ringColor.copy(alpha = if (connected) 0.28f else 0.18f),
                    radius = baseRadius + 10.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )

                if (connecting) {
                    val arcSize = (baseRadius + 10.dp.toPx()) * 2f
                    drawArc(
                        color = palette.primary,
                        startAngle = sweepAngle,
                        sweepAngle = 92f,
                        useCenter = false,
                        topLeft = Offset(center.x - arcSize / 2f, center.y - arcSize / 2f),
                        size = Size(arcSize, arcSize),
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .size(148.dp)
                    .shadow(
                        elevation = if (connected) 14.dp else 8.dp,
                        shape = CircleShape,
                        ambientColor = coreBorder,
                        spotColor = coreBorder,
                    )
                    .clip(CircleShape)
                    .background(coreBg)
                    .border(3.5.dp, coreBorder, CircleShape)
                    .semantics { contentDescription = buttonLabel }
                    .clickable(onClick = onToggle),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                if (failed) {
                    RetryGlyph(color = glyphColor, modifier = Modifier.size(40.dp))
                } else {
                    PowerGlyph(color = glyphColor, modifier = Modifier.size(42.dp))
                }
                Text(
                    text = buttonLabel,
                    color = glyphColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        // Steady LTR tabular duration timer BELOW the dial
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = formatDialDuration(elapsedSeconds),
                color = when {
                    connected -> palette.textPrimary
                    failed -> palette.error.copy(alpha = 0.85f)
                    else -> palette.textSecondary
                },
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }

        // Steady-height context area under timer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (failed && !errorHint.isNullOrBlank()) {
                Text(
                    text = errorHint,
                    color = palette.error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    text
