package com.example.malaerota

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
    activityCount: Int,
    packedCount: Int,
    expenseTotal: Double,
    onBack: () -> Unit,
    onOpenItinerary: () -> Unit,
    onOpenPacking: () -> Unit,
    onOpenExpenses: () -> Unit,
    onEditTrip: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Top
    ) {
        TextButton(onClick = onBack) {
            Text("← As minhas viagens")
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = trip.destination,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Resumo da viagem",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onEditTrip != null) {
            TextButton(onClick = onEditTrip) { Text("Editar dados da viagem") }
        }
        Spacer(Modifier.height(20.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Atividades: " + activityCount)
                Text("Artigos preparados: " + packedCount)
                Text("Despesas: " + String.format("%.2f €", expenseTotal))
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onOpenItinerary, modifier = Modifier.fillMaxWidth()) {
            Text("Itinerário")
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onOpenPacking, modifier = Modifier.fillMaxWidth()) {
            Text("Lista da mala")
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onOpenExpenses, modifier = Modifier.fillMaxWidth()) {
            Text("Despesas")
        }
    }
}

