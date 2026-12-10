import FirebaseAuth
import SwiftUI

/// The editor for one note (the iOS version of NoteEditorScreen.kt). noteId == nil creates a new note;
/// otherwise the note is loaded and Save updates it. onDone goes back to the list (which reloads itself).
struct NoteEditorView: View {
    let user: User
    let noteId: String?
    let onDone: () -> Void

    @Environment(NotesViewModel.self) private var notesViewModel

    @State private var title = ""
    @State private var content = ""
    // What was last loaded, to tell whether there are unsaved changes.
    @State private var originalTitle = ""
    @State private var originalContent = ""
    @State private var loaded = false
    @State private var loadError: String?
    @State private var error: String?
    @State private var busy = false // saving or deleting
    @State private var showDeleteDialog = false
    @State private var showDiscardDialog = false

    private var isNew: Bool { noteId == nil }
    private var hasChanges: Bool { title != originalTitle || content != originalContent }

    var body: some View {
        VStack(spacing: 0) {
            header
            if let loadError {
                centered(Text(loadError).foregroundStyle(Color.errorRed))
            } else if !loaded {
                centered(Text("Loading…").foregroundStyle(.gray))
            } else {
                fields
            }
        }
        .background(Color.cardBlue)
        // Our own header with "← Back". Hiding the system bar also turns off the swipe-back
        // gesture, so leaving always goes through close() and its "Discard changes?" check.
        .toolbar(.hidden, for: .navigationBar)
        .navigationBarBackButtonHidden(true)
        .task { await load() }
        .alert("Delete this note?", isPresented: $showDeleteDialog) {
            Button("Cancel", role: .cancel) {}
            Button("Delete", role: .destructive) { Task { await delete() } }
        } message: {
            Text("This can't be undone.")
        }
        .alert("Discard changes?", isPresented: $showDiscardDialog) {
            Button("Cancel", role: .cancel) {}
            Button("Discard", role: .destructive) { onDone() }
        } message: {
            Text("Your unsaved changes will be lost.")
        }
    }

    private var header: some View {
        HStack(spacing: 12) {
            Button("← Back") { close() }
                .foregroundStyle(Color.brand)
                .disabled(busy)
            Text(isNew ? "New note" : "Edit note")
                .font(.headline)
            Spacer()
            if !isNew && loaded {
                Button("Delete") { showDeleteDialog = true }
                    .foregroundStyle(Color.errorRed)
                    .disabled(busy)
            }
            // Styled like the web editor: filled blue Save, red text Delete.
            Button { Task { await save() } } label: {
                Text(busy ? "Saving…" : "Save")
                    .font(.subheadline.weight(.semibold))
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                    .foregroundStyle(.white)
                    .background(Color.brand.opacity(busy || !loaded ? 0.5 : 1), in: RoundedRectangle(cornerRadius: 8))
            }
            .disabled(busy || !loaded)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
    }

    private var fields: some View {
        VStack(alignment: .leading, spacing: 12) {
            TextField("Title", text: $title)
                .font(.title2.bold())
                .padding(12)
                .background(.white, in: RoundedRectangle(cornerRadius: 8))
            if let error {
                Text(error).foregroundStyle(Color.errorRed)
            }
            // TextEditor has no placeholder, so "Note" shows on top while it's empty.
            TextEditor(text: $content)
                .scrollContentBackground(.hidden)
                .padding(8)
                .background(.white, in: RoundedRectangle(cornerRadius: 8))
                .overlay(alignment: .topLeading) {
                    if content.isEmpty {
                        Text("Note").foregroundStyle(.gray).padding(.horizontal, 13).padding(.vertical, 16)
                            .allowsHitTesting(false)
                    }
                }
                .frame(maxHeight: .infinity) // fills the rest of the screen
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
    }

    private func centered(_ text: some View) -> some View {
        text.frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    /// Loads an existing note into the fields (a new note starts empty).
    private func load() async {
        guard let noteId else { loaded = true; return }
        guard !loaded else { return }
        switch await notesViewModel.getNote(user: user, id: noteId) {
        case .success(let note):
            title = note.title
            content = note.content
            originalTitle = note.title
            originalContent = note.content
            loaded = true
        case .failure(let error):
            loadError = error.localizedDescription
        }
    }

    /// ← Back: ask first if there are unsaved changes.
    private func close() {
        if hasChanges { showDiscardDialog = true } else { onDone() }
    }

    private func save() async {
        busy = true
        error = nil
        if let message = await notesViewModel.save(user: user, id: noteId, title: title, content: content) {
            error = message // e.g. "A note needs a title or content" from the API
            busy = false
        } else {
            onDone()
        }
    }

    private func delete() async {
        guard let noteId else { return }
        busy = true
        error = nil
        if let message = await notesViewModel.delete(user: user, id: noteId) {
            error = message
            busy = false
        } else {
            onDone()
        }
    }
}
