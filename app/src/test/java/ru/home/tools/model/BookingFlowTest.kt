package ru.home.tools.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BookingFlowTest {

    private val owner = user(1, "Иван Петров", Building.K2)
    private val renter = user(2, "Анна Смирнова", Building.K1)
    private val listing = ToolListing(10, owner.id, "Перфоратор", Category.POWER, "", Price.PerDay(300), emptyList(), ListingStatus.PUBLISHED, LocalDate.now())

    private fun user(id: Long, name: String, b: Building) =
        User(id, "u$id", name, b, 1, null, null, null, Role.RESIDENT, UserStatus.ACTIVE, 2024)

    private fun details(status: BookingStatus, vararg fixations: FixationType) = BookingDetails(
        booking = Booking(5, listing.id, renter.id, LocalDate.now(), LocalDate.now().plusDays(1), status, 0),
        listing = listing,
        owner = owner,
        renter = renter,
        fixations = fixations.mapIndexed { i, t -> PhotoFixation(i.toLong(), 5, t, "uri", MediaKind.PHOTO, 0) },
    )

    @Test
    fun onlyOwnerConfirmsRequest() {
        assertEquals(listOf(BookingStatus.CONFIRMED, BookingStatus.DECLINED), BookingFlow.allowed(details(BookingStatus.REQUESTED), owner.id))
        assertEquals(listOf(BookingStatus.CANCELLED), BookingFlow.allowed(details(BookingStatus.REQUESTED), renter.id))
    }

    @Test
    fun handoverNeedsBeforePhoto() {
        assertNotNull(BookingFlow.blocker(details(BookingStatus.CONFIRMED), BookingStatus.ACTIVE))
        assertNull(BookingFlow.blocker(details(BookingStatus.CONFIRMED, FixationType.BEFORE), BookingStatus.ACTIVE))
    }

    @Test
    fun returnNeedsAfterPhoto() {
        assertNotNull(BookingFlow.blocker(details(BookingStatus.ACTIVE, FixationType.BEFORE), BookingStatus.COMPLETED))
        assertNull(BookingFlow.blocker(details(BookingStatus.ACTIVE, FixationType.BEFORE, FixationType.AFTER), BookingStatus.COMPLETED))
    }

    @Test
    fun finishedRentalHasNoActions() {
        assertTrue(BookingFlow.allowed(details(BookingStatus.COMPLETED), owner.id).isEmpty())
        assertTrue(BookingFlow.allowed(details(BookingStatus.DECLINED), renter.id).isEmpty())
    }

    @Test
    fun missingPhotoBadgeBeforeHandover() {
        assertTrue(details(BookingStatus.CONFIRMED).missingPhoto)
        assertEquals(false, details(BookingStatus.CONFIRMED, FixationType.BEFORE).missingPhoto)
    }

    @Test
    fun counterpartIsTheOtherSide() {
        val d = details(BookingStatus.ACTIVE)
        assertEquals(renter, d.counterpart(owner.id))
        assertEquals(owner, d.counterpart(renter.id))
    }
}
