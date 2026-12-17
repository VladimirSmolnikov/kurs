package ru.home.tools.model

import java.time.LocalDate

/** Listing joined with its owner and current availability, as shown in the catalog. */
data class ListingCard(
    val listing: ToolListing,
    val owner: User,
    val busyToday: Boolean,
) {
    val availabilityLabel get() = if (busyToday) "Занят" else "Доступен"
}

data class BookingDetails(
    val booking: Booking,
    val listing: ToolListing,
    val owner: User,
    val renter: User,
    val fixations: List<PhotoFixation>,
) {
    fun counterpart(me: Long) = if (me == owner.id) renter else owner
    fun isOwner(me: Long) = me == owner.id

    val hasBefore get() = fixations.any { it.type == FixationType.BEFORE }
    val hasAfter get() = fixations.any { it.type == FixationType.AFTER }

    /** The "photo not taken" badge: handover is coming but nothing was recorded yet. */
    val missingPhoto: Boolean
        get() = (booking.status == BookingStatus.CONFIRMED && !hasBefore) ||
            (booking.status == BookingStatus.ACTIVE && booking.end != null && !booking.end.isAfter(LocalDate.now()) && !hasAfter)
}

data class ChatPreview(
    val booking: Booking,
    val listing: ToolListing,
    val counterpart: User,
    val lastMessage: Message?,
    val unread: Int,
)

/** Days of the availability strip: free, taken by a confirmed rental, or in the past. */
enum class DayState { FREE, BUSY, PAST }

object Availability {
    fun busyDays(bookings: List<Booking>): Set<LocalDate> = bookings
        .filter { it.status.blocksCalendar && it.start != null && it.end != null }
        .flatMap { b -> generateSequence(b.start!!) { it.plusDays(1) }.takeWhile { !it.isAfter(b.end) }.toList() }
        .toSet()

    fun strip(bookings: List<Booking>, from: LocalDate, days: Int): List<Pair<LocalDate, DayState>> {
        val busy = busyDays(bookings)
        val today = LocalDate.now()
        return (0 until days).map { i ->
            val d = from.plusDays(i.toLong())
            d to when {
                d.isBefore(today) -> DayState.PAST
                d in busy -> DayState.BUSY
                else -> DayState.FREE
            }
        }
    }

    fun isRangeFree(bookings: List<Booking>, start: LocalDate, end: LocalDate): Boolean {
        val busy = busyDays(bookings)
        return generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.none { it in busy }
    }
}
