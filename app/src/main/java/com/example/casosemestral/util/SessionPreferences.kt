package com.example.casosemestral.util

import android.content.Context
import android.content.SharedPreferences
import com.example.casosemestral.data.UserRole
import com.example.casosemestral.network.SessionManager

object SessionPreferences {
    private const val PREF_NAME = "corpaliv_session_prefs"
    private const val KEY_TOKEN = "auth_token"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_ROLE = "current_user_role"
    private const val KEY_NAME = "user_profile_name"
    private const val KEY_URL = "user_profile_url"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun saveSession(
        context: Context,
        token: String,
        role: UserRole,
        name: String,
        url: String?
    ) {
        SessionManager.authToken = token
        getPrefs(context).edit().apply {
            putString(KEY_TOKEN, token)
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_ROLE, role.name)
            putString(KEY_NAME, name)
            putString(KEY_URL, url)
            apply()
        }
    }

    fun restoreSession(context: Context): SessionData? {
        val prefs = getPrefs(context)
        val token = prefs.getString(KEY_TOKEN, null)
        val isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

        if (token.isNullOrBlank() || !isLoggedIn) {
            return null
        }

        SessionManager.authToken = token
        val roleStr = prefs.getString(KEY_ROLE, UserRole.DONOR.name) ?: UserRole.DONOR.name
        val role = try { UserRole.valueOf(roleStr) } catch (_: Throwable) { UserRole.DONOR }
        val name = prefs.getString(KEY_NAME, "Usuario") ?: "Usuario"
        val url = prefs.getString(KEY_URL, null)

        return SessionData(token, role, name, url)
    }

    fun clearSession(context: Context) {
        SessionManager.authToken = null
        getPrefs(context).edit().clear().apply()
    }
}

data class SessionData(
    val token: String,
    val role: UserRole,
    val name: String,
    val url: String?
)
