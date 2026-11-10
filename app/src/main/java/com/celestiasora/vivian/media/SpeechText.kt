package com.celestiasora.vivian.media

/**
 * Prepares assistant text for `/api/tts`: preserve voicetags (e.g. [playful], [example])
 * for ElevenLabs prompting, strip markdown decoration (emphasis, headings, code fences),
 * collapse blank lines, and cap the payload so long replies stay inside a reasonable audio length.
 */
object SpeechText {
    private const val MAX_CHUNK = 1_200

    fun trimForSpeech(text: String): String = text
        .replace(Regex("```[\\s\\S]*?```"), " ")
        .replace(Regex("[#*_`~>]"), "") // Keep [...] intact for ElevenLabs voicetags
        .replace(Regex("\\s*\\n\\s*\\n\\s*"), "\n")
        .trim()
        .take(MAX_CHUNK)
        .trim()
}
