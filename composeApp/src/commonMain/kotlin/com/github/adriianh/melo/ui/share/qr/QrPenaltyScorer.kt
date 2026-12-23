@file:Suppress("NestedBlockDepth")

package com.github.adriianh.melo.ui.share.qr

import kotlin.math.abs

/**
 * ISO/IEC 18004 mask penalty scorer (rules N1–N4) used by [QrCodeEncoder] to pick the optimal
 * mask pattern among masks 0..7.
 */
internal object QrPenaltyScorer {
    private const val PENALTY_N1 = 3
    private const val PENALTY_N2 = 3
    private const val PENALTY_N3 = 40
    private const val PENALTY_N4 = 10

    fun computeScore(
        size: Int,
        modules: BooleanArray,
    ): Int {
        var result = 0
        result += penaltyAdjacentAndFinder(size, modules, horizontal = true)
        result += penaltyAdjacentAndFinder(size, modules, horizontal = false)
        result += penaltyBlocks2x2(size, modules)
        result += penaltyDarkBalance(size, modules)
        return result
    }

    private fun penaltyAdjacentAndFinder(
        size: Int,
        modules: BooleanArray,
        horizontal: Boolean,
    ): Int {
        var penalty = 0
        val runHistory = IntArray(7)
        for (outer in 0 until size) {
            runHistory.fill(0)
            var runColor = false
            var runLen = 0
            for (inner in 0 until size) {
                val color = if (horizontal) modules[outer * size + inner] else modules[inner * size + outer]
                if (color == runColor) {
                    runLen++
                    if (runLen == 5) {
                        penalty += PENALTY_N1
                    } else if (runLen > 5) {
                        penalty++
                    }
                } else {
                    finderPenaltyAddHistory(runLen, runHistory)
                    if (!runColor) {
                        penalty += finderPenaltyCountPatterns(runHistory) * PENALTY_N3
                    }
                    runColor = color
                    runLen = 1
                }
            }
            penalty += finderPenaltyTerminateAndCount(runColor, runLen, runHistory, size) * PENALTY_N3
        }
        return penalty
    }

    private fun penaltyBlocks2x2(
        size: Int,
        modules: BooleanArray,
    ): Int {
        var penalty = 0
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + x + 1] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + x + 1]
                ) {
                    penalty += PENALTY_N2
                }
            }
        }
        return penalty
    }

    private fun penaltyDarkBalance(
        size: Int,
        modules: BooleanArray,
    ): Int {
        var dark = 0
        for (m in modules) {
            if (m) dark++
        }
        val total = size * size
        val k = (abs(dark * 20 - total * 10) + total - 1) / total - 1
        return k.coerceAtLeast(0) * PENALTY_N4
    }

    private fun finderPenaltyTerminateAndCount(
        currentRunColor: Boolean,
        currentRunLength: Int,
        runHistory: IntArray,
        size: Int,
    ): Int {
        var len = currentRunLength
        if (currentRunColor) {
            finderPenaltyAddHistory(len, runHistory)
            len = 0
        }
        len += size
        finderPenaltyAddHistory(len, runHistory)
        return finderPenaltyCountPatterns(runHistory)
    }

    private fun finderPenaltyCountPatterns(runHistory: IntArray): Int {
        val n = runHistory[1]
        val core =
            n > 0 &&
                runHistory[2] == n &&
                runHistory[3] == n * 3 &&
                runHistory[4] == n &&
                runHistory[5] == n
        return if (!core) {
            0
        } else {
            val left = if (runHistory[0] >= n * 4 && runHistory[6] >= n) 1 else 0
            val right = if (runHistory[6] >= n * 4 && runHistory[0] >= n) 1 else 0
            left + right
        }
    }

    private fun finderPenaltyAddHistory(
        runLength: Int,
        runHistory: IntArray,
    ) {
        val adjusted = if (runHistory[0] == 0) runLength + 1 else runLength
        for (i in runHistory.lastIndex downTo 1) {
            runHistory[i] = runHistory[i - 1]
        }
        runHistory[0] = adjusted
    }
}
