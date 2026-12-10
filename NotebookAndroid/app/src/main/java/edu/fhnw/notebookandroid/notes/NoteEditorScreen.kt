package edu.fhnw.notebookandroid.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseUser
import edu.fhnw.notebookandroid.auth.Brand
import kotlinx.coroutines.launch

private val ErrorRed = Color(0xFFB91C1C)

/**
 * The editor for one note. noteId == null creates a new note; otherwise the note is loaded
 * and Save updates it. onDone goes back to the list (which reloads itself).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    user: FirebaseUser,
    noteId: String?,
    notesViewModel: NotesViewModel,
    onDone: () -> Unit,
) {
    val isNew = noteId == null
    val scope = rememberCoroutineScope()

    // rememberSaveable keeps the typed text when the screen rotates.
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    // What was last loaded, to tell whether there are unsaved changes.
    var originalTitle by rememberSaveable { mutableStateOf("") }
    var originalContent by rememberSaveable { mutableStateOf("") }
    // Set once the note is loaded, so rotating doesn't load it again over the user's edits.
    var loaded by rememberSaveable { mutableStateOf(isNew) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) } // saving or deleting
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasChanges = title != originalTitle || content != originalContent

    // Load an existing note into the fields.
    LaunchedEffect(noteId) {
        if (noteId == null || loaded) return@LaunchedEffect
        notesViewModel.getNote(user, noteId)
            .onSuccess { note ->
                title = note.title
                content = note.content
                originalTitle = note.title
                originalContent = note.content
                loaded = true
            }
            .onFailure { loadError = it.message ?: "Could not load the note." }
    }

    // Back arrow and the system Back gesture: ask first if there are unsaved changes.
    fun close() {
        if (hasChanges) showDiscardDialog = true else onDone()
    }
    BackHandler(enabled = hasChanges && !busy) { showDiscardDialog = true }

    fun save() {
        busy = true
        error = null
        scope.launch {
            val message = notesViewModel.save(user, noteId, title, content)
            if (message == null) {
                onDone()
            } else {
                error = message // e.g. "A note needs a title or content" from the API
                busy = false
            }
        }
    }

    fun delete() {
        if (noteId == null) return
        busy = true
        error = null
        scope.launch {
            val message = notesViewModel.delete(user, noteId)
            showDeleteDialog = false
            if (message == null) {
                onDone()
            } else {
                error = message
                busy = false
            }
        }
    }

    Scaffold(
        containerColor = CardBlue,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardBlue),
                title = { Text(if (isNew) "New note" else "Edit note") },
                navigationIcon = {
                    TextButton(onClick = { close() }, enabled = !busy) { Text("← Back", color = Brand) }
                },
                actions = {
                    if (!isNew && loaded) {
                        TextButton(onClick = { showDeleteDialog = true }, enabled = !busy) {
                            Text("Delete", color = ErrorRed)
                        }
                    }
                    // Styled like the web editor: filled blue Save, red text Delete.
                    Button(
                        onClick = { save() },
                        enabled = !busy && loaded,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.padding(end = 8.dp),
                    ) { Text(if (busy) "Saving…" else "Save", fontWeight = FontWeight.SemiBold) }
                },
            )
        },
    ) { innerPadding ->
        val pageModifier = Modifier.padding(innerPadding).fillMaxSize()
        when {
            loadError != null -> Box(pageModifier, contentAlignment = Alignment.Center) {
                Text(loadError!!, color = ErrorRed)
            }
            !loaded -> Box(pageModifier, contentAlignment = Alignment.Center) {
                Text("Loading…", color = Color.Gray)
            }
            else -> Column(
                // imePadding: shrinks the fields when the keyboard opens, so the text stays above it.
                modifier = pageModifier.imePadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = ErrorRed) }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Note") },
                    modifier = Modifier.fillMaxWidth().weight(1f), // fills the rest of the screen
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!busy) showDeleteDialog = false },
            title = { Text("Delete this note?") },
            text = { Text("This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { delete() }, enabled = !busy) { Text("Delete", color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }, enabled = !busy) { Text("Cancel") }
            },
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("Your unsaved changes will be lost.") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onDone() }) { Text("Discard", color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Cancel") }
            },
        )
    }
}
