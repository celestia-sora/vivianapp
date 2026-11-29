package com.celestiasora.vivian.media

object SpeechText {
    private const val MAX_CHUNK = 1_200

    fun trimForSpeech(text: String): String = text
        .replace(Regex("```[\\s\\S]*?```"), " ")
        .replace(Regex("[#*_`~>]"), "") // keep [...] for elevenlabs voicetags
        .replace(Regex("\\s*\\n\\s*\\n\\s*"), "\n")
        .trim()
        .take(MAX_CHUNK)
        .trim()
}
