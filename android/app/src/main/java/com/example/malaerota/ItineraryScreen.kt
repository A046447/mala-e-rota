package com.example.malaerota

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun ItineraryPage(d: Store, day: Int, select: (Int) -> Unit, add: () -> Unit, edit: (Long) -> Unit, delete: (Long) -> Unit) {
    val dayCount = tripDayCount(d.trip)
    val activeDay = day.coerceIn(1, dayCount)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        heading("Itinerário da viagem", d.trip?.dest.orEmpty())
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            (1..dayCount).forEach { index -> FilterChip(selected = activeDay == index, onClick = { select(index) }, label = { Text("Dia $index") }) }
        }
        val activities = d.activities.filter { it.day == activeDay }.sortedBy { it.time }
        if (activities.isEmpty()) empty("Dia sem atividades", "Adiciona uma atividade para este dia.")
        activities.forEach { activity ->
            card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(activity.time, color = teal, fontWeight = FontWeight.Bold, modifier = Modifier.width(58.dp))
                    Column(Modifier.weight(1f).clickable { edit(activity.id) }) {
                        Text(activity.name, color = ink, fontWeight = FontWeight.SemiBold)
                        if (activity.place.isNotBlank()) Text(activity.place, color = muted, fontSize = 12.sp)
                        if (activity.notes.isNotBlank()) Text(activity.notes, color = muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = { delete(activity.id) }) { Text("Eliminar", color = muted) }
                }
            }
        }
        primary("+ Adicionar atividade", add)
    }
}

@Composable internal fun ActivityDialog(old: Activity?, day: Int, maxDay: Int, close: () -> Unit, save: (Activity) -> Unit) {
    var name by remember(old?.id) { mutableStateOf(old?.name.orEmpty()) }
    var time by remember(old?.id) { mutableStateOf(old?.time ?: "09:00") }
    var place by remember(old?.id) { mutableStateOf(old?.place.orEmpty()) }
    var notes by remember(old?.id) { mutableStateOf(old?.notes.orEmpty()) }
    var selectedDay by remember(old?.id, maxDay) { mutableIntStateOf((old?.day ?: day).coerceIn(1, maxDay)) }
    var error by remember(old?.id) { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, title = { Text(if (old == null) "Adicionar atividade" else "Editar atividade") }, text = {
        Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            text("Atividade", name, { name = it; error = "" })
            text("Hora", time, { time = it; error = "" }, "HH:MM")
            text("Local", place, { place = it })
            text("Notas", notes, { notes = it })
            Text("Dia", color = muted)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..maxDay).forEach { index -> FilterChip(selected = selectedDay == index, onClick = { selectedDay = index }, label = { Text(index.toString()) }) }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        TextButton(onClick = {
            when {
                name.isBlank() -> error = "Indica o nome da atividade."
                !Regex("(?:[01]\\d|2[0-3]):[0-5]\\d").matches(time.trim()) -> error = "Indica uma hora válida no formato HH:MM, por exemplo 09:30."
                else -> save(Activity(old?.id ?: System.currentTimeMillis(), selectedDay, time.trim(), name.trim(), place.trim(), notes.trim()))
            }
        }) { Text("Guardar", color = teal) }
    }, dismissButton = { TextButton(onClick = close) { Text("Cancelar") } })
}
