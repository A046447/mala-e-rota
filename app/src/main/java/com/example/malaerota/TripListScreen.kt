package com.example.malaerota

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.malaerota.ui.theme.DeepForest
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

private enum class TripPage {
    LIST, DETAILS, LOGISTICS, BUDGET, ITINERARY, PACKING, PACKING_REVIEW,
    EXPENSES, RESERVATIONS, RESERVATION_DETAILS, PLACES, OFFLINE, COMPLETED, SETTINGS
}

private data class TripDateEdit(val tripId: String, val values: TripFormValues)

@Composable
fun TripListScreen(
    userId: String,
    database: MalaRotaDatabase,
    firestore: FirebaseFirestore?,
    onSignOut: (() -> Unit)? = null
) {
    val trips = remember { mutableStateListOf<Trip>() }
    var isConnectedToFirebase by remember { mutableStateOf(false) }
    val repository = remember(userId, database, firestore) { TripRepository(database, firestore, userId) }
    DisposableEffect(repository) {
        repository.start({ loaded -> trips.clear(); trips.addAll(loaded) }, { isConnectedToFirebase = it })
        onDispose { repository.stop() }
    }

    var showForm by remember { mutableStateOf(false) }
    var editingTripId by remember { mutableStateOf<String?>(null) }
    var selectedTripId by remember { mutableStateOf<String?>(null) }
    var selectedReservationId by remember { mutableStateOf<Int?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var pendingTripDelete by remember { mutableStateOf<Trip?>(null) }
    var currentPage by remember { mutableStateOf(TripPage.LIST) }
    var placesReturnPage by remember { mutableStateOf(TripPage.ITINERARY) }
    var pendingDateEdit by remember { mutableStateOf<TripDateEdit?>(null) }

    fun updateTrip(tripId: String, update: (Trip) -> Trip) {
        val index = trips.indexOfFirst { it.id == tripId }
        if (index < 0) return
        val changed = update(trips[index]).copy(updatedAt = System.currentTimeMillis())
        trips[index] = changed
        repository.saveTrip(changed)
    }

    val appNavigation = AppNavigation(
        selected = when (currentPage) {
            TripPage.PACKING, TripPage.PACKING_REVIEW -> AppSection.BAG
            TripPage.EXPENSES, TripPage.BUDGET -> AppSection.EXPENSES
            TripPage.RESERVATIONS, TripPage.RESERVATION_DETAILS -> AppSection.RESERVATIONS
            else -> AppSection.HOME
        },
        onSelect = { section ->
            when (section) {
                AppSection.HOME -> { selectedTripId = null; currentPage = TripPage.LIST }
                AppSection.BAG -> if (selectedTripId != null) currentPage = TripPage.PACKING
                AppSection.EXPENSES -> if (selectedTripId != null) currentPage = TripPage.EXPENSES
                AppSection.RESERVATIONS -> if (selectedTripId != null) currentPage = TripPage.RESERVATIONS
            }
        }
    )
    CompositionLocalProvider(LocalAppNavigation provides appNavigation) {
    val selectedTrip = trips.firstOrNull { it.id == selectedTripId }
    if (selectedTrip != null) {
        when (currentPage) {
            TripPage.DETAILS -> TripDetailsScreen(
                trip = selectedTrip,
                onBack = { selectedTripId = null; currentPage = TripPage.LIST },
                onEditTrip = { editingTripId = selectedTrip.id; showForm = true },
                onOpenLogistics = { currentPage = TripPage.LOGISTICS },
                onOpenBudget = { currentPage = TripPage.BUDGET },
                onOpenItinerary = { currentPage = TripPage.ITINERARY },
                onOpenPlaces = { placesReturnPage = TripPage.DETAILS; currentPage = TripPage.PLACES },
                onOpenPacking = { currentPage = TripPage.PACKING },
                onOpenExpenses = { currentPage = TripPage.EXPENSES },
                onOpenReservations = { currentPage = TripPage.RESERVATIONS },
                onOpenOffline = { currentPage = TripPage.OFFLINE },
                onOpenCompleted = { currentPage = TripPage.COMPLETED }
            )
            TripPage.LOGISTICS -> LogisticsScreen(selectedTrip,
                onSave = { transport, from, accommodation ->
                    updateTrip(selectedTrip.id) { it.copy(transport = transport, departureLocation = from, accommodation = accommodation) }
                    currentPage = TripPage.DETAILS
                }, onBack = { currentPage = TripPage.DETAILS }, onDiscoverLodging = {
                    placesReturnPage = TripPage.LOGISTICS
                    currentPage = TripPage.PLACES
                })
            TripPage.BUDGET -> BudgetScreen(selectedTrip, selectedTrip.expenses,
                onSaveBudget = { amount, breakdown -> updateTrip(selectedTrip.id) {
                    it.copy(budget = amount, budgetBreakdown = breakdown)
                }; currentPage = TripPage.DETAILS },
                onBack = { currentPage = TripPage.DETAILS })
            TripPage.ITINERARY -> ItineraryScreen(
                trip = selectedTrip,
                onSaveActivity = { activity -> updateTrip(selectedTrip.id) { trip ->
                    val id = if (activity.id == 0) (trip.activities.maxOfOrNull { it.id } ?: 0) + 1 else activity.id
                    val exists = trip.activities.any { it.id == id }
                    trip.copy(activities = if (exists) trip.activities.map { if (it.id == id) activity.copy(id = id) else it }
                        else trip.activities + activity.copy(id = id))
                } },
                onDeleteActivity = { id -> updateTrip(selectedTrip.id) { it.copy(activities = it.activities.filterNot { a -> a.id == id }) } },
                onOpenPlaces = { placesReturnPage = TripPage.ITINERARY; currentPage = TripPage.PLACES },
                onBack = { currentPage = TripPage.DETAILS }
            )
            TripPage.PLACES -> PlacesScreen(
                destination = selectedTrip.destination,
                dayCount = tripDayCount(selectedTrip),
                interests = selectedTrip.interests,
                pace = selectedTrip.pace,
                departureDate = selectedTrip.departureDate,
                returnDate = selectedTrip.returnDate,
                onAddToItinerary = { title, day -> updateTrip(selectedTrip.id) { trip ->
                    val id = (trip.activities.maxOfOrNull { it.id } ?: 0) + 1
                    trip.copy(activities = trip.activities + TripActivity(id, day, title = title, location = title))
                }; currentPage = TripPage.ITINERARY },
                onSaveAccommodation = { name -> updateTrip(selectedTrip.id) { it.copy(accommodation = name) }; currentPage = TripPage.LOGISTICS },
                onBack = { currentPage = placesReturnPage },
                backLabel = if (placesReturnPage == TripPage.DETAILS) "Voltar à viagem" else if (placesReturnPage == TripPage.LOGISTICS) "Voltar ao transporte" else "Voltar ao itinerário",
                initialSearchType = if (placesReturnPage == TripPage.LOGISTICS) PlaceSearchType.ACCOMMODATION else PlaceSearchType.ACTIVITIES
            )
            TripPage.PACKING -> PackingScreen(
                trip = selectedTrip,
                items = selectedTrip.packingItems,
                onAddItem = { item -> updateTrip(selectedTrip.id) { it.copy(packingItems = it.packingItems + item) } },
                onUpdateItem = { changed -> updateTrip(selectedTrip.id) { trip -> trip.copy(packingItems = trip.packingItems.map { if (it.id == changed.id) changed else it }) } },
                onDeleteItem = { id -> updateTrip(selectedTrip.id) { it.copy(packingItems = it.packingItems.filterNot { p -> p.id == id }) } },
                onUseSuggestions = { updateTrip(selectedTrip.id) { it.copy(packingItems = suggestedPackingList(it)) } },
                onReview = { currentPage = TripPage.PACKING_REVIEW },
                onBack = { currentPage = TripPage.DETAILS }
            )
            TripPage.PACKING_REVIEW -> PackingReviewScreen(selectedTrip,
                onBack = { currentPage = TripPage.PACKING }, onOpenPacking = { currentPage = TripPage.PACKING })
            TripPage.EXPENSES -> ExpensesScreen(
                trip = selectedTrip,
                expenses = selectedTrip.expenses,
                onAddExpense = { description, amount, category -> updateTrip(selectedTrip.id) { trip ->
                    val id = (trip.expenses.maxOfOrNull { it.id } ?: 0) + 1
                    trip.copy(expenses = trip.expenses + ExpenseEntry(id, description, amount, category, todayLabel()))
                } },
                onDeleteExpense = { id -> updateTrip(selectedTrip.id) { it.copy(expenses = it.expenses.filterNot { e -> e.id == id }) } },
                onBack = { currentPage = TripPage.DETAILS }
            )
            TripPage.RESERVATIONS -> ReservationsScreen(
                trip = selectedTrip,
                onSave = { reservation -> updateTrip(selectedTrip.id) { trip ->
                    val id = if (reservation.id == 0) (trip.reservations.maxOfOrNull { it.id } ?: 0) + 1 else reservation.id
                    val exists = trip.reservations.any { it.id == id }
                    trip.copy(reservations = if (exists) trip.reservations.map { if (it.id == id) reservation.copy(id = id) else it }
                        else trip.reservations + reservation.copy(id = id))
                } },
                onDelete = { id -> updateTrip(selectedTrip.id) { it.copy(reservations = it.reservations.filterNot { r -> r.id == id }) } },
                onDetails = { selectedReservationId = it.id; currentPage = TripPage.RESERVATION_DETAILS },
                onBack = { currentPage = TripPage.DETAILS }
            )
            TripPage.RESERVATION_DETAILS -> selectedTrip.reservations.firstOrNull { it.id == selectedReservationId }?.let {
                ReservationDetailsScreen(it, onBack = { currentPage = TripPage.RESERVATIONS })
            } ?: run { currentPage = TripPage.RESERVATIONS }
            TripPage.OFFLINE -> OfflineTripScreen(selectedTrip, onBack = { currentPage = TripPage.DETAILS })
            TripPage.COMPLETED -> TripCompletedScreen(selectedTrip,
                onBack = { currentPage = TripPage.DETAILS },
                onToggleArchive = {
                    updateTrip(selectedTrip.id) { it.copy(archived = !it.archived) }
                    selectedTripId = null
                    currentPage = TripPage.LIST
                })
            TripPage.SETTINGS -> SettingsScreen(onBack = { currentPage = TripPage.DETAILS }, onSignOut = onSignOut)
            TripPage.LIST -> Unit
        }
    } else if (currentPage == TripPage.SETTINGS) {
        SettingsScreen(onBack = { currentPage = TripPage.LIST }, onSignOut = onSignOut)
    } else {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = { AppBottomNavigation() },
        ) { contentPadding ->
            Column(Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp, vertical = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("MALA & ROTA  ✦", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Row {
                        TextButton(onClick = { currentPage = TripPage.SETTINGS }) { Text("Definições") }
                        if (onSignOut != null) TextButton(onClick = onSignOut) { Text("Sair") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = if (firestore != null && isConnectedToFirebase) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape
                ) {
                    Text(
                        text = when {
                            firestore == null -> "  ●  Guardado neste dispositivo  "
                            isConnectedToFirebase -> "  ●  Ligado ao Firebase  "
                            else -> "  ●  Offline · dados guardados localmente  "
                        }, modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text("Olá! Para onde vamos?", style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text("Planeia a próxima viagem e organiza tudo num só lugar.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val visibleTrips = trips.filter { it.archived == showArchived }
                val featuredTrip = visibleTrips.firstOrNull()
                Button(onClick = { editingTripId = null; showForm = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("＋  Criar viagem") }
                Spacer(Modifier.height(14.dp))
                Spacer(Modifier.height(18.dp))
                if (!showArchived && featuredTrip != null) {
                    Card(Modifier.fillMaxWidth().clickable { selectedTripId = featuredTrip.id; currentPage = TripPage.DETAILS },
                        colors = CardDefaults.cardColors(containerColor = DeepForest), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Text("PRÓXIMA VIAGEM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(featuredTrip.destination, style = MaterialTheme.typography.headlineSmall, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                            Text("${if (featuredTrip.departureDate.isBlank() || featuredTrip.returnDate.isBlank()) "Datas por definir" else "${formatTripDate(featuredTrip.departureDate)} – ${formatTripDate(featuredTrip.returnDate)}"} · ${if (featuredTrip.travelers == 1) "1 viajante" else "${featuredTrip.travelers} viajantes"}",
                                style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = .82f))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Acesso rápido", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Mala" to TripPage.PACKING, "Despesas" to TripPage.EXPENSES, "Reservas" to TripPage.RESERVATIONS).forEach { (label, page) ->
                            Card(Modifier.weight(1f).clickable { selectedTripId = featuredTrip.id; currentPage = page },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp)) {
                                Text(label, Modifier.padding(horizontal = 10.dp, vertical = 13.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showArchived = false }) { Text(if (!showArchived) "● Ativas" else "Ativas") }
                    TextButton(onClick = { showArchived = true }) { Text(if (showArchived) "● Arquivadas" else "Arquivadas") }
                }
                if (visibleTrips.isEmpty()) {
                    Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("✦", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.height(12.dp))
                        EmptyState(if (showArchived) "Sem viagens arquivadas" else "A próxima aventura começa aqui",
                            if (showArchived) "As viagens arquivadas aparecem aqui e podem ser restauradas." else "Cria uma viagem para preparar a mala e organizar os dias.")
                    }
                } else {
                    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(visibleTrips, key = { it.id }) { trip ->
                            Card(Modifier.fillMaxWidth().clickable { selectedTripId = trip.id; currentPage = TripPage.DETAILS },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                                Column(Modifier.padding(18.dp)) {
                                    Text(trip.destination, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(5.dp))
                                    val dateSummary = when {
                                        trip.departureDate.isBlank() && trip.returnDate.isBlank() -> "Datas por definir"
                                        trip.departureDate.isBlank() -> "Partida por definir · regresso ${formatTripDate(trip.returnDate)}"
                                        trip.returnDate.isBlank() -> "Partida ${formatTripDate(trip.departureDate)} · regresso por definir"
                                        else -> "${formatTripDate(trip.departureDate)} – ${formatTripDate(trip.returnDate)}"
                                    }
                                    val travelersLabel = if (trip.travelers == 1) "1 viajante" else "${trip.travelers} viajantes"
                                    Text("$dateSummary · $travelersLabel",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(5.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Text("${trip.activities.size} ${if (trip.activities.size == 1) "atividade" else "atividades"} · ${trip.packingItems.size} ${if (trip.packingItems.size == 1) "artigo" else "artigos"} · ${trip.reservations.size} ${if (trip.reservations.size == 1) "reserva" else "reservas"}",
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row {
                                            TextButton(onClick = { pendingTripDelete = trip }) { Text("Eliminar") }
                                            Text("Abrir  ›", modifier = Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showForm) {
        val editing = trips.firstOrNull { it.id == editingTripId }
        TripFormDialog(initial = editing, onDismiss = { showForm = false; editingTripId = null }) { values ->
            if (editing == null) {
                val trip = Trip(id = UUID.randomUUID().toString(), destination = values.destination,
                    departureDate = values.departure, returnDate = values.returnDate, travelers = values.travelers,
                    transport = values.transport, departureLocation = values.departureLocation,
                    accommodation = values.accommodation, budget = values.budget, budgetBreakdown = values.budgetBreakdown,
                    interests = values.interests, pace = values.pace)
                trips.add(trip); repository.saveTrip(trip)
                selectedTripId = trip.id; currentPage = TripPage.DETAILS
            } else {
                val newDayCount = (java.time.temporal.ChronoUnit.DAYS.between(
                    parseTripDate(values.departure)!!, parseTripDate(values.returnDate)!!
                ).toInt() + 1).coerceIn(1, 60)
                val outOfRange = editing.activities.filter { it.day > newDayCount }
                if (outOfRange.isNotEmpty()) {
                    pendingDateEdit = TripDateEdit(editing.id, values)
                } else updateTrip(editing.id) { it.copy(destination = values.destination, departureDate = values.departure,
                    returnDate = values.returnDate, travelers = values.travelers, transport = values.transport,
                    departureLocation = values.departureLocation, accommodation = values.accommodation,
                    budget = values.budget, budgetBreakdown = values.budgetBreakdown,
                    interests = values.interests, pace = values.pace) }
            }
            showForm = false; editingTripId = null
        }
    }

    pendingDateEdit?.let { edit ->
        val trip = trips.firstOrNull { it.id == edit.tripId }
        if (trip != null) {
            val newDayCount = (java.time.temporal.ChronoUnit.DAYS.between(
                parseTripDate(edit.values.departure)!!, parseTripDate(edit.values.returnDate)!!
            ).toInt() + 1).coerceIn(1, 60)
            val outOfRange = trip.activities.filter { it.day > newDayCount }
            ActivitiesOutOfRangeDialog(
                activities = outOfRange,
                lastValidDay = newDayCount,
                onCancel = { pendingDateEdit = null },
                onConfirm = { choices ->
                    updateTrip(edit.tripId) { current ->
                        current.copy(
                            destination = edit.values.destination, departureDate = edit.values.departure,
                            returnDate = edit.values.returnDate, travelers = edit.values.travelers,
                            transport = edit.values.transport, departureLocation = edit.values.departureLocation,
                            accommodation = edit.values.accommodation, budget = edit.values.budget,
                            budgetBreakdown = edit.values.budgetBreakdown,
                            interests = edit.values.interests, pace = edit.values.pace,
                            activities = current.activities.mapNotNull { activity ->
                                if (activity.day <= newDayCount) activity
                                else choices[activity.id]?.let { newDay -> activity.copy(day = newDay) }
                            }
                        )
                    }
                    pendingDateEdit = null
                }
            )
        } else pendingDateEdit = null
    }

    pendingTripDelete?.let { trip ->
        AlertDialog(onDismissRequest = { pendingTripDelete = null },
            title = { Text("Eliminar viagem?") },
            text = { Text("A viagem “${trip.destination}” e os dados associados serão removidos deste dispositivo e da conta Firebase.") },
            confirmButton = { TextButton(onClick = {
                repository.deleteTrip(trip.id)
                trips.removeAll { it.id == trip.id }
                pendingTripDelete = null
            }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { pendingTripDelete = null }) { Text("Cancelar") } })
    }
}
