import SwiftUI

/// Email + password login screen.
struct LoginView: View {
    @Environment(AuthViewModel.self) private var auth

    @State private var email = ""
    @State private var password = ""
    @State private var showPassword = false
    @State private var errorMessage: String?
    @State private var isLoading = false

    private let brand = Color(red: 0x3B / 255, green: 0x4B / 255, blue: 0xD8 / 255)

    var body: some View {
        ScrollView {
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
                    Text("Log in")
                        .font(.largeTitle.bold())
                    Text("Your notes, on every device.")
                        .foregroundStyle(.secondary)
                }

                VStack(alignment: .leading, spacing: 8) {
                    Text("Email")
                        .font(.subheadline.weight(.semibold))
                    TextField("", text: $email)
                        .textContentType(.emailAddress)
                        .keyboardType(.emailAddress)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .padding(12)
                        .overlay(RoundedRectangle(cornerRadius: 8).stroke(Color.gray.opacity(0.4)))
                        .accessibilityLabel("Email")
                }

                VStack(alignment: .leading, spacing: 8) {
                    Text("Password")
                        .font(.subheadline.weight(.semibold))
                    HStack {
                        Group {
                            if showPassword {
                                TextField("", text: $password)
                            } else {
                                SecureField("", text: $password)
                            }
                        }
                        .textContentType(.password)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .accessibilityLabel("Password")

                        Button(showPassword ? "Hide" : "Show") {
                            showPassword.toggle()
                        }
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(brand)
                        .accessibilityLabel(showPassword ? "Hide password" : "Show password")
                    }
                    .padding(12)
                    .overlay(
                        RoundedRectangle(cornerRadius: 8)
                            .stroke(errorMessage == nil ? Color.gray.opacity(0.4) : Color.red)
                    )

                    if let errorMessage {
                        Text(errorMessage)
                            .font(.subheadline)
                            .foregroundStyle(.red)
                    }
                }

                Button {
                    Task { await logIn() }
                } label: {
                    Text(isLoading ? "Logging in…" : "Log in")
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(brand.opacity(isLoading ? 0.7 : 1))
                        .foregroundStyle(.white)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                }
                .disabled(isLoading)

                HStack(spacing: 4) {
                    Text("No account yet?")
                        .foregroundStyle(.secondary)
                    // Opens SignUpView; ContentView's NavigationStack gives it a back button.
                    NavigationLink("Create one") {
                        SignUpView()
                    }
                    .foregroundStyle(brand)
                    .underline()
                }
                .frame(maxWidth: .infinity)
            }
            .padding(24)
        }
    }

    private func logIn() async {
        errorMessage = nil
        isLoading = true
        do {
            try await auth.signIn(email: email, password: password)
            // No navigation needed: ContentView switches to the notes when auth.user is set.
        } catch {
            errorMessage = error.localizedDescription
        }
        isLoading = false
    }
}
