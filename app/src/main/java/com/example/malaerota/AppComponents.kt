package com.example.malaerota

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

@Composable internal fun FormPage(title:String,
    subtitle:String,
    content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(title,
            color=ink,
            fontSize=24.sp,
            fontWeight=FontWeight.Bold)
        Text(subtitle,
            color=muted,
            fontSize=13.sp)
        content()
    }
}

@Composable internal fun text(label:String,
    value:String,
    onChange:(String)->Unit,
    placeholder:String="") {
    OutlinedTextField(value,
        onChange,
        label= {
            Text(label)
        }
        ,
        placeholder= {
            if(placeholder.isNotBlank())Text(placeholder)
        }
        ,
        modifier=Modifier.fillMaxWidth(),
        singleLine=true,
        shape=RoundedCornerShape(14.dp))
}

@Composable internal fun primary(label:String,
    onClick:()->Unit) {
    Button(onClick,
        modifier=Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(14.dp),
        colors=ButtonDefaults.buttonColors(containerColor=teal,
            contentColor=white)) {
        Text(label,
            modifier=Modifier.padding(vertical=4.dp),
            fontWeight=FontWeight.SemiBold)
    }
}

@Composable internal fun secondary(label:String,
    onClick:()->Unit) {
    OutlinedButton(onClick,
        modifier=Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(14.dp)) {
        Text(label,
            color=teal,
            modifier=Modifier.padding(vertical=3.dp))
    }
}

@Composable internal fun heading(title:String,
    subtitle:String) {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(title,
            color=ink,
            fontSize=24.sp,
            fontWeight=FontWeight.Bold)
        Text(subtitle,
            color=muted,
            fontSize=13.sp)
    }
}

@Composable internal fun eyebrow(text:String) {
    Text(text,
        color=teal,
        fontSize=11.sp,
        fontWeight=FontWeight.Bold,
        letterSpacing=1.4.sp)
}

@Composable internal fun card(content:@Composable ColumnScope.()->Unit) {
    Surface(color=white,
        shape=RoundedCornerShape(17.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement=Arrangement.spacedBy(7.dp),
            content=content)
    }
}

@Composable internal fun info(text:String) {
    card {
        Text(text,
            color=ink,
            fontWeight=FontWeight.SemiBold)
    }
}

@Composable internal fun note(text:String) {
    Surface(color=mint,
        shape=RoundedCornerShape(14.dp)) {
        Text(text,
            color=ink,
            fontSize=13.sp,
            modifier=Modifier.padding(13.dp))
    }
}

@Composable internal fun empty(title:String,
    subtitle:String) {
    card {
        Text(title,
            color=ink,
            fontWeight=FontWeight.Bold)
        Text(subtitle,
            color=muted,
            fontSize=13.sp)
    }
}

@Composable internal fun metric(label:String,
    value:String) {
    Column {
        Text(label,
            color=mint,
            fontSize=11.sp)
        Text(value,
            color=white,
            fontWeight=FontWeight.Bold,
            fontSize=15.sp)
    }
}

@Composable internal fun tile(icon:ImageVector,
    title:String,
    subtitle:String,
    onClick:()->Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick=onClick),
        shape=RoundedCornerShape(16.dp),
        colors=CardDefaults.cardColors(containerColor=white)) {
        Row(Modifier.padding(14.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).background(mint,
                    CircleShape),
                contentAlignment=Alignment.Center) {
                Icon(icon,
                    contentDescription=null,
                    tint=teal,
                    modifier=Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f).padding(start=12.dp)) {
                Text(title,
                    color=ink,
                    fontWeight=FontWeight.SemiBold)
                Text(subtitle,
                    color=muted,
                    fontSize=12.sp)
            }
            Text("›",
                color=teal,
                fontSize=22.sp)
        }
    }
}

@Composable internal fun expenseTile(x:Expense,
    onClick:()->Unit) {
    card {
        Row(Modifier.fillMaxWidth().clickable(onClick=onClick),
            verticalAlignment=Alignment.CenterVertically) {
            Icon(
                imageVector=Icons.AutoMirrored.Outlined.ReceiptLong,
                contentDescription="Despesa",
                tint=teal,
                modifier=Modifier.size(22.dp)
            )
            Column(Modifier.weight(1f).padding(start=12.dp)) {
                Text(x.name,
                    color=ink,
                    fontWeight=FontWeight.SemiBold)
                Text(x.category+" · "+x.date,
                    color=muted,
                    fontSize=12.sp)
                if(x.originalAmount!=null&&x.originalCurrency!=null) {
                    Text("Original: ${"%.2f".format(java.util.Locale("pt", "PT"),x.originalAmount)} ${x.originalCurrency} · taxa ${x.rateDate.orEmpty()}",
                        color=muted,
                        fontSize=11.sp)
                }
            }
            Text("− "+money(x.amount),
                color=ink,
                fontWeight=FontWeight.Bold)
        }
    }
}

@Composable internal fun ConfirmDialog(title:String,
    yes:()->Unit,
    no:()->Unit) {
    AlertDialog(onDismissRequest=no,
        title= {
            Text(title)
        }
        ,
        text= {
            Text("Confirma para continuar. Esta ação atualiza os dados guardados no dispositivo.")
        }
        ,
        confirmButton= {
            TextButton(onClick=yes) {
                Text("Confirmar",
                    color=teal)
            }
        }
        ,
        dismissButton= {
            TextButton(onClick=no) {
                Text("Cancelar")
            }
        }
    )
}



@RequiresApi(Build.VERSION_CODES.LOLLIPOP)
internal fun money(n: Double) = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-PT")).format(n)

