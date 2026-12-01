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

@Composable internal fun BookingPage(d:Store,
    add:()->Unit,
    open:(Long)->Unit,
    edit:(Long)->Unit,
    delete:(Long)->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        heading("Reservas",
            "Informações num só lugar")
        note("Guarda referências de reservas já feitas. Não há compras nem integração com serviços.")
        if(d.bookings.isEmpty())empty("Sem reservas guardadas",
            "Adiciona uma reserva já feita.")
        d.bookings.forEach {
            x->card {
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement=Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f).clickable {
                            open(x.id)
                        }
                    ) {
                        Text(x.name,
                            color=ink,
                            fontWeight=FontWeight.Bold)
                        Text(x.type+" · "+x.dates,
                            color=muted)
                        Text(x.ref,
                            color=muted,
                            fontSize=12.sp)
                    }
                    Column {
                        TextButton(onClick= {
                                edit(x.id)
                            }
                        ) {
                            Text("Editar",
                                color=teal)
                        }
                        TextButton(onClick= {
                                delete(x.id)
                            }
                        ) {
                            Text("×",
                                color=muted)
                        }
                    }
                }
            }
        }
        primary("＋ Adicionar reserva",
            add)
    }
}

