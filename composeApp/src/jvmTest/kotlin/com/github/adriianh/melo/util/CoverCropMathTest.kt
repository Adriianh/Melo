package com.github.adriianh.melo.util

import com.github.adriianh.core.domain.model.MAX_COVER_FILE_BYTES
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.net.URI
import javax.imageio.ImageIO

class CoverCropMathTest {
    @Test
    fun `square image at 1x zoom returns full image`() {
        val rect = computeSquareCropRect(1000, 1000, CoverCropTransform(zoom = 1f, panX = 0f, panY = 0f))
        assertEquals(0f, rect.left, 0.0001f)
        assertEquals(0f, rect.top, 0.0001f)
        assertEquals(1f, rect.width, 0.0001f)
        assertEquals(1f, rect.height, 0.0001f)
    }

    @Test
    fun `landscape image at 1x zoom centers square crop horizontally`() {
        val rect = computeSquareCropRect(2000, 1000, CoverCropTransform(zoom = 1f, panX = 0f, panY = 0f))
        assertEquals(0.25f, rect.left, 0.0001f)
        assertEquals(0f, rect.top, 0.0001f)
        assertEquals(0.5f, rect.width, 0.0001f)
        assertEquals(1f, rect.height, 0.0001f)
    }

    @Test
    fun `zoom 2x with extreme pan stays strictly within bounds`() {
        val rect = computeSquareCropRect(1000, 1000, CoverCropTransform(zoom = 2f, panX = 5f, panY = -5f))
        assertEquals(0f, rect.left, 0.0001f)
        assertEquals(0.5f, rect.top, 0.0001f)
        assertEquals(0.5f, rect.width, 0.0001f)
        assertEquals(0.5f, rect.height, 0.0001f)
        assertTrue(rect.left + rect.width <= 1f + 0.0001f)
        assertTrue(rect.top + rect.height <= 1f + 0.0001f)
    }

    @Test
    fun `validateCoverImageInput enforces size limit and supported types`() {
        assertNull(validateCoverImageInput("cover.jpg", "image/jpeg", 1024L))
        assertNull(validateCoverImageInput("cover.webp", null, MAX_COVER_FILE_BYTES))
        assertNull(validateCoverImageInput("photo.heic", "image/heic", 500_000L))

        assertEquals(
            CoverValidationError.FILE_TOO_LARGE,
            validateCoverImageInput("huge.png", "image/png", MAX_COVER_FILE_BYTES + 1L),
        )
        assertEquals(
            CoverValidationError.UNSUPPORTED_TYPE,
            validateCoverImageInput("anim.gif", "image/gif", 1024L),
        )
        assertEquals(
            CoverValidationError.UNREADABLE,
            validateCoverImageInput("empty.jpg", "image/jpeg", 0L),
        )
    }

    @Test
    fun `computeSubsampleFactor scales down large dimensions by powers of two`() {
        assertEquals(1, computeSubsampleFactor(800, 600, 1024))
        assertEquals(2, computeSubsampleFactor(2048, 1536, 1024))
        assertEquals(4, computeSubsampleFactor(4096, 3000, 1024))
    }

    @Test
    fun `cropAndSavePlaylistCover outputs 1024x1024 jpeg and deletePlaylistCoverFile removes it`() =
        runTest {
            val tempSource = File.createTempFile("melo_cover_src_", ".png")
            try {
                val img = BufferedImage(400, 200, BufferedImage.TYPE_INT_RGB)
                val g = img.createGraphics()
                g.color = Color.BLUE
                g.fillRect(0, 0, 400, 200)
                g.dispose()
                ImageIO.write(img, "png", tempSource)

                val savedUri =
                    cropAndSavePlaylistCover(
                        sourceRef = tempSource.absolutePath,
                        transform = CoverCropTransform(zoom = 1.5f, panX = 0.2f, panY = -0.1f),
                        outputSizePx = 1024,
                    ).getOrThrow()

                val savedFile = File(URI(savedUri))
                assertTrue(savedFile.exists())
                val outputImg = ImageIO.read(savedFile)
                assertEquals(1024, outputImg.width)
                assertEquals(1024, outputImg.height)

                deletePlaylistCoverFile(savedUri)
                assertFalse(savedFile.exists())
            } finally {
                tempSource.delete()
            }
        }
}
