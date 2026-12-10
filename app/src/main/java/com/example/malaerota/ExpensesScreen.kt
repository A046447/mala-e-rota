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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val expenseCategories = listOf("Alimentação", "Transporte", "Alojamento", "Atividades", "Outros")

@Composable
fun ExpensesScreen(
    trip: Trip,
    expenses: List<ExpenseEntry>,
    onAddExpense: (String, Double, String) -> Unit,
    onDeleteExpense: (Int) -> Unit,
    onBack: () -> Unit
) {
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(expenseCategories.first()) }
    var showError by remember { mutableStateOf(false) }
    val total = expenses.sumOf { it.amount }
    val balance = trip.budget - total

    AppPage("Despesas", trip.destination, "Voltar à viagem", onBack) {
        AppCard {
            Column(Modifier.padding(16.dp)) {
                Text("Total gasto", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${"%.2f".format(total)} €", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (trip.budget > 0) {
                    Text("Orçamento ${"%.2f".format(trip.budget)} € · Saldo ${"%.2f".format(balance)} €",
                        color = if (balance < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { (total / trip.budget).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(description, { description = it; showError = false }, Modifier.fillMaxWidth(),
            label = { Text("Descrição") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
        OutlinedTextField(amountText, { amountText = it; showError = false }, Modifier.fillMaxWidth(),
            label = { Text("Valor em euros") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
            isError = showError)
        Text("Categoria", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            expenseCategories.forEach { option -> FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option) }) }
        }
        if (showError) Text("Indica uma descrição e um valor superior a zero.", color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val amount = amountText.trim().replace(',', '.').toDoubleOrNull()
            if (description.isBlank() || amount == null || amount <= 0.0) showError = true
            else {
                onAddExpense(description.trim(), amount, category)
                description = ""; amountText = ""; showError = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Registar despesa") }
        Spacer(Modifier.height(8.dp))
        Text("Histórico", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (expenses.isEmpty()) EmptyState("Sem despesas registadas", "As despesas ficam guardadas com a data e categoria.")
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(expenses.sortedByDescending { it.date }, key = { it.id }) { expense ->
                AppCard {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(expense.description, fontWeight = FontWeight.SemiBold)
                            Text("${expense.category} · ${expense.date.ifBlank { "Sem data" }}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text("${"%.2f".format(expense.amount)} €", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { onDeleteExpense(expense.id) }) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
    }
}

internal fun todayLabel(): String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-PT")))
