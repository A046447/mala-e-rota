package com.example.malaerota

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun BagPage(d: Store, add: () -> Unit, custom: () -> Unit, review: () -> Unit, delete: (Long) -> Unit) {
    val cats = listOf("Roupa", "Higiene", "Documentos", "Eletrónica", "Outros")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        heading("Lista de bagagem", "Para ${d.trip?.dest ?: "a viagem"}")
        card {
            Text("Progresso · ${d.items.count { it.ready }} de ${d.items.size} artigos", fontWeight = FontWeight.Bold, color = ink)
            LinearProgressIndicator(progress = { if (d.items.isEmpty()) 0f else d.items.count { it.ready }.toFloat() / d.items.size }, modifier = Modifier.fillMaxWidth().height(7.dp), color = teal, trackColor = mint)
            Text("O progresso conta artigos preparados, não unidades.", color = muted, fontSize = 12.sp)
        }
        cats.forEach { cat ->
            val list = d.items.filter { it.category.equals(cat, true) }
            if (list.isNotEmpty()) {
                Text(cat, color = ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                list.forEach { x ->
                    card {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(x.ready, { v -> val i = d.items.indexOfFirst { it.id == x.id }; if (i >= 0) d.items[i] = x.copy(ready = v); d.saveItems() }, colors = CheckboxDefaults.colors(checkedColor = teal))
                            Column(Modifier.weight(1f)) {
                                Text(x.name, color = ink, fontWeight = FontWeight.SemiBold, textDecoration = if (x.ready) TextDecoration.LineThrough else null)
                                Text("Quantidade: ${x.qty}", color = muted, fontSize = 12.sp)
                            }
                            TextButton(onClick = { delete(x.id) }) { Text("Eliminar", color = muted) }
                        }
                    }
                }
            }
        }
        if (d.items.isEmpty()) empty("A mala ainda está vazia", "Adiciona os artigos de que vais precisar.")
        primary("+ Adicionar artigo", add)
        secondary("Personalizar quantidades", custom)
        secondary("Rever mala", review)
    }
}

@Composable internal fun BagAddDialog(close: () -> Unit, add: (Item) -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Roupa") }
    var qty by remember { mutableStateOf("1") }
    var error by remember { mutableStateOf("") }
    val categories = listOf("Roupa", "Higiene", "Documentos", "Eletrónica", "Outros")
    AlertDialog(onDismissRequest = close, title = { Text("Adicionar artigo") }, text = {
        Column {
            text("Artigo", name, { name = it; error = "" })
            Text("Categoria", color = muted, fontSize = 12.sp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.chunked(2).forEach { rowCategories ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowCategories.forEach { option ->
                            FilterChip(
                                selected = category == option,
                                onClick = { category = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }
            }
            text("Quantidade", qty, { qty = it; error = "" })
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = {
        TextButton(onClick = {
            val count = qty.trim().toIntOrNull()
            when {
                name.isBlank() -> error = "Indica o nome do artigo."
                count == null || count <= 0 -> error = "Indica uma quantidade inteira superior a zero."
                else -> add(Item(System.currentTimeMillis(), name.trim(), category, count))
            }
        }) { Text("Adicionar", color = teal) }
    }, dismissButton = { TextButton(onClick = close) { Text("Cancelar") } })
}

