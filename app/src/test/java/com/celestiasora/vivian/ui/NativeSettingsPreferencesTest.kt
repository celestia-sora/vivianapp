package com.celestiasora.vivian.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class NativeSettingsPreferencesTest {
    @Test fun deviceLanguageIsUsedWhenNoExplicitAppLanguageWasChosen() {
        assertEquals("ja", effectiveAppLanguage("system", "ja-JP"))
        assertEquals("zh", effectiveAppLanguage("system", "zh_Hant_TW"))
        assertEquals("ko", effectiveAppLanguage("system", "KO"))
    }

    @Test fun explicitAppLanguageSurvivesDeviceLanguageChange() {
        assertEquals("en", effectiveAppLanguage("en", "th-TH"))
        assertEquals("ja", effectiveAppLanguage("ja", "ko-KR"))
    }

    @Test fun unsupportedDeviceOrSavedValueFallbackMatchesVivianWeb() {
        assertEquals("th", effectiveAppLanguage("system", "fr-CA"))
        assertEquals("en", effectiveAppLanguage("global", "en-US"))
        assertEquals("th", effectiveAppLanguage("unknown", ""))
    }
}
