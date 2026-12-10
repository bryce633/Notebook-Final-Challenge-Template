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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import edu.fhnw.notebookandroid.auth.AuthViewModel
import edu.fhnw.notebookandroid.auth.LoginScreen
import edu.fhnw.notebookandroid.auth.SignUpScreen
import edu.fhnw.notebookandroid.notes.NoteEditorScreen
import edu.fhnw.notebookandroid.notes.NotesScreen
import edu.fhnw.notebookandroid.notes.NotesViewModel
import edu.fhnw.notebookandroid.ui.theme.NotebookAndroidTheme
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    // One AuthViewModel for the app; it survives screen rotation.
    private val authViewModel: AuthViewModel by viewModels()
    // Holds the notes list; also survives rotation.
    private val notesViewModel: NotesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotebookAndroidTheme {
                // Picks the screen from the auth state: login when logged out, the notes when logged in.
                val state by authViewModel.state.collectAsState()
                // Which logged-out screen to show; rememberSaveable keeps it across screen rotation.
                var showSignUp by rememberSaveable { mutableStateOf(false) }
                // Once someone is logged in, reset it so a later logout starts on the login screen.
                LaunchedEffect(state.user) {
                    if (state.user != null) showSignUp = false
                }
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val user = state.user
                    when {
                        state.isCheckingSession -> Box(
                            Modifier.fillMaxSize().padding(innerPadding),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() } // Firebase is still restoring a saved session
                        // The notes screens have their own Scaffold and top bar, which handle the
                        // system bars themselves, so they don't get innerPadding.
                        user != null -> {
                            val navController = rememberNavController()
                            NavHost(navController, startDestination = "notes") {
                                composable("notes") {
                                    NotesScreen(
                                        user,
                                        notesViewModel,
                                        onNewNote = { navController.navigate("notes/new") },
                                        onOpenNote = { id -> navController.navigate("notes/$id") },
                                        onLogout = {
                                            notesViewModel.clear()
                                            authViewModel.signOut() // MainActivity switches back to LoginScreen
                                        },
                                    )
                                }
                                composable("notes/new") {
                                    NoteEditorScreen(user, null, notesViewModel, onDone = { navController.popBackStack() })
                                }
                                composable("notes/{id}") { entry ->
                                    NoteEditorScreen(
                                        user,
                                        entry.arguments?.getString("id"),
                                        notesViewModel,
                                        onDone = { navController.popBackStack() },
                                    )
                                }
                            }
                        }
                        showSignUp -> SignUpScreen(
                            authViewModel,
                            onBackToLogin = { showSignUp = false },
                            modifier = Modifier.padding(innerPadding),
                        )
                        else -> LoginScreen(
                            authViewModel,
                            onCreateAccount = { showSignUp = true },
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            }
        }
    }
}
