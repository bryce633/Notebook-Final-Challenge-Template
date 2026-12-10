import SwiftUI

/// Picks the screen from the auth state: login when logged out, the notes when logged in.
struct ContentView: View {
    @Environment(AuthViewModel.self) private var auth

    var body: some View {
        if auth.isCheckingSession {
            ProgressView() // Firebase is still restoring a saved session
        } else if let user = auth.user {
            NotesView(user: user)
        } else {
            // NavigationStack lets LoginView open SignUpView and come back.
            NavigationStack {
                LoginView()
            }
        }
    }
}
