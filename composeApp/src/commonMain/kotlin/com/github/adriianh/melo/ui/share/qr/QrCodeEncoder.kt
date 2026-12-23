@file:Suppress("TooManyFunctions", "NestedBlockDepth")

package com.github.adriianh.melo.ui.share.qr

import kotlin.math.abs

/**
 * Pure-Kotlin QR Code generator (ISO/IEC 18004, byte mode, versions 1–10, EC levels Q & H),
 * adapted from Project Nayuki's MIT-licensed QR Code generator algorithm.
 */
enum class QrEcc(
    internal val formatBits: Int,
) {
    /** ~25% error recovery (default for plain QR codes). */
    QUARTILE(3),

    /** ~30% error recovery (used when a center logo overlay is active). */
    HIGH(2),
}

class QrCodeMatrix internal constructor(
    val version: Int,
    val size: Int,
    val ecc: QrEcc,
    val mask: Int,
    private val modules: BooleanArray,
) {
    fun getModule(
        x: Int,
        y: Int,
    ): Boolean = x in 0 until size && y in 0 until size && modules[y * size + x]
}

object QrCodeEncoder {
    private const val MIN_VERSION = 1
    private const val MAX_VERSION = 10
    private const val PENALTY_N1 = 3
    private const val PENALTY_N2 = 3
    private const val PENALTY_N3 = 40
    private const val PENALTY_N4 = 10

    private val ECC_CODEWORDS_Q = intArrayOf(0, 13, 22, 18, 26, 18, 24, 18, 22, 20, 24)
    private val ECC_CODEWORDS_H = intArrayOf(0, 17, 28, 22, 16, 22, 28, 26, 26, 24, 28)
    private val NUM_BLOCKS_Q = intArrayOf(0, 1, 1, 2, 2, 4, 4, 6, 6, 8, 8)
    private val NUM_BLOCKS_H = intArrayOf(0, 1, 1, 2, 4, 4, 4, 5, 6, 8, 8)

    private val ALIGNMENT_POSITIONS =
        arrayOf(
            intArrayOf(),
            intArrayOf(),
            intArrayOf(6, 18),
            intArrayOf(6, 22),
            intArrayOf(6, 26),
            intArrayOf(6, 30),
            intArrayOf(6, 34),
            intArrayOf(6, 22, 38),
            intArrayOf(6, 24, 42),
            intArrayOf(6, 26, 46),
            intArrayOf(6, 28, 50),
        )

    fun encodeText(
        text: String,
        ecc: QrEcc = QrEcc.QUARTILE,
    ): QrCodeMatrix {
        require(text.isNotBlank()) { "QR payload must not be blank" }
        val payload = text.encodeToByteArray()
        val version = selectMinimumVersion(payload.size, ecc)
        val dataCodewords = encodeByteSegment(payload, version, ecc)
        val fullCodewords = addEccAndInterleave(dataCodewords, version, ecc)
        return buildBestMaskedMatrix(version, ecc, fullCodewords)
    }

    private fun selectMinimumVersion(
        byteLength: Int,
        ecc: QrEcc,
    ): Int {
        for (version in MIN_VERSION..MAX_VERSION) {
            val charCountBits = if (version <= 9) 8 else 16
            val usedBits = 4 + charCountBits + byteLength * 8
            val capacityBits = getNumDataCodewords(version, ecc) * 8
            if (usedBits <= capacityBits) return version
        }
        throw IllegalArgumentException("Payload too long ($byteLength bytes) for QR versions 1..$MAX_VERSION")
    }

    private fun encodeByteSegment(
        payload: ByteArray,
        version: Int,
        ecc: QrEcc,
    ): ByteArray {
        val capacityBits = getNumDataCodewords(version, ecc) * 8
        val bb = QrBitBuffer()
        bb.appendBits(0b0100, 4)
        val charCountBits = if (version <= 9) 8 else 16
        bb.appendBits(payload.size, charCountBits)
        for (b in payload) {
            bb.appendBits(b.toInt() and 0xFF, 8)
        }
        // Terminator (up to 4 zero bits)
        bb.appendBits(0, minOf(4, capacityBits - bb.bitLength))
        // Pad to byte boundary
        val remBits = (8 - (bb.bitLength % 8)) % 8
        bb.appendBits(0, remBits)
        // Alternate pad bytes 0xEC and 0x11
        var padByte = 0xEC
        while (bb.bitLength < capacityBits) {
            bb.appendBits(padByte, 8)
            padByte = padByte xor (0xEC xor 0x11)
        }
        return bb.toByteArray()
    }

    private fun addEccAndInterleave(
        data: ByteArray,
        version: Int,
        ecc: QrEcc,
    ): ByteArray {
        val numBlocks = numBlocks(version, ecc)
        val blockEccLen = eccCodewordsPerBlock(version, ecc)
        val rawCodewords = getNumRawDataModules(version) / 8
        val numShortBlocks = numBlocks - (rawCodewords % numBlocks)
        val shortBlockLen = rawCodewords / numBlocks

        val divisor = reedSolomonComputeDivisor(blockEccLen)
        val blocks = ArrayList<ByteArray>(numBlocks)
        var offset = 0
        for (i in 0 until numBlocks) {
            val dataLen = shortBlockLen - blockEccLen + if (i < numShortBlocks) 0 else 1
            val dat = data.copyOfRange(offset, offset + dataLen)
            offset += dataLen
            val rsEcc = reedSolomonComputeRemainder(dat, divisor)
            val block = ByteArray(shortBlockLen + if (i < numShortBlocks) 0 else 1)
            dat.copyInto(block, 0)
            rsEcc.copyInto(block, dataLen)
            blocks.add(block)
        }

        val result = ByteArray(rawCodewords)
        var outIdx = 0
        val maxDataLen = shortBlockLen - blockEccLen + 1
        for (i in 0 until maxDataLen) {
            for (j in 0 until numBlocks) {
                val blockDataLen = shortBlockLen - blockEccLen + if (j < numShortBlocks) 0 else 1
                if (i < blockDataLen) {
                    result[outIdx++] = blocks[j][i]
                }
            }
        }
        for (i in 0 until blockEccLen) {
            for (j in 0 until numBlocks) {
                val blockDataLen = shortBlockLen - blockEccLen + if (j < numShortBlocks) 0 else 1
                result[outIdx++] = blocks[j][blockDataLen + i]
            }
        }
        return result
    }

    private fun buildBestMaskedMatrix(
        version: Int,
        ecc: QrEcc,
        codewords: ByteArray,
    ): QrCodeMatrix {
        val size = version * 4 + 17
        val baseModules = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)
        drawFunctionPatterns(version, size, ecc, baseModules, isFunction)
        drawCodewords(size, codewords, baseModules, isFunction)

        var bestMask = 0
        var minPenalty = Int.MAX_VALUE
        var bestModules = BooleanArray(size * size)

        for (mask in 0..7) {
            val candidate = baseModules.copyOf()
            applyMask(size, mask, candidate, isFunction)
            drawFormatBits(size, ecc, mask, candidate, isFunction)
            val penalty = computePenaltyScore(size, candidate)
            if (penalty < minPenalty) {
                minPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }

        return QrCodeMatrix(
            version = version,
            size = size,
            ecc = ecc,
            mask = bestMask,
            modules = bestModules,
        )
    }

    private fun drawFunctionPatterns(
        version: Int,
        size: Int,
        ecc: QrEcc,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        // Timing patterns
        for (i in 0 until size) {
            setFunctionModule(size, 6, i, i % 2 == 0, modules, isFunction)
            setFunctionModule(size, i, 6, i % 2 == 0, modules, isFunction)
        }
        // 3 Finder patterns + separators
        drawFinderPattern(size, 3, 3, modules, isFunction)
        drawFinderPattern(size, size - 4, 3, modules, isFunction)
        drawFinderPattern(size, 3, size - 4, modules, isFunction)

        // Alignment patterns
        val alignPos = ALIGNMENT_POSITIONS[version]
        for (i in alignPos.indices) {
            for (j in alignPos.indices) {
                val isCorner =
                    (i == 0 && j == 0) ||
                        (i == 0 && j == alignPos.lastIndex) ||
                        (i == alignPos.lastIndex && j == 0)
                if (!isCorner) {
                    drawAlignmentPattern(size, alignPos[i], alignPos[j], modules, isFunction)
                }
            }
        }

        // Reserve format bits + dark module
        drawFormatBits(size, ecc, 0, modules, isFunction)
        if (version >= 7) {
            drawVersionBits(version, size, modules, isFunction)
        }
    }

    private fun drawFinderPattern(
        size: Int,
        cx: Int,
        cy: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val dist = maxOf(abs(dx), abs(dy))
                val xx = cx + dx
                val yy = cy + dy
                if (xx in 0 until size && yy in 0 until size) {
                    val dark = dist != 2 && dist != 4
                    setFunctionModule(size, xx, yy, dark, modules, isFunction)
                }
            }
        }
    }

    private fun drawAlignmentPattern(
        size: Int,
        cx: Int,
        cy: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dark = maxOf(abs(dx), abs(dy)) != 1
                setFunctionModule(size, cx + dx, cy + dy, dark, modules, isFunction)
            }
        }
    }

    private fun drawFormatBits(
        size: Int,
        ecc: QrEcc,
        mask: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        val data = (ecc.formatBits shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy (top-left)
        for (i in 0..5) setFunctionModule(size, 8, i, getBit(bits, i), modules, isFunction)
        setFunctionModule(size, 8, 7, getBit(bits, 6), modules, isFunction)
        setFunctionModule(size, 8, 8, getBit(bits, 7), modules, isFunction)
        setFunctionModule(size, 7, 8, getBit(bits, 8), modules, isFunction)
        for (i in 9..14) setFunctionModule(size, 14 - i, 8, getBit(bits, i), modules, isFunction)

        // Second copy (bottom-left and top-right)
        for (i in 0..7) setFunctionModule(size, size - 1 - i, 8, getBit(bits, i), modules, isFunction)
        for (i in 8..14) setFunctionModule(size, 8, size - 15 + i, getBit(bits, i), modules, isFunction)
        setFunctionModule(size, 8, size - 8, true, modules, isFunction)
    }

    private fun drawVersionBits(
        version: Int,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        var rem = version
        repeat(12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = getBit(bits, i)
            val a = size - 11 + (i % 3)
            val b = i / 3
            setFunctionModule(size, a, b, dark, modules, isFunction)
            setFunctionModule(size, b, a, dark, modules, isFunction)
        }
    }

    private fun drawCodewords(
        size: Int,
        codewords: ByteArray,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        var bitIdx = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                val upward = ((right + 1) and 2) == 0
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    val idx = y * size + x
                    if (!isFunction[idx]) {
                        val dark =
                            if (bitIdx < codewords.size * 8) {
                                getBit(codewords[bitIdx ushr 3].toInt() and 0xFF, 7 - (bitIdx and 7))
                            } else {
                                false
                            }
                        modules[idx] = dark
                        bitIdx++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(
        size: Int,
        mask: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (!isFunction[idx] && shouldInvert(mask, x, y)) {
                    modules[idx] = !modules[idx]
                }
            }
        }
    }

    private fun shouldInvert(
        mask: Int,
        x: Int,
        y: Int,
    ): Boolean =
        when (mask) {
            0 -> (x + y) % 2 == 0
            1 -> y % 2 == 0
            2 -> x % 3 == 0
            3 -> (x + y) % 3 == 0
            4 -> (x / 3 + y / 2) % 2 == 0
            5 -> (x * y) % 2 + (x * y) % 3 == 0
            6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
            else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
        }

    private fun computePenaltyScore(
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

    private fun setFunctionModule(
        size: Int,
        x: Int,
        y: Int,
        isDark: Boolean,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        val idx = y * size + x
        modules[idx] = isDark
        isFunction[idx] = true
    }

    private fun getBit(
        value: Int,
        bitIndex: Int,
    ): Boolean = ((value ushr bitIndex) and 1) != 0

    private fun getNumRawDataModules(version: Int): Int {
        var result = (16 * version + 128) * version + 64
        if (version >= 2) {
            val numAlign = version / 7 + 2
            result -= (25 * numAlign - 10) * numAlign - 55
            if (version >= 7) result -= 36
        }
        return result
    }

    private fun getNumDataCodewords(
        version: Int,
        ecc: QrEcc,
    ): Int = (getNumRawDataModules(version) / 8) - eccCodewordsPerBlock(version, ecc) * numBlocks(version, ecc)

    private fun eccCodewordsPerBlock(
        version: Int,
        ecc: QrEcc,
    ): Int = if (ecc == QrEcc.HIGH) ECC_CODEWORDS_H[version] else ECC_CODEWORDS_Q[version]

    private fun numBlocks(
        version: Int,
        ecc: QrEcc,
    ): Int = if (ecc == QrEcc.HIGH) NUM_BLOCKS_H[version] else NUM_BLOCKS_Q[version]

    private fun reedSolomonComputeDivisor(degree: Int): ByteArray {
        val result = ByteArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                var prod = reedSolomonMultiply(result[j].toInt() and 0xFF, root)
                if (j + 1 < degree) {
                    prod = prod xor (result[j + 1].toInt() and 0xFF)
                }
                result[j] = prod.toByte()
            }
            root = reedSolomonMultiply(root, 0x02)
        }
        return result
    }

    private fun reedSolomonComputeRemainder(
        data: ByteArray,
        divisor: ByteArray,
    ): ByteArray {
        val result = ByteArray(divisor.size)
        for (b in data) {
            val factor = (b.toInt() xor result[0].toInt()) and 0xFF
            for (i in 0 until result.size - 1) {
                result[i] = result[i + 1]
            }
            result[result.lastIndex] = 0
            for (i in divisor.indices) {
                val cur = result[i].toInt() and 0xFF
                val mul = reedSolomonMultiply(divisor[i].toInt() and 0xFF, factor)
                result[i] = (cur xor mul).toByte()
            }
        }
        return result
    }

    private fun reedSolomonMultiply(
        x: Int,
        y: Int,
    ): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }
}

private class QrBitBuffer {
    private val bytes = ArrayList<Byte>()
    var bitLength: Int = 0
        private set

    fun appendBits(
        value: Int,
        len: Int,
    ) {
        for (i in len - 1 downTo 0) {
            val bit = (value ushr i) and 1
            if (bitLength % 8 == 0) {
                bytes.add(0)
            }
            if (bit != 0) {
                val lastIdx = bytes.lastIndex
                bytes[lastIdx] = (bytes[lastIdx].toInt() or (1 shl (7 - (bitLength % 8)))).toByte()
            }
            bitLength++
        }
    }

    fun toByteArray(): ByteArray = bytes.toByteArray()
}
