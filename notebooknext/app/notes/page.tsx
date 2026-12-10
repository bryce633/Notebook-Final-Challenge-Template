"use client";

import { signOut } from "firebase/auth";
import Image from "next/image";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import NoteCard from "@/components/NoteCard";
import { useAuth } from "@/lib/auth-context";
import { auth } from "@/lib/firebase";
import { listNotes, type Note } from "@/lib/notes-api";

export default function NotesPage() {
  const router = useRouter();
  const { user, loading } = useAuth();
  const [notes, setNotes] = useState<Note[] | null>(null); // null while loading
  const [error, setError] = useState<string | null>(null);

  // Logged-out visitors belong on the login page.
  useEffect(() => {
    if (!loading && !user) router.replace("/login");
  }, [loading, user, router]);

  // Load this user's notes. Runs every time the page is opened,
  // so coming back from the editor shows the latest list.
  useEffect(() => {
    if (!user) return;
    let cancelled = false;
    listNotes(user)
      .then((result) => {
        if (!cancelled) setNotes(result);
      })
      .catch((err) => {
        if (!cancelled) setError(err instanceof Error ? err.message : "Could not load notes.");
      });
    return () => {
      cancelled = true;
    };
  }, [user]);

  async function handleLogout() {
    await signOut(auth); // the effect above then sends us to /login
  }

  return (
    <div className="flex flex-1 flex-col bg-gray-100">
      <header className="border-b border-gray-200 bg-white">
        <div className="flex items-center justify-between gap-4 px-4 py-4 sm:px-8">
          <div className="flex min-w-0 items-center gap-2 sm:gap-3">
            <Image src="/pocket-notebook-logo.svg" alt="" width={32} height={32} className="shrink-0" />
            {/* On phones the name may wrap to two short lines, so the buttons stay on one line. */}
            <span className="text-base font-bold leading-tight text-gray-900 sm:text-xl">Pocket Notebook</span>
          </div>
          <div className="flex shrink-0 items-center gap-3 sm:gap-6">
            <Link
              href="/notes/new"
              className="whitespace-nowrap rounded-lg bg-[#3B4BD8] px-3 py-2 text-sm font-semibold text-white hover:bg-[#3240c0] sm:px-4 sm:text-base"
            >
              + New note
            </Link>
            <button
              type="button"
              onClick={handleLogout}
              className="whitespace-nowrap text-sm font-semibold text-[#3B4BD8] hover:underline sm:text-base"
            >
              Log out
            </button>
          </div>
        </div>
      </header>

      <main className="flex-1 px-4 py-8 sm:px-8">
        {error ? (
          <p role="alert" className="text-red-700">
            {error}
          </p>
        ) : notes === null ? (
          <p className="text-gray-600">Loading notes…</p>
        ) : notes.length === 0 ? (
          <p className="text-gray-600">No notes yet</p>
        ) : (
          // 1 column on phones, 2 on tablets, 3–4 on wide screens.
          <div className="grid grid-cols-1 items-start gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
            {notes.map((note) => (
              <NoteCard key={note.id} note={note} />
            ))}
          </div>
        )}
      </main>
    </div>
  );
}
