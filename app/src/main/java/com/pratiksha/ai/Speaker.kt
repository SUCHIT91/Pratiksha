package com.pratiksha.ai

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Android ki built-in awaaz. Free hai, API key ki zaroorat nahi. */
object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false

    fun init(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) tts?.language = Locale("hi", "IN")
        }
    }

    /** Hindi aur English ki sab installed voices ke naam. */
    fun voiceNames(): List<String> =
        tts?.voices
            ?.filter { it.locale.language == "hi" || it.locale.language == "en" }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()

    private fun applyVoice(ctx: Context) {
        val name = Prefs.get(ctx, "tts_voice")
        tts?.voices?.find { it.name == name }?.let { tts?.voice = it }
    }

    /** null = sab theek, string = error message */
    fun speak(ctx: Context, text: String): String? {
        init(ctx)
        if (!ready) return "Awaaz engine abhi ready nahi hai. 2 second baad dobara bhejo."
        applyVoice(ctx)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pratiksha")
        return null
    }
}
