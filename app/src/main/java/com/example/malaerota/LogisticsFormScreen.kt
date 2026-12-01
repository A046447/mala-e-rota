package com.example.malaerota

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun LogisticsFormScreen(transport:String,stay:String,people:String,error:String,onTransport:(String)->Unit,onStay:(String)->Unit,onPeople:(String)->Unit,onError:(String)->Unit,onSave:()->Unit,onCancel:()->Unit) {
 FormPage("Transporte e alojamento","Informação opcional da viagem.") {
  text("Transporte",transport,onTransport)
  text("Alojamento",stay,onStay)
  text("Viajantes",people,{ value -> onPeople(value); onError("") })
  if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
  primary("Guardar",onSave)
  secondary("Cancelar",onCancel)
 }
}

