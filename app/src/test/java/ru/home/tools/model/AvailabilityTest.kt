package ru.home.tools.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AvailabilityTest {

    private val today = LocalDate.now()

    private fun booking(from: Long, to: Long, status: BookingStatus) =
        Booking(1, 1, 2, today.plusDays(from), today.plusDays(to), status, 0)

    @Test
    fun onlyConfirmedAndActiveBlockDays() {
        val busy = Availability.busyDays(
            listOf(
                booking(1, 2, BookingStatus.CONFIRMED),
                booking(5, 5, BookingStatus.ACTIVE),
                booking(7, 9, BookingStatus.REQUESTED),
                booking(10, 12, BookingStatus.CANCELLED),
            ),
        )
        assertEquals(setOf(today.plusDays(1), today.plusDays(2), today.plusDays(5)), busy)
    }

    @Test
    fun stripMarksPastFreeAndBusy() {
        val strip = Availability.strip(listOf(booking(1, 1, BookingStatus.CONFIRMED)), today.minusDays(1), 4)
        assertEquals(listOf(DayState.PAST, DayState.FREE, DayState.BUSY, DayState.FREE), strip.map { it.second })
    }

    @Test
    fun rangeOverlappingBusyDayIsNotFree() {
        val bookings = listOf(booking(3, 4, BookingStatus.ACTIVE))
        assertFalse(Availability.isRangeFree(bookings, today.plusDays(2), today.plusDays(3)))
        assertTrue(Availability.isRangeFree(bookings, today.plusDays(5), today.plusDays(8)))
    }

    @Test
    fun bookingDaysAreInclusive() {
        assertEquals(3, booking(0, 2, BookingStatus.ACTIVE).days)
        assertEquals(0, Booking(1, 1, 2, null, null, BookingStatus.INQUIRY, 0).days)
    }
}
