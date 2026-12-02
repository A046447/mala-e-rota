package com.example.malaerota

import android.content.Context
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal data class LocalAccountSession(val email: String, val storageKey: String)

/** Simple on-device account gate. It does not verify email addresses or use a server. */
internal class LocalAccountManager(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("mala_rota_local_accounts", Context.MODE_PRIVATE)

    fun hasAccounts(): Boolean = accounts().length() > 0

    fun currentSession(): LocalAccountSession? {
        val email = preferences.getString("session_email", null) ?: return null
        val key = preferences.getString("session_storage_key", null) ?: return null
        val accountExists = (0 until accounts().length()).any { index ->
            accounts().optJSONObject(index)?.optString("email") == email
        }
        return if (accountExists) LocalAccountSession(email, key) else null
    }

    fun createAccount(emailInput: String, password: String, confirmation: String): Result<LocalAccountSession> {
        val email = emailInput.trim().lowercase()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return Result.failure(IllegalArgumentException("Indica um endereço de email válido."))
        }
        if (password.length < 8) {
            return Result.failure(IllegalArgumentException("A palavra-passe deve ter pelo menos 8 caracteres."))
        }
        if (password != confirmation) {
            return Result.failure(IllegalArgumentException("As palavras-passe não coincidem."))
        }

        val rows = accounts()
        if ((0 until rows.length()).any { rows.optJSONObject(it)?.optString("email") == email }) {
            return Result.failure(IllegalArgumentException("Já existe uma conta com este email neste dispositivo."))
        }

        // Keep the current installation's SQLite data with its first local account.
        val storageKey = if (rows.length() == 0) "default" else "user_${sha256(email)}"
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val account = JSONObject()
            .put("email", email)
            .put("storageKey", storageKey)
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("passwordHash", Base64.encodeToString(passwordHash(password, salt), Base64.NO_WRAP))
        rows.put(account)
        preferences.edit()
            .putString("accounts", rows.toString())
            .putString("session_email", email)
            .putString("session_storage_key", storageKey)
            .apply()
        return Result.success(LocalAccountSession(email, storageKey))
    }

    fun signIn(emailInput: String, password: String): Result<LocalAccountSession> {
        val email = emailInput.trim().lowercase()
        val rows = accounts()
        for (index in 0 until rows.length()) {
            val account = rows.optJSONObject(index) ?: continue
            if (account.optString("email") != email) continue
            return try {
                val salt = Base64.decode(account.getString("salt"), Base64.NO_WRAP)
                val expected = Base64.decode(account.getString("passwordHash"), Base64.NO_WRAP)
                if (!MessageDigest.isEqual(expected, passwordHash(password, salt))) {
                    Result.failure(IllegalArgumentException("Email ou palavra-passe incorretos."))
                } else {
                    val session = LocalAccountSession(email, account.getString("storageKey"))
                    preferences.edit()
                        .putString("session_email", session.email)
                        .putString("session_storage_key", session.storageKey)
                        .apply()
                    Result.success(session)
                }
            } catch (_: Exception) {
                Result.failure(IllegalArgumentException("Não foi possível validar esta conta local."))
            }
        }
        return Result.failure(IllegalArgumentException("Email ou palavra-passe incorretos."))
    }

    fun signOut() {
        preferences.edit().remove("session_email").remove("session_storage_key").apply()
    }

    private fun accounts(): JSONArray = runCatching {
        JSONArray(preferences.getString("accounts", "[]"))
    }.getOrDefault(JSONArray())

    private fun passwordHash(password: String, salt: ByteArray): ByteArray {
        val specification = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(specification).encoded
        } finally {
            specification.clearPassword()
        }
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
}

@Composable
internal fun LocalAuthScreen(
    accountManager: LocalAccountManager,
    onAuthenticated: (LocalAccountSession) -> Unit,
) {
    var isCreating by remember { mutableStateOf(!accountManager.hasAccounts()) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        heading(
            if (isCreating) "Criar conta local" else "Iniciar sessão",
            "Acede às tuas viagens guardadas neste dispositivo."
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; error = "" },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = "" },
            label = { Text("Palavra-passe") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (isCreating) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = confirmation,
                onValueChange = { confirmation = it; error = "" },
                label = { Text("Confirmar palavra-passe") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(14.dp))
        primary(if (isCreating) "Criar conta" else "Entrar") {
            val result = if (isCreating) {
                accountManager.createAccount(email, password, confirmation)
            } else {
                accountManager.signIn(email, password)
            }
            result.onSuccess(onAuthenticated).onFailure { error = it.message.orEmpty() }
        }
        if (accountManager.hasAccounts()) {
            androidx.compose.material3.TextButton(
                onClick = { isCreating = !isCreating; error = "" },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isCreating) "Já tenho conta" else "Criar outra conta", color = teal)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Autenticação local: as contas e palavras-passe protegidas ficam neste dispositivo. " +
                "Não há verificação de email, recuperação de palavra-passe nem sincronização na nuvem.",
            color = muted,
            fontSize = 12.sp
        )
    }
}


@Composable
private fun heading(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun primary(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label)
    }
}

private val teal = Color(0xFF16877F)
private val muted = Color(0xFF687574)


