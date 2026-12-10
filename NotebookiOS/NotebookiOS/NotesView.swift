import FirebaseAuth
import SwiftUI

/// Matches the 30 s timeout in NotesAPI.
private let loadTimeoutSeconds = 30

/// Where the NavigationStack can go from the list.
enum NoteRoute: Hashable {
    case new
    case edit(id: String)
}

/// The notes list: header with branding, + New note and Log out, then the notes as cards
/// (the iOS version of NotesScreen.kt). Tapping a card or + New note pushes the editor.
struct NotesView: View {
    let user: User

    @Environment(AuthViewModel.self) private var auth
    @Environment(NotesViewModel.self) private var notesViewModel

    @State private var path: [NoteRoute] = []
    // Seconds until the request gives up, shown while the first load runs.
    @State private var secondsLeft = loadTimeoutSeconds

    private var waiting: Bool { notesViewModel.notes == nil && notesViewModel.error == nil }

    var body: some View {
        NavigationStack(path: $path) {
            VStack(spacing: 0) {
                header
                content
            }
            .toolbar(.hidden, for: .navigationBar) // our own header, like the Android top bar
            .navigationDestination(for: NoteRoute.self) { route in
                switch route {
                case .new: NoteEditorView(user: user, noteId: nil, onDone: { path.removeLast() })
                case .edit(let id): NoteEditorView(user: user, noteId: id, onDone: { path.removeLast() })
                }
            }
        }
        // Runs each time the list is showing again (path empty), so it always shows the latest notes.
        .task(id: path.isEmpty) {
            if path.isEmpty { notesViewModel.loadNotes(user: user) }
        }
        // Countdown while the first load runs: restarts at 30 and ticks down once a second.
        .task(id: waiting) {
            secondsLeft = loadTimeoutSeconds
            while waiting && secondsLeft > 0 {
                try? await Task.sleep(for: .seconds(1))
                if Task.isCancelled { return }
                secondsLeft -= 1
            }
        }
    }

    private var header: some View {
        HStack(spacing: 10) {
            Image("Logo")
                .resizable()
                .frame(width: 28, height: 28)
                .accessibilityHidden(true)
            // Branding, like the web header (the assignment asks for it on the notes screen).
            Text("Pocket Notebook")
                .font(.title3.bold())
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            Spacer()
            // Styled like the web header: a filled blue "+ New note" and a text "Log out".
            Button { path.append(.new) } label: {
                Text("+ New note")
                    .font(.subheadline.weight(.semibold))
                    .padding(.horizontal, 12)
                    .padding(.vertical, 8)
                    .foregroundStyle(.white)
                    .background(Color.brand, in: RoundedRectangle(cornerRadius: 8))
            }
            Button("Log out") {
                notesViewModel.clear()
                auth.signOut() // ContentView switches back to LoginView
            }
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(Color.brand)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
    }

    @ViewBuilder
    private var content: some View {
        if let error = notesViewModel.error {
            message(error, color: .errorRed)
        } else if let notes = notesViewModel.notes {
            if notes.isEmpty {
                message("No notes yet", color: .gray)
            } else {
                ScrollView {
                    // Adaptive: as many columns of at least 160 points as fit
                    // (2 on an iPhone held upright, more in landscape and on iPad).
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 160), spacing: 12, alignment: .top)], spacing: 12) {
                        ForEach(notes) { note in
                            NoteCard(note: note) { path.append(.edit(id: note.id)) }
                        }
                    }
                    .padding(16)
                }
            }
        } else {
            message("Loading notes… giving up in \(secondsLeft)s", color: .gray)
        }
    }

    private func message(_ text: String, color: Color) -> some View {
        Text(text)
            .foregroundStyle(color)
            .padding(16)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }
}
