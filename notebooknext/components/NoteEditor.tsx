"use client";

import { useRouter } from "next/navigation";
import { useEffect, useLayoutEffect, useState } from "react";
import ConfirmDialog from "@/components/ConfirmDialog";
import { useAuth } from "@/lib/auth-context";
import { createNote, deleteNote, getNote, updateNote } from "@/lib/notes-api";

// The editor for one note. Without noteId it creates a new note;
// with noteId it loads that note and saves changes to it.
export default function NoteEditor({ noteId }: { noteId?: string }) {
  const router = useRouter();
  const { user, loading } = useAuth();
  const isNew = noteId === undefined;

  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  // What was last loaded or saved, to tell whether there are unsaved changes.
  const [original, setOriginal] = useState({ title: "", content: "" });
  const [loadingNote, setLoadingNote] = useState(!isNew);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false); // saving or deleting
  const [dialog, setDialog] = useState<"delete" | "discard" | null>(null);

  const hasChanges = title !== original.title || content !== original.content;

  // Logged-out visitors belong on the login page.
  useEffect(() => {
    if (!loading && !user) router.replace("/login");
  }, [loading, user, router]);

  // Next.js (cacheComponents) keeps a page alive, hidden, after you leave it,
  // and shows it again with the same state when you come back. Without this,
  // reopening a note after Save showed "Saving…" with disabled buttons.
  // The cleanup runs when the page is hidden: clear everything temporary, and
  // for a new note also the fields, so "+ New note" always starts empty.
  // (An existing note is reloaded from the API by the effect below each time.)
  useLayoutEffect(() => {
    return () => {
      setBusy(false);
      setError(null);
      setDialog(null);
      if (isNew) {
        setTitle("");
        setContent("");
      }
    };
  }, [isNew]);

  // Load the existing note into the form.
  useEffect(() => {
    if (!user || isNew) return;
    let cancelled = false;
    getNote(user, noteId)
      .then((note) => {
        if (cancelled) return;
        setTitle(note.title);
        setContent(note.content);
        setOriginal({ title: note.title, content: note.content });
      })
      .catch((err) => {
        if (!cancelled) setLoadError(err instanceof Error ? err.message : "Could not load the note.");
      })
      .finally(() => {
        if (!cancelled) setLoadingNote(false);
      });
    return () => {
      cancelled = true;
    };
  }, [user, isNew, noteId]);

  async function handleSave() {
    if (!user) return;
    setBusy(true);
    setError(null);
    try {
      if (isNew) {
        await createNote(user, { title, content });
      } else {
        await updateNote(user, noteId, { title, content });
      }
      router.push("/notes"); // the list reloads and shows the change
    } catch (err) {
      // e.g. "A note needs a title or content" from the API
      setError(err instanceof Error ? err.message : "Could not save the note.");
      setBusy(false);
    }
  }

  async function handleDelete() {
    if (!user || isNew) return;
    setBusy(true);
    setError(null);
    try {
      await deleteNote(user, noteId);
      router.push("/notes");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not delete the note.");
      setDialog(null);
      setBusy(false);
    }
  }

  // Close and Cancel: ask first if there are unsaved changes.
  function handleClose() {
    if (hasChanges) setDialog("discard");
    else router.push("/notes");
  }

  if (loading || !user || loadingNote) {
    return (
      <main className="flex flex-1 items-center justify-center bg-gray-100">
        <p className="text-gray-600">Loading…</p>
      </main>
    );
  }

  if (loadError) {
    return (
      <main className="flex flex-1 flex-col items-center justify-center gap-4 bg-gray-100 px-4">
        <p role="alert" className="text-red-700">
          {loadError}
        </p>
        <button
          type="button"
          onClick={() => router.push("/notes")}
          className="font-semibold text-[#3B4BD8] hover:underline"
        >
          Back to notes
        </button>
      </main>
    );
  }

  return (
    <main className="flex flex-1 items-start justify-center bg-gray-100 px-4 py-8 sm:py-12">
      <div className="relative w-full max-w-2xl rounded-2xl bg-[#D3E3FD] p-6 shadow-lg sm:p-8">
        <button
          type="button"
          onClick={handleClose}
          aria-label="Close"
          className="absolute right-4 top-4 flex h-10 w-10 items-center justify-center rounded-full bg-white text-xl text-gray-900 hover:bg-gray-50"
        >
          ✕
        </button>

        <h1 className="text-sm font-semibold text-gray-600">{isNew ? "New note" : "Edit note"}</h1>

        <label htmlFor="note-title" className="mt-6 block text-sm font-semibold text-gray-700">
          Title
        </label>
        <input
          id="note-title"
          value={title}
          onChange={(event) => setTitle(event.target.value)}
          className="mt-2 w-full rounded-lg border border-gray-300 bg-[#F0F6FF] px-4 py-3 text-xl font-bold text-gray-900 focus:border-[#3B4BD8] focus:outline-none"
        />

        <label htmlFor="note-content" className="mt-5 block text-sm font-semibold text-gray-700">
          Note
        </label>
        <textarea
          id="note-content"
          value={content}
          onChange={(event) => setContent(event.target.value)}
          rows={8}
          className="mt-2 w-full resize-y rounded-lg border border-gray-300 bg-[#F0F6FF] px-4 py-3 text-gray-900 focus:border-[#3B4BD8] focus:outline-none"
        />

        {error && (
          <p role="alert" className="mt-4 text-red-700">
            {error}
          </p>
        )}

        <div className="mt-6 flex flex-wrap items-center justify-between gap-4">
          {/* Delete only makes sense for a note that already exists. */}
          {!isNew ? (
            <button
              type="button"
              onClick={() => setDialog("delete")}
              disabled={busy}
              className="font-semibold text-red-700 hover:underline disabled:opacity-50"
            >
              Delete note
            </button>
          ) : (
            <span />
          )}
          <div className="flex gap-3">
            <button
              type="button"
              onClick={handleClose}
              disabled={busy}
              className="rounded-lg border border-gray-400 bg-transparent px-5 py-2.5 font-semibold text-gray-900 hover:bg-white/50 disabled:opacity-50"
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={handleSave}
              disabled={busy}
              className="rounded-lg bg-[#3B4BD8] px-6 py-2.5 font-semibold text-white hover:bg-[#3240c0] disabled:opacity-50"
            >
              {busy ? "Saving…" : "Save"}
            </button>
          </div>
        </div>
      </div>

      <ConfirmDialog
        open={dialog === "delete"}
        title="Delete this note?"
        message="This can't be undone."
        confirmLabel="Delete"
        onConfirm={handleDelete}
        onCancel={() => setDialog(null)}
        busy={busy}
      />
      <ConfirmDialog
        open={dialog === "discard"}
        title="Discard changes?"
        message="Your unsaved changes will be lost."
        confirmLabel="Discard"
        onConfirm={() => router.push("/notes")}
        onCancel={() => setDialog(null)}
      />
    </main>
  );
}
