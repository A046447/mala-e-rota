package com.example.malaerota

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private enum class TripPage {
    LIST, DETAILS, ITINERARY, PACKING, EXPENSES
}

@Composable
fun TripListScreen() {
    val trips = remember { mutableStateListOf<Trip>() }
    val activitiesByTrip = remember { mutableStateMapOf<Int, List<String>>() }
    val packingByTrip = remember { mutableStateMapOf<Int, List<PackingEntry>>() }
    val expensesByTrip = remember { mutableStateMapOf<Int, List<ExpenseEntry>>() }

    var nextTripId by remember { mutableIntStateOf(1) }
    var nextPackingId by remember { mutableIntStateOf(1) }
    var nextExpenseId by remember { mutableIntStateOf(1) }
    var showForm by remember { mutableStateOf(false) }
    var selectedTripId by remember { mutableStateOf<Int?>(null) }
    var currentPage by remember { mutableStateOf(TripPage.LIST) }

    val selectedTrip = trips.firstOrNull { it.id == selectedTripId }

    if (selectedTrip != null) {
        val activities = activitiesByTrip[selectedTrip.id].orEmpty()
        val packingItems = packingByTrip[selectedTrip.id].orEmpty()
        val expenses = expensesByTrip[selectedTrip.id].orEmpty()

        when (currentPage) {
            TripPage.DETAILS -> TripDetailsScreen(
                trip = selectedTrip,
                activityCount = activities.size,
                packedCount = packingItems.count { it.packed },
                expenseTotal = expenses.sumOf { it.amount },
                onBack = {
                    selectedTripId = null
                    currentPage = TripPage.LIST
                },
                onOpenItinerary = { currentPage = TripPage.ITINERARY },
                onOpenPacking = { currentPage = TripPage.PACKING },
                onOpenExpenses = { currentPage = TripPage.EXPENSES }
            )

            TripPage.ITINERARY -> ItineraryScreen(
                destination = selectedTrip.destination,
                activities = activities,
                onAddActivity = { name ->
                    activitiesByTrip[selectedTrip.id] = activities + name
                },
                onBack = { currentPage = TripPage.DETAILS }
            )

            TripPage.PACKING -> PackingScreen(
                destination = selectedTrip.destination,
                items = packingItems,
                onAddItem = { name ->
                    packingByTrip[selectedTrip.id] = packingItems + PackingEntry(
                        id = nextPackingId,
                        name = name
                    )
                    nextPackingId += 1
                },
                onToggleItem = { itemId ->
                    packingByTrip[selectedTrip.id] = packingItems.map { item ->
                        if (item.id == itemId) item.copy(packed = !item.packed) else item
                    }
                },
                onBack = { currentPage = TripPage.DETAILS }
            )

            TripPage.EXPENSES -> ExpensesScreen(
                destination = selectedTrip.destination,
                expenses = expenses,
                onAddExpense = { description, amount ->
                    expensesByTrip[selectedTrip.id] = expenses + ExpenseEntry(
                        id = nextExpenseId,
                        description = description,
                        amount = amount
                    )
                    nextExpenseId += 1
                },
                onBack = { currentPage = TripPage.DETAILS }
            )

            TripPage.LIST -> Unit
        }
    } else {
        Scaffold(
            floatingActionButton = {
                FloatingActionButton(onClick = { showForm = true }) {
                    Text("+", style = MaterialTheme.typography.headlineSmall)
                }
            }
        ) { contentPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(24.dp)
            ) {
                Text(
                    text = "MALA & ROTA",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "As minhas viagens",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(20.dp))

                if (trips.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Ainda não tens viagens.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Cria a primeira para começar a planear.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { showForm = true }) {
                            Text("Criar viagem")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(trips, key = { it.id }) { trip ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedTripId = trip.id
                                        currentPage = TripPage.DETAILS
                                    }
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = trip.destination,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Abrir viagem",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm && selectedTrip == null) {
        TripFormDialog(
            onDismiss = { showForm = false },
            onSave = { destination ->
                trips.add(Trip(id = nextTripId, destination = destination))
                nextTripId += 1
                showForm = false
            }
        )
    }
}

