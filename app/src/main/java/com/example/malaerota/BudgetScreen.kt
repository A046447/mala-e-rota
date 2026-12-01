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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

@Composable internal fun ExpensesPage(t:Trip?,
    d:Store,
    add:()->Unit,
    history:()->Unit,
    budget:()->Unit) {
    val spent=d.expenses.sumOf {
        it.amount
    }
    var conversionAmount by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf("USD") }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    var exchangeRate by remember { mutableStateOf<ExchangeRate?>(null) }
    var conversionLoading by remember { mutableStateOf(false) }
    var conversionError by remember { mutableStateOf("") }
    val conversionScope = rememberCoroutineScope()
    fun convertToEuro() {
        val amount = conversionAmount.trim().replace(',', '.').toBigDecimalOrNull()
        if (amount == null || amount <= BigDecimal.ZERO) {
            conversionError = "Indica um valor acima de zero para converter."
            exchangeRate = null
            return
        }
        conversionScope.launch {
            conversionLoading = true
            conversionError = ""
            try {
                exchangeRate = CurrencyApi.rateToEuro(selectedCurrency)
            } catch (error: Exception) {
                exchangeRate = null
                conversionError = error.message
                    ?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível consultar a taxa. Verifica a ligação à internet."
            } finally {
                conversionLoading = false
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(11.dp)) {
        heading("Orçamento e despesas",
            "Acompanha os gastos da viagem")
        Card(colors=CardDefaults.cardColors(containerColor=ink),
            shape=RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("ORÇAMENTO TOTAL",
                    color=mint,
                    fontSize=11.sp)
                Text(money(t?.budget?:0.0),
                    color=white,
                    fontSize=31.sp,
                    fontWeight=FontWeight.Bold)
                LinearProgressIndicator(progress= {
                        if((t?.budget?:0.0)<=0)0f else(spent/(t?.budget?:1.0)).toFloat().coerceIn(0f,
                            1f)
                    }
                    ,
                    modifier=Modifier.fillMaxWidth().height(7.dp),
                    color=Color(0xFF70C7B3),
                    trackColor=white.copy(alpha=.2f))
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement=Arrangement.SpaceBetween) {
                    metric("Gasto",
                        money(spent))
                    metric("Disponível",
                        money((t?.budget?:0.0)-spent))
                }
            }
        }
        secondary("Editar orçamento",
            budget)
        card {
            Text("Conversor de moedas", color=ink, fontWeight=FontWeight.Bold, fontSize=18.sp)
            Text(
                "Consulta uma taxa de referência e vê o equivalente em euros. Só o código da moeda é enviado à API; o montante fica no dispositivo.",
                color=muted
            )
            OutlinedTextField(
                value=conversionAmount,
                onValueChange={ conversionAmount=it; conversionError=""; exchangeRate=null },
                label={ Text("Montante") },
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
                singleLine=true,
                modifier=Modifier.fillMaxWidth()
            )
            Box {
                OutlinedButton(onClick={ currencyMenuExpanded=true }) {
                    Text("Moeda: $selectedCurrency")
                }
                DropdownMenu(
                    expanded=currencyMenuExpanded,
                    onDismissRequest={ currencyMenuExpanded=false }
                ) {
                    listOf("USD", "GBP", "CHF", "JPY", "CAD", "BRL", "CNY", "AUD").forEach { code ->
                        DropdownMenuItem(
                            text={ Text(code) },
                            onClick={
                                selectedCurrency=code
                                currencyMenuExpanded=false
                                exchangeRate=null
                                conversionError=""
                            }
                        )
                    }
                }
            }
            primary(if (conversionLoading) "A consultar taxa…" else "Converter para euros") {
                if (!conversionLoading) convertToEuro()
            }
            if (conversionError.isNotBlank()) {
                Text(conversionError, color=MaterialTheme.colorScheme.error)
            }
            exchangeRate?.let { rate ->
                val amount = conversionAmount.trim().replace(',', '.').toBigDecimalOrNull()
                if (amount != null) {
                    val converted = amount.multiply(rate.value).setScale(2, RoundingMode.HALF_UP)
                    Text(
                        money(converted.toDouble()),
                        color=teal,
                        fontSize=23.sp,
                        fontWeight=FontWeight.Bold
                    )
                    Text(
                        "1 $selectedCurrency = ${rate.value.setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()} EUR · taxa de ${rate.date}",
                        color=muted
                    )
                    Text("Fonte: Frankfurter · taxa de referência, não cotação em tempo real.", color=muted, fontSize=12.sp)
                }
            }
        }
        Text("Despesas recentes",
            color=ink,
            fontWeight=FontWeight.Bold,
            fontSize=18.sp)
        d.expenses.take(3).forEach {
            x->expenseTile(x) {
            }
        }
        primary("＋ Registar despesa",
            add)
        secondary("Ver histórico",
            history)
    }
}

