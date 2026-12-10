import FirebaseAuth
import Foundation

/// Where the NestJS API runs. The iOS simulator shares the Mac's network, so localhost works.
private let apiBaseURL = URL(string: "http://localhost:3001")!

/// One note as the API sends it (the API leaves out ownerId).
struct Note: Codable, Identifiable, Hashable {
    let id: String
    let title: String
    let content: String
    let createdAt: String
    let updatedAt: String
}

/// An error with a message the screens can show as is.
struct NotesAPIError: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}

/// Calls the notes endpoints with the user's Firebase ID token (the iOS version of NotesApi.kt).
enum NotesAPI {
    /// Gives up after 30 seconds instead of waiting forever (the list shows a countdown).
    private static let session: URLSession = {
        let config = URLSessionConfiguration.default
        config.timeoutIntervalForRequest = 30
        config.timeoutIntervalForResource = 30
        return URLSession(configuration: config)
    }()

    static func listNotes(user: User) async throws -> [Note] {
        try await request(user, "GET", "notes")
    }

    static func getNote(user: User, id: String) async throws -> Note {
        try await request(user, "GET", "notes/\(id)")
    }

    static func createNote(user: User, title: String, content: String) async throws -> Note {
        try await request(user, "POST", "notes", body: ["title": title, "content": content])
    }

    static func updateNote(user: User, id: String, title: String, content: String) async throws -> Note {
        try await request(user, "PATCH", "notes/\(id)", body: ["title": title, "content": content])
    }

    /// The API answers with the deleted note; we don't need it.
    static func deleteNote(user: User, id: String) async throws {
        let _: Note = try await request(user, "DELETE", "notes/\(id)")
    }

    /// Sends one request and decodes the JSON answer into T. Throws NotesAPIError with a readable message.
    private static func request<T: Decodable>(
        _ user: User, _ method: String, _ path: String, body: [String: String]? = nil
    ) async throws -> T {
        let token: String
        do {
            token = try await user.getIDToken()
        } catch {
            throw NotesAPIError(message: "Could not get your sign-in token.")
        }

        var request = URLRequest(url: apiBaseURL.appending(path: path))
        request.httpMethod = method
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        if let body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = try JSONEncoder().encode(body)
        }

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await session.data(for: request)
        } catch {
            throw NotesAPIError(message: "Could not reach the API.") // offline, server down or timed out
        }

        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        guard (200..<300).contains(status) else {
            throw NotesAPIError(message: errorMessage(data, status: status))
        }
        do {
            return try JSONDecoder().decode(T.self, from: data)
        } catch {
            throw NotesAPIError(message: "Unexpected answer from the API.")
        }
    }

    /// Nest errors look like {"message": "Note not found"} or {"message": ["title must be a string"]}.
    private static func errorMessage(_ data: Data, status: Int) -> String {
        let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any]
        if let message = json?["message"] as? String { return message }
        if let messages = json?["message"] as? [String] { return messages.joined(separator: ", ") }
        return "API answered \(status)"
    }
}
