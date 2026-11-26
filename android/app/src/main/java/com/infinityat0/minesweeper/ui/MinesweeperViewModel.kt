package com.infinityat0.minesweeper.ui

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.infinityat0.minesweeper.game.Game
import com.infinityat0.minesweeper.game.Level
import com.infinityat0.minesweeper.game.Status
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Holds the game across configuration changes and drives the timer and best times. */
class MinesweeperViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("minesweeper", Context.MODE_PRIVATE)

    var level by mutableStateOf(
        runCatching { Level.valueOf(prefs.getString(KEY_LEVEL, null)!!) }.getOrDefault(Level.EASY),
    )
        private set

    var game by mutableStateOf(Game(level))
        private set

    /** The engine mutates in place; bumping this tells Compose to redraw. */
    var moves by mutableIntStateOf(0)
        private set

    var flagMode by mutableStateOf(false)
        private set

    var elapsedSeconds by mutableLongStateOf(0L)
        private set

    var best by mutableStateOf(loadBest(level))
        private set

    var newBest by mutableStateOf(false)
        private set

    private var startedAt = 0L
    private var timer: Job? = null

    fun newGame(newLevel: Level = level) {
        stopTimer()
        level = newLevel
        prefs.edit { putString(KEY_LEVEL, newLevel.name) }
        game = Game(newLevel)
        elapsedSeconds = 0
        newBest = false
        best = loadBest(newLevel)
        moves++
    }

    fun toggleFlagMode() {
        flagMode = !flagMode
    }

    /** A tap: chord on numbers, otherwise reveal (or flag in flag mode). */
    fun tap(r: Int, c: Int) {
        val cell = game.cell(r, c)
        when {
            cell.revealed -> game.chord(r, c)
            flagMode -> game.toggleFlag(r, c)
            else -> game.reveal(r, c)
        }
        afterMove()
    }

    /** A long press: always flags (or chords on a number). */
    fun longPress(r: Int, c: Int) {
        if (game.cell(r, c).revealed) game.chord(r, c) else game.toggleFlag(r, c)
        afterMove()
    }

    private fun afterMove() {
        when (game.status) {
            Status.PLAYING -> if (timer == null) startTimer()
            Status.WON -> {
                stopTimer()
                val t = elapsedSeconds
                val previous = best
                if (previous == null || t < previous) {
                    prefs.edit { putLong(bestKey(level), t) }
                    best = t
                    newBest = true
                }
            }
            Status.LOST -> stopTimer()
            Status.READY -> Unit
        }
        moves++
    }

    private fun startTimer() {
        startedAt = SystemClock.elapsedRealtime()
        timer = viewModelScope.launch {
            while (true) {
                elapsedSeconds = (SystemClock.elapsedRealtime() - startedAt) / 1000
                delay(250)
            }
        }
    }

    private fun stopTimer() {
        if (timer != null && startedAt != 0L) {
            elapsedSeconds = (SystemClock.elapsedRealtime() - startedAt) / 1000
        }
        timer?.cancel()
        timer = null
        startedAt = 0L
    }

    private fun loadBest(level: Level): Long? =
        prefs.getLong(bestKey(level), -1L).takeIf { it >= 0 }

    private fun bestKey(level: Level) = "best.${level.name}"

    private companion object {
        const val KEY_LEVEL = "level"
    }
}
