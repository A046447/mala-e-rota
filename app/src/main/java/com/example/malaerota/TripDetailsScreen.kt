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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    onEditTrip: (() -> Unit)? = null,
    onAddPackingSuggestions: (List<PackingSuggestion>) -> Int = { 0 }
) {
    val weatherScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var weather by remember(trip.destination) { mutableStateOf<WeatherConditions?>(null) }
    var weatherLoading by remember(trip.destination) { mutableStateOf(false) }
    var weatherError by remember(trip.destination) { mutableStateOf("") }
    var packingMessage by remember(trip.id) { mutableStateOf("") }
    val packingIdeas = remember(trip.id, trip.departureDate, trip.returnDate, trip.transport, weather) {
        packingSuggestions(trip, weather)
    }
    fun refreshWeather() {
        weatherScope.launch {
            weatherLoading = true
            weatherError = ""
            try {
                weather = WeatherApi.currentAt(trip.destination)
            } catch (error: Exception) {
                weather = null
                weatherError = error.message?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível consultar o tempo. Verifica a ligação à internet."
            } finally {
                weatherLoading = false
            }
        }
    }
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
        Spacer(Modifier.height(12.dp))
        AppCard {
            Column(Modifier.padding(18.dp)) {
                Text("Tempo no destino", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(weather?.location ?: trip.destination, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    weatherLoading -> Text("A consultar as condições atuais…")
                    weather != null -> {
                        val conditions = weather!!
                        Text("${conditions.temperatureC.roundToInt()}°C · ${weatherDescription(conditions.weatherCode)}",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("Sensação ${conditions.feelsLikeC.roundToInt()}°C · Humidade ${conditions.humidityPercent}%")
                        Text("Precipitação ${"%.1f".format(java.util.Locale.forLanguageTag("pt-PT"), conditions.precipitationMm)} mm · Vento ${conditions.windKmh.roundToInt()} km/h")
                        TextButton(onClick = ::refreshWeather) { Text("Atualizar") }
                    }
                    else -> {
                        Text(weatherError.ifBlank { "Consulta o tempo atual para adaptar as sugestões da mala." },
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = ::refreshWeather, enabled = !weatherLoading) { Text(if (weatherError.isBlank()) "Consultar o tempo" else "Tentar novamente") }
                    }
                }
                TextButton(onClick = { uriHandler.openUri("https://creativecommons.org/licenses/by/4.0/") }) {
                    Text("Fonte: Open-Meteo · CC BY 4.0", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        AppCard {
            Column(Modifier.padding(18.dp)) {
                Text("Sugestões para a mala", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (weather == null) "Lista inicial baseada na duração e no transporte. Consulta o tempo para receber sugestões meteorológicas."
                    else "Lista adaptada à duração, ao transporte e às condições meteorológicas atuais.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                packingIdeas.forEach { idea ->
                    Text("• ${idea.name} · ${idea.quantity} · ${idea.reason}", style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 5.dp))
                }
                if (packingMessage.isNotBlank()) Text(packingMessage, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp))
                Button(onClick = {
                    packingMessage = "${onAddPackingSuggestions(packingIdeas)} artigos novos adicionados à lista da mala."
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Adicionar sugestões à mala")
                }
                Text("O tempo apresentado é atual, não uma previsão para as datas futuras da viagem.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

