package com.example.malaerota

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun PlacesScreen(
    destination: String,
    dayCount: Int,
    interests: List<String>,
    pace: String,
    departureDate: String,
    returnDate: String,
    onAddToItinerary: (String, Int) -> Unit,
    onSaveAccommodation: (String) -> Unit,
    onBack: () -> Unit,
    backLabel: String = "Voltar ao itinerário",
    initialSearchType: PlaceSearchType = PlaceSearchType.ACTIVITIES
) {
    val scope = rememberCoroutineScope()
    var places by remember(destination) { mutableStateOf<List<PlaceSuggestion>>(emptyList()) }
    var error by remember(destination) { mutableStateOf("") }
    var loading by remember(destination) { mutableStateOf(false) }
    var selectedDay by remember { mutableIntStateOf(1) }
    var searchType by remember(destination) { mutableStateOf(initialSearchType) }
    var tripWeather by remember(destination, departureDate, returnDate) { mutableStateOf<TripWeatherSummary?>(null) }
    var forecastMessage by remember(destination, departureDate, returnDate) { mutableStateOf("A consultar a previsão para a viagem…") }
    val dayWeather = tripWeather?.days?.getOrNull(selectedDay - 1)
    val indoorCategories = setOf("Museu", "Galeria", "História e património", "Restaurante", "Café")
    val weatherSortedPlaces = remember(places, dayWeather, pace) {
        val rainExpected = (dayWeather?.precipitationProbability ?: 0) >= 40
        places.sortedWith(
            compareBy<PlaceSuggestion> { place ->
                when {
                    dayWeather == null -> 1
                    rainExpected && place.category in indoorCategories -> 0
                    !rainExpected && place.category !in indoorCategories -> 0
                    else -> 1
                }
            }.thenBy { place ->
                when (pace) {
                    "Calmo" -> if (place.category in setOf("Museu", "Galeria", "Miradouro", "Café")) 0 else 1
                    "Intenso" -> if (place.category in setOf("Atividade ao ar livre", "Ponto de interesse", "Parque")) 0 else 1
                    else -> 0
                }
            }.thenBy { it.name.lowercase() }
        )
    }
    val visiblePlaces = weatherSortedPlaces

    LaunchedEffect(destination, departureDate, returnDate) {
        forecastMessage = "A consultar a previsão para a viagem…"
        try {
            tripWeather = WeatherApi.forecastForTrip(destination, departureDate, returnDate)
            forecastMessage = if (tripWeather == null)
                "A previsão para estas datas ainda não está disponível. Consulta novamente até 16 dias antes da partida."
            else ""
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            tripWeather = null
            forecastMessage = "Não foi possível consultar a previsão. As sugestões continuam disponíveis sem este ajuste."
        }
    }

    AppPage(if (searchType == PlaceSearchType.ACTIVITIES) "Atividades no destino" else "Alojamentos no destino", destination, backLabel, onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = searchType == PlaceSearchType.ACTIVITIES,
                onClick = { searchType = PlaceSearchType.ACTIVITIES; places = emptyList(); error = "" },
                label = { Text("Atividades") })
            FilterChip(selected = searchType == PlaceSearchType.ACCOMMODATION,
                onClick = { searchType = PlaceSearchType.ACCOMMODATION; places = emptyList(); error = "" },
                label = { Text("Alojamentos") })
        }
        Text(if (searchType == PlaceSearchType.ACTIVITIES)
            "Sugestões registadas no OpenStreetMap. A pesquisa precisa de Internet."
        else "Alojamentos registados no OpenStreetMap, sem preços nem disponibilidade em tempo real.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("© OpenStreetMap contributors · dados sob ODbL", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (searchType == PlaceSearchType.ACTIVITIES) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..dayCount).forEach { day ->
                FilterChip(selected = selectedDay == day, onClick = { selectedDay = day }, label = { Text("Dia $day") })
            }
        }
        if (searchType == PlaceSearchType.ACTIVITIES) {
            AppCard {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("Sugestões para o dia $selectedDay · ${tripDateForDay(
                        Trip(id = "suggestion", destination = destination, departureDate = departureDate, returnDate = returnDate),
                        selectedDay
                    )}", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (dayWeather == null) forecastMessage
                        else "${dayWeather.minimumC.toInt()}–${dayWeather.maximumC.toInt()} °C · ${dayWeather.precipitationProbability}% de probabilidade de chuva. As sugestões interiores ou exteriores são ordenadas de acordo com esta previsão.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Interesses: ${interests.joinToString().ifBlank { "todos" }} · Ritmo: $pace",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Button(enabled = !loading, onClick = {
            loading = true; error = ""
            scope.launch {
                try { places = PlacesApi.find(destination, searchType, if (searchType == PlaceSearchType.ACTIVITIES) interests else emptyList()) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (e: Exception) { error = e.localizedMessage ?: "Não foi possível procurar locais." }
                finally { loading = false }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "A procurar…" else if (places.isEmpty()) "Procurar locais" else "Atualizar sugestões") }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall)
        if (places.isEmpty() && !loading && error.isBlank()) {
            EmptyState(if (searchType == PlaceSearchType.ACTIVITIES) "Descobre o que há por perto" else "Procura um alojamento",
                if (searchType == PlaceSearchType.ACTIVITIES) "A aplicação procura atrações, museus, miradouros, cafés e restaurantes registados na zona."
                else "A aplicação procura hotéis, hostels, casas de hóspedes e apartamentos registados na zona.")
        } else if (places.isNotEmpty()) {
            Text("${places.size} sugestões", style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visiblePlaces, key = { it.name }) { place ->
                    AppCard {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(place.category.uppercase(), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(place.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(place.detail, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = {
                                if (searchType == PlaceSearchType.ACTIVITIES) onAddToItinerary(place.name, selectedDay)
                                else onSaveAccommodation(place.name)
                            }, modifier = Modifier.align(androidx.compose.ui.Alignment.End)) {
                                Text(if (searchType == PlaceSearchType.ACTIVITIES) "Adicionar ao dia $selectedDay" else "Usar como opção de alojamento")
                            }
                        }
                    }
                }
            }
        }
    }
}
