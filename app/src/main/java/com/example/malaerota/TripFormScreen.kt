package com.example.malaerota

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun TripFormScreen(editing:Boolean,name:String,destination:String,start:String,end:String,error:String,onName:(String)->Unit,onDestination:(String)->Unit,onStart:(String)->Unit,onEnd:(String)->Unit,onError:(String)->Unit,onSave:()->Unit,onCancel:()->Unit) {
 FormPage(if(editing)"Editar viagem" else "Criar viagem","Destino e datas são os campos essenciais.") {
  text("Nome da viagem",name,onName); text("Destino",destination,onDestination); text("Partida (DD/MM/AAAA)",start,onStart); text("Regresso (DD/MM/AAAA)",end,onEnd)
  note("A viagem pode durar até $MAX_TRIP_DAYS dias, para todos os dias caberem no itinerário.")
  if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
  primary("Guardar viagem",onSave); secondary("Cancelar",onCancel)
 }
}

@Composable internal fun ResolveOutOfRangeActivitiesDialog(
 activities:List<Activity>,
 newDayCount:Int,
 onDismiss:()->Unit,
 onConfirm:(Map<Long,Int>,Set<Long>)->Unit
) {
 val newDays=remember(activities,newDayCount) { mutableStateMapOf<Long,Int>() }
 val deleted=remember(activities,newDayCount) { mutableStateListOf<Long>() }
 val allResolved=activities.all { it.id in newDays || it.id in deleted }

 AlertDialog(
  onDismissRequest=onDismiss,
  title={Text("A viagem vai ficar mais curta")},
  text={
   Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    Text("Estas atividades estão em dias que deixam de existir. Para cada uma, escolhe um novo dia ou elimina-a.")
    activities.sortedBy { it.day }.forEach { activity ->
     Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
      Text("${activity.name} · Dia ${activity.day}",fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold)
      Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
       var expanded by remember(activity.id) { mutableStateOf(false) }
       Box {
        TextButton(onClick={expanded=true},enabled=activity.id !in deleted) {
         Text(newDays[activity.id]?.let { "Mover para dia $it" } ?: "Escolher dia")
        }
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
         (1..newDayCount).forEach { targetDay ->
          DropdownMenuItem(text={Text("Dia $targetDay")},onClick={
           newDays[activity.id]=targetDay
           deleted.remove(activity.id)
           expanded=false
          })
         }
        }
       }
       TextButton(onClick={
        if(activity.id in deleted) deleted.remove(activity.id)
        else { deleted.add(activity.id); newDays.remove(activity.id) }
       }) { Text(if(activity.id in deleted) "Manter atividade" else "Eliminar") }
      }
     }
    }
   }
  },
  confirmButton={TextButton(onClick={onConfirm(newDays.toMap(),deleted.toSet())},enabled=allResolved){Text("Guardar alterações")}},
  dismissButton={TextButton(onClick=onDismiss){Text("Cancelar")}}
 )
}

