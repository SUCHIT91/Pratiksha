package com.pratiksha.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Live mode: sunna, jawab dena, bolkar sunana, phir dobara sunna. */
object LiveSession {
    private val main = Handler(Looper.getMainLooper())

    /** Ek baar sunta hai. Khaali string ka matlab kuch sunai nahi diya. */
    suspend fun listenOnce(ctx: Context): String = suspendCancellableCoroutine { cont ->
        main.post {
            if (!cont.isActive) return@post
            if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
                cont.resume("")
                return@post
            }
            val r = SpeechRecognizer.createSpeechRecognizer(ctx)
            fun finish(text: String) {
                restoreBeep(ctx)
                r.destroy()
                if (cont.isActive) cont.resume(text)
            }
            r.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                    var best = list.firstOrNull().orEmpty()
                    if (scores != null && scores.size == list.size && scores.isNotEmpty()) {
                        val i = scores.indices.maxByOrNull { scores[it] } ?: 0
                        best = list[i]
                    }
                    finish(best)
                }
                override fun onError(error: Int) = finish("")
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            cont.invokeOnCancellation {
                main.post {
                    try {
                        r.cancel()
                        r.destroy()
                    } catch (_: Exception) {
                    }
                }
            }
            muteBeep(ctx)
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Lang.micTag(ctx))
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Lang.micTag(ctx))
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
            })
        }
    }

    /** Awaaz khatam hone tak ruko, taaki Paruu apni hi awaaz na sune. */
    private suspend fun waitWhileSpeaking() {
        delay(400)
        while (Speaker.isPlaying()) delay(150)
        // Awaaz ki poonch (echo) khatam hone do, phir mic on karo
        delay(1200)
    }

    /** Live loop. Cancel hone par ruk jata hai aur awaaz bhi band ho jati hai. */
    suspend fun run(
        ctx: Context,
        voiceOn: () -> Boolean,
        onUser: (String) -> Unit,
        onBot: (String) -> Unit,
        onMood: (String) -> Unit,
        onStop: () -> Unit
    ) {
        try {
            while (true) {
                AppState.listening = true
                // Mic tabhi on ho jab Paruu bilkul chup ho
                while (Speaker.isPlaying()) delay(150)
                val heard = listenOnce(ctx).trim()
                AppState.listening = false
                if (heard.isEmpty()) {
                    delay(400)
                    continue
                }
                val low = heard.lowercase()
                if (low.contains("band karo") || low.contains("live band") || low == "bye") {
                    onUser(heard)
                    onBot("Theek hai, live band kar diya. Jab chaho mic dabaana.")
                    onStop()
                    return
                }
                onUser(heard)
                val cmd = PratikshaActions.run(ctx, heard)
                if (cmd != null) {
                    onBot(cmd)
                    if (voiceOn()) Speaker.speak(ctx, cmd)?.let(onBot)
                } else {
                    val (reply, mood) = AiClient.ask(ctx, heard)
                    onBot(reply)
                    if (mood.isNotBlank()) onMood(AiClient.moodLabel(mood))
                    if (voiceOn() && mood.isNotBlank()) {
                        Speaker.speak(ctx, reply, AiClient.styleFor(mood))?.let(onBot)
                    }
                }
                waitWhileSpeaking()
            }
        } finally {
            AppState.listening = false
            Speaker.stop()
        }
    }

    private var beepMuted = false

    private fun muteBeep(ctx: Context) {
        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            if (!beepMuted) {
                @Suppress("DEPRECATION")
                am.setStreamMute(android.media.AudioManager.STREAM_SYSTEM, true)
                beepMuted = true
            }
        } catch (_: Exception) {
        }
    }

    private fun restoreBeep(ctx: Context) {
        try {
            if (beepMuted) {
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                @Suppress("DEPRECATION")
                am.setStreamMute(android.media.AudioManager.STREAM_SYSTEM, false)
                beepMuted = false
            }
        } catch (_: Exception) {
        }
    }
}
