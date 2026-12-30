package com.msajed.tv.domain

import kotlin.random.Random

/**
 * Keeps the pixels from wearing unevenly: a mosque display shows nearly the same picture in the same place for years.
 * Everything follows from the minute alone, so nothing has to be stored.
 */
object ScreenCare {
    /** The furthest the picture moves from its place, in dp. Every screen has a wider margin than this. */
    const val MAX_SHIFT = 4
    private const val SHIFT_MINUTES = 3L
    private const val MOVE_MINUTES = 2L
    /** The dark screen is divided in as many rows as it has texts, so they can never lie over each other. */
    const val ROWS = 3

    /** Where the whole picture stands, right and down in dp. One step at a time, too small to be noticed. */
    fun shift(epochMinute: Long): Pair<Int, Int> {
        val step = epochMinute / SHIFT_MINUTES
        return wave(step) to wave(step / (2 * MAX_SHIFT))
    }

    /** -4, -3 … 4, 3 … -4 */
    private fun wave(n: Long): Int {
        val m = Math.floorMod(n, 4L * MAX_SHIFT).toInt()
        return (if (m <= 2 * MAX_SHIFT) m else 4 * MAX_SHIFT - m) - MAX_SHIFT
    }

    /** One text of the dark screen, and its place inside its row: -1 is one end, 1 the other. */
    data class Spot(val item: Int, val x: Float, val y: Float)

    /**
     * The rows of the dark screen from the top. Every two minutes each text goes to another row, and to a random
     * place in it; with random rows a text could come back where it was.
     */
    fun spots(epochMinute: Long): List<Spot> {
        val move = epochMinute / MOVE_MINUTES
        val random = Random(move)
        return (0 until ROWS).map { row ->
            Spot(Math.floorMod(row + move, ROWS.toLong()).toInt(), random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1)
        }
    }
}
