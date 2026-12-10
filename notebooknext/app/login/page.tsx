"use client";

import { FirebaseError } from "firebase/app";
import { signInWithEmailAndPassword } from "firebase/auth";
import Image from "next/image";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useLayoutEffect, useState, type FormEvent } from "react";
import { useAuth } from "@/lib/auth-context";
import { auth } from "@/lib/firebase";

// Turn Firebase error codes into messages a user can act on.
function loginErrorMessage(error: unknown): string {
  if (error instanceof FirebaseError) {
    switch (error.code) {
      case "auth/invalid-credential":
      case "auth/wrong-password":
      case "auth/user-not-found":
        return "Wrong email or password.";
      case "auth/invalid-email":
        return "Enter a valid email address.";
      case "auth/too-many-requests":
        return "Too many attempts. Try again in a few minutes.";
      case "auth/network-request-failed":
        return "Can't connect. Check your internet connection.";
    }
  }
  return "Something went wrong. Please try again.";
}

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const { user } = useAuth();

  // Next.js (Cache Components) hides pages instead of removing them, keeping their state.
  // When this page is hidden (after login), reset the form so it isn't stuck on
  // "Logging in…" and the password isn't kept around. The email stays filled in.
  useLayoutEffect(() => {
    return () => {
      setPassword("");
      setShowPassword(false);
      setError(null);
      setLoading(false);
    };
  }, []);

  // Already logged in (for example, a saved session)? Skip the login page.
  useEffect(() => {
    if (user) {
      router.replace("/");
    }
  }, [user, router]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); // stop the browser from reloading the page
    setError(null);
    setLoading(true);
    try {
      await signInWithEmailAndPassword(auth, email.trim(), password);
      router.push("/");
    } catch (err) {
      setError(loginErrorMessage(err));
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

        <h1 className="mt-6 text-3xl font-bold text-gray-900">Log in</h1>
        <p className="mt-1 text-gray-600">Your notes, on every device.</p>

        <form onSubmit={handleSubmit} className="mt-6 space-y-5">
          <div>
            <label htmlFor="email" className="block text-sm font-semibold text-gray-700">
              Email
            </label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="mt-2 w-full rounded-lg border border-gray-300 px-4 py-3 text-gray-900 outline-none focus:border-[#3B4BD8] focus:ring-2 focus:ring-[#3B4BD8]/20"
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
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                aria-invalid={error ? true : undefined}
                aria-describedby={error ? "login-error" : undefined}
                className={`w-full rounded-lg border px-4 py-3 pr-16 text-gray-900 outline-none focus:ring-2 ${
                  error
                    ? "border-red-700 focus:ring-red-700/20"
                    : "border-gray-300 focus:border-[#3B4BD8] focus:ring-[#3B4BD8]/20"
                }`}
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
            {error && (
              <p id="login-error" role="alert" className="mt-2 text-sm text-red-700">
                {error}
              </p>
            )}
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-lg bg-[#3B4BD8] py-3 font-semibold text-white hover:bg-[#3240c0] disabled:cursor-not-allowed disabled:opacity-70"
          >
            {loading ? "Logging in…" : "Log in"}
          </button>
        </form>

        <p className="mt-6 text-center text-gray-600">
          No account yet?{" "}
          <Link href="/signup" className="text-[#3B4BD8] underline">
            Create one
          </Link>
        </p>
      </div>
    </main>
  );
}
