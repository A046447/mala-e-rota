package pt.malaerota.validation

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

const val MAX_TRIP_DAYS = 60

private val tripDateFormatter = DateTimeFormatter
    .ofPattern("dd/MM/uuuu")
    .withResolverStyle(ResolverStyle.STRICT)

/** Accepts real dates in dd/MM/yyyy order, with a maximum inclusive duration of 60 days. */
fun validTripDates(start: String, end: String): Boolean = runCatching {
    val departure = LocalDate.parse(start.trim(), tripDateFormatter)
    val returnDate = LocalDate.parse(end.trim(), tripDateFormatter)
    !returnDate.isBefore(departure) &&
        ChronoUnit.DAYS.between(departure, returnDate) + 1 <= MAX_TRIP_DAYS
}.getOrDefault(false)

/** Returns a traveler count only when the input is a positive whole number. */
fun positiveTravelerCount(value: String): Int? =
    value.trim().toIntOrNull()?.takeIf { it > 0 }

/** Calculates the inclusive trip length, defaulting to one day for invalid input. */
fun tripDayCount(start: String, end: String): Int = runCatching {
    val departure = LocalDate.parse(start.trim(), tripDateFormatter)
    val returnDate = LocalDate.parse(end.trim(), tripDateFormatter)
    ChronoUnit.DAYS.between(departure, returnDate).toInt() + 1
}.getOrDefault(1).coerceIn(1, MAX_TRIP_DAYS)
