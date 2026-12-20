package com.celestiasora.vivian.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

private const val PREFS = "vivian_app_appearance"
private const val APP_LANGUAGE = "interface_language"

internal val supportedNativeLanguages = listOf("th", "en", "ja", "ko", "zh")

internal fun effectiveAppLanguage(setting: String, device: String): String =
    setting.takeIf { it in supportedNativeLanguages }
        ?: device.lowercase().substringBefore('-').substringBefore('_').takeIf { it in supportedNativeLanguages }
        ?: "th"

@Composable
internal fun rememberNativeAppLanguageSetting(): MutableState<String> {
    val context = LocalContext.current
    val store = remember(context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val current = remember(store) { mutableStateOf(store.getString(APP_LANGUAGE, "system") ?: "system") }
    DisposableEffect(store) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == APP_LANGUAGE || key == null) current.value = prefs.getString(APP_LANGUAGE, "system") ?: "system"
        }
        store.registerOnSharedPreferenceChangeListener(listener)
        current.value = store.getString(APP_LANGUAGE, "system") ?: "system"
        onDispose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return current
}

internal fun saveNativeAppLanguage(context: Context, language: String) {
    require(language == "system" || language in supportedNativeLanguages)
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(APP_LANGUAGE, language).apply()
}

@Composable
fun rememberNativeAppLanguage(): UiLang {
    val selected = rememberNativeAppLanguageSetting().value
    val device = LocalConfiguration.current.locales[0]?.language.orEmpty()
    return uiLangFor(effectiveAppLanguage(selected, device))
}
