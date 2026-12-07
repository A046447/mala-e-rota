package com.example.malaerota

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.unit.dp

data class ExpenseEntry(
    val id: Int,
    val description: String,
    val amount: Double
)

@Composable
fun ExpensesScreen(
    destination: String,
    expenses: List<ExpenseEntry>,
    onAddExpense: (String, Double) -> Unit,
    onBack: () -> Unit
) {
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val total = expenses.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Voltar à viagem") }
        Text(
            text = "Despesas",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(destination, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = description,
            onValueChange = { description = it; showError = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Descrição") },
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it; showError = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Valor em euros") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            isError = showError
        )
        if (showError) {
            Text(
                "Indica uma descrição e um valor superior a zero.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val amount = amountText.trim().replace(',', '.').toDoubleOrNull()
                if (description.isBlank() || amount == null || amount <= 0.0) {
                    showError = true
                } else {
                    onAddExpense(description.trim(), amount)
                    description = ""
                    amountText = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Adicionar despesa")
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Total: " + String.format("%.2f €", total),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        if (expenses.isEmpty()) {
            Text("Ainda não registaste despesas.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(expenses, key = { it.id }) { expense ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(expense.description, fontWeight = FontWeight.SemiBold)
                            Text(String.format("%.2f €", expense.amount))
                        }
                    }
                }
            }
        }
    }
}

