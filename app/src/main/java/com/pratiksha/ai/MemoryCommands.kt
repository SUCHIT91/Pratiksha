package com.pratiksha.ai

import android.content.Context

/** Chat se Paruu ko kuch yaad karwana. Keys/password kabhi save nahi hote. */
object MemoryCommands {
    private val secretWords = listOf(
        "password", "otp", "api key", "apikey", "token", "cvv", "secret",
        "card number", "pin number", "pin:", "passcode"
    )

    private fun looksSecret(text: String): Boolean {
        val low = text.lowercase()
        return secretWords.any { low.contains(it) }
    }

    private const val SECRET_REPLY =
        "Ye keys ya password chat mein mat do। Inhe Settings mein daalo, wahan ye safe rehte hain।"

    /** Null = ye command nahi tha, normal flow chalega. */
    fun handle(ctx: Context, raw: String): String? {
        val t = raw.trim()
        val low = t.lowercase()

        if (low.startsWith("yaad rakho") || low.startsWith("yaad rakh lo") ||
            low.startsWith("note karo") || low.startsWith("note kar lo")) {
            val body = t.substringAfter(" ", "")
                .replaceFirst(Regex("^(rakho|rakh lo|karo|kar lo)", RegexOption.IGNORE_CASE), "")
                .trim().trimStart(':').trim()
            if (body.isBlank()) return "Kya yaad rakhna hai? Jaise: yaad rakho ki meri meeting kal 10 baje hai"
            if (looksSecret(body)) return SECRET_REPLY
            val list = Notes.load(ctx)
            list.add(0, body)
            Notes.save(ctx, list)
            return "Theek hai, yaad rakh liya: \"$body\""
        }

        if (low.startsWith("mera naam ")) {
            val name = t.substring("mera naam ".length).removeSuffix(" hai").trim()
            if (name.isBlank()) return "Apna naam batao, jaise: mera naam Suchit hai"
            Prefs.set(ctx, "user_name", name)
            return "Theek hai, ab se main tumhe $name kahungi।"
        }

        if (low == "mere bare mein kya yaad hai" || low == "kya yaad hai") {
            val name = Prefs.get(ctx, "user_name")
            val notes = Notes.load(ctx)
            if (name.isBlank() && notes.isEmpty()) return "Abhi kuch yaad nahi hai।"
            val sb = StringBuilder()
            if (name.isNotBlank()) sb.append("Naam: $name\n")
            notes.forEachIndexed { i, n -> sb.append("${i + 1}. $n\n") }
            return sb.toString().trim()
        }

        if (low == "sab yaad bhool jao") {
            Notes.save(ctx, emptyList())
            Prefs.set(ctx, "user_name", "")
            return "Theek hai, sab bhool gayi।"
        }

        return null
    }

    /** AI ke system prompt mein jodne wali yaadein. */
    fun context(ctx: Context): String {
        val name = Prefs.get(ctx, "user_name")
        val notes = Notes.load(ctx).take(30)
        if (name.isBlank() && notes.isEmpty()) return ""
        val sb = StringBuilder("\n\nUser ke bare mein yaad rakhi baatein (zaroorat ho tabhi zikr karo):")
        if (name.isNotBlank()) sb.append("\n- User ka naam: $name")
        notes.forEach { sb.append("\n- $it") }
        return sb.toString()
    }
}
