package com.example.malaerota

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
fun ItineraryScreen(
    trip: Trip,
    onSaveActivity: (TripActivity) -> Unit,
    onDeleteActivity: (Int) -> Unit,
    onOpenPlaces: () -> Unit,
    onBack: () -> Unit
) {
    val dayCount = tripDayCount(trip)
    var selectedDay by remember(trip.id) { mutableIntStateOf(1) }
    var editing by remember { mutableStateOf<TripActivity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<TripActivity?>(null) }
    val dayActivities = trip.activities.filter { it.day == selectedDay }.sortedWith(
        compareBy<TripActivity> { it.time.isBlank() }.thenBy { it.time }
    )

    AppPage("Itinerário", "${trip.destination} · ${dayCount} ${if (dayCount == 1) "dia" else "dias"}", "Voltar à viagem", onBack) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..dayCount).forEach { day ->
                FilterChip(selected = selectedDay == day, onClick = { selectedDay = day },
                    label = { Text("Dia $day · ${tripDateForDay(trip, day)}") })
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Atividades por horário", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (dayActivities.isEmpty()) {
            EmptyState("Este dia ainda está livre", "Adiciona uma atividade ou procura sugestões de locais para visitar.")
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dayActivities, key = { it.id }) { activity ->
                    AppCard {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(activity.time.ifBlank { "Sem horário" }, color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold)
                                Row {
                                    TextButton(onClick = { editing = activity; showForm = true }) { Text("Editar") }
                                    TextButton(onClick = { deleting = activity }) { Text("Eliminar") }
                                }
                            }
                            Text(activity.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (activity.location.isNotBlank()) Text("⌖  ${activity.location}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (activity.notes.isNotBlank()) Text(activity.notes, Modifier.padding(top = 5.dp),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { editing = null; showForm = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Adicionar atividade") }
        TextButton(onClick = onOpenPlaces, modifier = Modifier.fillMaxWidth()) { Text("Descobrir locais perto do destino") }
    }

    if (showForm) ActivityFormDialog(dayCount, selectedDay, editing, onDismiss = { showForm = false }, onSave = {
        onSaveActivity(it); showForm = false
    })
    deleting?.let { activity ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Eliminar atividade?") },
            text = { Text("${activity.title} será removida do itinerário.") },
            confirmButton = { TextButton(onClick = { onDeleteActivity(activity.id); deleting = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } })
    }
}

@Composable
private fun ActivityFormDialog(dayCount: Int, initialDay: Int, initial: TripActivity?, onDismiss: () -> Unit,
                               onSave: (TripActivity) -> Unit) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var time by remember(initial?.id) { mutableStateOf(initial?.time.orEmpty()) }
    var location by remember(initial?.id) { mutableStateOf(initial?.location.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var day by remember(initial?.id) { mutableIntStateOf(initial?.day ?: initialDay) }
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Adicionar atividade" else "Editar atividade") },
        text = {
            Column(Modifier.height(440.dp).verticalScroll(rememberScrollState())) {
                Text("Dia da viagem", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    (1..dayCount).forEach { d -> FilterChip(selected = day == d, onClick = { day = d }, label = { Text("Dia $d") }) }
                }
                OutlinedTextField(title, { title = it; error = "" }, Modifier.fillMaxWidth(), label = { Text("Atividade") }, singleLine = true)
                OutlinedTextField(time, { time = it }, Modifier.fillMaxWidth(), label = { Text("Hora (ex.: 10:30)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                OutlinedTextField(location, { location = it }, Modifier.fillMaxWidth(), label = { Text("Local") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notas") })
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = {
            if (title.isBlank()) error = "Escreve o nome da atividade."
            else if (time.isNotBlank() && !Regex("^(?:[01]?[0-9]|2[0-3]):[0-5][0-9]$").matches(time.trim())) error = "A hora deve estar no formato 09:30."
            else onSave(TripActivity(initial?.id ?: 0, day, time.trim(), title.trim(), location.trim(), notes.trim()))
        }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}
