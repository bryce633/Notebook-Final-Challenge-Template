"use client";

import Link from "next/link";
import { useLayoutEffect, useRef, useState } from "react";
import type { Note } from "@/lib/notes-api";

// "Edited Dec 9" from the note's updatedAt, in the browser's locale.
function editedLabel(updatedAt: string) {
  const date = new Date(updatedAt);
  return `Edited ${date.toLocaleDateString(undefined, { month: "short", day: "numeric" })}`;
}

// One note in the grid. Title and preview link to the editor.
// When the content is longer than 3 lines, "View more" expands this card to the full text.
// (The button sits outside the link: a button inside a link isn't valid HTML.)
export default function NoteCard({ note }: { note: Note }) {
  const [expanded, setExpanded] = useState(false);
  const [isCutOff, setIsCutOff] = useState(false);
  const previewRef = useRef<HTMLParagraphElement>(null);

  // Check whether the 3-line preview hides text: then it is taller inside than it shows.
  // Re-checked when the card is resized (e.g. the grid gets more or fewer columns).
  useLayoutEffect(() => {
    const preview = previewRef.current;
    if (!preview || expanded) return;
    const check = () => setIsCutOff(preview.scrollHeight > preview.clientHeight + 1);
    check();
    const observer = new ResizeObserver(check);
    observer.observe(preview);
    return () => observer.disconnect();
  }, [note.content, expanded]);

  return (
    <div className="flex flex-col rounded-2xl bg-[#D3E3FD] p-5 shadow-sm transition hover:shadow-md">
      <Link
        href={`/notes/${note.id}`}
        className="rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-[#3B4BD8]"
      >
        <h2 className="text-lg font-bold text-gray-900">{note.title.trim() || "Untitled"}</h2>
        {note.content && (
          <p
            ref={previewRef}
            className={`mt-2 whitespace-pre-line text-gray-700 ${expanded ? "" : "line-clamp-3"}`}
          >
            {note.content}
          </p>
        )}
      </Link>
      {(isCutOff || expanded) && (
        <button
          type="button"
          onClick={() => setExpanded(!expanded)}
          className="mt-2 self-start text-sm font-semibold text-[#3B4BD8] hover:underline"
        >
          {expanded ? "View less" : "View more"}
        </button>
      )}
      <p className="mt-4 text-sm text-gray-500">{editedLabel(note.updatedAt)}</p>
    </div>
  );
}
