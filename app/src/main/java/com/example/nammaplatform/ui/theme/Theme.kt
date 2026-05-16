package com.example.nammaplatform.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = NammaYellow,
    secondary = NammaWhite,
    tertiary = NammaBlue,
    background = NammaBlack,
    surface = NammaBlue,
    onPrimary = NammaBlue,
    onSecondary = NammaBlue,
    onTertiary = NammaYellow,
    onBackground = NammaYellow,
    onSurface = NammaYellow,
)

private val LightColorScheme = lightColorScheme(
    primary = NammaBlue,
    secondary = NammaYellow,
    tertiary = NammaYellow,
    background = NammaWhite,
    surface = NammaYellow,
    onPrimary = NammaYellow,
    onSecondary = NammaBlue,
    onTertiary = NammaBlue,
    onBackground = NammaBlue,
    onSurface = NammaBlue,
)

@Composable
fun NAMMAPLATFORMTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}