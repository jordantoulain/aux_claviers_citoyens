"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { CustomSelect } from "@/components/CustomSelect";
import { EquipeDto } from "@/features/equipe/types";
import { TournoiSummaryDto } from "@/features/tournoi/types";

export interface TeamWithTournament {
  equipe: EquipeDto;
  tournoi: TournoiSummaryDto;
}

export function TeamsDirectory({ items }: { items: TeamWithTournament[] }) {
  const [selectedTournoiId, setSelectedTournoiId] = useState<string>("ALL");

  const tournaments = useMemo(() => {
    const map = new Map<string, TournoiSummaryDto>();
    for (const item of items) {
      map.set(item.tournoi.id, item.tournoi);
    }
    return Array.from(map.values());
  }, [items]);

  const filtered = useMemo(() => {
    if (selectedTournoiId === "ALL") return items;
    return items.filter((item) => item.tournoi.id === selectedTournoiId);
  }, [items, selectedTournoiId]);

  return (
    <div className="space-y-6">
      <div className="glass-panel-strong flex flex-wrap items-center justify-between gap-4 p-4">
        <span className="text-xs font-semibold uppercase tracking-wider text-[#5A6270]">
          Filtrer par tournoi
        </span>
        <CustomSelect
          value={selectedTournoiId}
          onChange={setSelectedTournoiId}
          variant="muted"
          className="w-full sm:w-auto sm:min-w-64"
          options={[
            {
              value: "ALL",
              label: `Tous les tournois (${items.length} équipes)`,
            },
            ...tournaments.map((t) => ({
              value: t.id,
              label: `${t.nom} — ${t.jeu.titre}`,
            })),
          ]}
        />
      </div>

      <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
        {filtered.length === 0 ? (
          <div className="glass-panel-strong col-span-full p-10 text-center text-sm text-[#5A6270]">
            Aucune équipe inscrite pour le moment.
          </div>
        ) : (
          filtered.map(({ equipe, tournoi }) => (
            <article
              key={equipe.id}
              className="glass-panel-strong flex min-w-0 flex-col justify-between space-y-5 p-5 sm:p-6"
            >
              <div className="space-y-4">
                <div className="flex items-center justify-between gap-2">
                  <Link
                    href={`/tournois/${tournoi.id}`}
                    className="inline-flex min-h-11 min-w-0 items-center bg-[#F2F4F8] px-2.5 py-1 text-[10px] font-semibold tracking-wider uppercase text-[#11141A] hover:bg-[#000091] hover:text-white"
                  >
                    {tournoi.nom}
                  </Link>
                  <span className="text-xs font-semibold tabular-nums text-[#000091]">
                    {equipe.points} pts
                  </span>
                </div>

                <div className="flex items-center gap-3.5">
                  {equipe.urlImage ? (
                    <img
                      src={equipe.urlImage}
                      alt={equipe.nom}
                      className="h-12 w-12 bg-[#F3F4F7] object-cover"
                    />
                  ) : (
                    <div className="flex h-12 w-12 items-center justify-center bg-[#ECEEF3] text-xs font-semibold text-[#11141A]">
                      {equipe.nom.slice(0, 2).toUpperCase()}
                    </div>
                  )}
                  <div className="min-w-0">
                    <h2 className="break-words text-base font-semibold text-[#11141A]">
                      {equipe.nom}
                    </h2>
                    <p className="text-xs text-[#5A6270]">{tournoi.jeu.titre}</p>
                  </div>
                </div>
              </div>

              <div className="space-y-1.5">
                <p className="text-[10px] font-semibold tracking-widest uppercase text-[#5A6270]">
                  Joueurs ({equipe.joueurs.length})
                </p>
                {equipe.joueurs.length === 0 ? (
                  <p className="bg-[#F3F4F7] px-3 py-2 text-xs text-[#737B89]">
                    Aucun joueur assigné
                  </p>
                ) : (
                  <div className="flex flex-wrap gap-1.5">
                    {equipe.joueurs.map((j) => (
                      <span
                        key={j.id}
                        className="bg-[#F3F4F7] px-2.5 py-1 text-xs text-[#11141A]"
                      >
                        {j.tagname}
                      </span>
                    ))}
                  </div>
                )}
              </div>
            </article>
          ))
        )}
      </div>
    </div>
  );
}
