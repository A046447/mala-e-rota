package com.example.malaerota

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

@Composable internal fun Trips(d:Store,
    new:()->Unit,
    open:(Long)->Unit,
    edit:(Long)->Unit,
    settings:()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(),
            horizontalArrangement=Arrangement.SpaceBetween) {
            Column {
                eyebrow("MALA & ROTA")
                Text("As minhas viagens",
                    fontSize=25.sp,
                    fontWeight=FontWeight.Bold,
                    color=ink)
            }
            IconButton(onClick=settings) {
                Icon(Icons.Outlined.Settings,
                    contentDescription="Definições",
                    tint=teal)
            }
        }
        Text("Olá! Para onde vamos?",
            color=muted)
        note("Os dados ficam guardados neste dispositivo.")
        primary("＋ Criar viagem",
            new)
        d.trips.filter {
            !it.archived
        }
        .forEach {
            x->card {
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(x.dest,
                        fontSize=23.sp,
                        color=ink,
                        fontWeight=FontWeight.Bold)
                    TextButton(onClick= {
                            edit(x.id)
                        }
                    ) {
                        Text("Editar",
                            color=teal)
                    }
                }
                Text(x.name,
                    color=muted)
                Text(x.start+" — "+x.end,
                    color=muted)
                Text(x.transport.ifBlank {
                        "Transporte opcional"
                    }
                    +" · "+if(x.budget>0)money(x.budget)else"Orçamento por definir",
                    color=teal)
                primary("Ver viagem") {
                    open(x.id)
                }
            }
        }
        if(d.trips.none {
                !it.archived
            }
        )empty("Ainda não tens viagens",
            "Cria a tua primeira viagem.")
        d.trips.filter {
            it.archived
        }
        .forEach {
            info("Arquivada · "+it.dest+" · "+it.start+" — "+it.end)
        }
    }
}

