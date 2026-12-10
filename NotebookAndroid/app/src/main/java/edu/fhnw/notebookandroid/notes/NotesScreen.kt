package edu.fhnw.notebookandroid.notes

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay
import edu.fhnw.notebookandroid.R
import edu.fhnw.notebookandroid.auth.Brand

/** android.permission.ACCESS_LOCAL_NETWORK, new in Android 17 (as a string so it compiles on older SDKs). */
/** Matches the 30 s connect/read timeout in NotesApi. */
private const val LOAD_TIMEOUT_SECONDS = 30

private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

/** The notes list: top bar with branding, New and Log out, then the notes as cards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    user: FirebaseUser,
    notesViewModel: NotesViewModel,
    onNewNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onLogout: () -> Unit,
) {
    val state by notesViewModel.state.collectAsState()

    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    // True once a load has been started (not while the permission dialog is still open).
    var loadStarted by remember { mutableStateOf(false) }
    // Seconds until the request gives up (NotesApi times out after 30 s).
    var secondsLeft by remember { mutableStateOf(LOAD_TIMEOUT_SECONDS) }

    fun startLoading() {
        loadStarted = true
        notesViewModel.loadNotes(user)
    }

    // Android 17 (API 37) blocks apps from local addresses like 10.0.2.2 (the API in development)
    // unless the user allows "local network" access. Asks once; loads the notes if allowed.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startLoading() else permissionDenied = true
    }

    // Runs each time this screen appears (also when coming back from the editor),
    // so the list always shows the latest notes.
    LaunchedEffect(user.uid) {
        val needsPermission = Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(context, LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permissionLauncher.launch(LOCAL_NETWORK) else startLoading()
    }

    // Countdown while the first load is running: restarts at 30 and ticks down once a second.
    val waiting = loadStarted && state.notes == null && state.error == null
    LaunchedEffect(waiting) {
        secondsLeft = LOAD_TIMEOUT_SECONDS
        while (waiting && secondsLeft > 0) {
            delay(1_000)
            secondsLeft--
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.pocket_notebook_logo),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.size(10.dp))
                        // Branding, like the web header (the assignment asks for it on the notes screen).
                        Text("Pocket Notebook", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    // Styled like the web header: a filled blue "+ New note" and a text "Log out".
                    Button(
                        onClick = onNewNote,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) { Text("+ New note", fontWeight = FontWeight.SemiBold) }
                    TextButton(onClick = onLogout) { Text("Log out", color = Brand, fontWeight = FontWeight.SemiBold) }
                },
            )
        },
    ) { innerPadding ->
        val notes = state.notes
        val error = state.error
        val textModifier = Modifier.padding(innerPadding).padding(16.dp)
        when {
            permissionDenied -> Text(
                "Pocket Notebook needs local network access to reach the notes server. " +
                    "Allow it in Settings > Apps > Pocket Notebook > Permissions.",
                color = Color(0xFFB91C1C),
                modifier = textModifier,
            )
            error != null -> Text(error, color = Color(0xFFB91C1C), modifier = textModifier)
            notes == null -> Text(
                if (loadStarted) "Loading notes… giving up in ${secondsLeft}s" else "Loading notes…",
                color = Color.Gray,
                modifier = textModifier,
            )
            notes.isEmpty() -> Text("No notes yet", color = Color.Gray, modifier = textModifier)
            // Adaptive: as many columns of at least 160dp as fit
            // (2 on a phone held upright, more in landscape and on tablets).
            else -> LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
            ) {
                items(notes, key = { it.id }) { note ->
                    NoteCard(note, onClick = { onOpenNote(note.id) })
                }
            }
        }
    }
}
