package com.example.shalatku.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */

/** Light color scheme built from UII's official blue/gold/gray brand palette. */
private val LightColors = lightColorScheme(
    primary = UiiBlue,
    onPrimary = Color.White,
    primaryContainer = UiiBlueContainerLight,
    onPrimaryContainer = UiiBlue,
    secondary = UiiGray,
    onSecondary = Color.White,
    secondaryContainer = UiiGrayContainerLight,
    onSecondaryContainer = UiiGray,
    tertiary = UiiGold,
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = UiiGoldContainerLight,
    onTertiaryContainer = Color(0xFF261A00),
)

/** Dark color scheme built from UII's official blue/gold/gray brand palette. */
private val DarkColors = darkColorScheme(
    primary = UiiBlueLight,
    onPrimary = Color(0xFF002C71),
    primaryContainer = UiiBlueContainerDark,
    onPrimaryContainer = UiiBlueContainerLight,
    secondary = Color(0xFFC6C6C6),
    onSecondary = Color(0xFF2E2E2E),
    secondaryContainer = UiiGrayContainerDark,
    onSecondaryContainer = UiiGrayContainerLight,
    tertiary = UiiGold,
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = UiiGoldContainerDark,
    onTertiaryContainer = UiiGoldContainerLight,
)

/**
 * App-wide Material theme wrapper. Picks a color scheme based on [darkTheme] and,
 * optionally, Android 12+ dynamic (wallpaper-derived) colors, then applies [Typography].
 * @param darkTheme whether to use the dark palette; defaults to the system setting.
 * @param dynamicColor whether to prefer Android 12+ dynamic color over the app palette.
 * @param content the composable tree to render inside this theme.
 */
@Composable
fun ShalatkuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off on purpose: on Android 12+ dynamic colour would replace UII's brand blue/gold
    // with wallpaper-derived colours.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
