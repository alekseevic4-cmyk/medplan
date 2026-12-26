package com.alisa.mealplan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val MintPrimary = Color(0xFF3E8E5A)
val MintDark = Color(0xFF1B5E3B)
val MintTrack = Color(0xFFD8EDDF)
val MintBgStart = Color(0xFFEAF7EE)
val MintBgEnd = Color(0xFFCFEEDD)

private val Scheme = lightColorScheme(
    primary = MintPrimary,
    onPrimary = Color.White,
    secondary = MintDark,
    tertiary = MintDark,
    background = Color(0xFFFAFDFB)
)

@Composable
fun MealPlanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
