import FirebaseCore
import SwiftUI

@main
struct NotebookiOSApp: App {
    @State private var auth: AuthViewModel
    @State private var notesViewModel = NotesViewModel()

    init() {
        // Read GoogleService-Info.plist and connect to the Firebase project.
        // Must run before anything uses Auth, so it happens before AuthViewModel is created.
        FirebaseApp.configure()
        _auth = State(initialValue: AuthViewModel())
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environment(auth) // every view can read it with @Environment(AuthViewModel.self)
                .environment(notesViewModel) // and the notes with @Environment(NotesViewModel.self)
        }
    }
}
