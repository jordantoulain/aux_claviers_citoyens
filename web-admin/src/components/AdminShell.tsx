"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { ReactNode, useState } from "react";
import { LogOut, Menu, User, X } from "lucide-react";
import { useAuth } from "@/features/auth/AuthContext";
import {
  enrolementRequis,
  navigationPour,
  pageAutorisee,
} from "@/features/auth/acces";

const PUBLIC_ROUTES = ["/login", "/register"];

export function AdminShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const { user, loading, logout } = useAuth();
  const isPublic = PUBLIC_ROUTES.includes(pathname);
  // Le menu mobile est lié à la page sur laquelle il a été ouvert :
  // il se referme donc automatiquement à chaque navigation.
  const [menuOuvertSur, setMenuOuvertSur] = useState<string | null>(null);
  const menuOuvert = menuOuvertSur === pathname;
  const navigation = user ? navigationPour(user) : [];
  const enrolement = user ? enrolementRequis(user) : false;
  // Page non autorisée pour ce compte : la redirection est en cours.
  const redirection = user ? !pageAutorisee(user, pathname) : false;

  return (
    <div className="relative min-h-screen overflow-x-clip">
      {/* Liseret bleu-blanc-rouge fixe tout en haut */}
      <div
        aria-hidden="true"
        className="tricolor-ribbon fixed inset-x-0 top-0 z-50 h-1"
      />

      {/* Fond liquid glass avec sphères floutées peu visibles */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 -z-10 overflow-hidden bg-[#F2F4F8]"
      >
        <div
          className="absolute -top-32 -left-24 h-[34rem] w-[34rem] opacity-[0.14]"
          style={{
            background: "radial-gradient(circle, #0038b8 0%, transparent 70%)",
            filter: "blur(95px)",
          }}
        />
        <div
          className="absolute top-1/4 right-[-8rem] h-[30rem] w-[30rem] opacity-[0.12]"
          style={{
            background: "radial-gradient(circle, #e1000f 0%, transparent 70%)",
            filter: "blur(105px)",
          }}
        />
        <div
          className="absolute bottom-[-10rem] left-1/3 h-[36rem] w-[36rem] opacity-[0.13]"
          style={{
            background: "radial-gradient(circle, #38bdf8 0%, transparent 70%)",
            filter: "blur(110px)",
          }}
        />
      </div>

      {isPublic ? (
        <main className="mx-auto flex min-h-screen max-w-7xl items-center justify-center px-4 py-12 sm:px-6">
          {children}
        </main>
      ) : loading || !user || redirection ? (
        <main className="mx-auto flex min-h-screen max-w-7xl items-center justify-center px-4 sm:px-6">
          <div className="glass-panel-strong px-8 py-6 text-xs font-medium tracking-widest uppercase text-[#5A6270]">
            Vérification de session en cours...
          </div>
        </main>
      ) : (
        <>
          <header className="glass-panel-strong sticky top-1 z-40">
            <div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-3 sm:px-6 lg:flex-wrap lg:gap-4 lg:py-4">
              <Link
                href="/"
                className="flex min-h-11 min-w-0 items-center gap-3"
              >
                <span className="inline-block h-3 w-3 shrink-0 bg-[#E1000F]" />
                <span className="truncate text-xs font-semibold tracking-[0.12em] uppercase text-[#11141A] sm:text-sm">
                  Aux Claviers Citoyens — {user.role === "JURY" ? "Jury" : "Admin"}
                </span>
              </Link>

              <button
                type="button"
                onClick={() => setMenuOuvertSur(menuOuvert ? null : pathname)}
                aria-expanded={menuOuvert}
                aria-controls="menu-admin"
                aria-label={menuOuvert ? "Fermer le menu" : "Ouvrir le menu"}
                className="flex h-11 w-11 shrink-0 items-center justify-center bg-[#11141A] text-white lg:hidden"
              >
                {menuOuvert ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
              </button>

              <nav className="hidden flex-wrap items-center gap-1 lg:order-last lg:flex lg:w-full">
                {navigation.map((item) => {
                  const active =
                    item.href === "/"
                      ? pathname === "/"
                      : pathname.startsWith(item.href);
                  return (
                    <Link
                      key={item.href}
                      href={item.href}
                      className={`px-4 py-2 text-xs font-medium tracking-wider uppercase transition-colors ${
                        active
                          ? "bg-[#11141A] text-white"
                          : "bg-white/60 text-[#49505C] hover:bg-white hover:text-[#11141A]"
                      }`}
                    >
                      {item.label}
                    </Link>
                  );
                })}
              </nav>

              <div className="hidden min-w-0 items-center gap-2 lg:flex">
                {!enrolement && (
                  <Link
                    href="/profil"
                    className="flex min-w-0 items-center gap-2 bg-[#F3F4F7] px-3 py-2 text-xs font-medium text-[#11141A] hover:bg-white"
                  >
                    <User className="h-3.5 w-3.5 shrink-0 text-[#000091]" />
                    <span className="max-w-[18rem] truncate">{user.nom || user.email}</span>
                  </Link>
                )}
                <button
                  type="button"
                  onClick={() => void logout()}
                  className="flex shrink-0 items-center gap-1.5 bg-[#11141A] px-3 py-2 text-xs font-medium uppercase tracking-wider text-white hover:bg-[#E1000F]"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  Déconnexion
                </button>
              </div>
            </div>

            {/* Menu repliable pour mobile et tablette */}
            {menuOuvert && (
              <div
                id="menu-admin"
                className="mx-auto max-w-7xl border-t border-[#11141A]/10 px-4 pb-4 sm:px-6 lg:hidden"
              >
                {navigation.length > 0 && (
                  <nav className="grid gap-1 pt-3 sm:grid-cols-2">
                    {navigation.map((item) => {
                      const active =
                        item.href === "/"
                          ? pathname === "/"
                          : pathname.startsWith(item.href);
                      return (
                        <Link
                          key={item.href}
                          href={item.href}
                          className={`flex min-h-11 items-center px-4 text-sm font-medium tracking-wider uppercase transition-colors ${
                            active
                              ? "bg-[#11141A] text-white"
                              : "bg-white/60 text-[#49505C] hover:bg-white hover:text-[#11141A]"
                          }`}
                        >
                          {item.label}
                        </Link>
                      );
                    })}
                  </nav>
                )}
                <div className="mt-3 flex flex-col gap-2 sm:flex-row">
                  {!enrolement && (
                    <Link
                      href="/profil"
                      className="flex min-h-11 min-w-0 flex-1 items-center gap-2 bg-[#F3F4F7] px-4 text-sm font-medium text-[#11141A] hover:bg-white"
                    >
                      <User className="h-4 w-4 shrink-0 text-[#000091]" />
                      <span className="truncate">{user.nom || user.email}</span>
                    </Link>
                  )}
                  <button
                    type="button"
                    onClick={() => void logout()}
                    className="flex min-h-11 items-center justify-center gap-2 bg-[#11141A] px-4 text-sm font-medium uppercase tracking-wider text-white hover:bg-[#E1000F]"
                  >
                    <LogOut className="h-4 w-4" />
                    Déconnexion
                  </button>
                </div>
              </div>
            )}
          </header>

          <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6 sm:py-10">{children}</main>
        </>
      )}
    </div>
  );
}
