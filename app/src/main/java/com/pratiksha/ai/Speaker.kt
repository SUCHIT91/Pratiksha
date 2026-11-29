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
 * Hybrid awaaz. Chhote jawab Android awaaz mein, lambe jawab Gemini mein.
 * Gemini ko sirf jawab ka saaf text jaata hai, koi English instruction nahi।
 */
object Speaker {
    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val PREFERRED = listOf(
        "gemini-3.8-flash-tts",
        "gemini-3.1-flash-tts-preview",
        "gemini-2.5-flash-preview-tts",
        "gemini-2.5-pro-preview-tts",
        "gemini-3.8-flash-lite-tts"
    )

    private const val DEFAULT_VOICE = "Aoede"
    private const val CACHE_VERSION = "v3"
    private const val SHORT_LIMIT = 60
    private const val DAILY_LIMIT = 30

    private class GemErr(val code: Int) : Exception("code $code")

    fun init(ctx: Context) = ensureTts(ctx)

    /** Emoji, markdown aur ajeeb symbols hatata hai, taaki awaaz mein glitch na aaye. */
    fun clean(text: String): String {
        val noMd = text.replace(Regex("[*#_`~>|\\[\\]{}<>\\\\^]"), " ")
        val onlySpeech = noMd.replace(Regex("[^\\p{L}\\p{N}\\p{M}\\s.,!?'\"।-]"), " ")
        return onlySpeech.replace(Regex("\\s+"), " ").trim()
    }

    private fun ensureTts(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                val hi = Locale("hi", "IN")
                val avail = tts?.isLanguageAvailable(hi) ?: TextToSpeech.LANG_NOT_SUPPORTED
                tts?.language = if (avail >= TextToSpeech.LANG_AVAILABLE) hi else Locale.ENGLISH
                tts?.setSpeechRate(0.95f)
                tts?.setPitch(1.1f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { AppState.speaking = true }
                    override fun onDone(utteranceId: String?) { AppState.speaking = false }
                    override fun onError(utteranceId: String?) { AppState.speaking = false }
                })
            }
        }
    }

    private fun androidSpeak(ctx: Context, text: String): String? {
        ensureTts(ctx)
        if (!ttsReady) return "Android awaaz engine abhi ready nahi hai. Dobara bolo."
        tts?.language = Lang.ttsLocale(ctx, text)
        tts?.speak(clean(text), TextToSpeech.QUEUE_FLUSH, null, "pr-" + System.currentTimeMillis())
        return null
    }

    private fun todayKey() = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(Date())
    private fun geminiUsedToday(ctx: Context): Int =
        Prefs.get(ctx, "gem_count_" + todayKey()).toIntOrNull() ?: 0
    private fun bumpGemini(ctx: Context) =
        Prefs.set(ctx, "gem_count_" + todayKey(), (geminiUsedToday(ctx) + 1).toString())

    private fun cacheFile(ctx: Context, voice: String, text: String): File {
        val dir = File(ctx.cacheDir, "tts").apply { mkdirs() }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest("$CACHE_VERSION|$voice|$text".toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(32)
        return File(dir, "$hash.wav")
    }

    private fun pickModels(key: String, saved: String): List<String> {
        val available = mutableSetOf<String>()
        try {
            val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=200")
                .openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("x-goog-api-key", key)
            }
            if (conn.responseCode in 200..299) {
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    .optJSONArray("models") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val n = arr.getJSONObject(i).optString("name").removePrefix("models/")
                    if (n.contains("tts")) available.add(n)
                }
            }
        } catch (_: Exception) {
        }
        val ordered = PREFERRED.filter { it in available }
        val rest = available.filter { it !in PREFERRED }
        val all = ordered + rest
        return if (saved.isNotBlank() && saved in all) listOf(saved) + all.filter { it != saved } else all
    }

    private fun geminiFetch(key: String, model: String, voice: String, text: String, out: File) {
        val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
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
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))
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

    /** moodStyle ab use nahi hota (glitch ki wajah tha), par purane call ke liye parameter rakha hai. */
    suspend fun speak(ctx: Context, text: String, moodStyle: String? = null): String? {
        val spoken = clean(text)
        if (spoken.isBlank()) return null
        val key = Prefs.get(ctx, "gemini_key")
        val voice = Prefs.get(ctx, "gemini_voice").ifBlank { DEFAULT_VOICE }

        if (spoken.length <= SHORT_LIMIT || key.isBlank()) {
            return withContext(Dispatchers.Main) { androidSpeak(ctx, spoken) }
        }

        val file = cacheFile(ctx, voice, spoken)
        if (file.exists() && file.length() > 44) {
            withContext(Dispatchers.Main) { play(file.absolutePath) }
            return null
        }

        if (geminiUsedToday(ctx) >= DAILY_LIMIT) {
            val err = withContext(Dispatchers.Main) { androidSpeak(ctx, spoken) }
            return err ?: "Aaj ki Gemini awaaz limit poori hui, Android awaaz se bol rahi hoon."
        }

        val models = withContext(Dispatchers.IO) { pickModels(key, Prefs.get(ctx, "tts_model")) }
        var lastCode = 0
        for (model in models) {
            try {
                withContext(Dispatchers.IO) { geminiFetch(key, model, voice, spoken, file) }
                Prefs.set(ctx, "tts_model", model)
                bumpGemini(ctx)
                withContext(Dispatchers.Main) { play(file.absolutePath) }
                return null
            } catch (e: GemErr) {
                lastCode = e.code
                if (e.code == 429) break
            } catch (_: Exception) {
                break
            }
        }

        val err = withContext(Dispatchers.Main) { androidSpeak(ctx, spoken) }
        return err ?: when (lastCode) {
            429 -> "Gemini quota khatam, Android awaaz se bol rahi hoon."
            0 -> "Internet ya Gemini se connect nahi hua, Android awaaz se bol rahi hoon."
            else -> "Gemini awaaz nahi chali (code $lastCode), Android awaaz se bol rahi hoon."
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
