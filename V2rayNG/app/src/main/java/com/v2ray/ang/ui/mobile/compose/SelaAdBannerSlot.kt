package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.v2ray.ang.R

@Composable
fun SelaAdBannerSlot(
    adLabel: String,
    adSizeLabel: String,
    title: String,
    hint: String,
    ctaText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SelaThemeTokens.palette
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    // روی گوشی‌های کوچک جمع‌وجور می‌ماند و روی گوشی‌های بلند تا سقف استاندارد ۲۵۰ بزرگ می‌شود
    val bannerMinHeight = (screenHeightDp - 518).coerceIn(68, 250).dp
    val isCompact = screenHeightDp < 660

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = bannerMinHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (isCompact) 10.dp else 16.dp, vertical = if (isCompact) 10.dp else 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = adLabel,
                color = palette.textSecondary,
                fontSize = if (isCompact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = adSizeLabel,
                color = palette.textSecondary,
                fontSize = if (isCompact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 40.dp else 52.dp)
                    .clip(RoundedCornerShape(if (isCompact) 12.dp else 16.dp))
                    .background(palette.surfaceSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_promotion_24dp),
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(if (isCompact) 18.dp else 24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = if (isCompact) 13.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = hint,
                    color = palette.textSecondary,
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    maxLines = if (isCompact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.primary)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ctaText,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}
