import type { User } from "firebase/auth";

// A note as the API sends it (dates arrive as ISO strings in JSON).
export type Note = {
  id: string;
  title: string;
  content: string;
  createdAt: string;
  updatedAt: string;
};

export type NoteInput = {
  title?: string;
  content?: string;
};

const API_URL = process.env.NEXT_PUBLIC_API_URL;

// Calls the Nest API with the signed-in user's Firebase ID token.
// getIdToken() refreshes the token when it has expired.
// Throws an Error with the API's message when the response isn't OK.
async function request<T>(user: User, path: string, init: RequestInit = {}): Promise<T> {
  const token = await user.getIdToken();
  const response = await fetch(`${API_URL}${path}`, {
    ...init,
    headers: {
      Authorization: `Bearer ${token}`,
      ...(init.body ? { "Content-Type": "application/json" } : {}),
    },
  });
  const body = await response.json().catch(() => null);
  if (!response.ok) {
    // Nest errors look like { statusCode, message, error }; message can be a list.
    const message = Array.isArray(body?.message) ? body.message.join(", ") : body?.message;
    throw new Error(message ?? `Request failed (${response.status})`);
  }
  return body as T;
}

export function listNotes(user: User) {
  return request<Note[]>(user, "/notes");
}

export function getNote(user: User, id: string) {
  return request<Note>(user, `/notes/${id}`);
}

export function createNote(user: User, input: NoteInput) {
  return request<Note>(user, "/notes", { method: "POST", body: JSON.stringify(input) });
}

export function updateNote(user: User, id: string, input: NoteInput) {
  return request<Note>(user, `/notes/${id}`, { method: "PATCH", body: JSON.stringify(input) });
}

export function deleteNote(user: User, id: string) {
  return request<Note>(user, `/notes/${id}`, { method: "DELETE" });
}
