package com.samson.receipe.sync

import android.content.Context

class SyncSettings(context: Context) {
    private val prefs = context.getSharedPreferences("receipe_sync", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = prefs.getString("base_url", "").orEmpty()
        set(value) {
            prefs.edit().putString("base_url", value).apply()
        }

    var token: String
        get() = prefs.getString("token", "").orEmpty()
        set(value) {
            prefs.edit().putString("token", value).apply()
        }

    var cursor: Long
        get() = prefs.getLong("cursor", 0L)
        set(value) {
            prefs.edit().putLong("cursor", value).apply()
        }

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && token.isNotBlank()

    fun save(rawBaseUrl: String, rawToken: String) {
        baseUrl = normalize(rawBaseUrl)
        token = rawToken.trim()
    }

    private fun normalize(input: String): String {
        val trimmed = input.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }
}
