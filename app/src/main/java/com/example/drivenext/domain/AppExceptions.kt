package com.example.drivenext.domain

/** Базовая ошибка прикладного уровня: её message безопасно показывать пользователю. */
open class AppException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Нет сети / сервер недоступен: UI должен показать экран No Connection. */
class ConnectionException(cause: Throwable? = null) : AppException("Нет подключения к интернету", cause)

/** Сервер ответил ошибкой; message — текст для диалога. */
class ApiException(message: String, val code: Int = 0) : AppException(message)
