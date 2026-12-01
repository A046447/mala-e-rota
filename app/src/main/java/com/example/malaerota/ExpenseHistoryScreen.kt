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

@Composable internal fun HistoryPage(d:Store,
    edit:(Long)->Unit,
    delete:(Long)->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(9.dp)) {
        heading("Histórico de despesas",
            d.expenses.size.toString()+" registos")
        if(d.expenses.isEmpty())empty("Sem despesas",
            "Regista um gasto para começar.")
        d.expenses.forEach {
            x->expenseTile(x) {
                edit(x.id)
            }
            TextButton(onClick= {
                    delete(x.id)
                }
            ) {
                Text("Eliminar "+x.name,
                    color=Color(0xFFB74242))
            }
        }
    }
}

