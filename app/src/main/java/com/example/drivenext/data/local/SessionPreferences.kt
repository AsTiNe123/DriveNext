package com.example.drivenext.data.local

import android.content.Context
import com.example.drivenext.domain.model.Session
import com.example.drivenext.domain.repository.SessionStorage

class SessionPreferences(context: Context) : SessionStorage {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var session: Session?
        get() {
            val access = prefs.getString(KEY_ACCESS, null)
            val refresh = prefs.getString(KEY_REFRESH, null)
            val userId = prefs.getString(KEY_USER_ID, null)
            return if (access != null && refresh != null && userId != null) Session(access, refresh, userId) else null
        }
        set(value) {
            prefs.edit().apply {
                if (value == null) {
                    clear()
                } else {
                    putString(KEY_ACCESS, value.accessToken)
                    putString(KEY_REFRESH, value.refreshToken)
                    putString(KEY_USER_ID, value.userId)
                }
            }.apply()
        }

    private companion object {
        const val PREFS_NAME = "drivenext_session"
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_USER_ID = "user_id"
    }
}
