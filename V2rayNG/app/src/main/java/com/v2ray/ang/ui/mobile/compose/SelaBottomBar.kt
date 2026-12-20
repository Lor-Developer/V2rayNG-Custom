package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.v2ray.ang.R
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SelaBottomBar(
    serverTitle: String,
    subtitle: String,
    pingMs: Long?,
    pingFailedLabel: String,
    settingsDescription: String,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenServers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SelaThemeTokens.palette

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(20.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.primaryTint)
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_settings_24dp),
                contentDescription = settingsDescription,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceSoft)
                .clickable(onClick = onToggleTheme),
            contentAlignment = Alignment.Center,
        ) {
            BarThemeGlyph(
                isDark = isDark,
                color = palette.accent,
                cutoutColor = palette.surfaceSoft,
                modifier = Modifier.size(19.dp),
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(palette.border),
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenServers)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = serverTitle,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (pingMs != null && pingMs != 0L) {
                    if (pingMs < 0L) {
                        Text(
                            text = pingFailedLabel,
                            color = palette.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        val pingColor = when {
                            pingMs <= 250L -> palette.success
                            pingMs <= 600L -> palette.warning
                            else -> palette.error
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "$pingMs ms",
                                color = pingColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more_24dp),
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(180f),
                )
            }
        }
    }
}

@Composable
private fun BarThemeGlyph(
    isDark: Boolean,
    color: Color,
    cutoutColor: Color,
    modifier: Modifier = Modifier,
) {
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
