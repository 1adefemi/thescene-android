package com.thescene.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thescene.app.data.Session
import com.thescene.app.ui.SceneNavHost
import com.thescene.app.ui.screens.AuthScreen
import com.thescene.app.ui.theme.SceneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as SceneApp).repository
        setContent {
            SceneTheme {
                CompositionLocalProvider(LocalRepo provides repository) {
                    Surface(Modifier.fillMaxSize()) { SceneRoot() }
                }
            }
        }
    }
}

@Composable
private fun SceneRoot() {
    val session by LocalRepo.current.session.collectAsStateWithLifecycle()
    when (val s = session) {
        Session.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        Session.SignedOut -> AuthScreen()
        is Session.SignedIn -> CompositionLocalProvider(LocalUser provides s.user) {
            SceneNavHost()
        }
    }
}
