package com.infinityat0.minesweeper.game

import kotlin.random.Random

/** Pure Minesweeper rules, ported from web/public/engine.js. No Android dependencies. */
enum class Level(val rows: Int, val cols: Int, val mines: Int, val label: String) {
    EASY(9, 9, 10, "Easy"),
    MEDIUM(16, 16, 40, "Medium"),
    HARD(16, 30, 99, "Hard"),
}

enum class Status { READY, PLAYING, WON, LOST }

class Cell {
    var mine = false
    var adjacent = 0
    var revealed = false
    var flagged = false
}

/**
 * A game in progress. Mines are placed lazily on the first reveal so the first
 * tap (and its neighbours) is always safe.
 */
class Game(
    val rows: Int,
    val cols: Int,
    mines: Int,
    private val random: Random = Random.Default,
) {
    constructor(level: Level, random: Random = Random.Default) :
        this(level.rows, level.cols, level.mines, random)

    init {
        require(mines >= 1 && mines < rows * cols) { "Invalid mine count for this board." }
    }

    var mines = mines
        private set
    var status = Status.READY
        private set
    val cells: List<Cell> = List(rows * cols) { Cell() }
    var revealedCount = 0
        private set

    /** Index of the mine that was hit, if any. */
    var exploded: Int? = null
        private set

    val isOver get() = status == Status.WON || status == Status.LOST
    val flagsPlaced get() = cells.count { it.flagged }

    fun index(r: Int, c: Int) = r * cols + c
    fun cell(r: Int, c: Int) = cells[index(r, c)]

    fun neighbours(r: Int, c: Int): List<Pair<Int, Int>> {
        val out = ArrayList<Pair<Int, Int>>(8)
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = r + dr
            val nc = c + dc
            if (nr in 0 until rows && nc in 0 until cols) out += nr to nc
        }
        return out
    }

    /** Places mines anywhere except the safe cell and its neighbours. */
    fun placeMines(safeR: Int, safeC: Int, positions: List<Int>? = null) {
        val forbidden = HashSet<Int>()
        forbidden += index(safeR, safeC)
        for ((r, c) in neighbours(safeR, safeC)) forbidden += index(r, c)

        val chosen = positions ?: run {
            val candidates = cells.indices.filter { it !in forbidden }.toMutableList()
            check(candidates.size >= mines) { "Too many mines for this board." }
            // Partial Fisher-Yates shuffle.
            for (i in 0 until mines) {
                val j = i + random.nextInt(candidates.size - i)
                candidates[i] = candidates[j].also { candidates[j] = candidates[i] }
            }
            candidates.subList(0, mines).toList()
        }

        for (i in chosen) cells[i].mine = true
        mines = chosen.size
        for (r in 0 until rows) for (c in 0 until cols) {
            cell(r, c).adjacent = neighbours(r, c).count { (nr, nc) -> cell(nr, nc).mine }
        }
        status = Status.PLAYING
    }

    private fun checkWin() {
        if (revealedCount == cells.size - mines) {
            status = Status.WON
            // Auto-flag remaining mines for a tidy finished board.
            for (cell in cells) if (cell.mine) cell.flagged = true
        }
    }

    /** Reveals a cell, flood-filling through zeroes. */
    fun reveal(r: Int, c: Int) {
        if (isOver) return
        if (status == Status.READY) placeMines(r, c)

        val start = cell(r, c)
        if (start.revealed || start.flagged) return

        if (start.mine) {
            start.revealed = true
            exploded = index(r, c)
            status = Status.LOST
            return
        }

        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.addLast(r to c)
        while (stack.isNotEmpty()) {
            val (cr, cc) = stack.removeLast()
            val cell = cell(cr, cc)
            if (cell.revealed || cell.flagged || cell.mine) continue
            cell.revealed = true
            revealedCount++
            if (cell.adjacent == 0) stack.addAll(neighbours(cr, cc))
        }
        checkWin()
    }

    fun toggleFlag(r: Int, c: Int) {
        if (status != Status.PLAYING && status != Status.READY) return
        val cell = cell(r, c)
        if (!cell.revealed) cell.flagged = !cell.flagged
    }

    /** On a revealed number whose flag count matches, reveal all unflagged neighbours. */
    fun chord(r: Int, c: Int) {
        if (status != Status.PLAYING) return
        val cell = cell(r, c)
        if (!cell.revealed || cell.adjacent == 0) return
        val around = neighbours(r, c)
        val flags = around.count { (nr, nc) -> cell(nr, nc).flagged }
        if (flags != cell.adjacent) return
        for ((nr, nc) in around) {
            reveal(nr, nc)
            if (status != Status.PLAYING) break
        }
    }
}
