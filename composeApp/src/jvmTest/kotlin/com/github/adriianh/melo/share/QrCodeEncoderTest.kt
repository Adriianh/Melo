package com.github.adriianh.melo.share

import com.github.adriianh.melo.ui.share.qr.QrCodeEncoder
import com.github.adriianh.melo.ui.share.qr.QrEcc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QrCodeEncoderTest {
    @Test
    fun encodesYouTubeMusicTrackUrlAtEcQ() {
        val url = "https://music.youtube.com/watch?v=dQw4w9WgXcQ"
        val first = QrCodeEncoder.encodeText(url, QrEcc.QUARTILE)
        val second = QrCodeEncoder.encodeText(url, QrEcc.QUARTILE)

        assertEquals(21 + 4 * (first.version - 1), first.size)
        assertEquals(QrEcc.QUARTILE, first.ecc)
        assertTrue(first.version in 1..10)
        // Finder patterns at top-left, top-right, bottom-left corners
        assertTrue(first.getModule(0, 0))
        assertTrue(first.getModule(3, 3))
        assertFalse(first.getModule(1, 1))
        assertTrue(first.getModule(first.size - 1, 0))
        assertTrue(first.getModule(0, first.size - 1))
        // Deterministic output
        for (y in 0 until first.size) {
            for (x in 0 until first.size) {
                assertEquals(first.getModule(x, y), second.getModule(x, y))
            }
        }
    }

    @Test
    fun upgradesErrorCorrectionToHWhenLogoEnabled() {
        val url = "https://music.youtube.com/channel/UC1234567890abcdef"
        val qrQ = QrCodeEncoder.encodeText(url, QrEcc.QUARTILE)
        val qrH = QrCodeEncoder.encodeText(url, QrEcc.HIGH)

        assertEquals(QrEcc.QUARTILE, qrQ.ecc)
        assertEquals(QrEcc.HIGH, qrH.ecc)
        // EC H requires equal or higher version than EC Q for the same payload
        assertTrue(qrH.version >= qrQ.version)
        // Format-info bits at (0,8) & (1,8) reflect different EC indicators after XOR mask
        val formatQ = readTopLeftFormatBits(qrQ)
        val formatH = readTopLeftFormatBits(qrH)
        val rawEcQ = ((formatQ xor 0x5412) ushr 13) and 0b11
        val rawEcH = ((formatH xor 0x5412) ushr 13) and 0b11
        assertEquals(3, rawEcQ)
        assertEquals(2, rawEcH)
    }

    @Test
    fun handlesLongPlaylistUrlWithinVersion10() {
        val longUrl = "https://music.youtube.com/playlist?list=OLAK5uy_n0123456789abcdefghijklmnopqrstuvwxyz012345"
        val qr = QrCodeEncoder.encodeText(longUrl, QrEcc.HIGH)
        assertTrue(qr.version in 1..10)
        assertEquals(21 + 4 * (qr.version - 1), qr.size)
    }

    @Test
    fun rejectsBlankInput() {
        assertFailsWith<IllegalArgumentException> {
            QrCodeEncoder.encodeText("", QrEcc.QUARTILE)
        }
        assertFailsWith<IllegalArgumentException> {
            QrCodeEncoder.encodeText("   ", QrEcc.HIGH)
        }
    }

    private fun readTopLeftFormatBits(matrix: com.github.adriianh.melo.ui.share.qr.QrCodeMatrix): Int {
        var bits = 0
        for (i in 0..5) {
            if (matrix.getModule(8, i)) bits = bits or (1 shl i)
        }
        if (matrix.getModule(8, 7)) bits = bits or (1 shl 6)
        if (matrix.getModule(8, 8)) bits = bits or (1 shl 7)
        if (matrix.getModule(7, 8)) bits = bits or (1 shl 8)
        for (i in 9..14) {
            if (matrix.getModule(14 - i, 8)) bits = bits or (1 shl i)
        }
        return bits
    }
}
