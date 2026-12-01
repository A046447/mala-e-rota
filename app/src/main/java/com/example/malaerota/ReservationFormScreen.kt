package com.example.malaerota

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun ReservationFormScreen(isNew:Boolean,name:String,type:String,dates:String,reference:String,notes:String,error:String,onName:(String)->Unit,onType:(String)->Unit,onDates:(String)->Unit,onReference:(String)->Unit,onNotes:(String)->Unit,onError:(String)->Unit,onSave:()->Unit,onCancel:()->Unit) {
 FormPage(if(isNew)"Adicionar reserva" else "Editar reserva","Guarda informações de serviços já reservados.") { text("Nome",name,onName);text("Tipo",type,onType);text("Datas",dates,onDates);text("Referência",reference,onReference);text("Notas",notes,onNotes);if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error);primary("Guardar reserva",onSave);secondary("Cancelar",onCancel) }
}

