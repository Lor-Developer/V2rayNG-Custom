package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class SelaPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceSheet: Color,
    val surfaceSoft: Color,
    val surfaceHover: Color,
    val primary: Color,
    val primaryPressed: Color,
    val primaryTint: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val divider: Color,
    val success: Color,
    val warning: Color,
    val warningBg: Color,
    val warningBorder: Color,
    val error: Color,
    val errorBg: Color,
    val errorBorder: Color,
    val switchOff: Color,
    val scrim: Color,
)

private val LightSelaPalette = SelaPalette(
    isDark = false,
    bgTop = Color(0xFFF4F7FC),
    bgBottom = Color(0xFFF4F7FC),
    surface = Color(0xFFFFFFFF),
    surfaceSheet = Color(0xFFFFFFFF),
    surfaceSoft = Color(0xFFEEF3FC),
    surfaceHover = Color(0xFFE7EEF9),
    primary = Color(0xFF2451E6),
    primaryPressed = Color(0xFF1E47D1),
    primaryTint = Color(0x142451E6),
    accent = Color(0xFF2451E6),
    textPrimary = Color(0xFF2451E6),
    textSecondary = Color(0xFF5B7BE8),
    border = Color(0xFFE2E8F0),
    divider = Color(0xFFF1F5F9),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    warningBg = Color(0xFFFFFBEB),
    warningBorder = Color(0xFFFDE68A),
    error = Color(0xFFE11D48),
    errorBg = Color(0xFFFFF1F2),
    errorBorder = Color(0xFFFECDD3),
    switchOff = Color(0xFFCBD5E1),
    scrim = Color(0x73020617),
)

private val DarkSelaPalette = SelaPalette(
    isDark = true,
    bgTop = Color(0xFF14254D),
    bgBottom = Color(0xFF0F1C3B),
    surface = Color(0xFF182B57),
    surfaceSheet = Color(0xFF162750),
    surfaceSoft = Color(0xFF101F42),
    surfaceHover = Color(0xFF1E356B),
    primary = Color(0xFF2451E6),
    primaryPressed = Color(0xFF1E47D1),
    primaryTint = Color(0x294D7CFF),
    accent = Color(0xFF9BB8FF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFA6BAE4),
    border = Color(0x388AACFF),
    divider = Color(0x268AACFF),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    warningBg = Color(0x1FF59E0B),
    warningBorder = Color(0x40FBBF24),
    error = Color(0xFFFB7185),
    errorBg = Color(0x1FF43F5E),
    errorBorder = Color(0x40FB7185),
    switchOff = Color(0xFF475569),
    scrim = Color(0x80020617),
)

private val LocalSelaPalette = staticCompositionLocalOf { LightSelaPalette }

object SelaThemeTokens {
    val palette: SelaPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalSelaPalette.current
}

private val LightColor = lightColorScheme(
    primary = Color(0xFF2451E6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEEF3FC),
    onPrimaryContainer = Color(0xFF2451E6),
    secondary = Color(0xFF5B7BE8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7EEF9),
    onSecondaryContainer = Color(0xFF1B3168),
    tertiary = Color(0xFF059669),
    onTertiary = Color(0xFFFFFFFF),
    error = Color(0xFFE11D48),
    errorContainer = Color(0xFFFFF1F2),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF9F1239),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF1B3168),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2451E6),
    surfaceVariant = Color(0xFFEEF3FC),
    onSurfaceVariant = Color(0xFF5B7BE8),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = Color(0xFFEEF3FC),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE7EEF9),
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFF4D7CFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1E356B),
    onPrimaryContainer = Color(0xFF9BB8FF),
    secondary = Color(0xFFA6BAE4),
    onSecondary = Color(0xFF0F1C3B),
    secondaryContainer = Color(0xFF182B57),
    onSecondaryContainer = Color(0xFFF8FAFC),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF064E3B),
    error = Color(0xFFFB7185),
    errorContainer = Color(0x33F43F5E),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFFFFE4E6),
    background = Color(0xFF0F1C3B),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF162750),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF101F42),
    onSurfaceVariant = Color(0xFFA6BAE4),
    outline = Color(0x408AACFF),
    outlineVariant = Color(0x268AACFF),
    surfaceContainerLowest = Color(0xFF0F1C3B),
    surfaceContainerLow = Color(0xFF101F42),
    surfaceContainer = Color(0xFF162750),
    surfaceContainerHigh = Color(0xFF182B57),
    surfaceContainerHighest = Color(0xFF1E356B),
)

val colorPing = Color(0xFF059669)
val colorPingRed = Color(0xFFE11D48)
val colorConfigType = Color(0xFF2451E6)
val colorFabActive = Color(0xFF2451E6)
val colorFabInactiveLight = Color(0xFF5B7BE8)
val colorFabInactiveDark = Color(0xFF4D7CFF)
val dividerColorLight = Color(0xFFF1F5F9)
val dividerColorDark = Color(0x268AACFF)

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return when (mode) {
        "1" -> false
        "2" -> true
        else -> isSystemInDarkTheme()
    }
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    val dynamicColor by ThemeManager.dynamicColorEnabled.collectAsState()
    val context = LocalContext.current
    val selaPalette = if (darkTheme) DarkSelaPalette else LightSelaPalette
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColor
        else -> LightColor
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalSelaPalette provides selaPalette,
        LocalAppNotification provides AppNotificationManager,
    ) {
        MaterialTheme(
            colorScheme = colorScheme
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNotificationBridge()
                content()
            }
        }
    }
}
