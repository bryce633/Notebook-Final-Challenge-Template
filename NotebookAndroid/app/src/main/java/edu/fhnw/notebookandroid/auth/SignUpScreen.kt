package edu.fhnw.notebookandroid.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Create-account screen: email, password, confirm password. Opened from LoginScreen. */
@Composable
fun SignUpScreen(authViewModel: AuthViewModel, onBackToLogin: () -> Unit, modifier: Modifier = Modifier) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // The system back button/gesture goes back to the login screen instead of closing the app.
    BackHandler(onBack = onBackToLogin)

    fun createAccount() {
        val problem = AuthViewModel.validateSignUp(email, password, confirmPassword)
        if (problem != null) {
            errorMessage = problem
            return // don't call Firebase with a form we know is invalid
        }
        errorMessage = null
        isLoading = true
        scope.launch {
            // No navigation needed: Firebase signs the new user in and MainActivity shows HomeScreen.
            errorMessage = authViewModel.signUp(email, password)
            isLoading = false
        }
    }

    val passwordTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column {
            Text("Create account", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("Start keeping your notes in one place.", color = Color.Gray)
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = passwordTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            supportingText = { Text("At least 6 characters.") },
            trailingIcon = {
                TextButton(
                    onClick = { showPassword = !showPassword },
                    modifier = Modifier.semantics {
                        contentDescription = if (showPassword) "Hide password" else "Show password"
                    },
                ) {
                    Text(if (showPassword) "Hide" else "Show", color = Brand)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm password") },
            singleLine = true,
            visualTransformation = passwordTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = errorMessage != null,
            supportingText = errorMessage?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = { createAccount() },
            enabled = !isLoading,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand, disabledContainerColor = Brand.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                if (isLoading) "Creating account…" else "Create account",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Already have an account?", color = Color.Gray)
            TextButton(onClick = onBackToLogin) {
                Text("Log in", color = Brand, textDecoration = TextDecoration.Underline)
            }
        }
    }
}
