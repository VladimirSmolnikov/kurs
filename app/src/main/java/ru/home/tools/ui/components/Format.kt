package ru.home.tools.ui.components

import ru.home.tools.data.BookingRepository
import ru.home.tools.model.Booking
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val ru: Locale = Locale.forLanguageTag("ru")
private val hm = DateTimeFormatter.ofPattern("HH:mm")
private val dm = DateTimeFormatter.ofPattern("d MMMM", ru)
private val dmShort = DateTimeFormatter.ofPattern("d MMM", ru)

fun Booking.datesLabel(): String =
    if (start == null || end == null) "даты не выбраны" else BookingRepository.range(start, end)

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun Long.timeLabel(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(hm)

/** "14:05" today, "вчера" yesterday, otherwise a short date — for the chat list. */
fun Long.chatListLabel(): String {
    val day = toLocalDate()
    val today = LocalDate.now()
    return when (day) {
        today -> timeLabel()
        today.minusDays(1) -> "вчера"
        else -> day.format(dmShort).trimEnd('.')
    }
}

fun LocalDate.dayHeader(): String {
    val today = LocalDate.now()
    return when (this) {
        today -> "Сегодня"
        today.minusDays(1) -> "Вчера"
        else -> format(dm)
    }
}

fun LocalDate.weekdayShort(): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, ru).replaceFirstChar { it.uppercase() }
