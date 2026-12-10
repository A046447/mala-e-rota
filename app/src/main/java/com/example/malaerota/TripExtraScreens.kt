package com.example.malaerota

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun LogisticsScreen(trip: Trip, onSave: (String, String, String) -> Unit, onBack: () -> Unit, onDiscoverLodging: () -> Unit) {
    var transport by remember(trip.id) { mutableStateOf(trip.transport) }
    var departure by remember(trip.id) { mutableStateOf(trip.departureLocation) }
    var accommodation by remember(trip.id) { mutableStateOf(trip.accommodation) }
    AppPage("Transporte e alojamento", trip.destination, "Voltar ao resumo", onBack) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text("Estes dados são opcionais e podem ser alterados mais tarde.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(transport, { transport = it }, Modifier.fillMaxWidth(), label = { Text("Transporte") },
                placeholder = { Text("Carro, autocarro, comboio ou avião") }, singleLine = true)
            OutlinedTextField(departure, { departure = it }, Modifier.fillMaxWidth(), label = { Text("Local de partida") }, singleLine = true)
            OutlinedTextField(accommodation, { accommodation = it }, Modifier.fillMaxWidth(), label = { Text("Alojamento") }, singleLine = true)
            val mode = transport.lowercase(java.util.Locale.ROOT)
            val advice = when {
                listOf("carro", "automóvel", "automovel", "car").any(mode::contains) ->
                    "De carro não precisas de bilhete de passageiro. Confirma portagens, combustível ou carregamento, estacionamento, carta de condução e documentos do veículo."
                listOf("autocarro", "ônibus", "onibus", "bus").any(mode::contains) ->
                    "Procura um bilhete por passageiro para ${departure.ifBlank { "o local de partida" }}–${trip.destination}. Confirma horários, estação, bagagem incluída e condições de alteração. Guarda o bilhete e a identificação em Reservas."
                listOf("comboio", "trem", "train").any(mode::contains) ->
                    "Procura bilhetes por passageiro para ${departure.ifBlank { "o local de partida" }}–${trip.destination}. Confirma tipo de comboio, estação, horário e lugar; guarda o bilhete em Reservas."
                listOf("avião", "aviao", "aéreo", "aereo", "flight").any(mode::contains) ->
                    "Procura voos de ida e volta por passageiro. Antes de comprar, confirma aeroporto, bagagem incluída, lugar, escalas e documento necessário. Faz o check-in dentro do prazo da companhia e guarda o cartão de embarque em Reservas."
                else -> "Escolhe o meio de transporte para veres o que convém confirmar antes da partida."
            }
            Spacer(Modifier.height(12.dp))
            AppCard {
                Column(Modifier.padding(14.dp)) {
                    Text("Bilhetes e preparativos", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(5.dp))
                    Text(advice, style = MaterialTheme.typography.bodySmall)
                    Text("A pesquisa de bilhetes com horários, preços e lugares disponíveis ainda precisa de acesso a uma API de transportes.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Button(onClick = onDiscoverLodging, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Text("Procurar alojamentos no destino")
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onSave(transport.trim(), departure.trim(), accommodation.trim()) }, modifier = Modifier.fillMaxWidth()) { Text("Guardar") }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private val budgetCategories = listOf("Transporte", "Alojamento", "Alimentação", "Atividades e outros")


@Composable
fun BudgetScreen(trip: Trip, expenses: List<ExpenseEntry>, onSaveBudget: (Double, Map<String, Double>) -> Unit, onBack: () -> Unit) {
    var budgetText by remember(trip.id) { mutableStateOf(if (trip.budget > 0) "%.2f".format(trip.budget) else "") }
    var categoryTexts by remember(trip.id) {
        mutableStateOf(budgetCategories.associateWith { trip.budgetBreakdown[it]?.let { value -> "%.2f".format(value) }.orEmpty() })
    }
    var error by remember { mutableStateOf("") }
    val total = expenses.sumOf { it.amount }
    AppPage("Orçamento e despesas", trip.destination, "Voltar ao resumo", onBack) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text("Quanto pretendes gastar?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(budgetText, { budgetText = it; error = "" }, Modifier.fillMaxWidth().padding(top = 12.dp),
                label = { Text("Orçamento total (€)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            Text("Categorias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
            budgetCategories.forEach { category ->
                OutlinedTextField(
                    value = categoryTexts[category].orEmpty(),
                    onValueChange = { value -> categoryTexts = categoryTexts.toMutableMap().apply { put(category, value) }; error = "" },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    label = { Text("$category (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
            }
            val allocated = categoryTexts.values.sumOf { it.trim().replace(',', '.').toDoubleOrNull() ?: 0.0 }
            val enteredTotal = budgetText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
            AppCard(Modifier.padding(top = 10.dp)) { Column(Modifier.padding(16.dp)) {
                Text("Distribuído: ${"%.2f".format(allocated)} €", fontWeight = FontWeight.SemiBold)
                Text("Por distribuir: ${"%.2f".format((enteredTotal - allocated).coerceAtLeast(0.0))} €",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
            if (error.isNotBlank()) Text(error, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)
            Button(onClick = {
                val amount = budgetText.trim().replace(',', '.').toDoubleOrNull()
                val parsed = budgetCategories.associateWith { category ->
                    categoryTexts[category].orEmpty().trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                }
                error = when {
                    amount == null || amount <= 0.0 -> "Indica um orçamento superior a zero."
                    categoryTexts.values.any { it.isNotBlank() && (it.trim().replace(',', '.').toDoubleOrNull() == null || it.trim().replace(',', '.').toDoubleOrNull()!! < 0.0) } -> "Confirma os valores das categorias."
                    parsed.values.sum() > amount -> "A distribuição não pode ultrapassar o orçamento total."
                    else -> ""
                }
                if (error.isBlank() && amount != null) onSaveBudget(amount, parsed.filterValues { it > 0.0 })
            }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Guardar orçamento") }
            Spacer(Modifier.height(16.dp))
            AppCard { Column(Modifier.padding(16.dp)) {
                Text("Gasto até agora", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${"%.2f".format(total)} €", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (trip.budget > 0) {
                    val balance = trip.budget - total
                    Text("Orçamento: ${"%.2f".format(trip.budget)} € · Saldo: ${"%.2f".format(balance)} €",
                        color = if (balance < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { (total / trip.budget).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
                }
            } }
            Spacer(Modifier.height(12.dp))
            Text("Despesas recentes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (expenses.isEmpty()) EmptyState("Sem despesas", "Os gastos registados aparecem aqui.")
            else expenses.sortedByDescending { it.date }.forEach { expense ->
                AppCard(Modifier.padding(top = 8.dp)) { Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(expense.description, fontWeight = FontWeight.SemiBold)
                        Text("${expense.category} · ${expense.date}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${"%.2f".format(expense.amount)} €", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                } }
            }
        }
    }
}

@Composable
fun ReservationsScreen(
    trip: Trip, onSave: (ReservationEntry) -> Unit, onDelete: (Int) -> Unit,
    onDetails: (ReservationEntry) -> Unit, onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<ReservationEntry?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ReservationEntry?>(null) }
    AppPage("Reservas", trip.destination, "Voltar ao resumo", onBack) {
        if (trip.reservations.isEmpty()) EmptyState("Ainda sem reservas", "Guarda os dados de transporte, alojamento ou atividades que já reservaste.")
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(trip.reservations, key = { it.id }) { reservation ->
                AppCard {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(reservation.type.uppercase(), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(reservation.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(listOf(
                            listOf(reservation.startDate, reservation.startTime).filter { it.isNotBlank() }.joinToString(" · "),
                            listOf(reservation.endDate, reservation.endTime).filter { it.isNotBlank() }.joinToString(" · ")
                        ).filter { it.isNotBlank() }.distinct().joinToString(" – "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { onDetails(reservation) }) { Text("Detalhes") }
                            TextButton(onClick = { editing = reservation; showForm = true }) { Text("Editar") }
                            TextButton(onClick = { pendingDelete = reservation }) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
        Button(onClick = { editing = null; showForm = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Adicionar reserva") }
        Text("A aplicação guarda referências; não efetua reservas nem compras.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showForm) ReservationFormDialog(editing, { showForm = false }) { onSave(it); showForm = false }
    pendingDelete?.let { reservation ->
        AlertDialog(onDismissRequest = { pendingDelete = null }, title = { Text("Eliminar reserva?") },
            text = { Text("${reservation.title} será removida da viagem.") },
            confirmButton = { TextButton(onClick = { onDelete(reservation.id); pendingDelete = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } })
    }
}

@Composable
private fun ReservationFormDialog(initial: ReservationEntry?, onDismiss: () -> Unit, onSave: (ReservationEntry) -> Unit) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var type by remember(initial?.id) { mutableStateOf(initial?.type ?: "Alojamento") }
    var reference by remember(initial?.id) { mutableStateOf(initial?.reference.orEmpty()) }
    var start by remember(initial?.id) { mutableStateOf(initial?.startDate.orEmpty()) }
    var end by remember(initial?.id) { mutableStateOf(initial?.endDate.orEmpty()) }
    var startTime by remember(initial?.id) { mutableStateOf(initial?.startTime.orEmpty()) }
    var endTime by remember(initial?.id) { mutableStateOf(initial?.endTime.orEmpty()) }
    var address by remember(initial?.id) { mutableStateOf(initial?.address.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) "Adicionar reserva" else "Editar reserva") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(title, { title = it; error = false }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(type, { type = it }, Modifier.fillMaxWidth(), label = { Text("Tipo: alojamento, transporte…") }, singleLine = true)
                OutlinedTextField(reference, { reference = it }, Modifier.fillMaxWidth(), label = { Text("Referência / código") }, singleLine = true)
                OutlinedTextField(start, { start = it }, Modifier.fillMaxWidth(), label = { Text("Data de entrada / início") }, singleLine = true)
                OutlinedTextField(startTime, { startTime = it }, Modifier.fillMaxWidth(), label = { Text("Hora de entrada") }, singleLine = true)
                OutlinedTextField(end, { end = it }, Modifier.fillMaxWidth(), label = { Text("Data de saída / fim") }, singleLine = true)
                OutlinedTextField(endTime, { endTime = it }, Modifier.fillMaxWidth(), label = { Text("Hora de saída") }, singleLine = true)
                OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Morada") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notas") })
                if (error) Text("Indica o nome da reserva.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = {
            if (title.isBlank()) error = true else onSave(ReservationEntry(
                id = initial?.id ?: 0, title = title.trim(), type = type.trim().ifBlank { "Outros" },
                reference = reference.trim(), startDate = start.trim(), endDate = end.trim(), notes = notes.trim(),
                startTime = startTime.trim(), endTime = endTime.trim(), address = address.trim()))
        }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable
fun ReservationDetailsScreen(reservation: ReservationEntry, onBack: () -> Unit) {
    AppPage("Detalhes da reserva", reservation.title, "Voltar às reservas", onBack) {
        AppCard { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailLine("Tipo", reservation.type)
            DetailLine("Entrada / início", listOf(reservation.startDate, reservation.startTime).filter { it.isNotBlank() }.joinToString(" · "))
            DetailLine("Saída / fim", listOf(reservation.endDate, reservation.endTime).filter { it.isNotBlank() }.joinToString(" · "))
            DetailLine("Referência", reservation.reference)
            DetailLine("Morada", reservation.address)
            DetailLine("Notas", reservation.notes)
        } }
        Spacer(Modifier.height(10.dp))
        Text("Os dados ficam guardados neste dispositivo para consulta sem Internet.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isNotBlank()) Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun OfflineTripScreen(trip: Trip, onBack: () -> Unit) {
    AppPage("Consulta sem Internet", trip.destination, "Voltar ao resumo", onBack) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                AppCard { Column(Modifier.padding(16.dp)) {
                    Text("Viagem", fontWeight = FontWeight.Bold)
                    DetailLine("Datas", listOf(trip.departureDate, trip.returnDate).filter { it.isNotBlank() }.joinToString(" – ", transform = ::formatTripDate))
                    DetailLine("Viajantes", trip.travelers.toString())
                    DetailLine("Transporte", trip.transport)
                    DetailLine("Alojamento", trip.accommodation)
                    DetailLine("Orçamento", if (trip.budget > 0) "${"%.2f".format(trip.budget)} €" else "Não definido")
                } }
            }
            item { SectionCard("Itinerário", if (trip.activities.isEmpty()) listOf("Sem atividades guardadas") else trip.activities
                .sortedWith(compareBy<TripActivity> { it.day }.thenBy { it.time })
                .map { "Dia ${it.day}${if (it.time.isNotBlank()) " · ${it.time}" else ""} — ${it.title}${if (it.location.isNotBlank()) " · ${it.location}" else ""}${if (it.notes.isNotBlank()) "\n${it.notes}" else ""}" }) }
            item { SectionCard("Mala", if (trip.packingItems.isEmpty()) listOf("Sem artigos guardados") else trip.packingItems.map {
                "${if (it.packedQuantity >= it.quantity) "✓" else "○"} ${it.name}: ${it.packedQuantity}/${it.quantity} · ${it.category}"
            }) }
            item { SectionCard("Despesas", if (trip.expenses.isEmpty()) listOf("Sem despesas") else trip.expenses.map {
                "${it.date} · ${it.description} · ${it.category} · ${"%.2f".format(it.amount)} €"
            } + "Total: ${"%.2f".format(trip.expenses.sumOf { it.amount })} €") }
            item { SectionCard("Reservas", if (trip.reservations.isEmpty()) listOf("Sem reservas") else trip.reservations.map {
                "${it.type} · ${it.title}" +
                    listOf(it.startDate, it.startTime, it.endDate, it.endTime, it.reference, it.address, it.notes)
                        .filter { value -> value.isNotBlank() }.joinToString(" · ", prefix = " · ")
            }) }
            item { Text("As sugestões de locais e do tempo precisam de ligação. Os dados guardados estão disponíveis offline.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun SectionCard(title: String, lines: List<String>) {
    AppCard { Column(Modifier.padding(16.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
    } }
}

@Composable
fun TripCompletedScreen(trip: Trip, onBack: () -> Unit, onToggleArchive: () -> Unit) {
    var confirmArchive by remember { mutableStateOf(false) }
    val total = trip.expenses.sumOf { it.amount }
    val packed = trip.packingItems.sumOf { it.packedQuantity.coerceAtMost(it.quantity) }
    val units = trip.packingItems.sumOf { it.quantity }
    AppPage("Viagem concluída", trip.destination, "Voltar ao resumo", onBack) {
        Text("Resumo da tua viagem", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        AppCard { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailLine("Datas", "${formatTripDate(trip.departureDate)} – ${formatTripDate(trip.returnDate)}")
            DetailLine("Atividades planeadas", trip.activities.size.toString())
            DetailLine("Mala preparada", "$packed de $units unidades")
            DetailLine("Despesas totais", "${"%.2f".format(total)} €")
            if (trip.budget > 0) DetailLine("Saldo do orçamento", "${"%.2f".format(trip.budget - total)} €")
            DetailLine("Reservas guardadas", trip.reservations.size.toString())
        } }
        Spacer(Modifier.height(8.dp))
        Text("Este balanço não elimina os dados da viagem.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Button(onClick = { confirmArchive = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (trip.archived) "Restaurar viagem" else "Arquivar viagem")
        }
    }
    if (confirmArchive) AlertDialog(onDismissRequest = { confirmArchive = false },
        title = { Text(if (trip.archived) "Restaurar viagem?" else "Arquivar viagem?") },
        text = { Text(if (trip.archived) "A viagem voltará à lista principal." else "A viagem sai da lista principal, mas os seus dados continuam guardados e podes restaurá-la depois.") },
        confirmButton = { TextButton(onClick = { confirmArchive = false; onToggleArchive() }) {
            Text(if (trip.archived) "Restaurar" else "Arquivar")
        } }, dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("Cancelar") } })
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onSignOut: (() -> Unit)?) {
    AppPage("Definições", "Mala & Rota", "Voltar ao início", onBack) {
        EmptyState("Dados e privacidade", "As viagens ficam guardadas localmente e são sincronizadas com a conta Firebase quando há ligação. A lista de locais é consultada na Internet e não é guardada como parte da viagem até a adicionares ao itinerário.")
        Text("Meteorologia: Open-Meteo (CC BY 4.0). Locais: © OpenStreetMap contributors (ODbL).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        if (onSignOut != null) Button(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Terminar sessão") }
    }
}

@Composable
fun ActivitiesOutOfRangeDialog(
    activities: List<TripActivity>,
    lastValidDay: Int,
    onCancel: () -> Unit,
    onConfirm: (Map<Int, Int?>) -> Unit
) {
    val selectedDays = remember(activities, lastValidDay) {
        mutableStateMapOf<Int, String>().apply { activities.forEach { this[it.id] = lastValidDay.toString() } }
    }
    val removals = remember(activities, lastValidDay) { mutableStateSetOf<Int>() }
    var error by remember(activities, lastValidDay) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("A viagem foi encurtada") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Text("Algumas atividades ficaram depois da nova data de regresso. Escolhe um novo dia para cada uma ou remove-a.")
                Spacer(Modifier.height(8.dp))
                activities.forEach { activity ->
                    AppCard {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(activity.title, fontWeight = FontWeight.SemiBold)
                            Text("Estava no dia ${activity.day}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (activity.id in removals) {
                                Text("Será removida", color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { removals.remove(activity.id); error = "" }) { Text("Escolher outro dia") }
                            } else {
                                OutlinedTextField(
                                    value = selectedDays[activity.id].orEmpty(),
                                    onValueChange = { selectedDays[activity.id] = it; error = "" },
                                    label = { Text("Novo dia (1–$lastValidDay)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextButton(onClick = { removals.add(activity.id); error = "" }) { Text("Remover atividade") }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val choices = mutableMapOf<Int, Int?>()
                var invalid = false
                activities.forEach { activity ->
                    if (activity.id in removals) choices[activity.id] = null
                    else {
                        val day = selectedDays[activity.id]?.toIntOrNull()
                        if (day == null || day !in 1..lastValidDay) invalid = true else choices[activity.id] = day
                    }
                }
                if (invalid) error = "Escolhe um dia válido para cada atividade ou remove-a."
                else onConfirm(choices)
            }) { Text("Guardar alterações") }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } }
    )
}
