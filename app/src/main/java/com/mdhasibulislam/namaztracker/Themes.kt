package com.mdhasibulislam.namaztracker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Customized themes for Noor. Add new themes to THEMES list below. */
data class NoorTheme(
    val name: String, val bg: Color, val card: Color, val accent: Color,
    val gold: Color, val muted: Color, val text: Color, val onAccent: Color
)

val THEMES = listOf(
    NoorTheme("Noor Green", Color(0xFF0F1F1A), Color(0xFF17352A), Color(0xFF2ECC8F), Color(0xFFF5C542), Color(0xFF9FC5B2), Color(0xFFEEF5F1), Color(0xFF0F1F1A)),
    NoorTheme("Midnight Blue", Color(0xFF0D1B2E), Color(0xFF122A44), Color(0xFFF5C542), Color(0xFFF5C542), Color(0xFF8FB8D8), Color(0xFFEEF5F1), Color(0xFF0D1B2E)),
    NoorTheme("Twilight Purple", Color(0xFF17102A), Color(0xFF241A40), Color(0xFFB388FF), Color(0xFFF5C542), Color(0xFFB9A8D8), Color(0xFFF1ECFA), Color(0xFF17102A)),
    NoorTheme("Desert Sand", Color(0xFF1F150C), Color(0xFF33200F), Color(0xFFF2994A), Color(0xFFF5C542), Color(0xFFD8BFA8), Color(0xFFFAF1E8), Color(0xFF1F150C)),
    NoorTheme("Cream Light", Color(0xFFF7F3E8), Color(0xFFFFFFFF), Color(0xFF1F7A5C), Color(0xFFB8860B), Color(0xFF5A7A6A), Color(0xFF0F3D33), Color(0xFFFFFFFF)),
    NoorTheme("Pure Black", Color(0xFF000000), Color(0xFF141414), Color(0xFFFFFFFF), Color(0xFFF5C542), Color(0xFF9A9A9A), Color(0xFFFFFFFF), Color(0xFF000000))
)

var currentTheme by mutableStateOf(THEMES[0])
val Bg: Color get() = currentTheme.bg
val Card: Color get() = currentTheme.card
val Green: Color get() = currentTheme.accent
val Gold: Color get() = currentTheme.gold
val Muted: Color get() = currentTheme.muted
val TextMain: Color get() = currentTheme.text
val OnAccent: Color get() = currentTheme.onAccent
