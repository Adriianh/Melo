package com.github.adriianh.melo.ui.share.qr

/**
 * Reed-Solomon GF(256) error correction helpers and bit-packing buffer for [QrCodeEncoder].
 */
internal object QrReedSolomon {
    fun computeDivisor(degree: Int): ByteArray {
        val result = ByteArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                var prod = multiply(result[j].toInt() and 0xFF, root)
                if (j + 1 < degree) {
                    prod = prod xor (result[j + 1].toInt() and 0xFF)
                }
                result[j] = prod.toByte()
            }
            root = multiply(root, 0x02)
        }
        return result
    }

    fun computeRemainder(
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
                val mul = multiply(divisor[i].toInt() and 0xFF, factor)
                result[i] = (cur xor mul).toByte()
            }
        }
        return result
    }

    private fun multiply(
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

internal class QrBitBuffer {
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
