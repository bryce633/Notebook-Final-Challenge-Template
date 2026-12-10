package edu.fhnw.notebookandroid.notes

import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Where the NestJS API runs. 10.0.2.2 is how the Android emulator reaches the Mac's localhost. */
private const val API_BASE_URL = "http://10.0.2.2:3001"

/** A note as the API sends it. Dates stay ISO strings, e.g. "2026-12-10T04:30:28.260Z". */
data class Note(
    val id: String,
    val title: String,
    val content: String,
    val createdAt: String,
    val updatedAt: String,
)

/** Calls the notes endpoints with the signed-in user's Firebase ID token. */
object NotesApi {
    suspend fun listNotes(user: FirebaseUser): List<Note> {
        val body = request(user, "GET", "/notes")
        val array = JSONArray(body)
        return List(array.length()) { i -> array.getJSONObject(i).toNote() }
    }

    suspend fun getNote(user: FirebaseUser, id: String): Note =
        JSONObject(request(user, "GET", "/notes/$id")).toNote()

    suspend fun createNote(user: FirebaseUser, title: String, content: String): Note =
        JSONObject(request(user, "POST", "/notes", noteBody(title, content))).toNote()

    suspend fun updateNote(user: FirebaseUser, id: String, title: String, content: String): Note =
        JSONObject(request(user, "PATCH", "/notes/$id", noteBody(title, content))).toNote()

    suspend fun deleteNote(user: FirebaseUser, id: String) {
        request(user, "DELETE", "/notes/$id")
    }

    private fun noteBody(title: String, content: String): String =
        JSONObject().put("title", title).put("content", content).toString()

    private fun JSONObject.toNote() = Note(
        id = getString("id"),
        title = getString("title"),
        content = getString("content"),
        createdAt = getString("createdAt"),
        updatedAt = getString("updatedAt"),
    )

    /**
     * Sends one request and returns the response body.
     * Throws an exception whose message is the API's error message (e.g. "Note not found")
     * or "Could not reach the API." when the server can't be reached.
     */
    private suspend fun request(user: FirebaseUser, method: String, path: String, body: String? = null): String {
        // getIdToken(false) returns the cached token, or a fresh one if it has expired.
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("No ID token")
        // Network calls must not run on the main (UI) thread.
        return withContext(Dispatchers.IO) {
            val connection = URL("$API_BASE_URL$path").openConnection() as HttpURLConnection
            try {
                // Without timeouts HttpURLConnection waits forever if the API can't be reached.
                connection.connectTimeout = 30_000
                connection.readTimeout = 30_000
                connection.requestMethod = method
                connection.setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toByteArray()) }
                }
                val status = connection.responseCode
                // Error responses are read from errorStream, not inputStream.
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                if (status !in 200..299) throw IllegalStateException(errorMessage(text, status))
                text
            } catch (e: IOException) {
                throw IllegalStateException("Could not reach the API.")
            } finally {
                connection.disconnect()
            }
        }
    }

    /** Nest errors look like { "statusCode": 400, "message": "..." }; message can also be a list. */
    private fun errorMessage(text: String, status: Int): String =
        try {
            val message = JSONObject(text).get("message")
            if (message is JSONArray) List(message.length()) { message.getString(it) }.joinToString(", ")
            else message.toString()
        } catch (e: Exception) {
            "Request failed ($status)"
        }
}
