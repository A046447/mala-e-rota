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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

@Composable internal fun Overview(t:Trip?,
    d:Store,
    edit:()->Unit,
    transport:()->Unit,
    budget:()->Unit,
    bag:()->Unit,
    cost:()->Unit,
    book:()->Unit,
    itin:()->Unit,
    offline:()->Unit,
    complete:()->Unit) {
    if(t==null) {
        empty("Sem viagem selecionada",
            "Escolhe uma viagem.")
        return
    }
    val destination = t.dest
    val weatherScope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var weather by remember(destination) { mutableStateOf<WeatherConditions?>(null) }
    var weatherLoading by remember(destination) { mutableStateOf(false) }
    var weatherError by remember(destination) { mutableStateOf("") }
    fun refreshWeather() {
        weatherScope.launch {
            weatherLoading = true
            weatherError = ""
            try {
                weather = WeatherApi.currentAt(destination)
            } catch (error: Exception) {
                weather = null
                weatherError = error.message
                    ?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível carregar o tempo. Verifica a ligação à internet."
            } finally {
                weatherLoading = false
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(11.dp)) {
        Row(Modifier.fillMaxWidth(),
            horizontalArrangement=Arrangement.SpaceBetween) {
            Column {
                eyebrow("RESUMO DA VIAGEM")
                Text(t.dest,
                    fontSize=28.sp,
                    fontWeight=FontWeight.Bold,
                    color=ink)
                Text(t.start+" — "+t.end,
                    color=muted)
            }
            TextButton(onClick=edit) {
                Text("Editar",
                    color=teal)
            }
        }
        card {
            Text(t.name,
                fontWeight=FontWeight.Bold,
                color=ink)
            Text(t.transport.ifBlank {
                    "Transporte por definir"
                }
                +" · "+t.stay.ifBlank {
                    "Alojamento opcional"
                }
                ,
                color=muted)
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement=Arrangement.SpaceBetween) {
                metric("Mala",
                    d.items.count {
                        it.ready
                    }
                    .toString()+"/"+d.items.size)
                metric("Gasto",
                    money(d.expenses.sumOf {
                            it.amount
                        }
                    ))
                metric("Saldo",
                    money(t.budget-d.expenses.sumOf {
                            it.amount
                        }
                    ))
            }
        }
        card {
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween,
                verticalAlignment=Alignment.CenterVertically) {
                Column {
                    Text("Tempo no destino", fontWeight=FontWeight.Bold, color=ink)
                    Text(weather?.location ?: destination, color=muted, fontSize=13.sp)
                }
                if (weather != null && !weatherLoading) {
                    TextButton(onClick=::refreshWeather) { Text("Atualizar", color=teal) }
                }
            }
            when {
                weatherLoading -> Text("A consultar as condições atuais…", color=muted)
                weather != null -> {
                    val conditions = weather!!
                    Text(
                        "${conditions.temperatureC.roundToInt()}°C · ${weatherDescription(conditions.weatherCode)}",
                        fontSize=20.sp,
                        fontWeight=FontWeight.SemiBold,
                        color=ink
                    )
                    Text(
                        "Sensação ${conditions.feelsLikeC.roundToInt()}°C · " +
                            "Humidade ${conditions.humidityPercent}%",
                        color=muted
                    )
                    Text(
                        "Precipitação ${String.format(Locale.forLanguageTag("pt-PT"), "%.1f", conditions.precipitationMm)} mm · " +
                            "Vento ${conditions.windKmh.roundToInt()} km/h",
                        color=muted
                    )
                    TextButton(onClick=::refreshWeather) { Text("Atualizar", color=teal) }
                }
                else -> {
                    Text(
                        if (weatherError.isBlank())
                            "Ao consultar, o nome do destino será enviado à Open-Meteo para obter o tempo atual."
                        else weatherError,
                        color=muted
                    )
                    TextButton(onClick=::refreshWeather) {
                        Text(if (weatherError.isBlank()) "Consultar o tempo" else "Tentar novamente", color=teal)
                    }
                }
            }
            TextButton(onClick={ uriHandler.openUri("https://creativecommons.org/licenses/by/4.0/") }) {
                Text("Fonte: Open-Meteo · CC BY 4.0", color=muted, fontSize=11.sp)
            }
        }
        Text("Organizar a viagem",
            fontSize=20.sp,
            fontWeight=FontWeight.Bold,
            color=ink)
        tile(Icons.Outlined.Luggage,
            "Lista de bagagem",
            "Preparar e ajustar",
            bag)
        tile(Icons.AutoMirrored.Outlined.ReceiptLong,
            "Orçamento e despesas",
            "Gasto "+money(d.expenses.sumOf {
                    it.amount
                }
            )
            ,
            cost)
        tile(Icons.AutoMirrored.Outlined.EventNote,
            "Reservas",
            "Guardar referências",
            book)
        tile(Icons.Outlined.CalendarMonth,
            "Itinerário",
            "Organizar atividades por dia",
            itin)
        tile(Icons.Outlined.FlightTakeoff,
            "Transporte e alojamento",
            "Complementos opcionais",
            transport)
        tile(Icons.Outlined.Savings,
            "Orçamento",
            "Definir ou alterar total",
            budget)
        tile(Icons.Outlined.PhoneAndroid,
            "Consulta offline",
            "Informação guardada localmente",
            offline)
        tile(Icons.Outlined.CheckCircleOutline,
            "Ver conclusão",
            "Balanço da viagem",
            complete)
    }
}

