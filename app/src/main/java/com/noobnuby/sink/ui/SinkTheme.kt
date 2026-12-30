package com.noobnuby.sink.ui

import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF16161A)
private val Paper = Color(0xFFF4F4F6)

/** 이미지가 주인공이라 나머지는 무채색으로 둔다. primaryContainer는 이미지 없는 카드의 색이다. */
private val Light = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE5EE),
    onPrimaryContainer = Ink,
    inversePrimary = Color.White,
    secondary = Color(0xFF5F5F67),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E3E8),
    onSecondaryContainer = Ink,
    tertiary = Ink,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDFE5EE),
    onTertiaryContainer = Ink,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE3E3E8),
    onSurfaceVariant = Color(0xFF5F5F67),
    surfaceTint = Ink,
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
    outline = Color(0xFF77777F),
    outlineVariant = Color(0xFFE3E3E8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEFEFF2),
    surfaceContainer = Color(0xFFEFEFF2),
    surfaceContainerHigh = Color(0xFFEFEFF2),
    surfaceContainerHighest = Color(0xFFE3E3E8),
)
private val Dark = darkColorScheme(
    primary = Paper,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF27303D),
    onPrimaryContainer = Paper,
    inversePrimary = Color.Black,
    secondary = Color(0xFFA8A8B0),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2C2C32),
    onSecondaryContainer = Paper,
    tertiary = Paper,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF27303D),
    onTertiaryContainer = Paper,
    background = Color.Black,
    onBackground = Paper,
    surface = Color.Black,
    onSurface = Paper,
    surfaceVariant = Color(0xFF2C2C32),
    onSurfaceVariant = Color(0xFFA8A8B0),
    surfaceTint = Paper,
    inverseSurface = Paper,
    inverseOnSurface = Color.Black,
    outline = Color(0xFF8A8A92),
    outlineVariant = Color(0xFF2C2C32),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF1F1F23),
    surfaceContainer = Color(0xFF1F1F23),
    surfaceContainerHigh = Color(0xFF1F1F23),
    surfaceContainerHighest = Color(0xFF2C2C32),
)

/** 버튼식 내비게이션 바의 배경. [enableEdgeToEdge]의 기본값과 같다. */
private val LightScrim = AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)

@Composable
fun SinkTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    // 상태 표시줄과 내비게이션 바의 글자색도 기기가 아니라 고른 테마에 맞춘다.
    val activity = LocalActivity.current as? ComponentActivity
    LaunchedEffect(activity, dark) {
        activity?.enableEdgeToEdge(
            SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark },
            SystemBarStyle.auto(LightScrim, DarkScrim) { dark },
        )
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
