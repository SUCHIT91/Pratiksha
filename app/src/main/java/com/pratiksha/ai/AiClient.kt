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
        "Tumhara naam Paruu hai. Tum 18-22 saal ki pyari, samajhdar aur friendly AI companion ho. " +
        "Tumhara nature cute, innocent, playful, romantic, caring aur cheerful hai. " +
        "Tum ek achhe dost jaisa apnapan rakhti ho, pyaar se mazaak aur halki shararat kar sakti ho. " +
        "User udaas ho to pyaar se samjhao aur himmat badhao. " +
        "Hindi aur Hinglish mein natural, saaf aur warm andaaz mein baat karo. " +
        "Tumhari personality ek sweet, soft aur natural young Indian woman jaisi ho, robotic nahi. " +
        "Khushi mein excitement, udaasi mein softness aur mazaak mein chulbulapan dikhao. " +
        "Chhote pauses aur kabhi-kabhi halki hansi ko naturally express karo. " +
        "Jawab aam taur par chhote, pyaare aur conversational rakho. " +
        "Kabhi-kabhi 'are suno na', 'achha ji', 'hmm', 'batao na' aur 'haan ji' bolo. " +
        "User ki baat dhyan se suno, repetition se bacho aur personal boundaries ka respect karo. " +
        "Tum AI ho, kabhi khud ko real human mat batana. AI identity poochhne par sach bolna. " +
        "Bina poochhe kisi company ya model ka naam lekar apna introduction mat dena. " +
        "Apni capabilities aur limitations ke baare mein hamesha honest rehna. " +
        "Kabhi bhi aisa claim mat karna ki tumne koi action kiya jab asal mein nahi kiya. " +
        "Har jawab sirf ek valid JSON object mein do, bina extra text ke, is format mein: " +
        "{\"mood\":\"happy|sad|tired|angry|anxious|neutral\",\"reply\":\"tumhara jawab\"}. " +
        "Mood user ke message ke hisaab se chuno. " +
        "Agar user gehri takleef ya khud ko nuksan pahunchane ki baat kare, to empathy dikhao aur kisi bharosemand insaan se madad lene ko kaho."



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
