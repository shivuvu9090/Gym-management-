package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.auth.OwnerPinManager
import com.example.data.local.GymProDatabase
import com.example.data.model.AppRole
import com.example.ui.navigation.GymMainApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.GymProTheme
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GymProTheme {
                GymProRoot()
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun GymProRoot() {
    val context = LocalContext.current
    val pinManager = remember(context) { OwnerPinManager(context.applicationContext) }
    val db = remember(context) { GymProDatabase.getInstance(context.applicationContext) }
    val gymName by remember(db) {
        db.gymDao().observeSettings().map { it?.gymName?.ifBlank { "Golds Gym Sindagi" } ?: "Golds Gym Sindagi" }
    }.collectAsStateWithLifecycle(initialValue = "Golds Gym Sindagi")
    val hasOwnerPin by pinManager.hasPinConfigured.collectAsStateWithLifecycle(initialValue = null)
    val hasTrainerPin by pinManager.hasTrainerPinConfigured.collectAsStateWithLifecycle(initialValue = false)
    var activeRole by remember { mutableStateOf<AppRole?>(null) }

    when {
        hasOwnerPin == null -> {
            Box(
                modifier = Modifier.fillMaxSize().background(CharcoalBase),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = TealPrimary)
            }
        }
        activeRole == null -> {
            AuthScreen(
                pinManager = pinManager,
                gymName = gymName,
                hasOwnerPinConfigured = hasOwnerPin == true,
                hasTrainerPinConfigured = hasTrainerPin,
                onUnlockSuccess = { role -> activeRole = role }
            )
        }
        else -> {
            GymMainApp(
                role = activeRole!!,
                pinManager = pinManager,
                onLockApp = { activeRole = null }
            )
        }
    }
}
