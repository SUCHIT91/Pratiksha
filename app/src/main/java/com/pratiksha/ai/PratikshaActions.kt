package com.pratiksha.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings

/**
 * Seedhe phone commands. Agar koi command match na ho to null return hota hai
 * aur message AI backend ko jaata hai.
 */
object PratikshaActions {

    fun run(context: Context, raw: String): String? {
        MemoryCommands.handle(context, raw)?.let { return it }
        val t = raw.lowercase().trim()
        val svc = PratikshaControl.service

        return when {
            t.contains("alarm") -> setAlarm(context, t)
            t == "home" || t == "home jao" -> svc?.let { it.goHome(); "Home screen par le gayi." } ?: needAccess()
            t == "back" || t == "wapas" -> svc?.let { it.goBack(); "Wapas ja rahi hoon." } ?: needAccess()
            t == "recent" || t == "recent apps" -> svc?.let { it.openRecents(); "Recent apps khol diye." } ?: needAccess()
            t == "notifications" || t == "notification" -> svc?.let { it.openNotifications(); "Notifications khol diye." } ?: needAccess()
            t == "screen padho" || t == "screen kya hai" -> svc?.let {
                val s = it.screenText()
                if (s.isBlank()) "Screen par padhne layak text nahi mila." else s.take(1500)
            } ?: needAccess()
            t.startsWith("tap ") -> svc?.let {
                val label = raw.trim().substring(4).trim()
                if (it.clickByText(label)) "\"$label\" par tap kar diya." else "\"$label\" screen par nahi mila."
            } ?: needAccess()
            t == "settings" || t == "settings kholo" -> {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Settings khol di."
            }
            t.startsWith("call ") || t.startsWith("dial ") -> dial(context, t)
            t.startsWith("search ") || t.startsWith("google ") -> search(context, t.substringAfter(" "))
            t.startsWith("open ") -> openApp(context, t.removePrefix("open ").trim())
            t.endsWith(" kholo") -> openApp(context, t.removeSuffix(" kholo").trim())
            t.endsWith(" khol do") -> openApp(context, t.removeSuffix(" khol do").trim())
            else -> null
        }
    }

    private fun needAccess() =
        "Phone control ke liye Accessibility on karni hogi. Upar wala button dabao."

    private fun openApp(context: Context, name: String): String {
        if (name.isBlank()) return "Kaunsa app kholna hai?"
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(0)
        val match = apps.firstOrNull { pm.getApplicationLabel(it).toString().lowercase() == name }
            ?: apps.firstOrNull { pm.getApplicationLabel(it).toString().lowercase().contains(name) }
            ?: return "\"$name\" naam ka app nahi mila."
        val intent = pm.getLaunchIntentForPackage(match.packageName)
            ?: return "${pm.getApplicationLabel(match)} ko khola nahi ja sakta."
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "${pm.getApplicationLabel(match)} khol diya."
    }

    private fun dial(context: Context, t: String): String {
        val number = Regex("\\+?[\\d][\\d\\s-]{4,}").find(t)?.value?.filter { it.isDigit() || it == '+' }
        if (number.isNullOrBlank()) return "Number bolo, jaise: call 9876543210"
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Dialer khol diya."
    }

    private fun search(context: Context, query: String): String {
        val url = "https://www.google.com/search?q=" + Uri.encode(query)
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "\"$query\" ki search khol di."
    }

    private fun setAlarm(context: Context, t: String): String {
        val m = Regex("(\\d{1,2})(?::(\\d{2}))?").find(t)
            ?: return "Time bolo, jaise: 7 baje alarm ya 6:30 am alarm"
        var hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
        val isPm = t.contains("pm") || t.contains("shaam") || t.contains("raat")
        if (isPm && hour < 12) hour += 12
        if (hour > 23 || minute > 59) return "Ye time sahi nahi lag raha."
        context.startActivity(
            Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "Pratiksha")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return "Alarm set karne ka screen khol diya ($hour:${minute.toString().padStart(2, '0')})."
    }
}
