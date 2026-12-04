"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { GitBranch, LayoutList, Search } from "lucide-react";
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

        <select
          value={selectedJeuId}
          onChange={(e) => setSelectedJeuId(e.target.value)}
          className="bg-[#F3F4F7] px-3.5 py-2.5 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        >
          <option value="ALL">Tous les jeux</option>
          {jeux.map((j) => (
            <option key={j.id} value={j.id}>
              {j.titre}
            </option>
          ))}
        </select>

        <select
          value={statutFilter}
          onChange={(e) =>
            setStatutFilter(e.target.value as "ALL" | "ACTIVE" | "INACTIVE")
          }
          className="bg-[#F3F4F7] px-3.5 py-2.5 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        >
          <option value="ALL">Tous les statuts</option>
          <option value="ACTIVE">En cours / Actifs</option>
          <option value="INACTIVE">Inactifs / Terminés</option>
        </select>
      </div>

      {/* Tableau des tournois */}
      <div className="glass-panel-strong overflow-x-auto">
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
                        className="inline-flex items-center gap-1.5 bg-[#F2F4F8] px-3 py-1.5 text-[11px] font-medium uppercase tracking-wider text-[#11141A] hover:bg-[#11141A] hover:text-white"
                      >
                        <LayoutList className="h-3 w-3" />
                        Classique
                      </Link>
                      <Link
                        href={`/tournois/${t.id}?view=tree`}
                        className="inline-flex items-center gap-1.5 bg-[#11141A] px-3 py-1.5 text-[11px] font-medium uppercase tracking-wider text-white hover:bg-[#000091]"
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
