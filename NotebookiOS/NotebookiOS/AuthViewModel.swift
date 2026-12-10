import FirebaseAuth
import Foundation
import Observation

/// Keeps track of who is logged in, for the whole app (the iOS version of the web AuthProvider).
/// Created once in NotebookiOSApp and shared with every view through the SwiftUI environment.
@Observable
final class AuthViewModel {
    /// The signed-in Firebase user, or nil when logged out.
    private(set) var user: User?
    /// True until Firebase has checked for a saved session (so we don't flash the login screen).
    private(set) var isCheckingSession = true

    private var listenerHandle: AuthStateDidChangeListenerHandle?

    init() {
        // Firebase restores the saved session at launch, then calls this,
        // and calls it again on every login or logout.
        listenerHandle = Auth.auth().addStateDidChangeListener { [weak self] _, user in
            self?.user = user
            self?.isCheckingSession = false
        }
    }

    /// Logs in with email and password. Throws a message the login screen can show.
    func signIn(email: String, password: String) async throws {
        do {
            _ = try await Auth.auth().signIn(
                withEmail: email.trimmingCharacters(in: .whitespaces),
                password: password
            )
        } catch {
            throw AuthMessageError(message: Self.loginErrorMessage(error))
        }
    }

    /// Checks the sign-up form before calling Firebase. Returns a message, or nil if it's valid.
    static func validateSignUp(email: String, password: String, confirmPassword: String) -> String? {
        let trimmed = email.trimmingCharacters(in: .whitespaces)
        if trimmed.range(of: #"^[^\s@]+@[^\s@]+\.[^\s@]+$"#, options: .regularExpression) == nil {
            return "Enter a valid email address."
        }
        if password.count < 6 { return "Password must be at least 6 characters." }
        if password != confirmPassword { return "Passwords don't match." }
        return nil
    }

    /// Creates an account and signs the new user in (the listener then shows the notes).
    func signUp(email: String, password: String) async throws {
        do {
            _ = try await Auth.auth().createUser(
                withEmail: email.trimmingCharacters(in: .whitespaces),
                password: password
            )
        } catch {
            throw AuthMessageError(message: Self.signUpErrorMessage(error))
        }
    }

    func signOut() {
        // The listener above sees the change and sets user to nil.
        try? Auth.auth().signOut()
    }

    /// Turns Firebase error codes into messages a user can act on (same wording as the web app).
    private static func loginErrorMessage(_ error: Error) -> String {
        switch AuthErrorCode(rawValue: (error as NSError).code) {
        case .invalidCredential, .wrongPassword, .userNotFound:
            return "Wrong email or password."
        case .invalidEmail:
            return "Enter a valid email address."
        case .tooManyRequests:
            return "Too many attempts. Try again in a few minutes."
        case .networkError:
            return "Can't connect. Check your internet connection."
        default:
            return "Something went wrong. Please try again."
        }
    }
}

extension AuthViewModel {
    /// Sign-up specific Firebase errors (same wording as the web app).
    fileprivate static func signUpErrorMessage(_ error: Error) -> String {
        switch AuthErrorCode(rawValue: (error as NSError).code) {
        case .emailAlreadyInUse:
            return "An account with this email already exists."
        case .invalidEmail:
            return "Enter a valid email address."
        case .weakPassword:
            return "Password must be at least 6 characters."
        case .tooManyRequests:
            return "Too many attempts. Try again in a few minutes."
        case .networkError:
            return "Can't connect. Check your internet connection."
        default:
            return "Something went wrong. Please try again."
        }
    }
}

/// An error that carries a ready-to-show message.
struct AuthMessageError: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}
