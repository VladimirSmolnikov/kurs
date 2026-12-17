package ru.home.tools.model

import java.time.LocalDate

enum class Role { RESIDENT, ADMIN }

enum class UserStatus { ACTIVE, BLOCKED }

data class User(
    val id: Long,
    val login: String,
    val name: String,
    val building: Building,
    val entrance: Int,
    val apartment: String?,
    val phone: String?,
    val photoUri: String?,
    val role: Role,
    val status: UserStatus,
    val registeredYear: Int,
) {
    val initials: String
        get() = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

    val isAdmin get() = role == Role.ADMIN

    fun addressLine(withApartment: Boolean = true): String = buildString {
        append(building.title)
        append(" · подъезд ").append(entrance)
        if (withApartment && !apartment.isNullOrBlank()) append(" · кв. ").append(apartment)
    }
}

/** Six buildings of the residential complex at Bolotnikovskaya st., 36. */
enum class Building(val number: Int, val col: Int, val row: Int) {
    K1(1, 0, 0), K2(2, 1, 0), K3(3, 2, 0), K4(4, 0, 1), K5(5, 1, 1), K6(6, 2, 1);

    val title get() = "36к$number"
    val short get() = "к$number"

    /** Rough walking time across the yard, in minutes. */
    fun minutesTo(other: Building): Int {
        if (other == this) return 1
        val steps = kotlin.math.abs(col - other.col) + kotlin.math.abs(row - other.row)
        return 1 + steps * 2
    }

    companion object {
        fun of(number: Int) = entries.first { it.number == number }
    }
}

enum class Category(val title: String) {
    POWER("Электроинструмент"),
    HAND("Ручной инструмент"),
    LADDERS("Лестницы"),
    CLEANING("Уборка"),
    MEASURE("Измерения"),
    PAINT("Покраска"),
    GARDEN("Сад и дача"),
}

/** Price is optional by the spec: per day, negotiable or free. */
sealed interface Price {
    data class PerDay(val rubles: Int) : Price
    data object Negotiable : Price
    data object Free : Price

    val label: String
        get() = when (this) {
            is PerDay -> "$rubles ₽/день"
            Negotiable -> "Договорная"
            Free -> "Бесплатно"
        }

    fun totalFor(days: Int): String = when (this) {
        is PerDay -> "${rubles * days} ₽ за $days ${daysWord(days)}"
        Negotiable -> "цена по договорённости"
        Free -> "бесплатно"
    }
}

enum class ListingStatus { PUBLISHED, PAUSED, BLOCKED }

data class ToolListing(
    val id: Long,
    val ownerId: Long,
    val title: String,
    val category: Category,
    val description: String,
    val price: Price,
    val photos: List<String>,
    val status: ListingStatus,
    val createdAt: LocalDate,
)

enum class BookingStatus(val title: String) {
    INQUIRY("Вопрос"),
    REQUESTED("Запрошена"),
    CONFIRMED("Подтверждена"),
    ACTIVE("Активна"),
    COMPLETED("Завершена"),
    DECLINED("Отклонена"),
    CANCELLED("Отменена");

    /** Dates of these bookings are taken in the availability calendar. */
    val blocksCalendar get() = this == CONFIRMED || this == ACTIVE

    val isOpen get() = this == REQUESTED || this == CONFIRMED || this == ACTIVE
}

data class Booking(
    val id: Long,
    val listingId: Long,
    val renterId: Long,
    val start: LocalDate?,
    val end: LocalDate?,
    val status: BookingStatus,
    val createdAt: Long,
) {
    val days: Int
        get() = if (start == null || end == null) 0 else (end.toEpochDay() - start.toEpochDay() + 1).toInt()

    fun covers(day: LocalDate) = start != null && end != null && !day.isBefore(start) && !day.isAfter(end)
}

data class Message(
    val id: Long,
    val chatId: Long,
    val senderId: Long?,
    val text: String,
    val timestamp: Long,
) {
    /** System notes (status changes) have no sender. */
    val isSystem get() = senderId == null
}

enum class FixationType(val title: String) { BEFORE("До передачи"), AFTER("После возврата") }

enum class MediaKind { PHOTO, VIDEO }

data class PhotoFixation(
    val id: Long,
    val bookingId: Long,
    val type: FixationType,
    val uri: String,
    val kind: MediaKind,
    val timestamp: Long,
)

data class EntranceCode(val code: String, val building: Building, val entrance: Int)

fun daysWord(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "день"
        m10 in 2..4 && m100 !in 12..14 -> "дня"
        else -> "дней"
    }
}
