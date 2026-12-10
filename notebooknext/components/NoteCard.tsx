import Link from "next/link";
import type { Note } from "@/lib/notes-api";

// "Edited Dec 9" from the note's updatedAt, in the browser's locale.
function editedLabel(updatedAt: string) {
  const date = new Date(updatedAt);
  return `Edited ${date.toLocaleDateString(undefined, { month: "short", day: "numeric" })}`;
}

// One note in the grid. The whole card is a link to its editor.
export default function NoteCard({ note }: { note: Note }) {
  return (
    <Link
      href={`/notes/${note.id}`}
      className="flex flex-col rounded-2xl bg-[#D3E3FD] p-5 shadow-sm transition hover:shadow-md focus:outline-none focus-visible:ring-2 focus-visible:ring-[#3B4BD8]"
    >
      <h2 className="text-lg font-bold text-gray-900">{note.title.trim() || "Untitled"}</h2>
      {note.content && (
        <p className="mt-2 line-clamp-3 whitespace-pre-line text-gray-700">{note.content}</p>
      )}
      <p className="mt-4 text-sm text-gray-500">{editedLabel(note.updatedAt)}</p>
    </Link>
  );
}
