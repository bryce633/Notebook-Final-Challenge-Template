package edu.fhnw.notebookandroid.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the notes screen shows. notes is null until the first load finishes. */
data class NotesState(
    val notes: List<Note>? = null,
    val error: String? = null,
)

/**
 * Holds the user's notes for the list screen and does create / update / delete for the editor.
 * MainActivity creates one; it survives screen rotation.
 */
class NotesViewModel : ViewModel() {
    private val _state = MutableStateFlow(NotesState())
    val state: StateFlow<NotesState> = _state.asStateFlow()

    /** (Re)loads the list. The notes screen calls this every time it appears. */
    fun loadNotes(user: FirebaseUser) {
        viewModelScope.launch {
            _state.value = try {
                NotesState(notes = NotesApi.listNotes(user))
            } catch (e: Exception) {
                NotesState(notes = _state.value.notes, error = e.message ?: "Could not load notes.")
            }
        }
    }

    /** Clears the list on logout, so the next user doesn't briefly see these notes. */
    fun clear() {
        _state.value = NotesState()
    }

    // The editor calls these and waits for the result.
    // save and delete return null on success, or an error message to show (like AuthViewModel.signIn).

    suspend fun getNote(user: FirebaseUser, id: String): Result<Note> =
        runCatching { NotesApi.getNote(user, id) }

    suspend fun save(user: FirebaseUser, id: String?, title: String, content: String): String? =
        try {
            if (id == null) NotesApi.createNote(user, title, content)
            else NotesApi.updateNote(user, id, title, content)
            null
        } catch (e: Exception) {
            e.message ?: "Could not save the note."
        }

    suspend fun delete(user: FirebaseUser, id: String): String? =
        try {
            NotesApi.deleteNote(user, id)
            null
        } catch (e: Exception) {
            e.message ?: "Could not delete the note."
        }
}
