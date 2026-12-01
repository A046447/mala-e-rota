package com.example.malaerota

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun SettingsPage(
    back: () -> Unit,
    reset: () -> Unit,
    accountEmail: String,
    logout: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        heading("Definições", "Preferências da aplicação")
        info("Versão · Mala & Rota 1.0")
        info("Base de dados local · As viagens, atividades, reservas, despesas e listas ficam guardadas neste dispositivo.")
        info("Os dados são guardados num ficheiro privado da aplicação e não são enviados para a nuvem.")
        info("As reservas são referências inseridas manualmente.")
        info("Sessão local · $accountEmail. Os dados desta conta permanecem guardados neste dispositivo.")
        secondary("Terminar sessão", logout)
        primary("Voltar ao início", back)
        secondary("Limpar listas da viagem", reset)
    }
}

