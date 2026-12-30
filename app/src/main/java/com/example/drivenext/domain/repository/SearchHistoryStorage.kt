package com.example.drivenext.domain.repository

interface SearchHistoryStorage {
    /** Последний поисковый запрос; сохраняется между запусками приложения. */
    var lastQuery: String
}
