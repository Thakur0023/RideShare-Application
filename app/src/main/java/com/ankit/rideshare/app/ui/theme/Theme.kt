package com.ankit.rideshare.app.ui.theme

import androidx.compose.ui.graphics.Color
import android.os.Build
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF79E2C6), onPrimary = Color(0xFF053C33),
    primaryContainer = Color(0xFF124C40), onPrimaryContainer = Color(0xFFC2F9E6),
    background = Color(0xFF0B1E20), surface = Color(0xFF0B1E20),
    surfaceVariant = Color(0xFF1D3738), onSurfaceVariant = Color(0xFFC3D9D5),
    surfaceContainerHighest = Color(0xFF193334)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF006B59), onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F4E6), onPrimaryContainer = Color(0xFF063F34),
    background = Color(0xFFF5F9F8), surface = Color(0xFFF5F9F8),
    onSurface = Color(0xFF102E30), onBackground = Color(0xFF102E30),
    surfaceVariant = Color(0xFFE2EFEB), onSurfaceVariant = Color(0xFF405957),
    surfaceContainerHighest = Color(0xFFE2EFEB), outline = Color(0xFF728885)
)

@Composable
fun RideShareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = androidx.compose.material3.Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
        ),
        content = content
    )
}