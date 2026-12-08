"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { GitBranch, LayoutList, Search } from "lucide-react";
import { CustomSelect } from "@/components/CustomSelect";
import { JeuDto } from "@/features/jeu/types";
import { TournoiSummaryDto } from "@/features/tournoi/types";

interface TournamentExplorerProps {
  tournois: TournoiSummaryDto[];
  jeux: JeuDto[];
}

export function TournamentExplorer({
  tournois,
  jeux,
}: TournamentExplorerProps) {
  const [search, setSearch] = useState("");
  const [selectedJeuId, setSelectedJeuId] = useState<string>("ALL");
  const [statutFilter, setStatutFilter] = useState<"ALL" | "ACTIVE" | "INACTIVE">("ALL");

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return tournois.filter((t) => {
      if (selectedJeuId !== "ALL" && t.jeu.id !== selectedJeuId) return false;
      if (statutFilter === "ACTIVE" && !t.statut) return false;
      if (statutFilter === "INACTIVE" && t.statut) return false;
      if (
        q &&
        !t.nom.toLowerCase().includes(q) &&
        !t.jeu.titre.toLowerCase().includes(q)
      ) {
        return false;
      }
      return true;
    });
  }, [tournois, search, selectedJeuId, statutFilter]);

  return (
    <div className="space-y-6">
      {/* Barre de recherche et filtres sans arrondis ni bordures */}
      <div className="glass-panel-strong grid grid-cols-1 gap-3 p-4 md:grid-cols-4">
        <div className="relative md:col-span-2">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#6B7280]" />
          <input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Rechercher un tournoi ou un jeu..."
            className="w-full bg-[#F3F4F7] py-2.5 pl-10 pr-4 text-sm text-[#11141A] placeholder-[#737B89] focus:bg-white focus:outline-none"
          />
        </div>

        <CustomSelect
          value={selectedJeuId}
          onChange={setSelectedJeuId}
          variant="muted"
          options={[
            { value: "ALL", label: "Tous les jeux" },
            ...jeux.map((j) => ({ value: j.id, label: j.titre })),
          ]}
        />

        <CustomSelect
          value={statutFilter}
          onChange={(val) =>
            setStatutFilter(val as "ALL" | "ACTIVE" | "INACTIVE")
          }
          variant="muted"
          options={[
            { value: "ALL", label: "Tous les statuts" },
            { value: "ACTIVE", label: "En cours / Actifs" },
            { value: "INACTIVE", label: "Inactifs / Terminés" },
          ]}
        />
      </div>

      {/* Cartes des tournois (mobile) */}
      <div className="space-y-2 md:hidden">
        {filtered.length === 0 ? (
          <div className="glass-panel-strong px-5 py-10 text-center text-sm text-[#5A6270]">
            Aucun tournoi ne correspond à ces critères.
          </div>
        ) : (
          filtered.map((t) => (
            <article key={t.id} className="glass-panel-strong space-y-3 p-4">
              <div className="flex items-center justify-between gap-3">
                <Link
                  href={`/tournois/${t.id}`}
                  className="flex min-h-11 min-w-0 items-center break-words text-sm font-semibold text-[#11141A] hover:text-[#000091]"
                >
                  {t.nom}
                </Link>
                <span
                  className={`shrink-0 px-2.5 py-1 text-[10px] font-semibold tracking-widest uppercase ${
                    t.statut
                      ? "bg-[#000091] text-white"
                      : "bg-[#E9ECF2] text-[#49505C]"
                  }`}
                >
                  {t.statut ? "Actif" : "Inactif"}
                </span>
              </div>
              <p className="text-xs text-[#5A6270]">
                {t.jeu.titre} · {t.nbEquipes} équipes max
              </p>
              <p className="text-xs tabular-nums text-[#5A6270]">
                {t.dateDebut ?? "—"} → {t.dateFin ?? "—"}
              </p>
              <div className="grid grid-cols-2 gap-1.5">
                <Link
                  href={`/tournois/${t.id}?view=classic`}
                  className="flex min-h-11 items-center justify-center gap-1.5 bg-[#F2F4F8] text-[11px] font-medium uppercase tracking-wider text-[#11141A] hover:bg-[#11141A] hover:text-white"
                >
                  <LayoutList className="h-3.5 w-3.5" />
                  Classique
                </Link>
                <Link
                  href={`/tournois/${t.id}?view=tree`}
                  className="flex min-h-11 items-center justify-center gap-1.5 bg-[#11141A] text-[11px] font-medium uppercase tracking-wider text-white hover:bg-[#000091]"
                >
                  <GitBranch className="h-3.5 w-3.5" />
                  Arbre
                </Link>
              </div>
            </article>
          ))
        )}
      </div>

      {/* Tableau des tournois (tablette et ordinateur) */}
      <div className="glass-panel-strong hidden overflow-x-auto md:block">
        <table className="w-full text-left text-sm">
          <thead className="bg-[#ECEEF3]/80 text-[11px] font-semibold tracking-wider uppercase text-[#5A6270]">
            <tr>
              <th className="px-6 py-4">Tournoi</th>
              <th className="px-6 py-4">Jeu</th>
              <th className="px-6 py-4">Dates</th>
              <th className="px-6 py-4">Capacité</th>
              <th className="px-6 py-4">Statut</th>
              <th className="px-6 py-4 text-right">Suivi</th>
            </tr>
          </thead>
          <tbody>
            {filtered.length === 0 ? (
              <tr>
                <td
                  colSpan={6}
                  className="px-6 py-12 text-center text-sm text-[#5A6270]"
                >
                  Aucun tournoi ne correspond à ces critères.
                </td>
              </tr>
            ) : (
              filtered.map((t, idx) => (
                <tr
                  key={t.id}
                  className={
                    idx % 2 === 0 ? "bg-white/80" : "bg-[#F6F7FA]/80"
                  }
                >
                  <td className="px-6 py-4 font-semibold text-[#11141A]">
                    <Link
                      href={`/tournois/${t.id}`}
                      className="hover:text-[#000091]"
                    >
                      {t.nom}
                    </Link>
                  </td>
                  <td className="px-6 py-4 text-[#49505C]">{t.jeu.titre}</td>
                  <td className="px-6 py-4 text-xs tabular-nums text-[#5A6270]">
                    {t.dateDebut ?? "—"} → {t.dateFin ?? "—"}
                  </td>
                  <td className="px-6 py-4 text-xs tabular-nums text-[#5A6270]">
                    {t.nbEquipes} équipes max
                  </td>
                  <td className="px-6 py-4">
                    <span
                      className={`inline-block px-2.5 py-1 text-[10px] font-semibold tracking-widest uppercase ${
                        t.statut
                          ? "bg-[#000091] text-white"
                          : "bg-[#E9ECF2] text-[#49505C]"
                      }`}
                    >
                      {t.statut ? "Actif" : "Inactif"}
                    </span>
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex justify-end gap-1.5">
                      <Link
                        href={`/tournois/${t.id}?view=classic`}
                        className="inline-flex min-h-11 items-center gap-1.5 bg-[#F2F4F8] px-3 py-1.5 lg:min-h-0 text-[11px] font-medium uppercase tracking-wider text-[#11141A] hover:bg-[#11141A] hover:text-white"
                      >
                        <LayoutList className="h-3 w-3" />
                        Classique
                      </Link>
                      <Link
                        href={`/tournois/${t.id}?view=tree`}
                        className="inline-flex min-h-11 items-center gap-1.5 bg-[#11141A] px-3 py-1.5 lg:min-h-0 text-[11px] font-medium uppercase tracking-wider text-white hover:bg-[#000091]"
                      >
                        <GitBranch className="h-3 w-3" />
                        Arbre
                      </Link>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
