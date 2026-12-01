package com.example.malaerota

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun BudgetSetupScreen(value:String,error:String,onValue:(String)->Unit,onError:(String)->Unit,onSave:()->Unit,onCancel:()->Unit) {
 FormPage("Orçamento inicial","Define um valor total em euros.") { text("Orçamento (€)",value,onValue); if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error); primary("Guardar orçamento",onSave); secondary("Cancelar",onCancel) }
}

