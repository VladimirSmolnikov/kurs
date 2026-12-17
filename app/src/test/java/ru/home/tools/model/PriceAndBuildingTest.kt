package ru.home.tools.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PriceAndBuildingTest {

    @Test
    fun priceLabels() {
        assertEquals("150 ₽/день", Price.PerDay(150).label)
        assertEquals("Договорная", Price.Negotiable.label)
        assertEquals("Бесплатно", Price.Free.label)
    }

    @Test
    fun totalForSeveralDays() {
        assertEquals("450 ₽ за 3 дня", Price.PerDay(150).totalFor(3))
        assertEquals("100 ₽ за 1 день", Price.PerDay(100).totalFor(1))
        assertEquals("бесплатно", Price.Free.totalFor(5))
    }

    @Test
    fun walkingTimeAcrossTheYard() {
        assertEquals(1, Building.K1.minutesTo(Building.K1))
        assertEquals(3, Building.K1.minutesTo(Building.K2))
        assertEquals(3, Building.K1.minutesTo(Building.K4))
        assertEquals(7, Building.K1.minutesTo(Building.K6))
        assertEquals(Building.K3.minutesTo(Building.K5), Building.K5.minutesTo(Building.K3))
    }

    @Test
    fun russianPluralForDays() {
        assertEquals(listOf("день", "дня", "дней", "дней", "день"), listOf(1, 2, 5, 11, 21).map(::daysWord))
    }

    @Test
    fun initialsFromName() {
        val u = User(1, "a", "Анна Смирнова", Building.K1, 2, "45", null, null, Role.RESIDENT, UserStatus.ACTIVE, 2023)
        assertEquals("АС", u.initials)
        assertEquals("36к1 · подъезд 2 · кв. 45", u.addressLine())
    }
}
