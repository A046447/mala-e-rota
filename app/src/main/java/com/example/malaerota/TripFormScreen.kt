package com.example.malaerota

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter

internal data class TripFormValues(
    val destination: String,
    val departure: String,
    val returnDate: String,
    val travelers: Int,
    val transport: String,
    val departureLocation: String,
    val accommodation: String,
    val budget: Double,
    val budgetBreakdown: Map<String, Double>,
    val interests: List<String>,
    val pace: String
)

private val tripBudgetCategories = listOf("Transporte", "Alojamento", "Alimentação", "Atividades e outros")

@Composable
internal fun TripFormDialog(
    initial: Trip? = null,
    onDismiss: () -> Unit,
    onSave: (TripFormValues) -> Unit
) {
    var step by remember(initial?.id) { mutableStateOf(1) }
    var destination by remember(initial?.id) { mutableStateOf(initial?.destination.orEmpty()) }
    var departure by remember(initial?.id) { mutableStateOf(initial?.departureDate?.toUiDate().orEmpty()) }
    var returnDate by remember(initial?.id) { mutableStateOf(initial?.returnDate?.toUiDate().orEmpty()) }
    var travelers by remember(initial?.id) { mutableStateOf((initial?.travelers ?: 1).toString()) }
    var transport by remember(initial?.id) { mutableStateOf(initial?.transport.orEmpty()) }
    var departureLocation by remember(initial?.id) { mutableStateOf(initial?.departureLocation.orEmpty()) }
    var accommodation by remember(initial?.id) { mutableStateOf(initial?.accommodation.orEmpty()) }
    var budget by remember(initial?.id) { mutableStateOf(if ((initial?.budget ?: 0.0) > 0) "${initial?.budget}" else "") }
    var allocations by remember(initial?.id) {
        mutableStateOf(tripBudgetCategories.associateWith { initial?.budgetBreakdown?.get(it)?.toString().orEmpty() })
    }
    var interests by remember(initial?.id) { mutableStateOf(initial?.interests.orEmpty().toSet()) }
    var pace by remember(initial?.id) { mutableStateOf(initial?.pace ?: "Equilibrado") }
    var error by remember { mutableStateOf("") }

    fun validateTrip(): TripFormValues? {
        val count = travelers.trim().toIntOrNull()
        val start = parseTripDate(departure)
        val end = parseTripDate(returnDate)
        error = when {
            destination.isBlank() -> "Indica o destino."
            start == null || end == null -> "Indica datas válidas no formato dia/mês/ano."
            end.isBefore(start) -> "O regresso tem de ser no mesmo dia ou depois da partida."
            java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1 > 60 -> "A viagem pode ter no máximo 60 dias."
            count == null || count <= 0 -> "O número de viajantes tem de ser um inteiro positivo."
            else -> ""
        }
        if (error.isNotBlank()) return null
        val amount = budget.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
        val parsed = tripBudgetCategories.associateWith { allocations[it].orEmpty().trim().replace(',', '.').toDoubleOrNull() ?: 0.0 }
        error = when {
            budget.isNotBlank() && amount <= 0.0 -> "O orçamento tem de ser superior a zero."
            allocations.values.any { it.isNotBlank() && (it.trim().replace(',', '.').toDoubleOrNull()?.let { value -> value < 0 } != false) } -> "Confirma os valores das categorias."
            parsed.values.sum() > amount -> "A distribuição não pode ultrapassar o orçamento total."
            else -> ""
        }
        if (error.isNotBlank()) return null
        return TripFormValues(destination.trim(), start!!.format(DateTimeFormatter.ISO_LOCAL_DATE),
            end!!.format(DateTimeFormatter.ISO_LOCAL_DATE), count!!, transport.trim(), departureLocation.trim(),
            accommodation.trim(), amount, parsed.filterValues { it > 0.0 },
            interests.toList(), pace)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Criar viagem · $step/3" else "Editar viagem · $step/3") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Text(when (step) {
                    1 -> "1. Destino e datas"
                    2 -> "2. Transporte e alojamento"
                    else -> "3. Orçamento inicial"
                }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(when (step) {
                    1 -> "Indica para onde vais, quando e quantas pessoas viajam."
                    2 -> "Podes preencher estes detalhes agora ou deixá-los para mais tarde."
                    else -> "Define um limite e distribui-o pelas categorias, se já souberes."
                }, Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (step == 1) {
                    OutlinedTextField(destination, { destination = it; error = "" }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("Destino") }, singleLine = true)
                    OutlinedTextField(departure, { departure = it; error = "" }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Partida (dd/mm/aaaa)") }, singleLine = true)
                    OutlinedTextField(returnDate, { returnDate = it; error = "" }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Regresso (dd/mm/aaaa)") }, singleLine = true)
                    OutlinedTextField(travelers, { travelers = it; error = "" }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Número de viajantes") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                } else if (step == 2) {
                    OutlinedTextField(transport, { transport = it; error = "" }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("Transporte") }, placeholder = { Text("Carro, comboio, avião…") }, singleLine = true)
                    OutlinedTextField(departureLocation, { departureLocation = it; error = "" }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Local de partida") }, singleLine = true)
                    OutlinedTextField(accommodation, { accommodation = it; error = "" }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Alojamento") }, singleLine = true)
                } else {
                    OutlinedTextField(budget, { budget = it; error = "" }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("Orçamento total (€) · opcional") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    tripBudgetCategories.forEach { category ->
                        OutlinedTextField(allocations[category].orEmpty(), { value -> allocations = allocations.toMutableMap().apply { put(category, value) }; error = "" },
                            Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("$category (€)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    }
                    Text("O que gostas de fazer?", Modifier.padding(top = 14.dp),
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Usamos estas escolhas para ordenar as sugestões de atividades.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    tripInterestOptions.chunked(2).forEach { rowOptions ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowOptions.forEach { option ->
                                FilterChip(
                                    selected = option in interests,
                                    onClick = {
                                        interests = if (option in interests) interests - option else interests + option
                                    },
                                    label = { Text(option) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Text("Ritmo da viagem", Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        tripPaceOptions.forEach { option ->
                            FilterChip(
                                selected = pace == option,
                                onClick = { pace = option },
                                label = { Text(option) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (error.isNotBlank()) Text(error, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (step < 3) {
                    if (step == 1) {
                        val count = travelers.trim().toIntOrNull()
                        val start = parseTripDate(departure)
                        val end = parseTripDate(returnDate)
                        error = when {
                            destination.isBlank() -> "Indica o destino."
                            start == null || end == null -> "Indica datas válidas no formato dia/mês/ano."
                            end.isBefore(start) -> "O regresso tem de ser no mesmo dia ou depois da partida."
                            java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1 > 60 -> "A viagem pode ter no máximo 60 dias."
                            count == null || count <= 0 -> "O número de viajantes tem de ser um inteiro positivo."
                            else -> ""
                        }
                    }
                    if (error.isBlank()) step++
                } else validateTrip()?.let(onSave)
            }) { Text(if (step < 3) "Continuar" else "Guardar viagem") }
        },
        dismissButton = {
            if (step > 1) TextButton(onClick = { step--; error = "" }) { Text("Voltar") }
            else TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private fun String.toUiDate(): String {
    val date = parseTripDate(this) ?: return this
    return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}
