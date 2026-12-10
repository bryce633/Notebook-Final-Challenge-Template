import FirebaseAuth
import Foundation
import Observation

/// Holds the user's notes for the list screen and does create / update / delete for the editor
/// (the iOS version of NotesViewModel.kt). Created once in NotebookiOSApp and shared through the environment.
@MainActor
@Observable
final class NotesViewModel {
    /// nil until the first load finishes.
    private(set) var notes: [Note]?
    private(set) var error: String?

    /// (Re)loads the list. The notes screen calls this every time it appears.
    /// Runs in its own Task, so leaving the screen doesn't cancel it halfway.
    func loadNotes(user: User) {
        Task {
            do {
                notes = try await NotesAPI.listNotes(user: user)
                error = nil
            } catch {
                self.error = error.localizedDescription // keeps the old notes, like Android
            }
        }
    }

    /// Clears the list on logout, so the next user doesn't briefly see these notes.
    func clear() {
        notes = nil
        error = nil
    }

    // The editor calls these and waits for the result.
    // save and delete return nil on success, or an error message to show.

    func getNote(user: User, id: String) async -> Result<Note, Error> {
        do { return .success(try await NotesAPI.getNote(user: user, id: id)) } catch { return .failure(error) }
    }

    func save(user: User, id: String?, title: String, content: String) async -> String? {
        do {
            if let id {
                _ = try await NotesAPI.updateNote(user: user, id: id, title: title, content: content)
            } else {
                _ = try await NotesAPI.createNote(user: user, title: title, content: content)
            }
            return nil
        } catch {
            return error.localizedDescription // e.g. "A note needs a title or content"
        }
    }

    func delete(user: User, id: String) async -> String? {
        do {
            try await NotesAPI.deleteNote(user: user, id: id)
            return nil
        } catch {
            return error.localizedDescription
        }
    }
}
