import { redirect } from "next/navigation";

// The notes screen is the app's home; /notes sends logged-out visitors to /login.
export default function Home() {
  redirect("/notes");
}
