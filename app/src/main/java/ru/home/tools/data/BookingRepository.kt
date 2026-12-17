package ru.home.tools.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.home.tools.data.db.AppDatabase
import ru.home.tools.data.db.BookingEntity
import ru.home.tools.data.db.MessageEntity
import ru.home.tools.model.BookingDetails
import ru.home.tools.model.BookingFlow
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.User
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class BookingRepository(private val db: AppDatabase) {

    fun allDetails(): Flow<List<BookingDetails>> = combine(
        db.bookings().observeAll(),
        db.listings().observeAll(),
        db.users().observeAll(),
        db.fixations().observeAll(),
    ) { bookings, listings, users, fixations ->
        val l = listings.associateBy { it.id }
        val u = users.associateBy { it.id }
        val f = fixations.groupBy { it.bookingId }
        bookings.mapNotNull { b ->
            val listing = l[b.listingId] ?: return@mapNotNull null
            val owner = u[listing.ownerId] ?: return@mapNotNull null
            val renter = u[b.renterId] ?: return@mapNotNull null
            BookingDetails(b.toModel(), listing.toModel(), owner.toModel(), renter.toModel(), f[b.id].orEmpty().map { it.toModel() })
        }
    }

    fun forUser(userId: Long): Flow<List<BookingDetails>> = allDetails().map { list ->
        list.filter { (it.renter.id == userId || it.owner.id == userId) && it.booking.status != BookingStatus.INQUIRY }
    }

    fun details(id: Long): Flow<BookingDetails?> = allDetails().map { list -> list.firstOrNull { it.booking.id == id } }

    /** "Написать" from a listing: reuse the open rental or inquiry chat with this owner, or start one. */
    suspend fun chatFor(listingId: Long, renterId: Long): Long {
        db.bookings().inquiry(listingId, renterId)?.let { return it.id }
        return db.bookings().insert(
            BookingEntity(listingId = listingId, renterId = renterId, startDate = null, endDate = null, status = BookingStatus.INQUIRY.name, createdAt = now()),
        )
    }

    /** A rental request keeps the previous conversation if there was one. */
    suspend fun request(listingId: Long, renter: User, start: LocalDate, end: LocalDate): Long {
        val inquiry = db.bookings().inquiry(listingId, renter.id)
        val id = if (inquiry != null) {
            db.bookings().update(inquiry.copy(startDate = start, endDate = end, status = BookingStatus.REQUESTED.name, createdAt = now()))
            inquiry.id
        } else {
            db.bookings().insert(
                BookingEntity(listingId = listingId, renterId = renter.id, startDate = start, endDate = end, status = BookingStatus.REQUESTED.name, createdAt = now()),
            )
        }
        db.messages().insert(MessageEntity(chatId = id, senderId = null, text = "${renter.name} просит в аренду на ${range(start, end)}", timestamp = now()))
        return id
    }

    suspend fun changeStatus(id: Long, target: BookingStatus, actor: User) {
        val b = db.bookings().get(id) ?: return
        db.bookings().update(b.copy(status = target.name))
        db.messages().insert(MessageEntity(chatId = id, senderId = null, text = BookingFlow.systemNote(actor, target), timestamp = now()))
    }

    private fun now() = System.currentTimeMillis()

    companion object {
        private val dayMonth = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru"))

        fun range(start: LocalDate, end: LocalDate): String = when {
            start == end -> start.format(dayMonth)
            start.month == end.month -> "${start.dayOfMonth}–${end.format(dayMonth)}"
            else -> "${start.format(dayMonth)} – ${end.format(dayMonth)}"
        }
    }
}
