package com.infinityat0.minesweeper.ui

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.infinityat0.minesweeper.game.Game
import com.infinityat0.minesweeper.game.Level
import com.infinityat0.minesweeper.game.Status

private val GAP = 2.dp
private val MIN_CELL = 20.dp
private val MAX_CELL = 44.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinesweeperScreen(vm: MinesweeperViewModel = viewModel()) {
    var showRules by rememberSaveable { mutableStateOf(false) }
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        // The engine mutates in place; reading `moves` here re-runs this scope after every move.
        vm.moves
        val game = vm.game
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Minesweeper", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Level.entries.forEachIndexed { i, level ->
                    SegmentedButton(
                        selected = vm.level == level,
                        onClick = { vm.newGame(level) },
                        shape = SegmentedButtonDefaults.itemShape(i, Level.entries.size),
                    ) { Text(level.label) }
                }
            }

            Stats(
                minesLeft = game.mines - game.flagsPlaced,
                time = vm.elapsedSeconds,
                best = vm.best,
            )

            Board(
                rows = game.rows,
                cols = game.cols,
                cells = List(game.rows * game.cols) { CellView.of(game, it / game.cols, it % game.cols) },
                onTap = vm::tap,
                onLongPress = vm::longPress,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )

            StatusMessage(game.status, vm.elapsedSeconds, vm.newBest)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (vm.flagMode) {
                    Button(onClick = vm::toggleFlagMode) { Text("🚩 Flag mode on") }
                } else {
                    OutlinedButton(onClick = vm::toggleFlagMode) { Text("🚩 Flag mode") }
                }
                FilledTonalButton(onClick = { vm.newGame() }) { Text("New game") }
            }
            TextButton(onClick = { showRules = true }) { Text("How to play") }
        }
    }

    if (showRules) RulesDialog(onDismiss = { showRules = false })
}

@Composable
private fun Stats(minesLeft: Int, time: Long, best: Long?) {
    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Stat("Mines left", minesLeft.toString())
        Stat("Time", time.toString())
        Stat("Best", best?.let { "${it}s" } ?: "–")
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = LocalBoardColors.current.muted,
            letterSpacing = 1.sp,
        )
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatusMessage(status: Status, time: Long, newBest: Boolean) {
    val colors = LocalBoardColors.current
    val (text, color) = when (status) {
        Status.READY -> "Tap any square to start. Long-press to flag." to MaterialTheme.colorScheme.onBackground
        Status.PLAYING -> "" to MaterialTheme.colorScheme.onBackground
        Status.WON -> (if (newBest) "Cleared in ${time}s. New best!" else "Cleared in ${time}s.") to colors.good
        Status.LOST -> "Boom. You hit a mine." to colors.bad
    }
    Text(
        text,
        color = color,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = Modifier.height(24.dp),
    )
}

/**
 * Draws the minefield. In portrait, wide boards (Hard is 30×16) are shown
 * transposed so they fit a phone screen; taps are mapped back to game coordinates.
 */
@Composable
private fun Board(
    rows: Int,
    cols: Int,
    cells: List<CellView>,
    onTap: (Int, Int) -> Unit,
    onLongPress: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val portrait = LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE
    val transposed = portrait && cols > rows
    val displayRows = if (transposed) cols else rows
    val displayCols = if (transposed) rows else cols
    val colors = LocalBoardColors.current

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val fit = min(
            (maxWidth - GAP * (displayCols + 1)) / displayCols,
            (maxHeight - GAP * (displayRows + 1)) / displayRows,
        )
        val cellSize = fit.coerceIn(MIN_CELL, MAX_CELL)
        Box(
            Modifier
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState()),
        ) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.grid)
                    .padding(GAP),
                verticalArrangement = Arrangement.spacedBy(GAP),
            ) {
                for (dr in 0 until displayRows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                        for (dc in 0 until displayCols) {
                            val r = if (transposed) dc else dr
                            val c = if (transposed) dr else dc
                            Cell(cells[r * cols + c], r, c, cellSize, onTap, onLongPress)
                        }
                    }
                }
            }
        }
    }
}

/** An immutable snapshot of one cell, so Compose redraws exactly the cells that changed. */
@Immutable
private data class CellView(
    val revealed: Boolean,
    val mine: Boolean,
    val flagged: Boolean,
    val adjacent: Int,
    val exploded: Boolean,
    val over: Boolean,
    val lost: Boolean,
) {
    companion object {
        fun of(game: Game, r: Int, c: Int): CellView {
            val cell = game.cell(r, c)
            return CellView(
                revealed = cell.revealed,
                mine = cell.mine,
                flagged = cell.flagged,
                adjacent = cell.adjacent,
                exploded = game.exploded == game.index(r, c),
                over = game.isOver,
                lost = game.status == Status.LOST,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Cell(
    cell: CellView,
    r: Int,
    c: Int,
    size: Dp,
    onTap: (Int, Int) -> Unit,
    onLongPress: (Int, Int) -> Unit,
) {
    val colors = LocalBoardColors.current
    val haptics = LocalHapticFeedback.current
    val wrongFlag = cell.lost && cell.flagged && !cell.mine

    val text: String
    val description: String
    val background: Brush
    when {
        cell.revealed && !cell.mine -> {
            text = if (cell.adjacent > 0) cell.adjacent.toString() else ""
            description = if (cell.adjacent > 0) "${cell.adjacent} nearby" else "empty"
            background = Brush.linearGradient(listOf(colors.open, colors.open))
        }
        cell.over && cell.mine && !cell.flagged -> {
            text = "💣"
            description = "mine"
            val bg = if (cell.exploded) colors.bad else colors.open
            background = Brush.linearGradient(listOf(bg, bg))
        }
        cell.flagged -> {
            text = if (wrongFlag) "✖" else "🚩"
            description = if (wrongFlag) "wrong flag" else "flagged"
            background = if (wrongFlag) {
                Brush.linearGradient(listOf(colors.open, colors.open))
            } else {
                Brush.linearGradient(listOf(colors.coverHighlight, colors.cover))
            }
        }
        else -> {
            text = ""
            description = "covered"
            background = Brush.linearGradient(listOf(colors.coverHighlight, colors.cover))
        }
    }

    val textColor = if (cell.revealed && cell.adjacent > 0 && !cell.mine) {
        colors.numbers[cell.adjacent - 1]
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val fontSize = with(LocalDensity.current) { (size * 0.55f).toSp() }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(4.dp))
            .background(background)
            .combinedClickable(
                onClick = { onTap(r, c) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress(r, c)
                },
            )
            .semantics { contentDescription = "Row ${r + 1}, column ${c + 1}: $description" },
        contentAlignment = Alignment.Center,
    ) {
        if (text.isNotEmpty()) {
            Text(
                text,
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                textDecoration = if (wrongFlag) TextDecoration.LineThrough else null,
            )
        }
    }
}

@Composable
private fun RulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } },
        title = { Text("How to play") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Tap a square to uncover it. Your first tap is always safe.",
                    "A number shows how many of the eight surrounding squares hide a mine.",
                    "Long-press, or turn on Flag mode, to mark a mine.",
                    "Tap an uncovered number whose mines are all flagged to open the rest of its neighbours.",
                    "Uncover every safe square to win.",
                ).forEach { Text("• $it") }
                Spacer(Modifier.height(4.dp))
            }
        },
    )
}
