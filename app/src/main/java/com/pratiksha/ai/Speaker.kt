package com.pratiksha.ai

import android.content.Context
import android.media.MediaPlayer
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Gemini ki awaaz. Key sirf phone ki Settings mein save hoti hai. */
object Speaker {
    private var player: MediaPlayer? = null
    private const val MODEL = "gemini-2.5-flash-preview-tts"
    private const val DEFAULT_STYLE = "Say warmly and gently, with emotion, like a caring friend"

    /** null = sab theek, string = error message */
    suspend fun speak(ctx: Context, text: String, moodStyle: String? = null): String? {
        val key = Prefs.get(ctx, "gemini_key")
        if (key.isBlank()) return "Settings mein Gemini API key daalo."
        val voice = Prefs.get(ctx, "gemini_voice").ifBlank { "Kore" }
        val style = moodStyle ?: Prefs.get(ctx, "gemini_style").ifBlank { DEFAULT_STYLE }

        val result: Pair<File?, String?> = withContext(Dispatchers.IO) {
            try {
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
                    .put(
                        "contents", JSONArray().put(
                            JSONObject().put(
                                "parts", JSONArray().put(JSONObject().put("text", "$style: $text"))
                            )
                        )
                    )
                    .put(
                        "generationConfig", JSONObject()
                            .put("responseModalities", JSONArray().put("AUDIO"))
                            .put(
                                "speechConfig", JSONObject().put(
                                    "voiceConfig", JSONObject().put(
                                        "prebuiltVoiceConfig", JSONObject().put("voiceName", voice)
                                    )
                                )
                            )
                    )
                conn.outputStream.use { it.write(body.toString().toByteArray()) }

                if (conn.responseCode !in 200..299) {
                    return@withContext Pair(null, "Gemini awaaz error (code ${conn.responseCode}). Key, voice naam ya limit check karo.")
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val data = json.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                    .getJSONObject("inlineData").getString("data")
                val pcm = Base64.decode(data, Base64.DEFAULT)
                val file = File(ctx.cacheDir, "pratiksha.wav")
                file.writeBytes(wav(pcm, 24000))
                Pair(file, null)
            } catch (e: Exception) {
                Pair(null, "Awaaz connect nahi hui (${e.message})")
            }
        }
        result.second?.let { return it }
        withContext(Dispatchers.Main) { play(result.first!!.absolutePath) }
        return null
    }

    fun isPlaying(): Boolean = player?.isPlaying == true

    fun stop() {
        try { player?.stop() } catch (_: Exception) {}
        player?.release()
        player = null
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

    /** Gemini ka raw PCM audio WAV header ke saath, taaki MediaPlayer chala sake. */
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
