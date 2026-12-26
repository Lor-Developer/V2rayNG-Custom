package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun SelaLogo(
    modifier: Modifier = Modifier,
    containerSize: Dp = 40.dp,
    cornerRadius: Dp = 12.dp,
) {
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2563EB),
                        Color(0xFF1D4ED8),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / 72f
            val sy = size.height / 72f
            val r = CornerRadius(4f * sx, 4f * sy)

            drawRoundRect(
                color = Color(0xFFE6F8FAFC),
                topLeft = Offset(11f * sx, 39f * sy),
                size = Size(12f * sx, 21f * sy),
                cornerRadius = r,
            )
            drawRoundRect(
                color = Color(0xFFF2F8FAFC),
                topLeft = Offset(29f * sx, 25.5f * sy),
                size = Size(12f * sx, 34.5f * sy),
                cornerRadius = r,
            )
            drawRoundRect(
                color = Color(0xFFF8FAFC),
                topLeft = Offset(47f * sx, 12f * sy),
                size = Size(12f * sx, 48f * sy),
                cornerRadius = r,
            )
        }
    }
}
