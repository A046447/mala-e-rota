package com.example.malaerota

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun ExpenseFormScreen(
    isNew:Boolean, name:String, category:String, amount:String, date:String, error:String,
    currencyCode:String, conversion:ConvertedAmount?, conversionLoading:Boolean,
    onName:(String)->Unit, onCategory:(String)->Unit, onAmount:(String)->Unit,
    onDate:(String)->Unit, onCurrency:(String)->Unit, onConvert:()->Unit,
    onSave:()->Unit, onCancel:()->Unit
) {
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    FormPage(if(isNew)"Registar despesa" else "Editar despesa","O orçamento e os totais são contabilizados em euros.") {
        text("Descrição",name,onName)
        text("Categoria",category,onCategory)
        text("Montante em $currencyCode",amount,onAmount)
        Box {
            OutlinedButton(onClick={ currencyMenuExpanded=true }) { Text("Moeda: $currencyCode") }
            DropdownMenu(expanded=currencyMenuExpanded,onDismissRequest={currencyMenuExpanded=false}) {
                listOf("EUR", "USD", "GBP", "CHF", "JPY", "CAD", "BRL", "CNY", "AUD").forEach { code ->
                    DropdownMenuItem(text={Text(code)},onClick={onCurrency(code);currencyMenuExpanded=false})
                }
            }
        }
        if(currencyCode != "EUR") {
            Text("A taxa é de referência. Só o código da moeda é enviado à API; o montante fica no dispositivo.",color=muted,fontSize=12.sp)
            primary(if(conversionLoading) "A consultar taxa…" else "Converter para euros") { if(!conversionLoading) onConvert() }
            conversion?.let { result ->
                Text("${result.originalAmount.toPlainString()} ${result.currencyCode} = ${result.amountInEuro.toPlainString()} €",color=ink,fontWeight=FontWeight.SemiBold)
                Text("Taxa ${result.rate.value.toPlainString()} · referência de ${result.rate.date}",color=muted,fontSize=12.sp)
            }
        }
        text("Data",date,onDate)
        if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
        primary("Guardar despesa",onSave)
        secondary("Cancelar",onCancel)
    }
}

