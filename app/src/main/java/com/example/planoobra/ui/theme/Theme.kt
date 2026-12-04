package com.example.planoobra.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = AzulObra,
    secondary = LaranjaObra,
    tertiary = LaranjaObra
)

private val ColorSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFEDF0F4)

private val LightColorScheme = lightColorScheme(
    primary = AzulObra,
    onPrimary = Branco,
    secondary = LaranjaObra,
    onSecondary = Branco,
    tertiary = LaranjaObra,
    background = CinzaFundo,
    surface = Branco,
    surfaceVariant = ColorSurfaceVariant,
    onSurfaceVariant = TextoSecundario,
    outlineVariant = BordaSutil
)

@Composable
fun PlanoObraTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false, // Desativado para manter as cores do PlanoObra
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
        content = content
    )
}
