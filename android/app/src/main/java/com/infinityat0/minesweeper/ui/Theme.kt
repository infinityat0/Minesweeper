package com.infinityat0.minesweeper.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colours taken from the web version's base.css and style.css. */
@Immutable
data class BoardColors(
    val muted: Color,
    val good: Color,
    val bad: Color,
    val cover: Color,
    val coverHighlight: Color,
    val open: Color,
    val grid: Color,
    val numbers: List<Color>,
)

private val LightBoard = BoardColors(
    muted = Color(0xFF756C62),
    good = Color(0xFF2E7D4F),
    bad = Color(0xFFB2392F),
    cover = Color(0xFFB9C6D2),
    coverHighlight = Color(0xFFD6E0E8),
    open = Color(0xFFEEF1F3),
    grid = Color(0xFF93A3B1),
    numbers = listOf(
        Color(0xFF1F5FBF), Color(0xFF2B7A3D), Color(0xFFC0392B), Color(0xFF4A2A9A),
        Color(0xFF8A3B12), Color(0xFF1B7F86), Color(0xFF222222), Color(0xFF666666),
    ),
)

private val DarkBoard = BoardColors(
    muted = Color(0xFFA19A91),
    good = Color(0xFF6CC48F),
    bad = Color(0xFFEF7B70),
    cover = Color(0xFF4A5563),
    coverHighlight = Color(0xFF5C6878),
    open = Color(0xFF2A2E34),
    grid = Color(0xFF1B1E22),
    numbers = listOf(
        Color(0xFF79AAF2), Color(0xFF7CCC8C), Color(0xFFF2877B), Color(0xFFB69AF2),
        Color(0xFFE6A372), Color(0xFF6FD3DA), Color(0xFFDDDDDD), Color(0xFFAAAAAA),
    ),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF2F6F9F),
    onPrimary = Color.White,
    background = Color(0xFFF4F1EA),
    onBackground = Color(0xFF24211D),
    surface = Color(0xFFF4F1EA),
    onSurface = Color(0xFF24211D),
    surfaceContainer = Color(0xFFFFFDF8),
    outline = Color(0xFFDCD3C6),
    error = Color(0xFFB2392F),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF6FB1E0),
    onPrimary = Color(0xFF10151A),
    background = Color(0xFF181A1D),
    onBackground = Color(0xFFE9E6E1),
    surface = Color(0xFF181A1D),
    onSurface = Color(0xFFE9E6E1),
    surfaceContainer = Color(0xFF22252A),
    outline = Color(0xFF3A3E45),
    error = Color(0xFFEF7B70),
)

val LocalBoardColors = staticCompositionLocalOf { LightBoard }

@Composable
fun MinesweeperTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalBoardColors provides if (dark) DarkBoard else LightBoard,
    ) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, content = content)
    }
}
