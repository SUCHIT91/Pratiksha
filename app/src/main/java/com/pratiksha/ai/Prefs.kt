package com.pratiksha.ai

import android.content.Context

/** Keys sirf is phone par save hoti hain, APK ya GitHub mein nahi. */
object Prefs {
    private const val FILE = "pratiksha_prefs"

    fun get(ctx: Context, key: String): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(key, "") ?: ""

    fun set(ctx: Context, key: String, value: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(key, value.trim()).apply()
    }
}
