package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val MidnightEmeraldColorScheme = darkColorScheme(
    primary = LuxuryGold,
    onPrimary = MidnightEmeraldBg,
    primaryContainer = EmeraldMainBg,
    onPrimaryContainer = PureWhite,
    secondary = DarkGreenSecondary,
    onSecondary = PureWhite,
    secondaryContainer = MidnightSecondaryBg,
    onSecondaryContainer = SoftCream,
    tertiary = LuxuryGoldSoft,
    onTertiary = MidnightEmeraldBg,
    background = MidnightEmeraldBg,
    onBackground = PureWhite,
    surface = MidnightSecondaryBg,
    onSurface = PureWhite,
    surfaceVariant = MidnightCardSurface,
    onSurfaceVariant = CreamMuted,
    outline = LuxuryGoldMuted,
    outlineVariant = LuxuryGold.copy(alpha = 0.22f)
)

private val LuxuryEmeraldColorScheme = lightColorScheme(
    primary = LuxuryGold,
    onPrimary = EmeraldMainBg,
    primaryContainer = EmeraldSecondaryBg,
    onPrimaryContainer = PureWhite,
    secondary = IslamicGreenSecondary,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldCardSurface,
    onSecondaryContainer = SoftCream,
    tertiary = LuxuryGold,
    onTertiary = EmeraldMainBg,
    background = EmeraldMainBg,
    onBackground = PureWhite,
    surface = EmeraldSecondaryBg,
    onSurface = PureWhite,
    surfaceVariant = EmeraldCardSurface,
    onSurfaceVariant = SoftCream,
    outline = LuxuryGoldMuted,
    outlineVariant = LuxuryGold.copy(alpha = 0.25f)
)

val NoorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isUrdu: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        MidnightEmeraldColorScheme
    } else {
        LuxuryEmeraldColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = appTypography(isUrdu = isUrdu),
        shapes = NoorShapes,
        content = content
    )
}
