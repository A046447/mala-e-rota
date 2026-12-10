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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

@Composable
fun PackingScreen(
    trip: Trip,
    items: List<PackingEntry>,
    onAddItem: (PackingEntry) -> Unit,
    onUpdateItem: (PackingEntry) -> Unit,
    onDeleteItem: (Int) -> Unit,
    onUseSuggestions: () -> Unit,
    onReview: () -> Unit,
    onBack: () -> Unit
) {
    var itemName by remember { mutableStateOf("") }
    var itemQuantity by remember { mutableStateOf("1") }
    var showError by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PackingEntry?>(null) }
    var weatherText by remember(trip.destination, trip.departureDate, trip.returnDate) {
        mutableStateOf("A consultar a previsão para as datas da viagem…")
    }
    var weatherItems by remember(trip.destination, trip.departureDate, trip.returnDate) {
        mutableStateOf<List<Pair<String, String>>>(emptyList())
    }
    val packedCount = items.sumOf { it.packedQuantity.coerceIn(0, it.quantity) }
    val totalCount = items.sumOf { it.quantity }

    LaunchedEffect(trip.destination, trip.departureDate, trip.returnDate) {
        weatherText = try {
            val weather = WeatherApi.forecastForTrip(trip.destination, trip.departureDate, trip.returnDate)
            if (weather == null) {
                weatherItems = emptyList()
                "A previsão para estas datas ainda não está disponível. Consulta novamente até 16 dias antes da partida."
            } else {
                val suggestions = tripWeatherPackingSuggestions(weather)
                weatherItems = buildList {
                    if (weather.precipitationProbabilityMax >= 40) add("Guarda-chuva ou impermeável" to "Acessórios")
                    if (weather.minimumC < 15) add("Casaco quente" to "Roupa")
                    if (weather.maximumC >= 25) {
                        add("Protetor solar" to "Higiene")
                        add("Óculos de sol" to "Acessórios")
                    }
                }
                "${weather.location}: previsão durante a viagem, ${weather.minimumC.toInt()}–${weather.maximumC.toInt()} °C e probabilidade máxima de chuva de ${weather.precipitationProbabilityMax}%. " +
                    (suggestions.joinToString(" ").ifBlank { "Sem artigos adicionais sugeridos pelo tempo previsto." })
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            weatherItems = emptyList()
            "Não foi possível consultar a previsão. Precisas de Internet; tenta novamente mais perto da viagem."
        }
    }

    AppPage("Preparar a mala", trip.destination, "Voltar à viagem", onBack) {
        if (totalCount > 0) {
            AppCard {
                Column(Modifier.padding(16.dp)) {
                    Text("$packedCount de $totalCount unidades preparadas", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { packedCount.toFloat() / totalCount.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        AppCard {
            Column(Modifier.padding(14.dp)) {
                Text("Sugestão para o tempo", style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(weatherText, style = MaterialTheme.typography.bodySmall)
                Text("A previsão só é mostrada quando as datas estão dentro do horizonte fiável do serviço.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Fonte: Open-Meteo · dados CC BY 4.0", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                val newWeatherItems = weatherItems.filterNot { (name, _) -> items.any { it.name.equals(name, ignoreCase = true) } }
                if (newWeatherItems.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        newWeatherItems.forEachIndexed { index, (name, category) ->
                            val nextId = (items.maxOfOrNull { it.id } ?: 0) + index + 1
                            onAddItem(PackingEntry(nextId, name, category = category,
                                quantity = trip.travelers.coerceAtLeast(1)))
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Adicionar sugestões do tempo à mala") }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            AppCard {
                Column(Modifier.padding(16.dp)) {
                    Text("Começa com uma lista sugerida", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("A quantidade é calculada a partir de ${tripDayCount(trip)} dias e ${if (trip.travelers == 1) "1 viajante" else "${trip.travelers} viajantes"}. Podes ajustar cada artigo.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onUseSuggestions, modifier = Modifier.fillMaxWidth()) { Text("Criar lista sugerida") }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        OutlinedTextField(
            value = itemName,
            onValueChange = { itemName = it; showError = false },
            modifier = Modifier.fillMaxWidth(), label = { Text("Novo artigo") }, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = itemQuantity, onValueChange = { itemQuantity = it; showError = false },
                modifier = Modifier.weight(1f), label = { Text("Quantidade") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Button(onClick = {
                val count = itemQuantity.toIntOrNull()
                if (itemName.isBlank() || count == null || count <= 0) showError = true
                else {
                    val id = (items.maxOfOrNull { it.id } ?: 0) + 1
                    onAddItem(PackingEntry(id, itemName.trim(), category = "Outros", quantity = count))
                    itemName = ""; itemQuantity = "1"
                }
            }) { Text("Adicionar") }
        }
        if (showError) Text("Indica um nome e uma quantidade inteira positiva.",
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        if (items.isNotEmpty()) {
            TextButton(onClick = onReview, modifier = Modifier.fillMaxWidth()) { Text("Rever o que falta") }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(items, key = { it.id }) { item ->
                    AppCard {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = item.packedQuantity >= item.quantity,
                                onCheckedChange = { checked -> onUpdateItem(item.copy(
                                    packed = checked, packedQuantity = if (checked) item.quantity else 0)) }
                            )
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(item.name, fontWeight = FontWeight.SemiBold)
                                Text("${item.category}${if (item.essential) " · Essencial" else ""}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${item.packedQuantity.coerceAtMost(item.quantity)}/${item.quantity}",
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { if (item.quantity < 99) onUpdateItem(item.copy(quantity = item.quantity + 1)) }) { Text("+") }
                                IconButton(onClick = { if (item.quantity > 1) onUpdateItem(item.copy(
                                    quantity = item.quantity - 1,
                                    packedQuantity = item.packedQuantity.coerceAtMost(item.quantity - 1),
                                    packed = item.packedQuantity >= item.quantity - 1)) }) { Text("−") }
                            }
                            TextButton(onClick = { pendingDelete = item }) { Text("Remover") }
                        }
                    }
                }
            }
        } else {
            Text("A lista está vazia. Podes usar a sugestão ou acrescentar os teus artigos.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    pendingDelete?.let { item ->
        AlertDialog(onDismissRequest = { pendingDelete = null }, title = { Text("Remover artigo?") },
            text = { Text("${item.name} será removido da lista da mala.") },
            confirmButton = { TextButton(onClick = { onDeleteItem(item.id); pendingDelete = null }) { Text("Remover") } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } })
    }
}

@Composable
fun PackingReviewScreen(trip: Trip, onBack: () -> Unit, onOpenPacking: () -> Unit) {
    val packed = trip.packingItems.sumOf { it.packedQuantity.coerceAtMost(it.quantity) }
    val total = trip.packingItems.sumOf { it.quantity }
    val missingEssentials = trip.packingItems.filter { it.essential && it.packedQuantity < it.quantity }
    AppPage("Rever a mala", "Confirma antes de partir · $packed/$total unidades", "Voltar à mala", onBack) {
        AppCard {
            Column(Modifier.padding(18.dp)) {
                Text("Preparação", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { if (total == 0) 0f else packed.toFloat() / total }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text("$packed de $total unidades preparadas", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Essenciais em falta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (missingEssentials.isEmpty()) {
            EmptyState("Tudo pronto", "Não há artigos essenciais por confirmar.")
        } else missingEssentials.forEach { item ->
            AppCard { Column(Modifier.padding(14.dp)) {
                Text(item.name, fontWeight = FontWeight.SemiBold)
                Text("Faltam ${item.quantity - item.packedQuantity} unidade(s)",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            } }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onOpenPacking, modifier = Modifier.fillMaxWidth()) { Text("Voltar à lista") }
    }
}
