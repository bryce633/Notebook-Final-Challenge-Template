"use client";

import { useParams } from "next/navigation";
import { Suspense } from "react";
import NoteEditor from "@/components/NoteEditor";

// Reads the note id from the URL. With cacheComponents on, Next needs URL hooks
// like useParams inside a Suspense boundary, so the page shell can be prerendered.
function EditNote() {
  const { id } = useParams<{ id: string }>();
  return <NoteEditor noteId={id} />;
}

// /notes/<id>: the editor for an existing note.
export default function EditNotePage() {
  return (
    <Suspense
      fallback={
        <main className="flex flex-1 items-center justify-center bg-gray-100">
          <p className="text-gray-600">Loading…</p>
        </main>
      }
    >
      <EditNote />
    </Suspense>
  );
}
