package edu.fhnw.notebookandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import edu.fhnw.notebookandroid.auth.AuthViewModel
import edu.fhnw.notebookandroid.auth.HomeScreen
import edu.fhnw.notebookandroid.auth.LoginScreen
import edu.fhnw.notebookandroid.ui.theme.NotebookAndroidTheme

class MainActivity : ComponentActivity() {
    // One AuthViewModel for the app; it survives screen rotation.
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotebookAndroidTheme {
                // Picks the screen from the auth state: login when logged out, home when logged in.
                val state by authViewModel.state.collectAsState()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val user = state.user
                    when {
                        state.isCheckingSession -> Box(
                            Modifier.fillMaxSize().padding(innerPadding),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() } // Firebase is still restoring a saved session
                        user != null -> HomeScreen(user, authViewModel, Modifier.padding(innerPadding))
                        else -> LoginScreen(authViewModel, Modifier.padding(innerPadding))
                    }
                }
            }
        }
    }
}
