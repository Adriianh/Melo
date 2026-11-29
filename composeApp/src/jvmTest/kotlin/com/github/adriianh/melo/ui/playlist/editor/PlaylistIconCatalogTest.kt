package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.github.adriianh.core.domain.model.PlaylistAccent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistIconCatalogTest {
    @Test
    fun parseEmojiCatalog_readsCategoriesAndKeywords() {
        val raw =
            """
            {
              "categories": [
                {
                  "id": "music",
                  "emojis": [
                    { "char": "🎧", "keywords": ["headphones", "auriculares"] }
                  ]
                }
              ]
            }
            """.trimIndent()
        val parsed = PlaylistCatalogLoader.parseEmojiCatalog(raw)
        assertEquals(1, parsed.categories.size)
        val firstCategory = parsed.categories.first()
        val firstEmoji = firstCategory.emojis.first()
        assertEquals("🎧", firstEmoji.char)
        assertTrue("auriculares" in firstEmoji.keywords)
    }

    @Test
    fun parseIconCatalog_resolvesRegistryIcons() {
        val raw =
            """
            {
              "icons": [
                { "id": "rocket", "quick": false, "keywords": ["space", "cohete"] },
                { "id": "favorite", "quick": true, "keywords": ["heart"] }
              ]
            }
            """.trimIndent()
        val parsed = PlaylistCatalogLoader.parseIconCatalog(raw)
        assertEquals(2, parsed.icons.size)
        parsed.icons.forEach { meta ->
            assertNotNull(PlaylistIconRegistry.resolve(meta.id), "Expected icon ${meta.id} in registry")
        }
    }

    @Test
    fun extractCustomEmoji_handlesSimpleZwjAndBlankInput() {
        assertNull(extractCustomEmoji("   "))
        assertEquals("🔥", extractCustomEmoji("  🔥 extra"))
        assertEquals("❤️‍🔥", extractCustomEmoji("❤️‍🔥"))
        assertEquals("🎧", extractCustomEmoji("🎧🎵"))
    }

    @Test
    fun resolvePlaylistAccentColor_customArgbDecodesAsSrgbIntNotPackedULong() {
        // Low 6 bits of 0x3B == 59, which would crash Color(ULong) with ArrayIndexOutOfBoundsException
        val resolved = resolvePlaylistAccentColor(PlaylistAccent.Custom(0xFF12343BL), Color.White)
        assertEquals(0xFF12343B.toInt(), resolved.toArgb())
        assertTrue(resolved.red in 0f..1f)
        assertTrue(resolved.green in 0f..1f)
        assertTrue(resolved.blue in 0f..1f)
    }
}
