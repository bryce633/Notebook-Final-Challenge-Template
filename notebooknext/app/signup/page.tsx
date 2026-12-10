"use client";

import { FirebaseError } from "firebase/app";
import { createUserWithEmailAndPassword } from "firebase/auth";
import Image from "next/image";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useLayoutEffect, useState, type FormEvent } from "react";
import { useAuth } from "@/lib/auth-context";
import { auth } from "@/lib/firebase";

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// Checks the form before calling Firebase. Returns an error message, or null if it's valid.
function validate(email: string, password: string, confirmPassword: string): string | null {
  if (!EMAIL_PATTERN.test(email.trim())) return "Enter a valid email address.";
  if (password.length < 6) return "Password must be at least 6 characters.";
  if (password !== confirmPassword) return "Passwords don't match.";
  return null;
}

// Turn Firebase error codes into messages a user can act on.
function signUpErrorMessage(error: unknown): string {
  if (error instanceof FirebaseError) {
    switch (error.code) {
      case "auth/email-already-in-use":
        return "An account with this email already exists.";
      case "auth/invalid-email":
        return "Enter a valid email address.";
      case "auth/weak-password":
        return "Password must be at least 6 characters.";
      case "auth/too-many-requests":
        return "Too many attempts. Try again in a few minutes.";
      case "auth/network-request-failed":
        return "Can't connect. Check your internet connection.";
    }
  }
  return "Something went wrong. Please try again.";
}

const inputClass =
  "w-full rounded-lg border border-gray-300 px-4 py-3 text-gray-900 outline-none focus:border-[#3B4BD8] focus:ring-2 focus:ring-[#3B4BD8]/20";

export default function SignUpPage() {
  const router = useRouter();
  const { user } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  // Next.js keeps hidden pages' state; clear the form when this page is hidden
  // so passwords aren't kept around and the button isn't stuck on "Creating account…".
  useLayoutEffect(() => {
    return () => {
      setPassword("");
      setConfirmPassword("");
      setShowPassword(false);
      setError(null);
      setLoading(false);
    };
  }, []);

  // Logged in (including right after creating the account)? Go to the home page.
  useEffect(() => {
    if (user) {
      router.replace("/");
    }
  }, [user, router]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); // stop the browser from reloading the page
    const problem = validate(email, password, confirmPassword);
    if (problem) {
      setError(problem);
      return; // don't call Firebase with a form we know is invalid
    }
    setError(null);
    setLoading(true);
    try {
      // Creates the account and signs the new user in; the effect above then goes to "/".
      await createUserWithEmailAndPassword(auth, email.trim(), password);
    } catch (err) {
      setError(signUpErrorMessage(err));
      setLoading(false);
    }
  }

  return (
    <main className="flex flex-1 items-center justify-center bg-gray-100 px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-gray-200 bg-white p-8 shadow-sm">
        <div className="flex items-center gap-3">
          <Image src="/pocket-notebook-logo.svg" alt="" width={32} height={32} />
          <span className="text-xl font-bold text-gray-900">Pocket Notebook</span>
        </div>

        <h1 className="mt-6 text-3xl font-bold text-gray-900">Create account</h1>
        <p className="mt-1 text-gray-600">Start keeping your notes in one place.</p>

        <form onSubmit={handleSubmit} noValidate className="mt-6 space-y-5">
          <div>
            <label htmlFor="email" className="block text-sm font-semibold text-gray-700">
              Email
            </label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className={`mt-2 ${inputClass}`}
            />
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-semibold text-gray-700">
              Password
            </label>
            <div className="relative mt-2">
              <input
                id="password"
                type={showPassword ? "text" : "password"}
                autoComplete="new-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className={`${inputClass} pr-16`}
              />
              <button
                type="button"
                onClick={() => setShowPassword((shown) => !shown)}
                aria-label={showPassword ? "Hide password" : "Show password"}
                className="absolute inset-y-0 right-0 px-4 text-sm font-medium text-[#3B4BD8]"
              >
                {showPassword ? "Hide" : "Show"}
              </button>
            </div>
            <p className="mt-1 text-xs text-gray-500">At least 6 characters.</p>
          </div>

          <div>
            <label htmlFor="confirm-password" className="block text-sm font-semibold text-gray-700">
              Confirm password
            </label>
            <input
              id="confirm-password"
              type={showPassword ? "text" : "password"}
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              aria-invalid={error ? true : undefined}
              aria-describedby={error ? "signup-error" : undefined}
              className={`mt-2 ${inputClass}`}
            />
            {error && (
              <p id="signup-error" role="alert" className="mt-2 text-sm text-red-700">
                {error}
              </p>
            )}
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-lg bg-[#3B4BD8] py-3 font-semibold text-white hover:bg-[#3240c0] disabled:cursor-not-allowed disabled:opacity-70"
          >
            {loading ? "Creating account…" : "Create account"}
          </button>
        </form>

        <p className="mt-6 text-center text-gray-600">
          Already have an account?{" "}
          <Link href="/login" className="text-[#3B4BD8] underline">
            Log in
          </Link>
        </p>
      </div>
    </main>
  );
}
