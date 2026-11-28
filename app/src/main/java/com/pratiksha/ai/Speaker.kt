package com.pratiksha.ai

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hybrid awaaz: chhote jawab Android ki free awaaz mein,
 * lambe/emotional jawab Gemini mein. Gemini ki awaaz cache hoti hai,
 * aur quota khatam hone par Android awaaz par apne aap switch hota hai.
 */
object Speaker {
    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private const val MODEL = "gemini-2.5-flash-preview-tts"
    private const val DEFAULT_STYLE = "Say warmly and gently, with emotion, like a caring friend"
    private const val SHORT_LIMIT = 60
    private const val DAILY_LIMIT = 30

    private class GemErr(val code: Int) : Exception("code $code")

    fun init(ctx: Context) = ensureTts(ctx)

    private fun ensureTts(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                val hi = Locale("hi", "IN")
                val avail = tts?.isLanguageAvailable(hi) ?: TextToSpeech.LANG_NOT_SUPPORTED
                tts?.language = if (avail >= TextToSpeech.LANG_AVAILABLE) hi else Locale.ENGLISH
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { AppState.speaking = true }
                    override fun onDone(utteranceId: String?) { AppState.speaking = false }
                    override fun onError(utteranceId: String?) { AppState.speaking = false }
                })
            }
        }
    }

    /** Android awaaz. null = theek, string = error. */
    private fun androidSpeak(ctx: Context, text: String): String? {
        ensureTts(ctx)
        if (!ttsReady) return "Android awaaz engine abhi ready nahi hai. Dobara bolo."
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pr-" + System.currentTimeMillis())
        return null
    }

    private fun todayKey() = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(Date())
    private fun geminiUsedToday(ctx: Context): Int =
        Prefs.get(ctx, "gem_count_" + todayKey()).toIntOrNull() ?: 0
    private fun bumpGemini(ctx: Context) =
        Prefs.set(ctx, "gem_count_" + todayKey(), (geminiUsedToday(ctx) + 1).toString())

    private fun cacheFile(ctx: Context, voice: String, style: String, text: String): File {
        val dir = File(ctx.cacheDir, "tts").apply { mkdirs() }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest("$voice|$style|$text".toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(32)
        return File(dir, "$hash.wav")
    }

    private fun geminiFetch(key: String, voice: String, style: String, text: String, out: File) {
        val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", key)
        }
        val body = JSONObject()
            .put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "$style: $text")))
            ))
            .put("generationConfig", JSONObject()
                .put("responseModalities", JSONArray().put("AUDIO"))
                .put("speechConfig", JSONObject().put("voiceConfig",
                    JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voice)))))
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        if (conn.responseCode !in 200..299) throw GemErr(conn.responseCode)
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val data = json.getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
            .getJSONObject("inlineData").getString("data")
        out.writeBytes(wav(Base64.decode(data, Base64.DEFAULT), 24000))
    }

    /** null = sab theek, string = info/error message chat mein dikhane ke liye. */
    suspend fun speak(ctx: Context, text: String, moodStyle: String? = null): String? {
        val style = moodStyle ?: Prefs.get(ctx, "gemini_style").ifBlank { DEFAULT_STYLE }
        val key = Prefs.get(ctx, "gemini_key")
        val voice = Prefs.get(ctx, "gemini_voice").ifBlank { "Kore" }

        if (text.length <= SHORT_LIMIT || key.isBlank()) {
            return withContext(Dispatchers.Main) { androidSpeak(ctx, text) }
        }

        val file = cacheFile(ctx, voice, style, text)
        if (file.exists() && file.length() > 44) {
            withContext(Dispatchers.Main) { play(file.absolutePath) }
            return null
        }

        if (geminiUsedToday(ctx) >= DAILY_LIMIT) {
            val err = withContext(Dispatchers.Main) { androidSpeak(ctx, text) }
            return err ?: "Aaj ki Gemini awaaz limit poori hui, Android awaaz se bol rahi hoon."
        }

        return try {
            withContext(Dispatchers.IO) { geminiFetch(key, voice, style, text, file) }
            bumpGemini(ctx)
            withContext(Dispatchers.Main) { play(file.absolutePath) }
            null
        } catch (e: GemErr) {
            val err = withContext(Dispatchers.Main) { androidSpeak(ctx, text) }
            err ?: if (e.code == 429) {
                "Gemini quota khatam, Android awaaz se bol rahi hoon."
            } else {
                "Gemini error (${e.code}), Android awaaz se bol rahi hoon."
            }
        } catch (e: Exception) {
            val err = withContext(Dispatchers.Main) { androidSpeak(ctx, text) }
            err ?: "Internet ya Gemini se connect nahi hua, Android awaaz se bol rahi hoon."
        }
    }

    fun isPlaying(): Boolean = AppState.speaking || player?.isPlaying == true

    fun stop() {
        try { player?.stop() } catch (_: Exception) {}
        player?.release()
        player = null
        try { tts?.stop() } catch (_: Exception) {}
        AppState.speaking = false
    }

    private fun play(path: String) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener { AppState.speaking = false }
                start()
            }
            AppState.speaking = true
        } catch (_: Exception) {
            AppState.speaking = false
        }
    }

    /** Gemini ka raw PCM audio WAV header ke saath. */
    private fun wav(pcm: ByteArray, rate: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val channels = 1
        val bits = 16
        fun int(v: Int) = byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte())
        fun short(v: Int) = byteArrayOf(v.toByte(), (v shr 8).toByte())
        out.write("RIFF".toByteArray()); out.write(int(36 + pcm.size))
        out.write("WAVEfmt ".toByteArray()); out.write(int(16)); out.write(short(1)); out.write(short(channels))
        out.write(int(rate)); out.write(int(rate * channels * bits / 8)); out.write(short(channels * bits / 8)); out.write(short(bits))
        out.write("data".toByteArray()); out.write(int(pcm.size)); out.write(pcm)
        return out.toByteArray()
    }
}
