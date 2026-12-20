package com.celestiasora.vivian.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CompanionFileDraftTest {
    @Test fun importsSmallUtf8FileAsVisibleTextRatherThanAnUploadedDocument() {
        assertEquals("[notes.txt]\nFirst line\nSecond line",
            companionFileDraft("\uFEFFFirst line\nSecond line\n".toByteArray(), "notes.txt"))
    }

    @Test fun rejectsBlankInvalidBinaryAndOversizeFilesWithoutTruncating() {
        assertNull(companionFileDraft("   ".toByteArray(), "empty.txt"))
        assertNull(companionFileDraft(byteArrayOf(0xff.toByte(), 0x01), "binary.txt"))
        assertNull(companionFileDraft("Read\u0000me".toByteArray(), "binary.txt"))
        assertNull(companionFileDraft("x".repeat(2801).toByteArray(), "large.txt"))
        assertNull(companionFileDraft(ByteArray(8193) { 65 }, "large.txt"))
    }

    @Test fun doesNotLetDocumentNamesAddExtraLines() {
        assertEquals("[project.csv]\nsafe", companionFileDraft("safe".toByteArray(), "project\n.csv"))
    }
}
