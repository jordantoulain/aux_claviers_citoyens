"use client";

import {
  createContext,
  ReactNode,
  useCallback,
  useContext,
  useEffect,
  useState,
} from "react";
import { usePathname, useRouter } from "next/navigation";
import { redirectionPour } from "./acces";
import { authApi } from "./authApi";
import { AuthUserDto } from "./types";

interface AuthContextValue {
  user: AuthUserDto | null;
  loading: boolean;
  refreshUser: () => Promise<void>;
  setUser: (user: AuthUserDto | null) => void;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

const PUBLIC_ROUTES = ["/login", "/register"];

export function AuthProvider({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const [user, setUser] = useState<AuthUserDto | null>(null);
  const [loading, setLoading] = useState(true);

  const isPublic = PUBLIC_ROUTES.includes(pathname);

  const refreshUser = useCallback(async () => {
    try {
      const current = await authApi.me();
      setUser(current);
    } catch {
      setUser(null);
      if (!PUBLIC_ROUTES.includes(pathname)) {
        router.replace("/login");
      }
    } finally {
      setLoading(false);
    }
  }, [pathname, router]);

  useEffect(() => {
    if (isPublic) {
      setLoading(false);
      return;
    }
    setLoading(true);
    void refreshUser();
  }, [isPublic, refreshUser]);

  // Enrôlement TOTP imposé et pages réservées aux administrateurs
  useEffect(() => {
    if (isPublic || loading || !user) return;
    const cible = redirectionPour(user, pathname);
    if (cible) router.replace(cible);
  }, [isPublic, loading, user, pathname, router]);

  const logout = async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null);
      router.replace("/login");
    }
  };

  return (
    <AuthContext.Provider
      value={{ user, loading, refreshUser, setUser, logout }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth doit être utilisé dans AuthProvider.");
  }
  return ctx;
}
