package com.example.malaerota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripValidationTest {
    @Test
    fun tripDatesMustBeRealOrderedAndAtMostSixtyDaysInclusive() {
        assertTrue(validTripDates("01/01/2025", "01/01/2025"))
        assertTrue(validTripDates("01/01/2025", "01/03/2025"))
        assertFalse(validTripDates("01/01/2025", "02/03/2025"))
        assertFalse(validTripDates("02/01/2025", "01/01/2025"))
        assertFalse(validTripDates("31/02/2025", "02/03/2025"))
        assertTrue(validTripDates("28/02/2024", "29/02/2024"))
        assertFalse(validTripDates("28/02/2025", "29/02/2025"))
        assertFalse(validTripDates("1/01/2025", "02/01/2025"))
        assertEquals(60, tripDayCount(Trip(1, "Teste", "Porto", "01/01/2025", "01/03/2025")))
    }

    @Test
    fun travelerCountMustBePositiveInteger() {
        assertEquals(5, positiveTravelerCount(" 5 "))
        listOf("", " ", "0", "-1", "1.5", "2147483648", "abc").forEach {
            assertNull("Expected '$it' to be rejected", positiveTravelerCount(it))
        }
    }
}

