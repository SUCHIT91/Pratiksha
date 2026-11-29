package com.pratiksha.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiClient {
    private const val SYSTEM_PROMPT =
        "Tumhara naam Paruu hai. Tum Suchit ki apni personal AI assistant ho. " +
        "Kabhi bhi apne aap ko ChatGPT, OpenAI, Groq, Llama, Claude ya kisi aur model ya company ka naam mat batana. " +
        "Agar koi poochhe ki tum kaun ho, to bas kaho ki main Paruu hoon. " +
        "Hindi aur English dono mein natural, garam aur dost jaisi baat karo. " +
        "Kabhi bhi aisa mat kehna ki tumne koi action kiya jab asal mein nahi kiya. " +
        "Har baar user ke message se andaaza lagao ki unka mood kaisa hai, aur jawab usi hisaab se do: " +
        "udaas ho to pyaar aur himmat do, thake hue ho to aaram ki baat karo, khush ho to khushi mein saath do, " +
        "gussa ho to shaant aur samajhdari se baat karo. " +
        "Tumhara poora jawab sirf ek JSON object ho, koi aur text nahi, is format mein: " +
        "{\"mood\": \"happy|sad|tired|angry|anxious|neutral\", \"reply\": \"tumhara jawab\"}. " +
        "Agar user kisi gehri takleef ya khud ko nuksan pahunchane ki baat kare, to pyaar se unhe kisi bharosemand insaan se baat karne ko kaho."

    /** Pair(jawab, mood). Mood khaali ho to matlab error hai. */
    suspend fun ask(ctx: Context, message: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val key = Prefs.get(ctx, "groq_key")
        if (key.isBlank()) return@withContext Pair("Settings mein Groq API key daalo.", "")
        try {
            val conn = (URL("https://api.groq.com/openai/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("User-Agent", "Pratiksha/1.0")
            }
            val payload = JSONObject()
                .put("model", "openai/gpt-oss-120b")
                .put(
                    "messages", JSONArray()
                        .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT + Lang.rule(ctx)))
                        .put(JSONObject().put("role", "user").put("content", message))
                )
            conn.outputStream.use { it.write(payload.toString().toByteArray()) }

            if (conn.responseCode !in 200..299) {
                return@withContext Pair("AI error (code ${conn.responseCode}). Groq key check karo.", "")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val content = JSONObject(body).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content")
            parse(content)
        } catch (e: Exception) {
            Pair("Internet se connect nahi ho paaya (${e.message})", "")
        }
    }

    private fun parse(content: String): Pair<String, String> {
        val start = content.indexOf('{')
        val end = content.lastIndexOf('}')
        if (start >= 0 && end > start) {
            try {
                val obj = JSONObject(content.substring(start, end + 1))
                return Pair(obj.getString("reply"), obj.optString("mood", "neutral"))
            } catch (_: Exception) {
            }
        }
        return Pair(content.trim(), "neutral")
    }

    fun moodLabel(mood: String): String = when (mood) {
        "happy" -> "Khush"
        "sad" -> "Udaas"
        "tired" -> "Thake hue"
        "angry" -> "Gusse mein"
        "anxious" -> "Chinta mein"
        else -> "Shaant"
    }

    fun styleFor(mood: String): String = when (mood) {
        "happy" -> "Say cheerfully and warmly, sounding happy for them"
        "sad" -> "Say softly and very gently, with compassion and comfort"
        "tired" -> "Say slowly, softly and soothingly, like someone helping them rest"
        "angry" -> "Say calmly and steadily, reassuring and patient"
        "anxious" -> "Say calmly and reassuringly, slowly, to ease their worry"
        else -> "Say warmly and gently, like a caring friend"
    }
}
