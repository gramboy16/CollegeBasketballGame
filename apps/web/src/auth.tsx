import { createContext, useContext, useMemo, useState, type ReactNode } from "react";
import { clearUser, currentUser, storeUser } from "./api";

type AuthValue = {
  user: string | null;
  signIn: (name: string) => void;
  signOut: () => void;
};

const AuthContext = createContext<AuthValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<string | null>(() => currentUser());
  const value = useMemo<AuthValue>(
    () => ({
      user,
      signIn: (name: string) => {
        storeUser(name);
        setUser(name);
      },
      signOut: () => {
        clearUser();
        setUser(null);
      },
    }),
    [user],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthValue {
  const value = useContext(AuthContext);
  if (!value) {
    throw new Error("AuthProvider is missing");
  }
  return value;
}
