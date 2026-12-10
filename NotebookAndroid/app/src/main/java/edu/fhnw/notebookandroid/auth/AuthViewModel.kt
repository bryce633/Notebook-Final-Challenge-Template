package edu.fhnw.notebookandroid.auth

import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/** What the screens need to know about the login state. */
data class AuthState(
    /** The signed-in Firebase user, or null when logged out. */
    val user: FirebaseUser? = null,
    /** True until Firebase has checked for a saved session (so we don't flash the login screen). */
    val isCheckingSession: Boolean = true,
)

/**
 * Keeps track of who is logged in, for the whole app (the Android version of the web AuthProvider).
 * MainActivity creates one and passes it to the screens.
 */
class AuthViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state.asStateFlow()

    // Firebase restores the saved session at launch, then calls this,
    // and calls it again on every login or logout.
    private val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _state.value = AuthState(user = firebaseAuth.currentUser, isCheckingSession = false)
    }

    init {
        auth.addAuthStateListener(listener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(listener) // stop listening when the ViewModel is destroyed
    }

    /** Logs in with email and password. Returns null on success, or a message the login screen can show. */
    suspend fun signIn(email: String, password: String): String? =
        try {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            null
        } catch (e: Exception) {
            loginErrorMessage(e)
        }

    /**
     * Creates an account and signs the new user in (the listener then shows HomeScreen).
     * Returns null on success, or a message the sign-up screen can show.
     */
    suspend fun signUp(email: String, password: String): String? =
        try {
            auth.createUserWithEmailAndPassword(email.trim(), password).await()
            null
        } catch (e: Exception) {
            signUpErrorMessage(e)
        }

    fun signOut() {
        auth.signOut() // the listener above sees the change and sets user to null
    }

    /** Sign-up specific Firebase errors (same wording as web and iOS). */
    private fun signUpErrorMessage(e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException -> "An account with this email already exists."
        is FirebaseAuthWeakPasswordException -> "Password must be at least 6 characters."
        is FirebaseAuthInvalidCredentialsException -> "Enter a valid email address."
        else -> loginErrorMessage(e) // network, too many attempts, anything else
    }

    companion object {
        private val EMAIL_PATTERN = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")

        /** Checks the sign-up form before calling Firebase. Returns a message, or null if it's valid. */
        fun validateSignUp(email: String, password: String, confirmPassword: String): String? = when {
            !EMAIL_PATTERN.matches(email.trim()) -> "Enter a valid email address."
            password.length < 6 -> "Password must be at least 6 characters."
            password != confirmPassword -> "Passwords don't match."
            else -> null
        }
    }

    /** Turns Firebase exceptions into messages a user can act on (same wording as web and iOS). */
    private fun loginErrorMessage(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException ->
            if (e.errorCode == "ERROR_INVALID_EMAIL") "Enter a valid email address."
            else "Wrong email or password."
        is FirebaseAuthInvalidUserException -> "Wrong email or password."
        is FirebaseTooManyRequestsException -> "Too many attempts. Try again in a few minutes."
        is FirebaseNetworkException -> "Can't connect. Check your internet connection."
        else -> "Something went wrong. Please try again."
    }
}
