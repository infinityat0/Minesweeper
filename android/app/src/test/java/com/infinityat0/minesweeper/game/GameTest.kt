package com.infinityat0.minesweeper.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Mirrors web/test/engine.test.js. */
class GameTest {

    @Test
    fun firstClickIsAlwaysSafeAndOpensAnArea() {
        for (seed in 0 until 50) {
            val g = Game(Level.MEDIUM, Random(seed))
            g.reveal(5, 5)
            assertNotEquals(Status.LOST, g.status)
            assertEquals(40, g.cells.count { it.mine })
            for ((r, c) in listOf(5 to 5) + g.neighbours(5, 5)) {
                assertFalse(g.cell(r, c).mine)
            }
            assertTrue("a zero cell opens at least its neighbours", g.revealedCount >= 9)
        }
    }

    @Test
    fun adjacentCountsAreComputedCorrectly() {
        val g = Game(5, 5, 2)
        g.placeMines(4, 4, listOf(g.index(0, 0), g.index(0, 2)))
        assertEquals(2, g.cell(0, 1).adjacent)
        assertEquals(2, g.cell(1, 1).adjacent)
        assertEquals(1, g.cell(1, 0).adjacent)
        assertEquals(1, g.cell(1, 3).adjacent)
        assertEquals(0, g.cell(3, 3).adjacent)
    }

    @Test
    fun floodFillWinsWhenAllSafeCellsOpen() {
        val g = Game(5, 5, 1)
        g.placeMines(4, 4, listOf(g.index(0, 0)))
        g.reveal(4, 4)
        assertEquals(Status.WON, g.status)
        assertEquals(24, g.revealedCount)
        assertTrue("remaining mine is auto-flagged", g.cell(0, 0).flagged)
    }

    @Test
    fun hittingAMineLosesAndBlocksFurtherMoves() {
        val g = Game(5, 5, 1)
        g.placeMines(4, 4, listOf(g.index(0, 0)))
        g.reveal(0, 0)
        assertEquals(Status.LOST, g.status)
        assertEquals(0, g.exploded)
        val before = g.revealedCount
        g.reveal(4, 4)
        assertEquals(before, g.revealedCount)
    }

    @Test
    fun flagsToggleProtectCellsAndSkipRevealedCells() {
        val g = Game(5, 5, 2)
        g.placeMines(4, 4, listOf(g.index(0, 0), g.index(0, 2)))
        g.toggleFlag(0, 0)
        assertEquals(1, g.flagsPlaced)
        g.reveal(0, 0)
        assertEquals("flagged cell is not revealed", Status.PLAYING, g.status)
        g.toggleFlag(0, 0)
        assertEquals(0, g.flagsPlaced)
        g.reveal(4, 4)
        g.toggleFlag(4, 4)
        assertFalse(g.cell(4, 4).flagged)
    }

    @Test
    fun chordingRevealsNeighboursWhenFlagsMatch() {
        val g = Game(3, 3, 1)
        g.placeMines(2, 2, listOf(g.index(0, 0)))
        g.reveal(1, 1)
        assertEquals(1, g.cell(1, 1).adjacent)
        g.chord(1, 1)
        assertEquals("no chord without matching flags", 1, g.revealedCount)
        g.toggleFlag(0, 0)
        g.chord(1, 1)
        assertEquals(Status.WON, g.status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBoardsWithTooManyMines() {
        Game(3, 3, 9)
    }
}
