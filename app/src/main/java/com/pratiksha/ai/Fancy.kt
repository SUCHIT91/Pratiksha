package com.pratiksha.ai

/** A-Z aur a-z ko bold Unicode letters mein badalta hai. Baaki characters waise hi rahte hain. */
fun fancy(text: String): String {
    val sb = StringBuilder()
    for (c in text) {
        when (c) {
            in 'A'..'Z' -> sb.appendCodePoint(0x1D400 + (c - 'A'))
            in 'a'..'z' -> sb.appendCodePoint(0x1D41A + (c - 'a'))
            else -> sb.append(c)
        }
    }
    return sb.toString()
}
