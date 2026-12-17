package com.padel.management.data.local

import android.content.Context
import androidx.core.content.edit

/**
 * "Remember me": Firebase keeps the user signed in across restarts, so the
 * splash screen uses this flag to decide whether to keep or end that session.
 */
class SessionPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var rememberMe: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_ME, false)
        set(value) = prefs.edit { putBoolean(KEY_REMEMBER_ME, value) }

    /** Pre-fills the login email next time; only saved when "remember me" is on. */
    var savedEmail: String
        get() = prefs.getString(KEY_EMAIL, "").orEmpty()
        set(value) = prefs.edit { putString(KEY_EMAIL, value) }

    /** On logout: forget the session but keep the email for convenience. */
    fun clearSession() = prefs.edit { putBoolean(KEY_REMEMBER_ME, false) }

    private companion object {
        const val FILE = "auth_session"
        const val KEY_REMEMBER_ME = "remember_me"
        const val KEY_EMAIL = "email"
    }
}
