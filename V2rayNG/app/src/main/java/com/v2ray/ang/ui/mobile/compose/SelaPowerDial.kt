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
        connected -> palette.success
        connecting -> palette.primary
        failed -> palette.error
        else -> palette.primary.copy(alpha = 0.25f)
    }

    val coreBg = when {
        connected -> palette.success
        failed -> palette.errorBg
        else -> palette.surface
    }

    val coreBorder = when {
        connected -> palette.success
        connecting -> palette.primary
        failed -> palette.errorBorder
        else -> palette.border
    }

    val glyphColor = when {
        connected -> Color.White
        failed -> palette.error
        else -> palette.primary
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(188.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.36f

                if (connected) {
                    val r1 = baseRadius + pulse * (size.minDimension * 0.13f)
                    drawCircle(
                        color = palette.success.copy(alpha = (1f - pulse) * 0.28f),
                        radius = r1,
                        center = center,
                    )
                    val p2 = (pulse + 0.5f) % 1f
                    val r2 = baseRadius + p2 * (size.minDimension * 0.13f)
                    drawCircle(
                        color = palette.success.copy(alpha = (1f - p2) * 0.22f),
                        radius = r2,
                        center = center,
                    )
                }

                drawCircle(
                    color = ringColor.copy(alpha = if (connected) 0.25f else 0.16f),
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

            Box(
                modifier = Modifier
                    .size(132.dp)
                    .shadow(
                        elevation = if (connected) 14.dp else 8.dp,
                        shape = CircleShape,
                        ambientColor = coreBorder,
                        spotColor = coreBorder,
                    )
                    .clip(CircleShape)
                    .background(coreBg)
                    .border(2.dp, coreBorder, CircleShape)
                    .semantics { contentDescription = buttonLabel }
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                if (failed) {
                    RetryGlyph(color = glyphColor, modifier = Modifier.size(46.dp))
                } else {
                    PowerGlyph(color = glyphColor, modifier = Modifier.size(48.dp))
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = statusText,
                color = when {
                    connected -> palette.success
                    failed -> palette.error
                    else -> palette.textPrimary
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            if (connected) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formatDialDuration(elapsedSeconds),
                        color = palette.textSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }

            if (failed && !errorHint.isNullOrBlank()) {
                Text(
                    text = errorHint,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }

            if (failed && !errorActionLabel.isNullOrBlank() && onErrorAction != null) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.primaryTint)
                        .border(1.dp, palette.primary.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onErrorAction)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = errorActionLabel,
                        color = palette.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private fun formatDialDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return if (h > 0L) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
private fun PowerGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round)
        val pad = size.minDimension * 0.12f
        val arcSize = size.minDimension - pad * 2f
        drawArc(
            color = color,
            startAngle = -52f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(arcSize, arcSize),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(size.width / 2f, size.height * 0.08f),
            end = Offset(size.width / 2f, size.height * 0.44f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun RetryGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pad = size.minDimension * 0.16f
        val arcSize = size.minDimension - pad * 2f
        drawArc(
            color = color,
            startAngle = 35f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(arcSize, arcSize),
            style = stroke,
        )
        val tipX = size.width * 0.84f
        val tipY = size.height * 0.34f
        drawLine(color, Offset(tipX, tipY), Offset(tipX - size.width * 0.18f, tipY - size.height * 0.02f), stroke.width, StrokeCap.Round)
        drawLine(color, Offset(tipX, tipY), Offset(tipX - size.width * 0.01f, tipY - size.height * 0.18f), stroke.width, StrokeCap.Round)
    }
}
