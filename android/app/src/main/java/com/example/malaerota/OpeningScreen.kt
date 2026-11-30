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

@Composable internal fun Opening(start:()->Unit) {
    Column(Modifier.fillMaxSize().background(ink).padding(25.dp),
        horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.Center) {
        Box(Modifier.size(86.dp).background(mint,
                CircleShape),
            contentAlignment=Alignment.Center) {
            Text("▣",
                fontSize=48.sp,
                color=teal)
        }
        Spacer(Modifier.height(24.dp))
        Text("Mala & Rota",
            fontSize=34.sp,
            color=white,
            fontWeight=FontWeight.Bold)
        Text("Prepara a viagem, sem complicações.",
            color=mint)
        Spacer(Modifier.height(30.dp))
        primary("Começar",
            start)
        Text("Dados guardados neste dispositivo",
            color=Color(0xFFD8E5E2),
            fontSize=12.sp)
    }
}

