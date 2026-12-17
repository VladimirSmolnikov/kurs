package ru.home.tools.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.home.tools.data.db.AppDatabase
import ru.home.tools.model.Booking
import ru.home.tools.model.ListingCard
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.ToolListing
import java.time.LocalDate

class ListingRepository(private val db: AppDatabase) {

    /** Every listing with owner and "busy today" flag; filtering is done by the screen. */
    fun cards(): Flow<List<ListingCard>> = combine(
        db.listings().observeAll(),
        db.users().observeAll(),
        db.bookings().observeAll(),
    ) { listings, users, bookings ->
        val owners = users.associateBy { it.id }
        val today = LocalDate.now()
        val busy = bookings.map { it.toModel() }
            .filter { it.status.blocksCalendar && it.covers(today) }
            .map { it.listingId }
            .toSet()
        listings.mapNotNull { l ->
            val owner = owners[l.ownerId] ?: return@mapNotNull null
            ListingCard(l.toModel(), owner.toModel(), l.id in busy)
        }
    }

    fun card(id: Long): Flow<ListingCard?> = cards().map { list -> list.firstOrNull { it.listing.id == id } }

    fun bookingsOf(listingId: Long): Flow<List<Booking>> =
        db.bookings().observeAll().map { list -> list.filter { it.listingId == listingId }.map { it.toModel() } }

    suspend fun get(id: Long): ToolListing? = db.listings().get(id)?.toModel()

    suspend fun save(listing: ToolListing): Long =
        if (listing.id == 0L) db.listings().insert(listing.toEntity())
        else listing.id.also { db.listings().update(listing.toEntity()) }

    suspend fun setStatus(id: Long, status: ListingStatus) = db.listings().setStatus(id, status.name)

    suspend fun delete(id: Long) = db.listings().delete(id)
}
