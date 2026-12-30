package com.example.drivenext.ui.profile

/** Преобразует дату регистрации (ISO-8601) в фразу вида «июле 2024» для подписи «Присоединился в …». */
object JoinDateFormatter {

    private val MONTHS_PREPOSITIONAL = listOf(
        "январе", "феврале", "марте", "апреле", "мае", "июне",
        "июле", "августе", "сентябре", "октябре", "ноябре", "декабре"
    )

    /** Возвращает null, если [isoDate] не похожа на дату (тогда подпись не показывается). */
    fun format(isoDate: String?): String? {
        val match = Regex("""^(\d{4})-(\d{2})""").find(isoDate.orEmpty()) ?: return null
        val year = match.groupValues[1]
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val name = MONTHS_PREPOSITIONAL.getOrNull(month - 1) ?: return null
        return "$name $year"
    }
}
