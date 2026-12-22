package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = DarkLeafPrimary,
    onPrimary = OnDarkLeafPrimary,
    primaryContainer = DarkSproutContainer,
    onPrimaryContainer = OnDarkSproutContainer,
    secondary = DarkHarvestGold,
    onSecondary = OnDarkHarvestGold,
    secondaryContainer = DarkPlantainCream,
    onSecondaryContainer = OnDarkPlantainCream,
    tertiary = DarkLateriteSoil,
    onTertiary = OnDarkLateriteSoil,
    tertiaryContainer = DarkTerracottaContainer,
    onTertiaryContainer = OnDarkTerracottaContainer,
    background = CanopyBackground,
    onBackground = OnCanopy,
    surface = CanopySurface,
    onSurface = OnCanopy,
    surfaceVariant = CanopyVariant,
    onSurfaceVariant = OnCanopyVariant,
    outline = DarkOutline,
    outlineVariant = CanopyVariant,
    error = ChiliError,
    onError = OnChiliError,
    errorContainer = ChiliContainer,
    onErrorContainer = OnChiliContainer
)

private val LightColorScheme = lightColorScheme(
    primary = LeafPrimary,
    onPrimary = OnLeafPrimary,
    primaryContainer = SproutContainer,
    onPrimaryContainer = OnSproutContainer,
    secondary = HarvestGold,
    onSecondary = OnHarvestGold,
    secondaryContainer = PlantainCream,
    onSecondaryContainer = OnPlantainCream,
    tertiary = LateriteSoil,
    onTertiary = OnLateriteSoil,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = ParchmentBackground,
    onBackground = OnParchment,
    surface = IvorySurface,
    onSurface = OnParchment,
    surfaceVariant = SoftSageVariant,
    onSurfaceVariant = OnSoftSage,
    outline = OutlineMoss,
    outlineVariant = OutlineHairline,
    error = ChiliError,
    onError = OnChiliError,
    errorContainer = ChiliContainer,
    onErrorContainer = OnChiliContainer
)

val FarmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PangadanFarmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isMalayalam: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = buildAppTypography(isMalayalam = isMalayalam)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = FarmShapes,
        content = content
    )
}
