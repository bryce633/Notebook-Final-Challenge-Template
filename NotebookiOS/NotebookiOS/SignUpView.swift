import SwiftUI

/// Create-account screen: email, password, confirm password. Opened from LoginView.
struct SignUpView: View {
    @Environment(AuthViewModel.self) private var auth
    @Environment(\.dismiss) private var dismiss // goes back to LoginView

    @State private var email = ""
    @State private var password = ""
    @State private var confirmPassword = ""
    @State private var showPassword = false
    @State private var errorMessage: String?
    @State private var isLoading = false

    private let brand = Color(red: 0x3B / 255, green: 0x4B / 255, blue: 0xD8 / 255)

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Create account")
                        .font(.largeTitle.bold())
                    Text("Start keeping your notes in one place.")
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
                        passwordField(text: $password, label: "Password")
                        Button(showPassword ? "Hide" : "Show") {
                            showPassword.toggle()
                        }
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(brand)
                        .accessibilityLabel(showPassword ? "Hide password" : "Show password")
                    }
                    .padding(12)
                    .overlay(RoundedRectangle(cornerRadius: 8).stroke(Color.gray.opacity(0.4)))
                    Text("At least 6 characters.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }

                VStack(alignment: .leading, spacing: 8) {
                    Text("Confirm password")
                        .font(.subheadline.weight(.semibold))
                    passwordField(text: $confirmPassword, label: "Confirm password")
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
                    Task { await createAccount() }
                } label: {
                    Text(isLoading ? "Creating account…" : "Create account")
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(brand.opacity(isLoading ? 0.7 : 1))
                        .foregroundStyle(.white)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                }
                .disabled(isLoading)

                HStack(spacing: 4) {
                    Text("Already have an account?")
                        .foregroundStyle(.secondary)
                    Button("Log in") { dismiss() }
                        .foregroundStyle(brand)
                        .underline()
                }
                .frame(maxWidth: .infinity)
            }
            .padding(24)
        }
    }

    /// A password field that follows the Show/Hide toggle.
    @ViewBuilder
    private func passwordField(text: Binding<String>, label: String) -> some View {
        Group {
            if showPassword {
                TextField("", text: text)
            } else {
                SecureField("", text: text)
            }
        }
        .textContentType(.newPassword)
        .textInputAutocapitalization(.never)
        .autocorrectionDisabled()
        .accessibilityLabel(label)
    }

    private func createAccount() async {
        if let problem = AuthViewModel.validateSignUp(
            email: email, password: password, confirmPassword: confirmPassword
        ) {
            errorMessage = problem
            return // don't call Firebase with a form we know is invalid
        }
        errorMessage = nil
        isLoading = true
        do {
            try await auth.signUp(email: email, password: password)
            // No navigation needed: Firebase signs the new user in and ContentView shows the notes.
        } catch {
            errorMessage = error.localizedDescription
        }
        isLoading = false
    }
}
