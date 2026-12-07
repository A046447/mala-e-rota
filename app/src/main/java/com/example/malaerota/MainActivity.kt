package com.example.malaerota

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.malaerota.ui.theme.MalaERotaTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val firebaseApp = FirebaseApp.initializeApp(this)
        val database = MalaRotaDatabase.getDatabase(this)
        val firestore = firebaseApp?.let { FirebaseFirestore.getInstance(it) }

        setContent {
            var welcomeDone by remember {
                mutableStateOf(getSharedPreferences("mala_rota_ui", MODE_PRIVATE).getBoolean("welcome_done", false))
            }
            var isAuthenticated by remember(firebaseApp) {
                mutableStateOf(
                    firebaseApp?.let { FirebaseAuth.getInstance(it).currentUser != null } ?: false
                )
            }
            val auth = firebaseApp?.let { FirebaseAuth.getInstance(it) }

            MalaERotaTheme {
                when {
                    auth == null -> TripListScreen(
                        userId = "local",
                        database = database,
                        firestore = null
                    )
                    isAuthenticated -> TripListScreen(
                        userId = auth.currentUser?.uid ?: "local",
                        database = database,
                        firestore = firestore,
                        onSignOut = {
                            auth.signOut()
                            isAuthenticated = false
                        }
                    )
                    !welcomeDone -> WelcomeScreen(onStart = {
                        getSharedPreferences("mala_rota_ui", MODE_PRIVATE).edit().putBoolean("welcome_done", true).apply()
                        welcomeDone = true
                    })
                    else -> LocalAuthScreen(
                        auth = auth,
                        onAuthenticated = { isAuthenticated = true }
                    )
                }
            }
        }
    }
}
