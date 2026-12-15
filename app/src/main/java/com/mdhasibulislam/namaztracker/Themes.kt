package com.mdhasibulislam.namaztracker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Customized themes for Noor. Add new themes to THEMES list below. */
data class NoorTheme(
    val name: String, val bg: Color, val card: Color, val accent: Color,
    val gold: Color, val muted: Color, val text: Color, val onAccent: Color,
    val track: Color, val highlight: Color, val danger: Color,
    val ayatStart: Color, val ayatEnd: Color, val ayatText: Color,
    val isLight: Boolean = false
)

val THEMES = listOf(
    NoorTheme("Noor Green", Color(0xFF0F1F1A), Color(0xFF17352A), Color(0xFF2ECC8F), Color(0xFFF5C542), Color(0xFF9FC5B2), Color(0xFFEEF5F1), Color(0xFF0F1F1A), Color(0xFF1F4D3A), Color(0xFF1D4032), Color(0xFF5A2E2E), Color(0xFF1D3A6E), Color(0xFF123528), Color(0xFFEEF5F1)),
    NoorTheme("Midnight Blue", Color(0xFF0D1B2E), Color(0xFF122A44), Color(0xFF4FC3F7), Color(0xFFF5C542), Color(0xFF8FB8D8), Color(0xFFEEF5F1), Color(0xFF0D1B2E), Color(0xFF1D3A5C), Color(0xFF1A3550), Color(0xFF5A2E2E), Color(0xFF1D3A6E), Color(0xFF123528), Color(0xFFEEF5F1)),
    NoorTheme("Twilight Purple", Color(0xFF17102A), Color(0xFF241A40), Color(0xFFB388FF), Color(0xFFF5C542), Color(0xFFB9A8D8), Color(0xFFF1ECFA), Color(0xFF17102A), Color(0xFF35245C), Color(0xFF2E1F4D), Color(0xFF5A2E3E), Color(0xFF2A1D5E), Color(0xFF1D1235), Color(0xFFF1ECFA)),
    NoorTheme("Desert Sand", Color(0xFF1F150C), Color(0xFF33200F), Color(0xFFF2994A), Color(0xFFF5C542), Color(0xFFD8BFA8), Color(0xFFFAF1E8), Color(0xFF1F150C), Color(0xFF4D3319), Color(0xFF402A12), Color(0xFF5A2E2E), Color(0xFF4D2E12), Color(0xFF33200F), Color(0xFFFAF1E8)),
    NoorTheme("Cream Light", Color(0xFFF7F3E8), Color(0xFFFFFFFF), Color(0xFF1F7A5C), Color(0xFFB8860B), Color(0xFF5A7A6A), Color(0xFF0F3D33), Color(0xFFFFFFFF), Color(0xFFE4DCC4), Color(0xFFDDEEDD), Color(0xFFF3D9D2), Color(0xFFEAF3E4), Color(0xFFF7F3E8), Color(0xFF0F3D33), isLight = true),
    NoorTheme("Pure Black", Color(0xFF000000), Color(0xFF141414), Color(0xFFFFFFFF), Color(0xFFF5C542), Color(0xFF9A9A9A), Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFF2A2A2A), Color(0xFF222222), Color(0xFF4A2222), Color(0xFF1A1A1A), Color(0xFF000000), Color(0xFFFFFFFF))
)

var currentTheme by mutableStateOf(THEMES[0])
val Bg: Color get() = currentTheme.bg
val Card: Color get() = currentTheme.card
val Green: Color get() = currentTheme.accent
val Gold: Color get() = currentTheme.gold
val Muted: Color get() = currentTheme.muted
val TextMain: Color get() = currentTheme.text
val OnAccent: Color get() = currentTheme.onAccent

val Track: Color get() = currentTheme.track
val Highlight: Color get() = currentTheme.highlight
val Danger: Color get() = currentTheme.danger
val AyatStart: Color get() = currentTheme.ayatStart
val AyatEnd: Color get() = currentTheme.ayatEnd
val AyatText: Color get() = currentTheme.ayatText
