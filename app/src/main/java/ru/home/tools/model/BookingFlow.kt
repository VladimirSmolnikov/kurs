package ru.home.tools.model

/**
 * Who can move a rental to which status.
 * requested -> confirmed (owner) -> active (handover, needs "before" photo) -> completed (needs "after" photo).
 */
object BookingFlow {

    fun allowed(details: BookingDetails, me: Long): List<BookingStatus> {
        val owner = details.isOwner(me)
        return when (details.booking.status) {
            BookingStatus.REQUESTED -> if (owner) listOf(BookingStatus.CONFIRMED, BookingStatus.DECLINED) else listOf(BookingStatus.CANCELLED)
            BookingStatus.CONFIRMED -> listOf(BookingStatus.ACTIVE, BookingStatus.CANCELLED)
            BookingStatus.ACTIVE -> listOf(BookingStatus.COMPLETED)
            else -> emptyList()
        }
    }

    /** Why the action is not available yet, or null if it can be done. */
    fun blocker(details: BookingDetails, target: BookingStatus): String? = when (target) {
        BookingStatus.ACTIVE -> if (!details.hasBefore) "Сначала сфотографируйте инструмент при передаче" else null
        BookingStatus.COMPLETED -> if (!details.hasAfter) "Сначала сфотографируйте инструмент после возврата" else null
        else -> null
    }

    fun systemNote(actor: User, target: BookingStatus): String = when (target) {
        BookingStatus.CONFIRMED -> "${actor.name} подтвердил(а) аренду"
        BookingStatus.DECLINED -> "${actor.name} отклонил(а) заявку"
        BookingStatus.CANCELLED -> "${actor.name} отменил(а) аренду"
        BookingStatus.ACTIVE -> "Инструмент передан — фото «до» сохранены"
        BookingStatus.COMPLETED -> "Инструмент возвращён — аренда завершена"
        else -> "Статус: ${target.title}"
    }
}
