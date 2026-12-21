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

    @Test fun menuElevatesPinnedWithoutDuplicationOrMovingPlugins() {
        val data = rows + listOf(
            WebMoreEntry("conversations", "Conversations", "chat"),
            WebMoreEntry("personality", "Personality", "instructions"),
            WebMoreEntry("scenes", "Scenes", "wallpaper"),
            WebMoreEntry("status", "Status", "quota"),
            WebMoreEntry("call", "Call Vivian", "call"),
        )
        val sections = moreSections(data, setOf("plugins", "character", "memories", "missing"))
        assertEquals("plugins", sections.plugins?.id)
        assertEquals(listOf("memories", "character"), sections.pinned.map { it.id })
        assertEquals(listOf("voice", "personality", "scenes"), sections.customize.map { it.id })
        assertEquals(listOf("conversations", "status", "call"), sections.account.map { it.id })
        val rendered = listOfNotNull(sections.plugins) + sections.pinned + sections.customize + sections.account
        assertEquals(data.size, rendered.size)
        assertEquals(data.toSet(), rendered.toSet())
    }

    @Test fun menuColumnsUsePhoneAndWideSpaceWithoutTrappingLargeLabels() {
        assertEquals(2, moreColumnCount(350f, 1f, isWide = false))
        assertEquals(1, moreColumnCount(250f, 1f, isWide = false))
        assertEquals(1, moreColumnCount(350f, 1.65f, isWide = false))
        assertEquals(3, moreColumnCount(550f, 1f, isWide = true))
        assertEquals(4, moreColumnCount(750f, 1f, isWide = true))
        assertEquals(2, moreColumnCount(750f, 2f, isWide = true))
    }
}
