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

@Composable internal fun CompletePage(t:Trip?,
    d:Store,
    archive:()->Unit,
    back:()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("✓",
            fontSize=44.sp,
            color=teal)
        heading("Viagem concluída",
            t?.dest?:"")
        info("Mala · "+d.items.count {
                it.ready
            }
            +" de "+d.items.size+" artigos")
        info("Gasto · "+money(d.expenses.sumOf {
                    it.amount
                }
            ))
        info("Saldo · "+money((t?.budget?:0.0)-d.expenses.sumOf {
                    it.amount
                }
            ))
        primary("Arquivar viagem",
            archive)
        secondary("Voltar ao resumo",
            back)
    }
}

