package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
            .background(Color(0xFF2451E6)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(containerSize * 0.55f)) {
            val sx = size.width / 24f
            val sy = size.height / 24f
            val r = CornerRadius(1.9f * sx, 1.9f * sy)

            drawRoundRect(
                color = Color.White,
                topLeft = Offset(4f * sx, 13f * sy),
                size = Size(3.8f * sx, 7f * sy),
                cornerRadius = r,
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(10.1f * sx, 8.5f * sy),
                size = Size(3.8f * sx, 11.5f * sy),
                cornerRadius = r,
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(16.2f * sx, 4f * sy),
                size = Size(3.8f * sx, 16f * sy),
                cornerRadius = r,
            )
        }
    }
}
