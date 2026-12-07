package com.example.malaerota

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class PackingEntry(
    val id: Int,
    val name: String,
    val packed: Boolean = false
)

@Composable
fun PackingScreen(
    destination: String,
    items: List<PackingEntry>,
    onAddItem: (String) -> Unit,
    onToggleItem: (Int) -> Unit,
    onBack: () -> Unit
) {
    var itemName by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Voltar à viagem") }
        Text(
            text = "Lista da mala",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(destination, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = itemName,
            onValueChange = { itemName = it; showError = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Novo artigo") },
            singleLine = true,
            isError = showError
        )
        if (showError) {
            Text(
                "Escreve o nome do artigo.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val value = itemName.trim()
                if (value.isBlank()) {
                    showError = true
                } else {
                    onAddItem(value)
                    itemName = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Adicionar artigo")
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Preparados: " + items.count { it.packed } + " de " + items.size,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            Text("Ainda não adicionaste artigos.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.packed,
                                onCheckedChange = { onToggleItem(item.id) }
                            )
                            Text(item.name, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

