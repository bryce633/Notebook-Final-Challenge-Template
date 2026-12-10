import FirebaseAuth
import SwiftUI

/// Where the NestJS API runs. The iOS simulator shares the Mac's network, so localhost works.
private let apiBaseURL = URL(string: "http://localhost:3001")!

/// Shown when logged in: the user's email, a check of the protected API route, and Log out.
struct HomeView: View {
    @Environment(AuthViewModel.self) private var auth

    @State private var apiMessage: String?
    @State private var apiError: String?

    private let brand = Color(red: 0x3B / 255, green: 0x4B / 255, blue: 0xD8 / 255)

    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            HStack(spacing: 12) {
                Image("Logo")
                    .resizable()
                    .frame(width: 32, height: 32)
                    .accessibilityHidden(true)
                Text("Pocket Notebook")
                    .font(.title3.bold())
            }

            VStack(alignment: .leading, spacing: 4) {
                Text("You're logged in")
                    .font(.largeTitle.bold())
                Text("Signed in as \(auth.user?.email ?? "")")
                    .foregroundStyle(.secondary)
            }

            VStack(alignment: .leading, spacing: 4) {
                Text("Protected API check")
                    .font(.subheadline.weight(.semibold))
                if let apiMessage {
                    Text(apiMessage).foregroundStyle(.green)
                } else if let apiError {
                    Text(apiError).foregroundStyle(.red)
                } else {
                    Text("Checking…").foregroundStyle(.secondary)
                }
            }
            .font(.subheadline)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(12)
            .background(Color.gray.opacity(0.1))
            .clipShape(RoundedRectangle(cornerRadius: 8))

            Button {
                auth.signOut() // ContentView switches back to LoginView
            } label: {
                Text("Log out")
                    .font(.headline)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
                    .foregroundStyle(brand)
                    .overlay(RoundedRectangle(cornerRadius: 8).stroke(brand))
            }

            Spacer()
        }
        .padding(24)
        .task { await checkApi() } // runs when the screen appears
    }

    /// Calls GET /authed with this user's Firebase ID token.
    private func checkApi() async {
        guard let user = auth.user else { return }
        do {
            let token = try await user.getIDToken()
            var request = URLRequest(url: apiBaseURL.appending(path: "authed"))
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            let (data, response) = try await URLSession.shared.data(for: request)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 0
            guard status == 200 else {
                apiError = "API answered \(status)"
                return
            }
            apiMessage = String(decoding: data, as: UTF8.self)
        } catch {
            apiError = "Could not reach the API."
        }
    }
}
