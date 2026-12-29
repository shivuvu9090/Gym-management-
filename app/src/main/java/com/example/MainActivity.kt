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
import com.example.ui.navigation.GymMainApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.GymProTheme
import com.example.ui.theme.TealPrimary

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
    val hasPin by pinManager.hasPinConfigured.collectAsStateWithLifecycle(initialValue = null)
    var unlocked by remember { mutableStateOf(false) }

    when {
        hasPin == null -> {
            Box(
                modifier = Modifier.fillMaxSize().background(CharcoalBase),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = TealPrimary)
            }
        }
        !unlocked -> {
            AuthScreen(
                pinManager = pinManager,
                hasPinConfigured = hasPin == true,
                onUnlockSuccess = { unlocked = true }
            )
        }
        else -> {
            GymMainApp(
                pinManager = pinManager,
                onLockApp = { unlocked = false }
            )
        }
    }
}
