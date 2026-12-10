package com.example.malaerota

data class Trip(
    val id: String,
    val destination: String,
    val departureDate: String = "",
    val returnDate: String = "",
    val travelers: Int = 1,
    val transport: String = "",
    val departureLocation: String = "",
    val accommodation: String = "",
    val budget: Double = 0.0,
    val budgetBreakdown: Map<String, Double> = emptyMap(),
    val interests: List<String> = emptyList(),
    val pace: String = "Equilibrado",
    val activities: List<TripActivity> = emptyList(),
    val packingItems: List<PackingEntry> = emptyList(),
    val expenses: List<ExpenseEntry> = emptyList(),
    val reservations: List<ReservationEntry> = emptyList(),
    val archived: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class TripActivity(
    val id: Int,
    val day: Int = 1,
    val time: String = "",
    val title: String,
    val location: String = "",
    val notes: String = ""
)

data class PackingEntry(
    val id: Int,
    val name: String,
    val packed: Boolean = false,
    val category: String = "Outros",
    val quantity: Int = 1,
    val essential: Boolean = false,
    val packedQuantity: Int = if (packed) quantity else 0
)

data class ExpenseEntry(
    val id: Int,
    val description: String,
    val amount: Double,
    val category: String = "Outros",
    val date: String = ""
)

data class ReservationEntry(
    val id: Int,
    val title: String,
    val type: String = "Outros",
    val reference: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val notes: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val address: String = ""
)
