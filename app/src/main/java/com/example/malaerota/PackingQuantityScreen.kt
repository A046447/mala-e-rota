package com.example.malaerota

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun PackingQuantityScreen(d: Store, onBack: () -> Unit) {
 val draft = remember(d.selected) { mutableStateListOf<Item>().apply { addAll(d.items) } }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
  heading("Personalizar quantidades", "Ajusta os artigos para esta viagem.")
  draft.forEach { item ->
   card {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) {
      Text(item.name, color = ink, fontWeight = FontWeight.SemiBold)
      Text(item.category, color = muted, fontSize = 12.sp)
     }
     TextButton(onClick = { updateItem(draft, item.copy(qty = (item.qty - 1).coerceAtLeast(1))) }) { Text("−") }
     Text(item.qty.toString())
     TextButton(onClick = { updateItem(draft, item.copy(qty = item.qty + 1)) }) { Text("+") }
    }
   }
  }
  primary("Guardar") {
   d.items.clear()
   d.items.addAll(draft)
   d.saveItems()
   onBack()
  }
  secondary("Cancelar", onBack)
 }
}

private fun updateItem(items: SnapshotStateList<Item>, updated: Item) {
 val index = items.indexOfFirst { it.id == updated.id }
 if (index >= 0) items[index] = updated
}

