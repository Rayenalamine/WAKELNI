package tn.wakelni.courier.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColorScheme = lightColorScheme(
    primary = WakelniLightColors.Primary,
    onPrimary = WakelniLightColors.OnPrimary,
    secondary = WakelniLightColors.Secondary,
    onSecondary = WakelniLightColors.OnSecondary,
    tertiary = WakelniLightColors.Accent,
    onTertiary = WakelniLightColors.OnAccent,
    background = WakelniLightColors.Background,
    onBackground = WakelniLightColors.TextPrimary,
    surface = WakelniLightColors.Surface,
    onSurface = WakelniLightColors.TextPrimary,
    surfaceVariant = WakelniLightColors.SurfaceVariant,
    onSurfaceVariant = WakelniLightColors.TextSecondary,
    outline = WakelniLightColors.Divider,
    error = WakelniLightColors.Error,
)

private val DarkColorScheme = darkColorScheme(
    primary = WakelniDarkColors.Primary,
    onPrimary = WakelniDarkColors.OnPrimary,
    secondary = WakelniDarkColors.Secondary,
    onSecondary = WakelniDarkColors.OnSecondary,
    tertiary = WakelniDarkColors.Accent,
    onTertiary = WakelniDarkColors.OnAccent,
    background = WakelniDarkColors.Background,
    onBackground = WakelniDarkColors.TextPrimary,
    surface = WakelniDarkColors.Surface,
    onSurface = WakelniDarkColors.TextPrimary,
    surfaceVariant = WakelniDarkColors.SurfaceVariant,
    onSurfaceVariant = WakelniDarkColors.TextSecondary,
    outline = WakelniDarkColors.Divider,
    error = WakelniDarkColors.Error,
)

private val WakelniShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
)

private val WakelniTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.Bold, lineHeight = 29.sp, letterSpacing = (-0.25).sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, lineHeight = 25.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp),
)

@Composable
fun WakelniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = WakelniShapes,
        typography = WakelniTypography,
        content = content,
    )
}

