package com.pratiksha.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Paruu ka agent: Groq plan banata hai, app tools chalati hai, result se agla step. */
object Agent {
    private const val MODEL = "openai/gpt-oss-120b"
    private var pendingCall: String? = null

    private const val SYSTEM =
        "Tum Paruu ho, ek dost jaisi AI agent. Har user message ke liye sirf JSON do: " +
        "{\"actions\":[{\"tool\":\"NAAM\",\"args\":{...}}],\"reply\":\"jawab\"}. " +
        "Tools: open_app(name), search(query), call(number) [user se confirm hoga], " +
        "alarm(time jaise 7:30), remind(minutes, text), note_save(text), note_list(), " +
        "read_screen(), tap(label), home(), back(), recent(). " +
        "Agar koi tool nahi chahiye to actions khaali [] rakho aur reply mein seedha jawab do. " +
        "Tool ka result mile to agla JSON do. Jo kaam nahi hua use kiya bata mat do. " +
        "Keys, password, OTP kabhi save mat karo. Hindi ya Hinglish mein dost ki tarah bolo."

    suspend fun run(ctx: Context, text: String): String = withContext(Dispatchers.IO) {
        pendingCall?.let { num ->
            pendingCall = null
            val t = text.lowercase().trim()
            return@withContext if (t in listOf("haan", "ha", "yes", "kar do", "karo")) doCall(ctx, num)
            else "Theek hai, call nahi kiya."
        }
        MemoryCommands.handle(ctx, text)?.let { return@withContext it }
        PratikshaActions.run(ctx, text)?.let { return@withContext it }

        val history = JSONArray()
        history.put(msg("system", SYSTEM + Lang.rule(ctx) + MemoryCommands.context(ctx)))
        history.put(msg("user", text))

        for (step in 0 until 5) {
            val raw = chat(ctx, history) ?: return@withContext "Groq se connect nahi hua. Settings mein key check karo."
            val plan = parse(raw)
            val actions = plan.optJSONArray("actions") ?: JSONArray()
            if (actions.length() == 0) return@withContext plan.optString("reply").ifBlank { raw.trim() }

            history.put(msg("assistant", raw))
            val results = StringBuilder()
            for (i in 0 until actions.length()) {
                val a = actions.getJSONObject(i)
                val out = execute(ctx, a.optString("tool"), a.optJSONObject("args") ?: JSONObject())
                if (out.startsWith("CONFIRM:")) return@withContext out.removePrefix("CONFIRM:")
                results.append(a.optString("tool")).append(" -> ").append(out).append("\n")
            }
            history.put(msg("user", "TOOL_RESULT:\n" + results +
                "Ab agle step ka JSON do, ya final reply do (actions khaali [])."))
        }
        "Kaam poora nahi ho paaya, phir se bolo."
    }

    private fun execute(ctx: Context, tool: String, args: JSONObject): String = when (tool) {
        "open_app" -> PratikshaActions.run(ctx, "open " + args.optString("name")) ?: "app nahi khula"
        "search" -> PratikshaActions.run(ctx, "search " + args.optString("query")) ?: "search nahi hui"
        "alarm" -> PratikshaActions.run(ctx, args.optString("time") + " alarm") ?: "alarm nahi hua"
        "call" -> {
            val n = args.optString("number").filter { it.isDigit() || it == '+' }
            pendingCall = n
            "CONFIRM:$n par call karun? (haan / nahi)"
        }
        "remind" -> Reminders.schedule(ctx, args.optInt("minutes", 5), args.optString("text"))
        "note_save" -> {
            val l = Notes.load(ctx)
            l.add(0, args.optString("text"))
            Notes.save(ctx, l)
            "note save ho gaya"
        }
        "note_list" -> Notes.load(ctx).take(10).joinToString("; ").ifBlank { "koi note nahi" }
        "read_screen" -> PratikshaActions.run(ctx, "screen padho") ?: "screen nahi padhi"
        "tap" -> PratikshaActions.run(ctx, "tap " + args.optString("label")) ?: "tap nahi hua"
        "home" -> PratikshaActions.run(ctx, "home") ?: "home nahi hua"
        "back" -> PratikshaActions.run(ctx, "back") ?: "back nahi hua"
        "recent" -> PratikshaActions.run(ctx, "recent") ?: "recent nahi khula"
        else -> "ye tool available nahi hai"
    }

    private fun doCall(ctx: Context, n: String): String {
        ctx.startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return "Dialer khol diya: $n. Call aap khud dabao."
    }

    private fun msg(role: String, content: String) = JSONObject().put("role", role).put("content", content)

    private fun chat(ctx: Context, history: JSONArray): String? {
        val key = Prefs.get(ctx, "groq_key")
        if (key.isBlank()) return null
        return try {
            val conn = (URL("https://api.groq.com/openai/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("User-Agent", "Pratiksha/1.0")
            }
            val body = JSONObject().put("model", MODEL).put("messages", history)
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            if (conn.responseCode !in 200..299) return null
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        } catch (_: Exception) {
            null
        }
    }

    private fun parse(raw: String): JSONObject {
        val s = raw.indexOf('{')
        val e = raw.lastIndexOf('}')
        if (s >= 0 && e > s) {
            try {
                return JSONObject(raw.substring(s, e + 1))
            } catch (_: Exception) {
            }
        }
        return JSONObject().put("reply", raw.trim())
    }
}
