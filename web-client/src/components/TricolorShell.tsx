"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { ReactNode, useState } from "react";
import { Menu, X } from "lucide-react";

const NAV_LINKS = [
  { href: "/", label: "Accueil" },
  { href: "/tournois", label: "Tournois" },
  { href: "/equipes", label: "Équipes" },
  { href: "/jeux", label: "Jeux" },
  { href: "/joueurs", label: "Joueurs" },
];

export function TricolorShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  // Le menu mobile est lié à la page sur laquelle il a été ouvert :
  // il se referme donc automatiquement à chaque navigation.
  const [menuOuvertSur, setMenuOuvertSur] = useState<string | null>(null);
  const menuOuvert = menuOuvertSur === pathname;

  return (
    <div className="relative min-h-screen overflow-x-clip">
      {/* Liseret bleu-blanc-rouge fixe tout en haut de l'écran */}
      <div
        aria-hidden="true"
        className="tricolor-ribbon fixed inset-x-0 top-0 z-50 h-1"
      />

      {/* Fond liquid glass avec sphères colorées adaptatives */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 -z-10 overflow-hidden bg-[#F2F4F8]"
      >
        <div
          className="absolute -top-32 -left-24 h-[34rem] w-[34rem] opacity-[0.22] transition-all duration-700"
          style={{
            background:
              "radial-gradient(circle, var(--theme-orb-1) 0%, transparent 70%)",
            filter: "blur(95px)",
          }}
        />
        <div
          className="absolute top-1/4 right-[-8rem] h-[30rem] w-[30rem] opacity-[0.18] transition-all duration-700"
          style={{
            background:
              "radial-gradient(circle, var(--theme-orb-2) 0%, transparent 70%)",
            filter: "blur(105px)",
          }}
        />
        <div
          className="absolute bottom-[-10rem] left-1/3 h-[36rem] w-[36rem] opacity-[0.16] transition-all duration-700"
          style={{
            background:
              "radial-gradient(circle, var(--theme-orb-3) 0%, transparent 70%)",
            filter: "blur(110px)",
          }}
        />
        <div
          className="absolute bottom-16 right-1/4 h-[22rem] w-[22rem] opacity-[0.15] transition-all duration-700"
          style={{
            background:
              "radial-gradient(circle, var(--theme-orb-1) 0%, transparent 70%)",
            filter: "blur(90px)",
          }}
        />
      </div>

      {/* Navigation principale épurée */}
      <header className="glass-panel-strong sticky top-1 z-40">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-3 sm:px-6 lg:gap-4 lg:py-4">
          <Link href="/" className="flex min-h-11 min-w-0 items-center gap-3">
            <span
              className="inline-block h-3 w-3 shrink-0 transition-colors duration-500"
              style={{ backgroundColor: "var(--theme-accent)" }}
            />
            <span className="truncate text-xs font-semibold tracking-[0.12em] uppercase text-[#11141A] sm:text-sm">
              Aux Claviers Citoyens
            </span>
          </Link>

          <button
            type="button"
            onClick={() => setMenuOuvertSur(menuOuvert ? null : pathname)}
            aria-expanded={menuOuvert}
            aria-controls="menu-principal"
            aria-label={menuOuvert ? "Fermer le menu" : "Ouvrir le menu"}
            className="flex h-11 w-11 shrink-0 items-center justify-center bg-[#11141A] text-white lg:hidden"
          >
            {menuOuvert ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>

          <nav className="hidden flex-wrap items-center gap-1 lg:flex">
            {NAV_LINKS.map((item) => {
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
        </div>

        {/* Menu repliable pour mobile et tablette */}
        {menuOuvert && (
          <nav
            id="menu-principal"
            className="mx-auto grid max-w-7xl gap-1 border-t border-[#11141A]/10 px-4 pt-3 pb-4 sm:grid-cols-2 sm:px-6 lg:hidden"
          >
            {NAV_LINKS.map((item) => {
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
      </header>

      <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6 sm:py-10">{children}</main>
    </div>
  );
}
