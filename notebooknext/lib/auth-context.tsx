"use client";

import { onAuthStateChanged, type User } from "firebase/auth";
import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import { auth } from "@/lib/firebase";

type AuthState = {
  user: User | null; // the signed-in Firebase user, or null when logged out
  loading: boolean; // true until Firebase has checked for a saved session
};

const AuthContext = createContext<AuthState>({ user: null, loading: true });

// Wraps the whole app (see app/layout.tsx) so every page can call useAuth().
export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>({ user: null, loading: true });

  useEffect(() => {
    // Firebase restores the saved session on page load, then calls this,
    // and calls it again on every login or logout.
    const unsubscribe = onAuthStateChanged(auth, (user) => {
      setState({ user, loading: false });
    });
    return unsubscribe; // stop listening when the provider unmounts
  }, []);

  return <AuthContext.Provider value={state}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  return useContext(AuthContext);
}
