package com.celestiasora.vivian.ui

import androidx.compose.ui.graphics.vector.PathParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VivianWebMoreTest {
    private val rows = listOf(
        WebMoreEntry("plugins", "プラグイン", "plugins mcp"),
        WebMoreEntry("memories", "ความจำ", "memories"),
        WebMoreEntry("character", "ตัวละคร", "character model expression pose"),
        WebMoreEntry("voice", "音声", "voice speech language"),
    )

    @Test fun searchMatchesLocalizedTextOrKeywordsIgnoringCaseAndEdges() {
        assertEquals(listOf("character"), webMoreVisible(rows, " MODEL ", emptySet()).map { it.id })
        assertEquals(listOf("plugins"), webMoreVisible(rows, "プラグ", emptySet()).map { it.id })
        assertEquals(listOf("voice"), webMoreVisible(rows, "音声", emptySet()).map { it.id })
    }

    @Test fun noMatchesAreEmptyAndClearingRestoresTheGrid() {
        assertEquals(emptyList<WebMoreEntry>(), webMoreVisible(rows, "zxq", setOf("voice")))
        assertEquals(rows, webMoreVisible(rows, "", emptySet()))
    }

    @Test fun glyphsParseAsNativePathNodes() {
        for (glyph in WebGlyph.entries) for (path in glyph.nodes) {
            assertTrue(glyph.name, PathParser().parsePathString(path).toNodes().isNotEmpty())
        }
    }
    @Test fun pinPromotesCardsWithoutMovingPluginsOrReversingPeerOrder() {
        assertEquals(listOf("plugins", "character", "voice", "memories"),
            webMoreVisible(rows, "", setOf("voice", "character", "missing")).map { it.id })
        assertEquals(listOf("plugins", "voice", "memories", "character"),
            webMoreVisible(rows, "", setOf("voice")).map { it.id })
    }
}
