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
 * Jo model ek baar kaam kare wahi save hota hai, taaki har baar list na mangni pade.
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
    private const val CACHE_VERSION = "v4"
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

    private var pending: Pair<Context, String>? = null

    private fun ensureTts(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.setSpeechRate(0.95f)
                tts?.setPitch(1.1f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { AppState.speaking = true }
                    override fun onDone(utteranceId: String?) { AppState.speaking = false }
                    override fun onError(utteranceId: String?) { AppState.speaking = false }
                })
                pending?.let { (c, t) ->
                    pending = null
                    speakNow(c, t)
                }
            }
        }
    }

    private fun speakNow(ctx: Context, text: String) {
        tts?.language = Lang.ttsLocale(ctx, text)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pr-" + System.currentTimeMillis())
    }

    /** Engine ready na ho to text queue mein rakhta hai, error nahi dikhata. */
    private fun androidSpeak(ctx: Context, text: String): String? {
        ensureTts(ctx)
        val clean = clean(text)
        if (ttsReady) {
            speakNow(ctx, clean)
        } else {
            pending = Pair(ctx.applicationContext, clean)
        }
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

    /** Sirf tab call hota hai jab saved model fail ho. */
    private fun pickModels(key: String): List<String> {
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
        return if (all.isNotEmpty()) all else PREFERRED
    }

    /** PCM ko even byte bana kar, kinaron par fade karke aur end par silence jod kar saaf karta hai. */
    private fun fixPcm(raw: ByteArray, rate: Int): ByteArray {
        val n = raw.size / 2
        val s = IntArray(n) { i -> (raw[2 * i].toInt() and 0xFF) or (raw[2 * i + 1].toInt() shl 8) }
        val fin = minOf(n, rate / 100)
        for (i in 0 until fin) s[i] = s[i] * i / fin
        val fout = minOf(n, rate * 4 / 100)
        for (i in 0 until fout) {
            val idx = n - fout + i
            s[idx] = s[idx] * (fout - i) / fout
        }
        val pad = rate * 15 / 100
        val total = n + pad
        val out = ByteArray(total * 2)
        for (i in 0 until n) {
            val v = s[i]
            out[2 * i] = (v and 0xFF).toByte()
            out[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
        }
        return out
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
        val inline = json.getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
            .getJSONObject("inlineData")
        val data = inline.getString("data")
        val mime = inline.optString("mimeType")
        val rate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
        out.writeBytes(wav(fixPcm(Base64.decode(data, Base64.DEFAULT), rate), rate))
    }

    /** 0 = success, 429 / HTTP code, -1 = network ya koi aur error. */
    private fun tryOne(key: String, model: String, voice: String, text: String, out: File): Int =
        try {
            geminiFetch(key, model, voice, text, out)
            0
        } catch (e: GemErr) {
            e.code
        } catch (_: Exception) {
            -1
        }

    /** null = sab theek, string = chat mein dikhane wala message. */
    suspend fun speak(ctx: Context, text: String, moodStyle: String? = null): String? {
        val spoken = clean(text)
        if (spoken.isBlank()) return null
        if (CloudVoice.available(ctx)) {
            val cloudErr = CloudVoice.speak(ctx, spoken)
            if (cloudErr == null) return null
        }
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

        val saved = Prefs.get(ctx, "tts_model")
        var ok = false
        var lastCode = 0

        if (saved.isNotBlank()) {
            val r = withContext(Dispatchers.IO) { tryOne(key, saved, voice, spoken, file) }
            lastCode = r
            if (r == 0) {
                ok = true
            } else if (r != 429) {
                Prefs.set(ctx, "tts_model", "")
            }
        }

        if (!ok && lastCode != 429) {
            val list = withContext(Dispatchers.IO) { pickModels(key) }
            for (m in list) {
                if (m == saved) continue
                val r = withContext(Dispatchers.IO) { tryOne(key, m, voice, spoken, file) }
                lastCode = r
                if (r == 0) {
                    Prefs.set(ctx, "tts_model", m)
                    ok = true
                    break
                }
                if (r == 429) break
            }
        }

        if (ok) {
            bumpGemini(ctx)
            withContext(Dispatchers.Main) { play(file.absolutePath) }
            return null
        }

        val err = withContext(Dispatchers.Main) { androidSpeak(ctx, spoken) }
        return err ?: when (lastCode) {
            429 -> "Gemini quota khatam, Android awaaz se bol rahi hoon."
            -1 -> "Internet ya Gemini se connect nahi hua, Android awaaz se bol rahi hoon."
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

    fun play(path: String) {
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
