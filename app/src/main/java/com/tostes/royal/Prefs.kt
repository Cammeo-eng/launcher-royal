package com.tostes.royal

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("royal", Context.MODE_PRIVATE)

    private fun list(key: String, default: List<String>): List<String> =
        sp.getString(key, null)?.split(",")?.filter { it.isNotBlank() } ?: default

    private fun putList(key: String, value: List<String>) {
        sp.edit().putString(key, value.joinToString(",")).apply()
    }

    var dock: List<String>
        get() = list("dock", Config.DEFAULT_DOCK)
        set(value) = putList("dock", value)

    var home: List<String>
        get() = list("home", Config.DEFAULT_HOME)
        set(value) = putList("home", value)

    var recent: List<String>
        get() = list("recent", emptyList())
        set(value) = putList("recent", value)

    var accent: Long
        get() = sp.getLong("accent", Config.ACCENTS[0])
        set(value) = sp.edit().putLong("accent", value).apply()

    var blackBackground: Boolean
        get() = sp.getBoolean("black_bg", false)
        set(value) = sp.edit().putBoolean("black_bg", value).apply()

    var lastBriefing: String
        get() = sp.getString("last_briefing", "") ?: ""
        set(value) = sp.edit().putString("last_briefing", value).apply()

    var libraryView: Boolean
        get() = sp.getBoolean("library_list", false)
        set(value) = sp.edit().putBoolean("library_list", value).apply()

    var reminders: String
        get() = sp.getString("reminders", "[]") ?: "[]"
        set(value) = sp.edit().putString("reminders", value).apply()

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(value) = sp.edit().putBoolean("onboarded", value).apply()
}
