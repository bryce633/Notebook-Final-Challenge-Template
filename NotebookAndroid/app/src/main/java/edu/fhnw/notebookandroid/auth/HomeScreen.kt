package edu.fhnw.notebookandroid.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import edu.fhnw.notebookandroid.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Where the NestJS API runs. 10.0.2.2 is how the Android emulator reaches the Mac's localhost. */
private const val API_BASE_URL = "http://10.0.2.2:3001"

/** Shown when logged in: the user's email, a check of the protected API route, and Log out. */
@Composable
fun HomeScreen(user: FirebaseUser, authViewModel: AuthViewModel, modifier: Modifier = Modifier) {
    var apiMessage by remember { mutableStateOf<String?>(null) }
    var apiError by remember { mutableStateOf<String?>(null) }

    // Runs once when the screen appears (and again if the user changes).
    LaunchedEffect(user.uid) {
        try {
            apiMessage = callAuthed(user)
        } catch (e: Exception) {
            apiError = e.message ?: "Could not reach the API."
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.pocket_notebook_logo),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.size(12.dp))
            Text("Pocket Notebook", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Column {
            Text("You're logged in", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("Signed in as ${user.email ?: ""}", color = Color.Gray)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Gray.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                .padding(12.dp),
        ) {
            Text("Protected API check", fontWeight = FontWeight.SemiBold)
            when {
                apiMessage != null -> Text(apiMessage!!, color = Color(0xFF15803D))
                apiError != null -> Text(apiError!!, color = Color(0xFFB91C1C))
                else -> Text("Checking…", color = Color.Gray)
            }
        }

        OutlinedButton(
            onClick = { authViewModel.signOut() }, // MainActivity switches back to LoginScreen
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Brand),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Log out", color = Brand, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Calls GET /authed with this user's Firebase ID token and returns the reply text. */
private suspend fun callAuthed(user: FirebaseUser): String {
    val token = user.getIdToken(false).await().token
        ?: throw IllegalStateException("No ID token")
    // Network calls must not run on the main (UI) thread.
    return withContext(Dispatchers.IO) {
        val connection = URL("$API_BASE_URL/authed").openConnection() as HttpURLConnection
        try {
            connection.setRequestProperty("Authorization", "Bearer $token")
            val status = connection.responseCode
            if (status != 200) throw IllegalStateException("API answered $status")
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (e: java.io.IOException) {
            throw IllegalStateException("Could not reach the API.")
        } finally {
            connection.disconnect()
        }
    }
}
