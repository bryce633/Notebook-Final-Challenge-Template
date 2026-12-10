"use client";

import { signOut } from "firebase/auth";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth-context";
import { auth } from "@/lib/firebase";

export default function Home() {
  const router = useRouter();
  const { user, loading } = useAuth();
  const [apiMessage, setApiMessage] = useState<string | null>(null);
  const [apiError, setApiError] = useState<string | null>(null);

  // Logged-out visitors belong on the login page.
  useEffect(() => {
    if (!loading && !user) {
      router.replace("/login");
    }
  }, [loading, user, router]);

  // Call the protected API route with this user's Firebase ID token.
  useEffect(() => {
    if (!user) return;
    let cancelled = false;
    async function checkApi() {
      try {
        const token = await user!.getIdToken();
        const response = await fetch(`${process.env.NEXT_PUBLIC_API_URL}/authed`, {
          headers: { Authorization: `Bearer ${token}` },
        });
        if (!response.ok) {
          throw new Error(`API answered ${response.status}`);
        }
        const text = await response.text();
        if (!cancelled) setApiMessage(text);
      } catch (err) {
        if (!cancelled) setApiError(err instanceof Error ? err.message : "Could not reach the API.");
      }
    }
    checkApi();
    return () => {
      cancelled = true;
    };
  }, [user]);

  async function handleLogout() {
    await signOut(auth); // AuthProvider sees the change, and the effect above sends us to /login
  }

  if (loading || !user) {
    return (
      <main className="flex flex-1 items-center justify-center bg-gray-100">
        <p className="text-gray-600">Loading…</p>
      </main>
    );
  }

  return (
    <main className="flex flex-1 items-center justify-center bg-gray-100 px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-gray-200 bg-white p-8 shadow-sm">
        <div className="flex items-center gap-3">
          <Image src="/pocket-notebook-logo.svg" alt="" width={32} height={32} />
          <span className="text-xl font-bold text-gray-900">Pocket Notebook</span>
        </div>

        <h1 className="mt-6 text-3xl font-bold text-gray-900">You&apos;re logged in</h1>
        <p className="mt-1 text-gray-600">
          Signed in as <span className="font-semibold text-gray-900">{user.email}</span>
        </p>

        <div className="mt-6 rounded-lg bg-gray-50 px-4 py-3 text-sm">
          <p className="font-semibold text-gray-700">Protected API check</p>
          {apiMessage && <p className="mt-1 text-green-700">{apiMessage}</p>}
          {apiError && (
            <p role="alert" className="mt-1 text-red-700">
              {apiError}
            </p>
          )}
          {!apiMessage && !apiError && <p className="mt-1 text-gray-600">Checking…</p>}
        </div>

        <button
          type="button"
          onClick={handleLogout}
          className="mt-6 w-full rounded-lg border border-[#3B4BD8] py-3 font-semibold text-[#3B4BD8] hover:bg-[#3B4BD8]/5"
        >
          Log out
        </button>
      </div>
    </main>
  );
}
