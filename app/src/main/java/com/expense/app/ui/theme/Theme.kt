package com.expense.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.expense.app.domain.model.Currency

private val ExpenseColors = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    inversePrimary = Color(0xFF9BC0EA),
    secondary = DarkBlue,
    onSecondary = Color.White,
    secondaryContainer = BlueTint,
    onSecondaryContainer = OnPrimaryContainer,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessContainer,
    onTertiaryContainer = Color(0xFF1E3B27),
    background = Background,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondary,
    surfaceTint = PrimaryBlue,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SurfaceWarm,
    surfaceContainer = Color(0xFFF9F6EF),
    surfaceContainerHigh = SurfaceMuted,
    surfaceContainerHighest = Color(0xFFE8E3D8),
    outline = OutlineWarm,
    outlineVariant = OutlineVariantWarm,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    scrim = Color.Black,
    inverseSurface = TextPrimary,
    inverseOnSurface = Color(0xFFF8F6F1),
)

private val ExpenseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val LocalCurrency = staticCompositionLocalOf { Currency.INR }

@Composable
fun ExpenseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ExpenseColors,
        typography = ExpenseTypography,
        shapes = ExpenseShapes,
        content = content,
    )
}
