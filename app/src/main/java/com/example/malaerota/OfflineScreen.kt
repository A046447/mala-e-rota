package com.example.malaerota

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

@Composable internal fun OfflinePage(t:Trip?,
    d:Store,
    back:()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(9.dp)) {
        heading("Consulta offline",
            "Informação guardada neste dispositivo")
        note("Esta área mostra dados locais sem exigir conta, rede, mapas ou GPS.")
        if(t!=null) {
            info("Destino · "+t.dest)
            info("Datas · "+t.start+" — "+t.end)
            info("Transporte · "+t.transport)
            info("Alojamento · "+t.stay)
            info("Orçamento · "+money(t.budget))
        }
        Text("Reservas",color=ink,fontWeight=FontWeight.Bold,fontSize=18.sp)
        if(d.bookings.isEmpty()) empty("Sem reservas guardadas","As reservas guardadas aparecerão aqui.")
        d.bookings.forEach { booking ->
            card {
                Text(booking.name,color=ink,fontWeight=FontWeight.SemiBold)
                val details=listOf(booking.type,booking.dates,booking.ref)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if(details.isNotBlank()) info(details)
                if(booking.notes.isNotBlank()) info("Notas · "+booking.notes)
            }
        }
        Text("Itinerário",color=ink,fontWeight=FontWeight.Bold,fontSize=18.sp)
        if(d.activities.isEmpty()) empty("Sem atividades guardadas","O itinerário aparecerá aqui quando adicionares atividades.")
        d.activities.sortedWith(compareBy<Activity> { it.day }.thenBy { it.time }).forEach { activity ->
            val place=activity.place.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            info("Dia ${activity.day} · ${activity.time} · ${activity.name}$place")
            if(activity.notes.isNotBlank()) info("Notas · "+activity.notes)
        }
        Text("Lista da mala",color=ink,fontWeight=FontWeight.Bold,fontSize=18.sp)
        if(d.items.isEmpty()) empty("Mala vazia","Os artigos guardados aparecerão aqui.")
        d.items.sortedWith(compareBy<Item> { it.category }.thenBy { it.name }).forEach { item ->
            val state=if(item.ready) "Preparado" else "Por preparar"
            info("${item.name} · ${item.qty} un. · ${item.category} · $state")
        }
        Text("Despesas",color=ink,fontWeight=FontWeight.Bold,fontSize=18.sp)
        if(d.expenses.isEmpty()) empty("Sem despesas guardadas","As despesas guardadas aparecerão aqui.")
        d.expenses.forEach { expense ->
            info("${expense.name} · ${money(expense.amount)} · ${expense.category} · ${expense.date}")
        }
        if(d.expenses.isNotEmpty()) {
            info("Total gasto · "+money(d.expenses.sumOf { it.amount }))
        }
        primary("Voltar ao resumo",
            back)
    }
}

