package com.example.malaerota

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun TripDetailsScreen(
    trip: Trip,
    onBack: () -> Unit,
    onEditTrip: () -> Unit,
    onOpenLogistics: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenItinerary: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenPacking: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenReservations: () -> Unit,
    onOpenOffline: () -> Unit,
    onOpenCompleted: () -> Unit
) {
    val count = tripDayCount(trip)
    val totalPacked = trip.packingItems.sumOf { it.packedQuantity.coerceAtMost(it.quantity) }
    val units = trip.packingItems.sumOf { it.quantity }
    val spent = trip.expenses.sumOf { it.amount }
    val datesReady = trip.departureDate.isNotBlank() && trip.returnDate.isNotBlank()
    val itineraryReady = trip.activities.isNotEmpty()
    val bagProgress = if (units == 0) 0f else totalPacked.toFloat() / units
    val progress = ((if (datesReady) 1f else 0f) + (if (itineraryReady) 1f else 0f) + bagProgress) / 3f
    val dateSummary = when {
        trip.departureDate.isBlank() && trip.returnDate.isBlank() -> "Datas por definir"
        trip.departureDate.isBlank() -> "Partida por definir · regresso ${formatTripDate(trip.returnDate)}"
        trip.returnDate.isBlank() -> "Partida ${formatTripDate(trip.departureDate)} · regresso por definir"
        else -> "${formatTripDate(trip.departureDate)} – ${formatTripDate(trip.returnDate)}"
    }

    AppPage(trip.destination, "A tua viagem", "As minhas viagens", onBack) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            AppCard {
                Column(Modifier.padding(16.dp)) {
                    Text("Resumo geral", style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(dateSummary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${if (trip.travelers == 1) "1 viajante" else "${trip.travelers} viajantes"} · $count ${if (count == 1) "dia" else "dias"}${if (trip.transport.isNotBlank()) " · ${trip.transport}" else ""}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Ritmo: ${trip.pace} · Interesses: ${trip.interests.joinToString().ifBlank { "gerais" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (trip.accommodation.isNotBlank()) Text("Alojamento: ${trip.accommodation}",
                        style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onEditTrip) { Text("Editar viagem") }
                }
            }
            Spacer(Modifier.height(12.dp))
            AppCard {
                Column(Modifier.padding(16.dp)) {
                    Text("Preparação · ${(progress * 100).toInt()}%", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(7.dp))
                    androidx.compose.material3.LinearProgressIndicator(progress = { progress }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(7.dp))
                    Text("${if (units > 0) "$totalPacked/$units artigos preparados · " else ""}${trip.activities.size} ${if (trip.activities.size == 1) "atividade" else "atividades"} · ${trip.reservations.size} ${if (trip.reservations.size == 1) "reserva" else "reservas"}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            ActionCard("01", "Transporte e alojamento", trip.transport.ifBlank { "Adicionar detalhes" }, onOpenLogistics)
            Spacer(Modifier.height(8.dp))
            ActionCard("02", "Orçamento e despesas", if (trip.budget > 0) "${"%.2f".format(spent)} € de ${"%.2f".format(trip.budget)} €" else "Definir orçamento e acompanhar gastos", onOpenBudget)
            Spacer(Modifier.height(8.dp))
            ActionCard("03", "Preparar a mala", if (units > 0) "$totalPacked de $units unidades preparadas" else "Criar uma lista sugerida para esta viagem", onOpenPacking)
            Spacer(Modifier.height(8.dp))
            ActionCard("04", "Itinerário", "$count ${if (count == 1) "dia" else "dias"} · ${trip.activities.size} ${if (trip.activities.size == 1) "atividade" else "atividades"}", onOpenItinerary)
            Spacer(Modifier.height(8.dp))
            ActionCard("05", "Descobrir atividades", "Atrações, museus, miradouros e restaurantes em ${trip.destination}", onOpenPlaces)
            Spacer(Modifier.height(8.dp))
            ActionCard("06", "Registar despesa", "${trip.expenses.size} ${if (trip.expenses.size == 1) "registo" else "registos"} · consultar histórico", onOpenExpenses)
            Spacer(Modifier.height(8.dp))
            ActionCard("07", "Reservas", "${trip.reservations.size} ${if (trip.reservations.size == 1) "reserva guardada" else "reservas guardadas"}", onOpenReservations)
            Spacer(Modifier.height(8.dp))
            ActionCard("08", "Consulta sem Internet", "Viagem, mala, itinerário, despesas e reservas", onOpenOffline)
            Spacer(Modifier.height(8.dp))
            ActionCard("09", "Ver conclusão", "Balanço da viagem", onOpenCompleted)
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ActionCard(number: String, title: String, detail: String, onClick: () -> Unit) {
    AppCard {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(number, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
