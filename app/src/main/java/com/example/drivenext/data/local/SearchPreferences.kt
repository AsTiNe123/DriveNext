package com.example.drivenext.data.local

import android.content.Context
import com.example.drivenext.domain.repository.SearchHistoryStorage

class SearchPreferences(context: Context) : SearchHistoryStorage {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var lastQuery: String
        get() = prefs.getString(KEY_LAST_QUERY, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_LAST_QUERY, value).apply()

    private companion object {
        const val PREFS_NAME = "drivenext_search"
        const val KEY_LAST_QUERY = "last_query"
    }
}
