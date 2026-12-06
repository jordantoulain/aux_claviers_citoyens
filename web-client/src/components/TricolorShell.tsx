"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { ReactNode } from "react";

const NAV_LINKS = [
  { href: "/", label: "Accueil" },
  { href: "/tournois", label: "Tournois" },
  { href: "/equipes", label: "Équipes" },
  { href: "/jeux", label: "Jeux" },
  { href: "/joueurs", label: "Joueurs" },
];

export function TricolorShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();

  return (
    <div className="relative min-h-screen overflow-x-hidden">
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
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <Link href="/" className="flex items-center gap-3">
            <span
              className="inline-block h-3 w-3 transition-colors duration-500"
              style={{ backgroundColor: "var(--theme-accent)" }}
            />
            <span className="text-sm font-semibold tracking-[0.12em] uppercase text-[#11141A]">
              Aux Claviers Citoyens
            </span>
          </Link>

          <nav className="flex flex-wrap items-center gap-1">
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
      </header>

      <main className="mx-auto max-w-7xl px-6 py-10">{children}</main>
    </div>
  );
}
