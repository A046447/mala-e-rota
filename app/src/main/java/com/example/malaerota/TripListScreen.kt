package com.example.malaerota

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

private enum class TripPage { LIST, DETAILS, ITINERARY, PACKING, EXPENSES }

@Composable
fun TripListScreen(
    userId: String,
    database: MalaRotaDatabase,
    firestore: FirebaseFirestore?,
    onSignOut: (() -> Unit)? = null
) {
    val trips = remember { mutableStateListOf<Trip>() }
    var firebaseConnected by remember { mutableStateOf(false) }
    val repository = remember(userId, database, firestore) { TripRepository(database, firestore, userId) }
    DisposableEffect(repository) {
        repository.start({ loaded -> trips.clear(); trips.addAll(loaded) }, { firebaseConnected = it })
        onDispose { repository.stop() }
    }

    var selectedTripId by remember { mutableStateOf<String?>(null) }
    var currentPage by remember { mutableStateOf(TripPage.LIST) }
    var showForm by remember { mutableStateOf(false) }
    var editingTripId by remember { mutableStateOf<String?>(null) }
    val selectedTrip = trips.firstOrNull { it.id == selectedTripId }
    val editingTrip = trips.firstOrNull { it.id == editingTripId }

    fun updateTrip(id: String, update: (Trip) -> Trip) {
        val index = trips.indexOfFirst { it.id == id }
        if (index < 0) return
        val changed = update(trips[index]).copy(updatedAt = System.currentTimeMillis())
        trips[index] = changed
        repository.saveTrip(changed)
    }

    val navigation = AppNavigation(
        selected = when (currentPage) {
            TripPage.PACKING -> AppSection.BAG
            TripPage.EXPENSES -> AppSection.EXPENSES
            else -> AppSection.HOME
        },
        onSelect = { section ->
            when (section) {
                AppSection.HOME -> { selectedTripId = null; currentPage = TripPage.LIST }
                AppSection.BAG -> if (selectedTrip != null) currentPage = TripPage.PACKING
                AppSection.EXPENSES -> if (selectedTrip != null) currentPage = TripPage.EXPENSES
            }
        }
    )

    CompositionLocalProvider(LocalAppNavigation provides navigation) {
        if (selectedTrip != null) {
            when (currentPage) {
                TripPage.DETAILS -> TripDetailsScreen(
                    trip = selectedTrip,
                    activityCount = selectedTrip.activities.size,
                    packedCount = selectedTrip.packingItems.count { it.packed },
                    expenseTotal = selectedTrip.expenses.sumOf { it.amount },
                    onBack = { selectedTripId = null; currentPage = TripPage.LIST },
                    onOpenItinerary = { currentPage = TripPage.ITINERARY },
                    onOpenPacking = { currentPage = TripPage.PACKING },
                    onOpenExpenses = { currentPage = TripPage.EXPENSES },
                    onEditTrip = { editingTripId = selectedTrip.id; showForm = true },
                    onAddPackingSuggestions = { suggestions ->
                        var added = 0
                        updateTrip(selectedTrip.id) { trip ->
                            val items = trip.packingItems.toMutableList()
                            suggestions.forEach { suggestion ->
                                if (items.none { it.name.trim().equals(suggestion.name, ignoreCase = true) }) {
                                    val id = (items.maxOfOrNull { it.id } ?: 0) + 1
                                    items.add(
                                        PackingEntry(
                                            id = id,
                                            name = suggestion.name,
                                            category = suggestion.category,
                                            quantity = suggestion.quantity,
                                        )
                                    )
                                    added++
                                }
                            }
                            trip.copy(packingItems = items)
                        }
                        added
                    }
                )
                TripPage.ITINERARY -> ItineraryScreen(
                    destination = selectedTrip.destination,
                    activities = selectedTrip.activities.map { it.title },
                    onAddActivity = { title -> updateTrip(selectedTrip.id) { trip ->
                        val id = (trip.activities.maxOfOrNull { it.id } ?: 0) + 1
                        trip.copy(activities = trip.activities + TripActivity(id, title = title))
                    } },
                    onBack = { currentPage = TripPage.DETAILS }
                )
                TripPage.PACKING -> PackingScreen(
                    destination = selectedTrip.destination,
                    items = selectedTrip.packingItems,
                    onAddItem = { name -> updateTrip(selectedTrip.id) { trip ->
                        val id = (trip.packingItems.maxOfOrNull { it.id } ?: 0) + 1
                        trip.copy(packingItems = trip.packingItems + PackingEntry(id, name))
                    } },
                    onToggleItem = { itemId -> updateTrip(selectedTrip.id) { trip ->
                        trip.copy(packingItems = trip.packingItems.map { item ->
                            if (item.id == itemId) item.copy(packed = !item.packed,
                                packedQuantity = if (item.packed) 0 else item.quantity) else item
                        })
                    } },
                    onBack = { currentPage = TripPage.DETAILS }
                )
                TripPage.EXPENSES -> ExpensesScreen(
                    destination = selectedTrip.destination,
                    expenses = selectedTrip.expenses,
                    onAddExpense = { description, amount -> updateTrip(selectedTrip.id) { trip ->
                        val id = (trip.expenses.maxOfOrNull { it.id } ?: 0) + 1
                        trip.copy(expenses = trip.expenses + ExpenseEntry(id, description, amount))
                    } },
                    onBack = { currentPage = TripPage.DETAILS }
                )
                TripPage.LIST -> Unit
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = { AppBottomNavigation() },
                floatingActionButton = {
                    FloatingActionButton(onClick = { editingTripId = null; showForm = true }) { Text("+") }
                }
            ) { insets ->
                Column(
                    Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text("MALA & ROTA", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("As minhas viagens", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                    Text("Planeia cada detalhe num só lugar.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(if (firestore == null) "Guardado neste dispositivo" else if (firebaseConnected)
                        "Sincronizado com Firebase" else "A aguardar ligação ao Firebase",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(18.dp))
                    if (trips.isEmpty()) EmptyState("Ainda não tens viagens", "Toca no + para criar a tua primeira viagem.")
                    trips.filterNot { it.archived }.forEach { trip ->
                        AppCard(Modifier.padding(bottom = 10.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(trip.destination, style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                Text("${trip.departureDate} – ${trip.returnDate} · ${trip.travelers} viajante(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (trip.transport.isNotBlank()) Text(trip.transport,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { selectedTripId = trip.id; currentPage = TripPage.DETAILS }) { Text("Abrir") }
                                    TextButton(onClick = { editingTripId = trip.id; showForm = true }) { Text("Editar") }
                                }
                            }
                        }
                    }
                    if (onSignOut != null) TextButton(onClick = onSignOut) { Text("Terminar sessão") }
                }
            }
        }
    }

    if (showForm) TripFormDialog(initial = editingTrip, onDismiss = { showForm = false }) { values ->
        val previous = editingTrip
        val trip = Trip(
            id = previous?.id ?: UUID.randomUUID().toString(),
            destination = values.destination,
            departureDate = values.departure,
            returnDate = values.returnDate,
            travelers = values.travelers,
            transport = values.transport,
            departureLocation = values.departureLocation,
            accommodation = values.accommodation,
            budget = values.budget,
            budgetBreakdown = values.budgetBreakdown,
            activities = previous?.activities.orEmpty(),
            packingItems = previous?.packingItems.orEmpty(),
            expenses = previous?.expenses.orEmpty(),
            reservations = previous?.reservations.orEmpty(),
            archived = previous?.archived ?: false
        )
        val index = trips.indexOfFirst { it.id == trip.id }
        if (index >= 0) trips[index] = trip else trips.add(trip)
        repository.saveTrip(trip)
        showForm = false
    }
}
