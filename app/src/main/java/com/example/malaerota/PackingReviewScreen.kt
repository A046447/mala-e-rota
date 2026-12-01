package com.example.malaerota

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun PackingReviewScreen(items:List<Item>,onBack:()->Unit) {
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) { heading("Rever mala","Confirma artigos preparados.");info("${items.count{it.ready}} de ${items.size} artigos preparados");items.forEach{info((if(it.ready)"✓  " else "○  ")+it.name+" · "+it.qty+" un.")};primary("Voltar à lista",onBack) }
}

